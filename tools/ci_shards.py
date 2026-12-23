"""CI-only Android partitioning. A shard can publish evidence, never a passing suite."""

import argparse
import json
import os
from pathlib import Path

import dirty_tests as runner
import impact
import shard_plan

# CI uses the one emulator recipe in test_android.sh, which is part of the device input hash.
DEVICE = runner.BASELINES / "device-ci.json"
RESULTS = runner.ANDROID / "build/shards"


def selection(full):
    paths = runner.output("git", "ls-files", "-z", "--cached", "--others", "--exclude-standard").split("\0")
    files = runner.inputs("device", paths)
    tests = runner.kotlin_tests("device", files)
    tree = None if full else runner.read_baseline(DEVICE)
    selected = impact.select("device", files, tests, tree)
    timings = tree.get("timings") if tree else None
    matrix = [{"number": i, "cases": ",".join(group)}
              for i, group in enumerate(shard_plan.plan(selected, timings), 1)]
    return files, tests, tree, selected, matrix


def plan(full):
    _, tests, _, selected, matrix = selection(full)
    summary = f"Android: {len(selected)} of {len(tests)} tests across {len(matrix)} emulators"
    print(summary)
    lines = [f"### {summary}", ""]
    for row in matrix:
        cases = row["cases"].split(",")
        lines.append(f"#### Shard {row['number']} · {len(cases)} tests")
        for case in cases:
            lines.append(f"- `{case}` — {', '.join(selected[case])}")
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as md:
            print("\n".join(lines), file=md)
    with open(os.environ.get("GITHUB_OUTPUT", os.devnull), "a", encoding="utf-8") as out:
        print("matrix=" + json.dumps(matrix, separators=(",", ":")), file=out)
        print(f"count={len(matrix)}", file=out)


def membership(report, expected):
    cases = {}
    for line in report.splitlines():
        case, status, payload, *hits, timing = line.split("\t")
        if status != "passed" or case in cases or not hits or not payload or not timing.startswith("ms="):
            raise ValueError(f"Invalid result for {case}")
        duration = int(timing[3:])
        if duration < 1:
            raise ValueError(f"Invalid duration for {case}")
        cases[case] = duration
    if cases.keys() != set(expected):
        raise ValueError(f"Wrong cases in shard: {cases.keys() ^ set(expected)}")
    return cases


def run_shard(serial):
    number = int(os.environ["SHARD_NUMBER"])
    cases = os.environ["SHARD_CASES"].split(",")
    tests = runner.kotlin_tests("device", runner.output("git", "ls-files", "-z").split("\0"))
    if not set(cases) <= tests.keys() or len(set(cases)) != len(cases):
        raise ValueError("Invalid shard assignment")
    adb = [str(Path(os.environ["ANDROID_HOME"]) / "platform-tools" / "adb"), "-s", serial]
    profile = [runner.output(*adb, "shell", "getprop", "ro.build.fingerprint"),
               runner.output(*adb, "shell", "wm", "size"), runner.output(*adb, "shell", "wm", "density")]
    head = runner.output("git", "rev-parse", "HEAD")
    print(f"Shard {number}: running {len(cases)} tests on {profile}", flush=True)
    raw = runner.run_device(adb, cases, False)
    timings = membership(raw, cases)
    runner.write_json(RESULTS / f"shard-{number}.json",
                      {"head": head, "number": number, "profile": profile, "report": raw})
    print(f"Shard {number}: verified {len(timings)} results in {sum(timings.values()) / 1000:.1f}s")


def collect(directory, head, matrix, selected):
    expected = {f"shard-{row['number']}.json" for row in matrix}
    if {path.name for path in directory.glob("shard-*.json")} != expected:
        raise ValueError("Missing or extra Android shard files")
    reports, times, profile = [], {}, None
    for row in matrix:
        result = json.loads((directory / f"shard-{row['number']}.json").read_text(encoding="utf-8"))
        if result["head"] != head or result["number"] != row["number"]:
            raise ValueError("Wrong commit or shard number")
        if not result["profile"] or (profile is not None and profile != result["profile"]):
            raise ValueError("Inconsistent Android emulator profiles")
        profile = result["profile"]
        samples = membership(result["report"], row["cases"].split(","))
        if times.keys() & samples.keys():
            raise ValueError("Overlapping Android shard results")
        times.update(samples)
        reports.append(result["report"].rstrip())
    if times.keys() != set(selected):
        raise ValueError("Android shards do not cover exactly the selected tests")
    return "\n".join(reports), times, profile


def merge(args):
    files, tests, tree, selected, matrix = selection(args.full)
    if matrix != json.loads(os.environ["SHARD_MATRIX"]):
        raise ValueError("Shard plan differs from the current selection and saved timing history")
    head = runner.output("git", "rev-parse", "HEAD")
    raw, times, profile = collect(RESULTS, head, matrix, selected)
    if selected:
        if len(selected) < len(tests) and tree.get("profile") != profile:
            raise ValueError("Emulator profile changed. Rebuild the baseline with full_tests.")
        runner.gradle(":app:impactMap")
        classes = (runner.EVIDENCE / "classes.tsv").read_text(encoding="utf-8").splitlines()
        evidence, probes = runner.decode_hits(raw, dict(line.split("\t") for line in classes))
        updated = impact.update("device", files, tests, tree, evidence, head)
        runner.retain_probes(updated, tree, probes)
        timings = shard_plan.update(tree.get("timings") if tree else None, times)
        updated["timings"] = {case: row for case, row in timings.items() if case in tests}
        updated["profile"] = profile
        tree = updated
    print(f"Verified {len(selected)} Android tests from {len(matrix)} shards, "
          f"reused {len(tests) - len(selected)}", flush=True)
    # The host already honored --full. Validate its evidence instead of rerunning the tests.
    args.full = False
    runner.run(args, verified_trees={DEVICE: tree})


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    for action in ("plan", "merge"):
        commands.add_parser(action).add_argument("--full", action="store_true")
    commands.add_parser("assemble")
    commands.add_parser("run").add_argument("--device", required=True)
    args = parser.parse_args()
    if args.command == "plan":
        plan(args.full)
    elif args.command == "assemble":
        # CI shards only boot the x86_64 emulator image; the checks job builds all ABIs and the bundle.
        runner.gradle(":app:assembleDebug", ":app:assembleDebugAndroidTest", "-PdevAbi=x86_64")
    elif args.command == "run":
        run_shard(args.device)
    else:
        args.plan = False
        args.device = []
        merge(args)
