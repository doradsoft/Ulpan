"""Report line coverage of a platform and the executable part of the exact Git diff."""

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
# Name, language, source folder and how a line is counted.
PLATFORMS = {
    "android": ("Android", "Kotlin", PREFIX,
                "JaCoCo counts a line once if any instruction ran. The report includes cached results "
                "from unchanged passing tests."),
    "ios": ("iOS", "Swift", "ios/Ulpan/",
            "Xcode counts a line if the unit or interface tests ran it on iPhone, iPhone Duo or iPad."),
    "web": ("Website", "TypeScript", "web/src/",
            "The report covers the modules published to the browser. A line counts if any part of it ran in "
            "the Playwright tests, or if the unit tests ran it."),
}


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


def read_lines(path, prefix):
    """Read lines.json, the output of xccov view --archive --json, or lcov, by path from the repository root."""
    result = {}
    if path.suffix == ".info":
        for line in path.read_text(encoding="utf-8").splitlines():
            if line.startswith("SF:"):
                name = line[3:].replace("\\", "/")
                values = result.setdefault(prefix + name.split("src/", 1)[-1], {"executable": [], "covered": []})
            elif line.startswith("DA:"):
                number, count = map(int, line[3:].split(",")[:2])
                values["executable"].append(number)
                if count:
                    values["covered"].append(number)
        return result
    for name, values in json.loads(path.read_text(encoding="utf-8")).items():
        if isinstance(values, list):
            _, found, name = name.rpartition("/" + prefix)
            if not found:
                continue
            name = prefix + name
            lines = [line for line in values if line.get("isExecutable")]
            values = {"executable": [line["line"] for line in lines],
                      "covered": [line["line"] for line in lines if line.get("executionCount", 0)]}
        if values["executable"]:
            result[name] = values
    return result


def combine(reports):
    """Take the executable lines from the first report and add the hits of the others."""
    first, *others = reports
    result = {}
    for name, values in first.items():
        lines, hits = set(values["executable"]), set(values["covered"])
        for other in others:
            hits.update(other.get(name, {"covered": []})["covered"])
        result[name] = {"executable": sorted(lines), "covered": sorted(hits & lines)}
    return result


def badge(value, name="Android"):
    return f'''<svg xmlns="http://www.w3.org/2000/svg" width="158" height="22" role="img" aria-label="{name} coverage {value}">
<title>{name} line coverage {value}</title>
<rect width="158" height="22" rx="4" fill="#16483f"/>
<path fill="#087965" d="M96 0h58q4 0 4 4v14q0 4-4 4H96z"/>
<g font-family="Verdana,Arial,sans-serif" font-size="11" text-anchor="middle" fill="#fff">
<text x="48" y="15">app coverage</text><text x="127" y="15">{value}</text>
</g></svg>
'''


def report(files, changed, sha, base, platform="android"):
    title, language, prefix, method = PLATFORMS[platform]
    rows, lcov = [], []
    total = covered = patch_total = patch_hit = 0
    for path, values in sorted(files.items()):
        lines, hits = set(values["executable"]), set(values["covered"])
        if not path.startswith(prefix) or not lines or not hits <= lines or min(lines) < 1:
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
        rows.append(f"| [{path[len(prefix):]}]({url}) | {len(hits)}/{len(lines)} "
                    f"| {percentage(len(hits), len(lines))} | {percentage(len(new & hits), len(new))} | {links} |")
        lcov.extend(["TN:Ulpan", f"SF:{path}"])
        lcov.extend(f"DA:{n},{int(n in hits)}" for n in sorted(lines))
        lcov.extend([f"LF:{len(lines)}", f"LH:{len(hits)}", "end_of_record"])
    if not total:
        raise ValueError("Empty coverage report")
    value = percentage(covered, total)
    header = [f"# Ulpan · {title} line coverage", "",
              f"**{value}** · {covered:,} of {total:,} executable {language} lines at "
              f"[{sha[:8]}]({PROJECT}/commit/{sha}).", ""]
    if base:
        patch = f"**{percentage(patch_hit, patch_total)}** · {patch_hit:,} of {patch_total:,}" if patch_total else "No"
        header.extend([f"{patch} executable lines added or modified since "
                       f"[{base[:8]}]({PROJECT}/commit/{base}).", ""])
    header.extend([f"{method} A dash indicates no executable lines in the diff.", "",
                   "| Application source | Hits | Coverage | Changed lines | Missed changed lines |",
                   "|---|---:|---:|---:|---|"])
    return {"README.md": "\n".join(header + rows) + "\n", "lcov.info": "\n".join(lcov) + "\n",
            "coverage.svg": badge(value, title)}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--base", default="", help="Revision to compare to the tested tree")
    parser.add_argument("--output", type=Path, default=IMPACT / "report")
    parser.add_argument("--platform", choices=PLATFORMS, default="android")
    parser.add_argument("--input", type=Path, nargs="+", default=[IMPACT / "lines.json"],
                        help="The first report sets the executable lines. The others add hits.")
    parser.add_argument("--save-lines", type=Path, help="Only convert the input to lines.json")
    args = parser.parse_args()
    prefix = PLATFORMS[args.platform][2]
    files = combine([read_lines(path, prefix) for path in args.input])
    if args.save_lines:
        args.save_lines.write_text(json.dumps(files), encoding="utf-8")
        return
    sha = git("rev-parse", "HEAD")
    base = git("rev-parse", "--verify", "--end-of-options", args.base + "^{commit}") \
        if args.base and args.base != "0" * 40 else ""
    changed = added_lines(git("diff", "--no-ext-diff", "--no-color", "-U0", base, "--", prefix)) if base else {}
    out = report(files, changed, sha, base, args.platform)
    args.output.mkdir(parents=True, exist_ok=True)
    for name, content in out.items():
        (args.output / name).write_text(content, encoding="utf-8")
    print(out["README.md"].split("| Application source")[0])
    if os.environ.get("GITHUB_STEP_SUMMARY"):
        with open(os.environ["GITHUB_STEP_SUMMARY"], "a", encoding="utf-8") as summary:
            summary.write(out["README.md"])


if __name__ == "__main__":
    main()
