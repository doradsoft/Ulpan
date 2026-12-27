"""One release identity for Android, iOS and the static website."""

import argparse
import json
import re
import subprocess
from pathlib import Path


ROOT = Path(__file__).resolve().parents[1]
PLAY_MAX_CODE = 2_100_000_000


def encode(version: str) -> int:
    if not re.fullmatch(r"(?:0|[1-9][0-9]*)\.(?:0|[1-9][0-9]?)\.(?:0|[1-9][0-9]?)", version):
        raise ValueError(f"Expected major.minor.patch with minor and patch in 0..99, got {version!r}")
    major, minor, patch = map(int, version.split("."))
    return major * 10_000 + minor * 100 + patch


def display(code: int) -> str:
    if not 1 <= code <= PLAY_MAX_CODE:
        raise ValueError(f"Build {code} is outside the Google Play range")
    major, rest = divmod(code, 10_000)
    minor, patch = divmod(rest, 100)
    return f"{major}.{minor}.{patch}"


def current(root: Path = ROOT) -> tuple[str, int]:
    """Follow the first parent so a merge advances once, regardless of branch size."""
    def git(*args):
        return subprocess.check_output(["git", *args], cwd=root, text=True, encoding="utf-8").strip()

    if git("rev-parse", "--is-shallow-repository") == "true":
        raise ValueError("Versioning requires full history. Run git fetch --unshallow.")

    base = (root / "VERSION").read_text(encoding="utf-8").strip()
    code = encode(base)
    anchors = git("log", "--first-parent", "-2", "--format=%H", "HEAD", "--", "VERSION").splitlines()
    tip = "HEAD"
    # Preview an uncommitted change exactly as it would ship on the next commit.
    if anchors and git("show", f"{anchors[0]}:VERSION") == base:
        tip = anchors.pop(0)
        distance = int(git("rev-list", "--first-parent", "--count", f"{tip}..HEAD"))
    else:
        distance = 0
    if anchors:
        previous = anchors[0]
        prior_code = encode(git("show", f"{previous}:VERSION"))
        prior_code += int(git("rev-list", "--first-parent", "--count", f"{previous}..{tip}"))
        if tip != "HEAD":
            prior_code -= 1  # Exclude the commit that started the new series.
        if code <= prior_code:
            raise ValueError(f"VERSION must advance beyond {display(prior_code)} (build {prior_code})")
    code += distance
    return display(code), code


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--json", action="store_true")
    args = parser.parse_args()
    try:
        version, build = current()
    except ValueError as error:
        parser.error(str(error))
    if args.json:
        print(json.dumps({"version": version, "build": build}))
    else:
        print(version, build)
