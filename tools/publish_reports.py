"""Publish coverage reports and README badges to the codex/coverage branch."""

import argparse
import json
import shutil
import subprocess
import tempfile
import time
from pathlib import Path

BRANCH = "codex/coverage"
# Android's report keeps the address it had before the other platforms joined.
REPORTS = {"android": "", "ios": "ios", "web": "web"}


def totals(lcov):
    """Return the hit and executable line counts of an lcov file."""
    hit = count = 0
    for line in lcov.splitlines():
        if line.startswith("LH:"):
            hit += int(line[3:])
        elif line.startswith("LF:"):
            count += int(line[3:])
    return hit, count


def coverage_badge(hit, count):
    """Describe a badge as Shields reads it, https://shields.io/badges/endpoint-badge."""
    value = 100 * hit / count
    color = "brightgreen" if value >= 90 else "green" if value >= 75 else "yellowgreen" if value >= 60 else "orange"
    return {"schemaVersion": 1, "label": "coverage", "message": f"{value:.1f}%", "color": color}


def write_coverage_badges(root):
    """Write a badge for each published report and one for all of them together."""
    found = {}
    for platform, folder in REPORTS.items():
        lcov = root / folder / "lcov.info"
        if lcov.is_file():
            hit, count = totals(lcov.read_text(encoding="utf-8"))
            if count:
                found[platform] = hit, count
    if found:
        found["all"] = sum(hit for hit, _ in found.values()), sum(count for _, count in found.values())
    (root / "badges").mkdir(exist_ok=True)
    for platform, (hit, count) in found.items():
        (root / "badges" / f"coverage-{platform}.json").write_text(
            json.dumps(coverage_badge(hit, count)) + "\n", encoding="utf-8")


def publish(source, folder, remote, message, attempts=5):
    """Replace only these files. Another workflow may publish its own at the same time."""
    for attempt in range(attempts):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)

            def git(*args, check=True):
                return subprocess.run(["git", "-C", temporary, *args], check=check).returncode

            git("init", "--quiet", "-b", BRANCH)
            git("remote", "add", "origin", remote)
            exists = subprocess.run(["git", "ls-remote", "--exit-code", remote, f"refs/heads/{BRANCH}"],
                                    stdout=subprocess.DEVNULL).returncode
            if exists == 0:
                git("fetch", "--quiet", "--depth", "1", "origin", BRANCH)
                git("reset", "--quiet", "--hard", "FETCH_HEAD")
            elif exists != 2:
                raise RuntimeError(f"Cannot read {BRANCH}")
            target = root / folder
            target.mkdir(parents=True, exist_ok=True)
            for file in sorted(source.iterdir()):
                shutil.copyfile(file, target / file.name)
            write_coverage_badges(root)
            git("add", "--all")
            if git("diff", "--cached", "--quiet", check=False) == 0:
                print("Nothing changed.")
                return
            git("-c", "user.name=github-actions",
                "-c", "user.email=github-actions[bot]@users.noreply.github.com", "commit", "--quiet", "-m", message)
            if git("push", "origin", f"HEAD:refs/heads/{BRANCH}", check=False) == 0:
                return
        time.sleep(2 * attempt + 1)
    raise RuntimeError(f"Could not push to {BRANCH}")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("source", type=Path, help="Folder with the files to publish")
    parser.add_argument("folder", help="Folder on the branch, or . for its root")
    parser.add_argument("--remote", default="https://github.com/doradsoft/Ulpan.git")
    parser.add_argument("--message", required=True)
    args = parser.parse_args()
    publish(args.source.resolve(), args.folder, args.remote, args.message)


if __name__ == "__main__":
    main()
