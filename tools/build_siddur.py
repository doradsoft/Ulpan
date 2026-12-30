"""Build the offline weekday siddur from specific Hebrew editions in Sefaria-Export.

Only the three reviewed files are used. In particular, merged versions can
silently substitute an unrelated edition with different redistribution terms.
"""
import argparse
import hashlib
import html
import json
from pathlib import Path
import re
from urllib.parse import quote
from urllib.request import urlopen

ASSETS = Path(__file__).resolve().parents[1] / "android/app/src/main/assets"
BUCKET = "https://storage.googleapis.com/sefaria-export/json/Liturgy/Siddur/"
METSUDAH = "The Metsudah siddur, 1981"
# Output ID and label, source book, exact Hebrew file (including spaces), license and SHA-256.
EDITIONS = (
    ("ashkenaz", "אשכנז", "Ashkenaz", METSUDAH, "CC-BY",
     "0bc7b4d90d9f8d936566c756363da0109809e7bc72fdb65e0e629c16413cbb5d"),
    ("sefard", "ספרד", "Sefard", METSUDAH, "CC-BY",
     "f52b56e3a89b63da7f51290a34a96f067d01591fe362e8ea95f95b6d5c38061d"),
    ("mizrach", "עדות המזרח", "Edot HaMizrach", " Shaliehsaboo Edition", "CC0",
     "9df50a335fa75a7805986b9ebceb7642b925a61b1942c77ea60b4b5e111841c2"),
)
SERVICES = {
    "shacharit": "שחרית", "mincha": "מנחה", "arvit": "ערבית",
    "bedtime": "קריאת שמע שעל המיטה", "meals": "ברכת המזון",
}
# Paths within the edition. Preserve the order within each service.
PATHS = {
    "ashkenaz": (
        ("Weekday/Shacharit",), ("Weekday/Minchah",), ("Weekday/Maariv",),
        ("Weekday/Maariv/Keri'at Shema al Hamita",), ("Berachot/Birkat HaMazon",),
    ),
    "sefard": (
        ("Upon Arising", "Weekday Shacharit"), ("Weekday Mincha",), ("Weekday Maariv",),
        ("Bedtime Shema",), ("Birchat HaMazon/Birchat HaMazon",),
    ),
    "mizrach": (
        ("Preparatory Prayers", "Weekday Shacharit"), ("Weekday Mincha",), ("Weekday Arvit",),
        ("Bedtime Shema",), ("Post Meal Blessing",),
    ),
}
BLESSINGS = (
    "אבות", "גבורות", "קדושת השם", "דעת", "תשובה", "סליחה", "גאולה", "רפואה", "ברכת השנים",
    "קיבוץ גלויות", "משפט", "ברכת המינים", "צדיקים", "בניין ירושלים", "מלכות בית דוד",
    "שומע תפילה", "עבודה", "הודאה", "שלום",
)
# First paragraph of each blessing, followed by the end of the Amidah, zero based.
# The Shaliehsaboo and Sefard files each supply the whole prayer as a flat list.
# Keep inserts, instructions and alternate texts in their original places.
AMIDAH = {
    ("sefard", "shacharit"): (0, 7, 20, 39, 41, 43, 45, 48, 53, 61, 63, 69, 71, 73, 75, 77, 81, 91, 115, 121),
    ("sefard", "mincha"): (0, 7, 20, 39, 41, 43, 45, 49, 51, 58, 60, 66, 68, 70, 76, 78, 83, 93, 117, 123),
    ("sefard", "arvit"): (0, 7, 19, 25, 29, 31, 33, 35, 37, 45, 47, 53, 55, 57, 59, 61, 63, 72, 86, 92, 96),
    ("mizrach", "shacharit"): (0, 3, 6, 10, 11, 12, 13, 17, 18, 22, 23, 24, 25, 26, 27, 28, 32, 40, 65, 66, 72),
    ("mizrach", "mincha"): (0, 3, 6, 9, 10, 11, 12, 16, 17, 21, 22, 23, 24, 25, 29, 30, 34, 42, 63, 64, 72),
    ("mizrach", "arvit"): (0, 3, 6, 7, 11, 12, 13, 14, 15, 19, 20, 21, 22, 23, 24, 25, 29, 37, 44, 45, 51),
}
TITLES = {"The Shema": "קריאת שמע וברכותיה", "Blessings of the Shema": "קריאת שמע וברכותיה",
          "Alenu": "עלינו לשבח", "Aleinu": "עלינו לשבח", "Tefilin": "תפילין",
          "Order of Tefillin": "תפילין", "Order of Talit": "טלית"}


