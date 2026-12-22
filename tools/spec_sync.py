"""Validate both native catalogs and compile the Markdown contract for SwiftUI."""
import argparse
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "android/app/src/main/java/com/doradsoft/ulpan"
SWIFT = ROOT / "ios/Ulpan"
SPEC = ROOT / "spec.md"
FIELDS = "id title subtitle progress levels topics dates portions art fill edge screen".split()
SERIES_FIELDS = "id title subtitle art fill edge games".split()


def read(file):
    return file.read_text(encoding="utf-8")


def section(doc, name):
    rows = doc.split("### " + name + "\n", 1)[1].strip().split("\n\n", 1)[0].splitlines()
    return [[c.strip() for c in row.strip("|").split("|")] for row in rows[2:]]


def topics(source):
    names = dict(re.findall(r'(\w+)\("([^"]+)"\)', source.split("enum class Category(")[1].split(";")[0]))
    return [[key, names[group], label] for key, group, label in
            re.findall(r'(\w+)\(Category\.(\w+), "([^"]+)"\)', source)]


def levels(code):
    if "entries.toSet()" in code or "allLevels" in code:
        if "- Difficulty.TEEN" in code:
            return "012"
        return "123" if "- Difficulty.BABY" in code else "0123"
    if "fractionLevels" in code:
        return "123"
    return "".join(str(i) for i, name in enumerate(["BABY", "LITTLE", "BIG", "TEEN"])
                   if "Difficulty." + name in code)


def android_rows(source):
    cards = {k: [art, background, border] for k, art, background, border in re.findall(
        r'Game\.(\w+) -> Triple\(R.drawable.(\w+), Color\(0xFF(\w+)\), Color\(0xFF(\w+)\)\)', read(SRC / "Home.kt"))}
    shelves = read(SRC / "moving/ShelfGame.kt").split("enum class ShelfMode(")[1].split(") {")[1].split("}")[0]
    modes = {s.strip().split("(")[0].rstrip(","): levels(s) or "0123" for s in shelves.splitlines() if s.strip()}
    enum = source.split("enum class Game(")[1].split("private constructor")[0]
    entries = re.findall(r'^    (\w+)\("([^"]+)", "([^"]+)", (.+?)\)[,;](?=\s*(?:[A-Z_]+\("|\Z))', enum, re.M | re.S)
    for name, title, subtitle, args in entries:
        age = levels(args)
        if args.startswith("ShelfMode."):
            age = modes[args.split(".")[1].split(",")[0]]
            progress = "שלב"
        else:
            progress = args.split('"')[1]
        tags = ",".join(re.findall(r"Subcategory\.(\w+)", args))
        dates = ",".join(re.findall(r"Occasion\.(\w+)", args)) or "-"
        portions = ",".join(re.findall(r"Parasha\.(\w+)", args)) or "-"
        if "studyDates" in args:
            dates = "*"
        if "studyReadings" in args:
            portions = "*"
        if "pictureDates" in args:
            dates = "@pictures"
        if "pictureReadings" in args:
            portions = "@pictures"
        if "templeDates" in args or "jerusalemDates" in args:
            dates = "TEVET,THREE_WEEKS" + (",JERUSALEM_DAY" if "jerusalemDates" in args else "")
        yield [name, title, subtitle, progress, age, tags, dates, portions, *cards[name]]


def android_series(source):
    styles = {k: [art, background, border] for k, art, background, border in re.findall(
        r'GameSeries\.(\w+) -> Triple\(R\.drawable\.(\w+), Color\(0xFF(\w+)\), Color\(0xFF(\w+)\)\)',
        read(SRC / "Home.kt"))}
    enum = source.split("enum class GameSeries(")[1].split("\n}")[0]
    entries = re.findall(r'^    (\w+)\("([^"]+)", "([^"]+)", listOf\(([^)]+)\)\)[,;]', enum, re.M | re.S)
    for name, title, subtitle, games_raw in entries:
        games = ",".join(re.findall(r"Game\.(\w+)", games_raw))
        yield [name, title, subtitle, *styles[name], games]


