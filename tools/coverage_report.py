"""Publish app line coverage and the executable part of the exact Git diff."""

import argparse
import json
import os
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
IMPACT = ROOT / "android/app/build/impact"
PROJECT = "https://github.com/doradsoft/Ulpan"
PREFIX = "android/app/src/main/java/com/doradsoft/ulpan/"


def git(*args):
    return subprocess.check_output(["git", *args], cwd=ROOT, text=True, encoding="utf-8").strip()


def added_lines(diff):
    """Parse new-side ranges from git diff -U0, including entire added files."""
    result = {}
    lines = None
    for line in diff.splitlines():
        if line.startswith("diff --git "):
            lines = None
        elif line.startswith("+++ b/"):
            lines = result.setdefault(line[6:], set())
        elif lines is not None and line.startswith("@@ "):
            hunk = re.match(r"@@ -\d+(?:,\d+)? \+(\d+)(?:,(\d+))? @@", line)
            if not hunk:
                raise ValueError(f"Unexpected hunk {line!r}")
            start, count = int(hunk[1]), int(hunk[2] or 1)
            lines.update(range(start, start + count))
    return result


def percentage(hit, count):
    return f"{100 * hit / count:.2f}%" if count else "—"


def badge(value):
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="158" height="22" role="img" aria-label="Android coverage {value}">
<title>Android line coverage {value}</title>
<rect width="158" height="22" rx="4" fill="#16483f"/>
<path fill="#087965" d="M96 0h58q4 0 4 4v14q0 4-4 4H96z"/>
<g font-family="Verdana,Arial,sans-serif" font-size="11" text-anchor="middle" fill="#fff">
<text x="48" y="15">app coverage</text><text x="127" y="15">{value}</text>
</g></svg>
'''


def report(files, changed, sha, base):
    rows, lcov = [], []
    total = covered = patch_total = patch_hit = 0
    for path, values in sorted(files.items()):
        lines, hits = set(values["executable"]), set(values["covered"])
        if not path.startswith(PREFIX) or not lines or not hits <= lines or min(lines) < 1:
            raise ValueError(f"Invalid coverage for {path}")
        new = changed.get(path, set()) & lines
        total += len(lines)
        covered += len(hits)
        patch_total += len(new)
        patch_hit += len(new & hits)
        url = f"{PROJECT}/blob/{sha}/{path}"
        misses = sorted(new - hits)
        links = ", ".join(f"[{n}]({url}#L{n})" for n in misses[:8])
        if len(misses) > 8:
            links += f" +{len(misses) - 8}"
        rows.append(f"| [{path.removeprefix(PREFIX)}]({url}) | {len(hits)}/{len(lines)} "
                    f"| {percentage(len(hits), len(lines))} | {percentage(len(new & hits), len(new))} | {links} |")
        lcov.extend(["TN:Ulpan", f"SF:{path}"])
        lcov.extend(f"DA:{n},{int(n in hits)}" for n in sorted(lines))
        lcov.extend([f"LF:{len(lines)}", f"LH:{len(hits)}", "end_of_record"])
    if not total:
        raise ValueError("Empty coverage report")
    value = percentage(covered, total)
    header = ["# Ulpan · Android line coverage", "",
              f"**{value}** · {covered:,} of {total:,} executable Kotlin lines at "
              f"[{sha[:8]}]({PROJECT}/commit/{sha}).", ""]
    if base:
        patch = f"**{percentage(patch_hit, patch_total)}** · {patch_hit:,} of {patch_total:,}" if patch_total else "No"
        header.extend([f"{patch} executable lines added or modified since "
                       f"[{base[:8]}]({PROJECT}/commit/{base}).", ""])
    header.extend(["JaCoCo counts a line once if any instruction ran. The report includes cached results "
                   "from unchanged passing tests. A dash indicates no executable lines in the diff.", "",
                   "| Application source | Hits | Coverage | Changed lines | Missed changed lines |",
                   "|---|---:|---:|---:|---|"])
    return {"README.md": "\n".join(header + rows) + "\n", "lcov.info": "\n".join(lcov) + "\n",
            "coverage.svg": badge(value)}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="", help="Revision to compare to the tested tree")
    parser.add_argument("--output", type=Path, default=IMPACT / "report")
    args = parser.parse_args()
    sha = git("rev-parse", "HEAD")
    base = git("rev-parse", "--verify", "--end-of-options", args.base + "^{commit}") \
        if args.base and args.base != "0" * 40 else ""
    changed = added_lines(git("diff", "--no-ext-diff", "--no-color", "-U0", base, "--", PREFIX)) if base else {}
    files = json.loads((IMPACT / "lines.json").read_text(encoding="utf-8"))
    out = report(files, changed, sha, base)
    args.output.mkdir(parents=True, exist_ok=True)
    for name, content in out.items():
        (args.output / name).write_text(content, encoding="utf-8")
    print(out["README.md"].split("JaCoCo")[0])
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            summary.write(out["README.md"])


if __name__ == "__main__":
    main()
