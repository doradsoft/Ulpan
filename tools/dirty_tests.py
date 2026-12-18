"""Run only affected tests using successful, per-test execution evidence."""

import argparse
import hashlib
import inspect
import json
import os
import re
import subprocess
import sys
import unittest
from concurrent.futures import ThreadPoolExecutor
from copy import deepcopy
from pathlib import Path

import impact

ROOT = Path(__file__).resolve().parents[1]
ANDROID = ROOT / "android"
BUILD = ANDROID / "app/build"
EVIDENCE = BUILD / "impact"
BASELINES = ANDROID / "build/coverage-trees"
PACKAGE = "com.doradsoft.ulpan"


def output(*args):
    return subprocess.check_output(args, cwd=ROOT, text=True, encoding="utf-8").strip()


def inputs(suite, paths):
    """Hash the working files too, so local, staged and accumulated changes all count."""
    def relevant(path):
        if path in ("tools/dirty_tests.py", "tools/impact.py", ".github/workflows/android.yml"):
            return True
        if suite == "python":
            return path.startswith("tools/") and path.endswith(".py")
        if path.startswith(("android/app/src/test/", "android/app/src/impactJvm/")):
            return suite == "jvm"
        if path.startswith(("android/app/src/androidTest/", "android/app/src/impactAndroid/")):
            return suite == "device"
        return path.startswith("android/") or path == "docs/index.html"

    return {path: hashlib.sha256((ROOT / path).read_bytes()).hexdigest()
            for path in paths if relevant(path) and (ROOT / path).is_file()}


def kotlin_tests(suite, files):
    """Ulpan uses JUnit 4, with one test class per Kotlin file."""
    source = "test" if suite == "jvm" else "androidTest"
    tests = {}
    for path in files:
        if not path.startswith(f"android/app/src/{source}/") or not path.endswith(".kt"):
            continue
        code = (ROOT / path).read_text(encoding="utf-8")
        annotations = re.findall(r"@(?:org\.junit\.)?Test\b", code)
        if not annotations:
            continue
        package = re.search(r"(?m)^package\s+([\w.]+)", code)
        classes = re.findall(r"(?m)^(?:public )?class\s+(\w+)", code)
        methods = re.findall(r"@(?:org\.junit\.)?Test\b(?:\([^)]*\))?\s+(?:public\s+)?fun\s+(\w+)\s*\(", code)
        if not package or len(classes) != 1 or len(set(methods)) != len(annotations):
            raise ValueError(f"Unsupported JUnit declaration in {path}. Check test discovery.")
        for method in methods:
            tests[f"{package[1]}.{classes[0]}#{method}"] = path
    return tests


def python_tests():
    def cases(suite):
        for test in suite:
            if isinstance(test, unittest.TestSuite):
                yield from cases(test)
            else:
                yield test

    discovered = unittest.defaultTestLoader.discover(str(ROOT / "tools"))
    if unittest.defaultTestLoader.errors:
        raise ValueError(unittest.defaultTestLoader.errors)
    return {test.id(): Path(inspect.getfile(type(test))).resolve().relative_to(ROOT).as_posix()
            for test in cases(discovered)}


def run_python(selected, files, tests):
    modules = {str(ROOT / path): path for path in files.keys() - set(tests.values()) if path.endswith(".py")}
    evidence = {}

    class Result(unittest.TextTestResult):
        def startTest(self, test):
            super().startTest(test)
            self.hits = set()
            sys.setprofile(self.record)

        def record(self, frame, event, arg):
            if event == "call" and frame.f_code.co_filename in modules:
                self.hits.add(modules[frame.f_code.co_filename])

        def stopTest(self, test):
            sys.setprofile(None)
            super().stopTest(test)

        def addSuccess(self, test):
            evidence[test.id()] = sorted(self.hits)
            super().addSuccess(test)

    suite = unittest.defaultTestLoader.loadTestsFromNames(list(selected))
    result = unittest.TextTestRunner(resultclass=Result).run(suite)
    if not result.wasSuccessful():
        raise RuntimeError("Python tests failed")
    return evidence


def gradle(*tasks):
    wrapper = ANDROID / ("gradlew.bat" if os.name == "nt" else "gradlew")
    subprocess.run([wrapper, "--no-watch-fs", "--console=plain", "--max-workers=4", "-PulpanImpact=true", *tasks],
                   cwd=ANDROID, check=True)


def decode_hits(report, classes):
    evidence = {}
    for line in report.splitlines():
        case, result, *hits = line.split("\t")
        if result != "passed" or case in evidence:
            raise ValueError(f"Duplicate or unsuccessful test {case} ({result})")
        evidence[case] = sorted({classes[hit] for hit in hits if hit in classes})
        if not evidence[case]:
            raise ValueError(f"No mapped application coverage for {case}")
    return evidence


