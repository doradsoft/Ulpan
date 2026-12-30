"""Measure the app's slowest moments on one emulator and compare them with the base commit.

Hosted runners differ in speed, so a change is compared with its base on the same machine.
The limits catch what slows down gradually, over many small changes.
"""

import argparse
import json
import os
import shutil
import subprocess
import tempfile
from pathlib import Path
from statistics import median

ROOT = Path(__file__).resolve().parents[1]
PERF = ROOT / "android/build/perf"
RESULTS = PERF / "results"
APP = "com.doradsoft.ulpan"
SUITE = APP + ".benchmark"
OUTPUT = f"/sdcard/Android/media/{SUITE}"

# Benchmark method: what the player waits for, and its limit in milliseconds on the CI emulator.
CHECKS = {
    "openApp": ("Open the app, to the first frame", 2_500),
    "returnHome": ("Press Home in a game, longest frame", 200),
    "scrollLibrary": ("Scroll the library, longest frame", 120),
    "wheelLibrary": ("Wheel down and back on a wide screen, longest frame", 120),
}
# A slowdown must exceed both, because short measurements vary more from run to run.
SLOWER, MARGIN = 1.35, 25


def build(checkout, *tasks):
    subprocess.run([checkout / "android/gradlew", "--no-watch-fs", "--console=plain", "--max-workers=4",
                    "-PdevAbi=x86_64", *tasks, "-x", ":app:lintVitalBenchmark"], cwd=checkout / "android", check=True)
    return checkout / "android/app/build/outputs/apk/benchmark/app-x86_64-benchmark.apk"


def assemble(base):
    shutil.rmtree(PERF, ignore_errors=True)
    RESULTS.mkdir(parents=True)
    shutil.copy(build(ROOT, ":app:assembleBenchmark", ":benchmark:assembleBenchmark"), PERF / "head.apk")
    shutil.copy(ROOT / "android/benchmark/build/outputs/apk/benchmark/benchmark-benchmark.apk", PERF / "suite.apk")
    known = base and subprocess.run(["git", "cat-file", "-e", f"{base}:android/app/src/benchmark/AndroidManifest.xml"],
                                    cwd=ROOT, stderr=subprocess.DEVNULL).returncode == 0
    if not known:
        print("The base has no performance build. Checking the limits only.", flush=True)
        return
    with tempfile.TemporaryDirectory() as temp:
        checkout = Path(temp) / "base"
        subprocess.run(["git", "worktree", "add", "--detach", checkout, base], cwd=ROOT, check=True)
        try:
            shutil.copy(build(checkout, ":app:assembleBenchmark"), PERF / "base.apk")
        finally:
            subprocess.run(["git", "worktree", "remove", "--force", checkout], cwd=ROOT, check=True)


def read(report):
    """The median over the iterations, taking the longest frame of each where frames are measured."""
    values = {}
    for row in report["benchmarks"]:
        if "timeToInitialDisplayMs" in row["metrics"]:
            runs = row["metrics"]["timeToInitialDisplayMs"]["runs"]
        else:
            # The emulator sometimes records no frame in an iteration. That measures nothing, neither fast nor slow.
            every = row["sampledMetrics"]["frameDurationCpuMs"]["runs"]
            runs = [max(frames) for frames in every if frames]
            if len(runs) * 2 <= len(every):
                raise ValueError(f"{row['name']}: only {len(runs)} of {len(every)} iterations recorded frames")
        print(f"{row['name']}: {', '.join(f'{run:.0f}' for run in runs)} ms", flush=True)
        values[row["name"]] = median(runs)
    if values.keys() != CHECKS.keys():
        raise ValueError(f"Wrong measurements: {sorted(values.keys() ^ CHECKS.keys())}")
    return values


def judge(head, base):
    """Return a Markdown table and the reasons to fail."""
    lines = ["### Performance", "", "| | Base | This build | Limit |", "| --- | ---: | ---: | ---: |"]
    failures = []
    for name, (label, limit) in CHECKS.items():
        now, before = head[name], base[name] if base else None
        lines.append(f"| {label} | {f'{before:.0f} ms' if base else '-'} | {now:.0f} ms | {limit} ms |")
        if now > limit:
            failures.append(f"{label}: {now:.0f} ms is over the limit of {limit} ms")
        if base and now > before * SLOWER and now > before + MARGIN:
            failures.append(f"{label}: {now:.0f} ms, up from {before:.0f} ms on the base")
    return "\n".join(lines), failures


def missing_perfetto_frames(output):
    # Only retry the specific failure where Android supplies no frames for a
    # single measurement. Never retry a measured regression or a test failure.
    return ("java.lang.IllegalStateException: Observed no expect/actual slices in trace, "
            "please report bug and attach perfetto trace." in output
            and f"Tests run: {len(CHECKS)},  Failures: 1" in output.splitlines()
            and "There was 1 failure:" in output.splitlines())


def measure(adb, name):
    subprocess.run([*adb, "install", "-r", "-d", PERF / f"{name}.apk"], check=True)
    for attempt in range(1, 4):
        subprocess.run([*adb, "shell", "rm", "-rf", OUTPUT], check=True)
        result = subprocess.run([*adb, "shell", "am", "instrument", "-w",
                                 "-e", "androidx.benchmark.suppressErrors", "EMULATOR",
                                 f"{SUITE}/androidx.test.runner.AndroidJUnitRunner"],
                                check=True, capture_output=True, text=True, encoding="utf-8")
        print(result.stdout, flush=True)
        complete = f"OK ({len(CHECKS)} tests)" in result.stdout.splitlines()
        folder = name if complete else f"{name}-incomplete-{attempt}"
        subprocess.run([*adb, "pull", OUTPUT, RESULTS / folder], check=True)
        if complete:
            break
        if attempt == 3 or not missing_perfetto_frames(result.stdout):
            raise SystemExit(f"The {name} measurements did not finish")
        print(f"No frame data in trace for {name}, repeating the suite on this emulator", flush=True)
    report, = (RESULTS / name).rglob("*benchmarkData.json")
    return read(json.loads(report.read_text(encoding="utf-8")))


def run(serial):
    adb = [str(Path(os.environ["ANDROID_HOME"]) / "platform-tools" / "adb"), "-s", serial]
    subprocess.run([*adb, "install", "-r", PERF / "suite.apk"], check=True)
    base = measure(adb, "base") if (PERF / "base.apk").exists() else None
    table, failures = judge(measure(adb, "head"), base)
    print(table)
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            print(table, file=summary)
    for failure in failures:
        print(f"::error::{failure}")
    if failures:
        raise SystemExit(1)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    commands = parser.add_subparsers(dest="command", required=True)
    commands.add_parser("assemble").add_argument("--base", default="")
    commands.add_parser("run").add_argument("--device", required=True)
    options = parser.parse_args()
    if options.command == "assemble":
        assemble(options.base)
    else:
        run(options.device)
