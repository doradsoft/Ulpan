"""Export reviewed readings, sources and lesson parameters into the offline iOS bundle."""
import json
import re
import sys
from pathlib import Path

SRC = Path("android/app/src/main/java/com/doradsoft/ulpan")


def source(name):
    return (SRC / f"{name}.kt").read_text(encoding="utf8")


def lessons():
    counting = source("counting/CountItem")
    constants = dict(re.findall(r'const val (\w+) = "([^"]+)"', counting))
    rows = re.findall(r'([A-Z_]+)\((\d+), Reading\("([^"]+)",\s*"[^"]+"\), ("[^"]+"|[A-Z_]+)\)', counting)
    numbers = [dict(id=name, amount=int(n), label=text.replace("|", ""), source=constants.get(ref, ref.strip('"')))
               for name, n, text, ref in rows]
    assert len(numbers) == 33 and len({n["label"] for n in numbers}) == len(numbers)
    paints = [dict(id=name, rgb=int(rgb, 16), image=image, label=label.replace("|", ""), item=item.replace("|", ""))
              for name, rgb, image, label, item in re.findall(
                  r'([A-Z]+)\(Color\(0xFF([0-9A-F]+)\), R.drawable.(\w+), Reading\("([^"]+)", "[^"]+"\), Reading\("([^"]+)"',
                  source("colors/ColorsScreen").replace("Color.White", "Color(0xFFFFFFFF)"))]
    assert len(paints) == 8

    def fractions(name):
        return [dict(n=int(n), d=int(d), label=label.replace("|", ""))
                for n, d, label in re.findall(r'Fraction\((\d+), (\d+), "([^"]+)"', source(f"fractions/{name}"))]

    deck = fractions("Fractions")
    weights = fractions("ScalesRound")
    assert len(deck) == 18 and len(weights) == 27
    options = [dict(total=int(num), choices=re.findall(r'"([\d-]+)"', keys))
               for num, keys in re.findall(r'deal\((\d+), (".*?")\)', source("fractions/Basket"))]
    assert len(options) == 15 and all(option["choices"] for option in options)
    return dict(counts=numbers, colors=paints, fractions=deck, weights=weights, baskets=options)


if __name__ == "__main__":
    target = Path(sys.argv[1])
    target.mkdir(parents=True, exist_ok=True)
    (target / "math.json").write_text(json.dumps(lessons(), ensure_ascii=False, separators=(",", ":")), encoding="utf8")