def run_device(adb, selected, all_tests):
    apk = BUILD / "outputs/apk"
    abi = output(*adb, "shell", "getprop", "ro.product.cpu.abi")
    for path in (apk / f"debug/app-{abi}-debug.apk", apk / "androidTest/debug/app-debug-androidTest.apk"):
        subprocess.run([*adb, "install", "-r", "-t", path], check=True)
    private = [*adb, "shell", "run-as", PACKAGE]
    output(*private, "rm", "-f", "files/impact.tsv")
    args = [] if all_tests else ["-e", "class", ",".join(selected)]
    log = output(*adb, "shell", "am", "instrument", "-w", "-r", *args,
                 "-e", "listener", PACKAGE + ".impact.ImpactListener",
                 PACKAGE + ".test/androidx.test.runner.AndroidJUnitRunner")
    if f"OK ({len(selected)} test" not in log or "INSTRUMENTATION_CODE: -1" not in log:
        print(log)
        raise RuntimeError("Instrumentation failed or executed an unexpected number of tests")
    return output(*private, "cat", "files/impact.tsv")


def read_baseline(path):
    if not path.is_file():
        return None
    try:
        tree = json.loads(path.read_text(encoding="utf-8"))
    except (ValueError, OSError):
        return None
    sha = tree.get("snapshot") if isinstance(tree, dict) else None
    if not isinstance(sha, str) or not re.fullmatch("[0-9a-f]{40}", sha):
        return None
    if subprocess.run(["git", "merge-base", "--is-ancestor", sha, "HEAD"], cwd=ROOT).returncode:
        return None
    return tree


def write_json(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    temp = path.with_suffix(".tmp")
    temp.write_text(json.dumps(data, sort_keys=True, indent=2) + "\n", encoding="utf-8")
    temp.replace(path)


def run(args):
    head = output("git", "rev-parse", "HEAD")
    paths = output("git", "ls-files", "-z", "--cached", "--others", "--exclude-standard").split("\0")
    plans = []
    for suite, serial in [("python", None), ("jvm", None)] + [("device", s) for s in dict.fromkeys(args.device)]:
        key, adb = suite, None
        if serial:
            adb = [str(Path(os.environ["ANDROID_HOME"]) / "platform-tools" / "adb"), "-s", serial]
            profile = [serial, output(*adb, "shell", "getprop", "ro.build.fingerprint"),
                       output(*adb, "shell", "wm", "size"), output(*adb, "shell", "wm", "density")]
            key += "-" + hashlib.sha256(repr(profile).encode()).hexdigest()[:16]
        files = inputs(suite, paths)
        tests = python_tests() if suite == "python" else kotlin_tests(suite, files)
        path = BASELINES / f"{key}.json"
        tree = None if args.full else read_baseline(path)
        selected = impact.select(suite, files, tests, tree)
        summary = f"{serial or suite}: {len(selected)} of {len(tests)} tests selected"
        print(summary, flush=True)
        write_json(EVIDENCE / f"selection-{key}.json",
                   {"selected": selected, "skipped": sorted(tests.keys() - selected.keys())})
        if os.environ.get("GITHUB_STEP_SUMMARY"):
            with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as md:
                print(f"### {summary}", file=md)
                for case, why in selected.items():
                    print(f"- `{case}` — {', '.join(why)}", file=md)
        if selected:
            plans.append((suite, adb, files, tests, path, tree, selected))
    if args.plan:
        return

    def execute(plan):
        suite, adb, files, tests, path, tree, selected = plan
        # An interrupted run must retry its selection, including a forced rerun of an unchanged tree.
        if tree is None:
            path.unlink(missing_ok=True)
        elif path.is_file() and isinstance(tree.get("tests"), dict):
            pending = deepcopy(tree)
            for case in selected.keys() & pending["tests"].keys():
                if isinstance(pending["tests"][case], dict):
                    pending["tests"][case]["passed"] = False
            write_json(path, pending)
        all_tests = len(selected) == len(tests)
        if suite == "python":
            evidence = run_python(selected, files, tests)
        else:
            if suite == "jvm":
                report = EVIDENCE / "jvm.tsv"
                report.unlink(missing_ok=True)
                gradle(":app:impactTest", *([] if all_tests else ["-PimpactTests=" + ",".join(selected)]))
                raw = report.read_text(encoding="utf-8")
            else:
                raw = run_device(adb, selected, all_tests)
            mapping = (EVIDENCE / "classes.tsv").read_text(encoding="utf-8").splitlines()
            evidence = decode_hits(raw, dict(line.split("\t") for line in mapping))
        if evidence.keys() != selected.keys():
            raise ValueError(f"Selection and results disagree: {evidence.keys() ^ selected.keys()}")
        updated = impact.update(suite, files, tests, tree, evidence, head)
        write_json(path, updated)
        print(f"{path.stem}: verified {len(evidence)} results", flush=True)

    # Capture the revision before running any tests, including tests which patch the process environment.
    devices = [plan for plan in plans if plan[0] == "device"]
    if devices:
        code = output("git", "rev-list", "--first-parent", "--count", head)
    for plan in plans:
        if plan[0] != "device":
            execute(plan)
    if devices:
        gradle(":app:impactMap", ":app:assembleDebug", ":app:assembleDebugAndroidTest", f"-PplayVersionCode={code}")
        # Each device runs its own cases serially. Only independent devices can run in parallel.
        with ThreadPoolExecutor(max_workers=len(devices)) as pool:
            list(pool.map(execute, devices))


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--device", action="append", default=[], metavar="SERIAL",
                        help="Also install and run affected instrumentation tests on this adb device")
    parser.add_argument("--full", action="store_true", help="Regenerate the selected suites' coverage from scratch")
    parser.add_argument("--plan", action="store_true", help="Write selection manifests without running tests")
    run(parser.parse_args())