def edition(rite, book, version, license_name, digest, cache):
    path = cache / f"{rite}.json"
    if not path.is_file():
        url = BUCKET + quote(f"Siddur {book}/Hebrew/{version}.json")
        with urlopen(url, timeout=60) as source:
            path.write_bytes(source.read())
    raw = path.read_bytes()
    if hashlib.sha256(raw).hexdigest() != digest:
        raise ValueError(f"Review updated text, rights and prayer boundaries for {rite}")
    data = json.loads(raw)
    if (data["language"], data["title"], data["versionTitle"].strip(), data["license"]) != (
            "he", f"Siddur {book}", version.strip(), license_name):
        raise ValueError(f"Unexpected edition for {rite}")
    return data


def amidah(rite, service, text):
    if rite == "ashkenaz":
        # Merge the chazzan's Kedusha and priestly blessing into their neighboring sections.
        text = list(text.values())
        # Keep the edition's standalone introduction directly before the prayer.
        # A jump to Avot should land on the blessing itself, even on a small phone.
        if text[0][0].startswith("<small>המתפלל צריך"):
            yield "לפני העמידה", text[0][:1]
            text[0] = text[0][1:]
        starts = range(20) if service == "arvit" else [i for i in range(22) if i not in (3, 19)]
    else:
        starts = AMIDAH[rite, service]
    labels = ["עמידה · " + name for name in BLESSINGS] + ["סיום העמידה"]
    if len(starts) > len(labels):
        labels.append("אחרי העמידה")
    for name, start, stop in zip(labels, starts, [*starts[1:], len(text)], strict=True):
        yield name, text[start:stop]


def sections(rite, data, service, paths):
    for path in paths:
        node, text = data["schema"], data["text"]
        for part in path.split("/"):
            node = next(child for child in node["nodes"] if child["enTitle"] == part)
            text = text[part]
        if service in ("bedtime", "meals"):
            yield SERVICES[service], text
            continue
        for child in node["nodes"]:
            key = child["enTitle"]
            if key == "Keri'at Shema al Hamita":
                continue  # separate service
            if key in ("Amidah", "Amida"):
                yield from amidah(rite, service, text[key])
            else:
                yield TITLES.get(key, child["heTitle"].strip()), text[key]


def paragraphs(node):
    if isinstance(node, str):
        # Keep the edition's smaller directions visibly distinct in plain text.
        for line in re.split(r"<br\s*/?>", node):
            line = line.replace("<small>", "[").replace("</small>", "]")
            line = html.unescape(re.sub(r"</?(?:b|big)>", "", line))
            line = " ".join(line.split())
            if line:
                yield line
    else:
        for child in node.values() if isinstance(node, dict) else node:
            yield from paragraphs(child)


def length(line):
    # A vowel point shares its base letter's width.
    return len(re.sub("[\u0591-\u05bd\u05bf\u05c1\u05c2\u05c4\u05c5\u05c7]", "", line))


def page_breaks(content):
    page, used = [], 0
    for para in paragraphs(content):
        while length(para) > 530:
            # Prefer a complete sentence or verse. Never separate a base letter from its marks.
            words = para.split()
            split = size = 0
            for i, word in enumerate(words, 1):
                size += length(word) + 1
                if size > 500:
                    split = split or i - 1
                    break
                if size > 275 and word.endswith(("׃", ":", ".", "]")):
                    split = i
            if not split:
                raise ValueError("No suitable break in long paragraph")
            if page and used > 90:
                yield r"\n".join(page)
                page, used = [], 0
            yield r"\n".join([*page, " ".join(words[:split])])
            page, used, para = [], 0, " ".join(words[split:])
        size = length(para)
        if page and used + size > 530:
            yield r"\n".join(page)
            page, used = [], 0
        page.append(para)
        used += size + 14
    if page:
        yield r"\n".join(page)


def pages(content):
    # Each page can be opened directly. Repeat the brackets if a long
    # instruction flows across a page break, preserving nested notes.
    depth = 0
    for text in page_breaks(content):
        opening = "[" * depth
        depth += text.count("[") - text.count("]")
        if depth < 0:
            raise ValueError("Unmatched closing bracket")
        yield opening + text + "]" * depth
    if depth:
        raise ValueError("Unclosed instruction at end of section")


def build(cache):
    cache.mkdir(parents=True, exist_ok=True)
    rows = []
    for rite, label, *metadata in EDITIONS:
        data = edition(rite, *metadata, cache)
        for (service, title), paths in zip(SERVICES.items(), PATHS[rite], strict=True):
            for section, text in sections(rite, data, service, paths):
                for page in pages(text):
                    if re.search(r"[<>\t\r\n]", page):
                        raise ValueError(f"Unexpected markup in {rite} {service} {section}")
                    rows.append("\t".join((rite, label, service, title, section, page)))
    (ASSETS / "siddur.tsv").write_text("\n".join(rows) + "\n", encoding="utf-8", newline="\n")
    print(f"Wrote {len(rows)} pages for {len(EDITIONS)} rites")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("cache", type=Path, help="Directory for the reviewed Sefaria-Export files")
    build(parser.parse_args().cache)