def check_diff(base):
    changed = subprocess.check_output(["git", "diff", "--name-only", base, "HEAD"], cwd=ROOT, text=True).splitlines()
    android = any(p.startswith("android/app/src/main/") and p.endswith(".kt") for p in changed)
    swift = any(p.startswith("ios/Ulpan/") and p.endswith(".swift") for p in changed)
    if android or swift:
        if "spec.md" not in changed:
            raise SystemExit("Update spec.md for this native change, including the relevant acceptance check.")
        if not (android and swift):
            diff = subprocess.check_output(["git", "diff", base, "HEAD", "--", "spec.md"], cwd=ROOT, text=True,
                                           encoding="utf-8")
            if not re.search(r"^\+Platform exception \((Android|iOS)\) .{30,}", diff, re.M):
                raise SystemExit("Implement the change on both platforms or explain the platform exception in spec.md.")


def validate():
    spec = read(SPEC)
    kotlin = read(SRC / "Game.kt")
    rows = section(spec, "Lesson catalog")
    groups = section(spec, "Topics")
    ages = section(spec, "Age guidance")
    android_ages = re.findall(r'([A-Z]+)\("([^"]+)", "([^"]+)", "([^"]+)"\)',
                              kotlin.split("enum class Difficulty(")[1].split("}")[0])
    if [tuple(row) for row in ages] != android_ages or [r[0] for r in ages] != ["BABY", "LITTLE", "BIG", "TEEN"]:
        raise SystemExit("Age guidance differs from spec.md")
    if groups != topics(kotlin):
        raise SystemExit("Category hierarchy differs from spec.md")
    actual = list(android_rows(kotlin))
    if len(rows) != len(actual) or not rows:
        raise SystemExit(f"Catalog mismatch: {len(rows)} specified, {len(actual)} Android")
    routes = set(re.findall(r"Game\.(\w+)", read(SRC / "Ulpan.kt").split("when (current) {")[1].split("private enum")[0]))
    if routes != {row[0] for row in rows}:
        raise SystemExit("Android routes do not match the catalog")
    cards = []
    for row, values in zip(rows, actual):
        if len(row) != len(FIELDS) or row[:-1] != values:
            raise SystemExit(f"Different lesson: {row} vs Android {values}")
        card = dict(zip(FIELDS, row))
        handler = SWIFT / card["screen"] / (card["screen"] + "Game.swift")
        if not handler.is_file() or ("struct " + card["screen"] + "Game:") not in read(handler):
            raise SystemExit(f"Missing SwiftUI screen for {card['id']}")
        card["levels"] = [int(c) for c in card["levels"]]
        for key in ["dates", "portions", "topics"]:
            card[key] = [] if card[key] == "-" else card[key].split(",")
        cards.append(card)
    card_ids = {card["id"] for card in cards}
    spec_series = section(spec, "Series")
    actual_series = list(android_series(kotlin))
    if len(spec_series) != len(actual_series):
        raise SystemExit(f"Series mismatch: {len(spec_series)} specified, {len(actual_series)} Android")
    seen_in_series = set()
    series_list = []
    for row, values in zip(spec_series, actual_series):
        if len(row) != len(SERIES_FIELDS) or row != values:
            raise SystemExit(f"Different series: {row} vs Android {values}")
        entry = dict(zip(SERIES_FIELDS, row))
        entry["games"] = entry["games"].split(",")
        if len(entry["games"]) < 2:
            raise SystemExit(f"Series {entry['id']} must contain at least 2 games")
        for gid in entry["games"]:
            if gid not in card_ids:
                raise SystemExit(f"Unknown game {gid} in series {entry['id']}")
            if gid in seen_in_series:
                raise SystemExit(f"Duplicate game {gid} across series")
            seen_in_series.add(gid)
        series_list.append(entry)
    return {"topics": [dict(zip(["id", "category", "name"], row)) for row in groups], "cards": cards,
            "series": series_list,
            "ages": [dict(zip(["label", "range", "description"], row[1:])) for row in ages]}


if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--base")
    parser.add_argument("--output", type=Path)
    args = parser.parse_args()
    result = validate()
    if args.base:
        check_diff(args.base)
    if args.output:
        args.output.write_text(json.dumps(result, ensure_ascii=False), encoding="utf-8")
    print(f"Verified {len(result['cards'])} lessons and {len(result['topics'])} topics")
