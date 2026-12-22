"""Export reviewed readings, sources and lesson parameters into the offline iOS bundle."""
import json
import re
import sys
from pathlib import Path

SRC = Path("android/app/src/main/java/com/doradsoft/ulpan")


def source(name):
    return (SRC / f"{name}.kt").read_text(encoding="utf8")


def cases(code, enum):
    body = code.split(f"enum class {enum}(", 1)[1].split(") {", 1)[1]
    body = body.split("\n}", 1)[0].split(";", 1)[0]
    parts = re.split(r"^    ([A-Z_]+)\(", re.sub(r"//[^\n]*", "", body), flags=re.M)
    return [(key, raw.strip().rstrip(",").removesuffix(")")) for key, raw in zip(parts[1::2], parts[2::2])]


def lessons():
    counting = source("counting/CountItem")
    constants = dict(re.findall(r'const val (\w+) = "([^"]+)"', counting))
    numbers = []
    for name, body in cases(counting, "CountItem"):
        match = re.match(r'(\d+),\s*Reading\("([^"]+)",\s*"[^"]+"\),\s*("[^"]+"|[A-Z_]+)', body)
        assert match, (name, body)
        n, text, ref = match.groups()
        numbers.append(dict(
            id=name, amount=int(n), label=text.replace("|", ""), source=constants.get(ref, ref.strip('"')),
            dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body),
        ))
    assert len(numbers) == 33 and len({n["label"] for n in numbers}) == len(numbers)
    colors_src = source("colors/ColorsScreen").replace("Color.White", "Color(0xFFFFFFFF)")
    paints = []
    for name, body in cases(colors_src, "Paint"):
        match = re.match(
            r'Color\(0xFF([0-9A-F]+)\),\s*R\.drawable\.(\w+),\s*Reading\("([^"]+)",\s*"[^"]+"\),\s*Reading\("([^"]+)"',
            body,
        )
        assert match, (name, body)
        rgb, image, label, item = match.groups()
        paints.append(dict(
            id=name, rgb=int(rgb, 16), image=image, label=label.replace("|", ""), item=item.replace("|", ""),
            dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body),
        ))
    assert len(paints) == 8

    def fractions(name):
        return [dict(n=int(n), d=int(d), label=label.replace("|", ""))
                for n, d, label in re.findall(r'Fraction\((\d+), (\d+), "([^"]+)"', source(f"fractions/{name}"))]

    deck = fractions("Fractions")
    weights = fractions("ScalesRound")
    assert len(deck) == 18 and len(weights) == 27
    return dict(counts=numbers, colors=paints, fractions=deck, weights=weights)


if __name__ == "__main__":
    target = Path(sys.argv[1])
    target.mkdir(parents=True, exist_ok=True)
    (target / "math.json").write_text(json.dumps(lessons(), ensure_ascii=False, separators=(",", ":")), encoding="utf8")
