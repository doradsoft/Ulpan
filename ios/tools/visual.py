"""Export the reviewed lesson data and artwork coordinates used by both native apps."""
from pathlib import Path
import json
import re
import sys

android = Path("android/app/src/main")
src = android / "java/com/doradsoft/ulpan"
quoted = r'"(?:[^"\\]|\\.)*"'


def kotlin(path):
    return (src / (path + ".kt")).read_text(encoding="utf-8")


def words(raw):
    return [json.loads(s).replace("|", "") for s in re.findall(quoted, raw)]


def cases(path, enum):
    body = kotlin(path).split(f"enum class {enum}(", 1)[1].split(") {", 1)[1]
    body = body.split("\n}", 1)[0].split(";", 1)[0]
    parts = re.split(r"^    ([A-Z_]+)\(", re.sub(r"//[^\n]*", "", body), flags=re.M)
    return [(key, raw.strip().rstrip(",").removesuffix(")")) for key, raw in zip(parts[1::2], parts[2::2])]


def image(code):
    name = re.search(r"R.drawable.(\w+)", code)[1]
    assert (android / f"res/drawable-nodpi/{name}.webp").exists(), name
    return name


def details():
    tables = {}
    for path in sorted((src / "pictures").glob("*Details.kt")):
        for name, group in re.findall(r"val (\w+) = listOf\((.*?)\n\)", path.read_text("utf-8"), re.S):
            rows = []
            for raw in group.split("detail(")[1:]:
                x, y, rx, ry = [int(v) for v in raw.split(",")[:4]]
                row = dict(x=x, y=y, rx=rx, ry=ry, name=words(raw)[0])
                edit = re.search(r"(tint|scaleBy|copyFrom|mirror)\(([^)]*)\)", raw)
                if edit:
                    row["edit"] = edit[1]
                    args = edit[2]
                    if args.startswith("Hue."):
                        row["hue"] = args.split(",")[0][4:]
                    row["args"] = [float(v) for v in re.findall(r"\d*\.\d+|\d+", args)]
                rows.append(row)
            assert sum("edit" in d for d in rows) >= 6, name
            tables[name] = rows
    return tables


def anatomy():
    diagrams = {}
    for key, body in cases("anatomy/AnatomyDiagram", "AnatomyDiagram"):
        organs = []
        for organ in body.split("Organ(")[1:]:
            x, y, width, height = map(int, organ.split(",")[1:5])
            name, _, position = words(organ)
            # Even a shared edge can overlap after scaling with fractional pixels.
            for other in organs:
                if not (x + width < other["x"] or y + height < other["y"] or
                        other["x"] + other["width"] < x or other["y"] + other["height"] < y):
                    raise ValueError(f"Separate the cutouts of {name} and {other['name']}")
            organs.append(dict(art=image(organ), name=name, position=position,
                               x=x, y=y, width=width, height=height))
        if len(organs) != 5:
            raise ValueError(f"Expected five anatomy cutouts for {key}")
        lesson = key.split("_", 1)[0]
        diagrams.setdefault(lesson, []).append(dict(base=image(body), fact=words(body)[0], organs=organs))
    return diagrams


def library():
    tables = details()
    scenes = []
    frames = {}
    for key, name, x, y, rx, ry in re.findall(
        r'PictureScene\.(\w+) -> frame\("([^"]+)", (\d+), (\d+), (\d+), (\d+)\)',
        kotlin("memory/MemorySubject"),
    ):
        frames[key] = dict(name=name, x=int(x), y=int(y), rx=int(rx), ry=int(ry))
    for scene, body in cases("pictures/PictureRound", "PictureScene"):
        key = re.search(r"\b(chapter\d+|\w+Details)\b", body)[1]
        captions = words(body)
        width, height = (800, 450) if key.startswith(("chapter", "shemot")) else (750, 500)
        frame = frames[scene]
        detail, = [d for d in tables[key] if d["name"] == frame["name"]]
        for axis, bound in (("x", width), ("y", height)):
            center, radius = frame[axis], frame["r" + axis]
            if not 0 <= center - radius < detail[axis] < center + radius <= bound:
                raise ValueError(f"Check the memory frame of {scene}")
        scenes.append(dict(image=image(body), story=captions[0], caption=captions[1] if len(captions) > 1 else "",
                           alt=captions[-1], details=tables[key], memory=frame, width=width, height=height,
                           dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body)))
    if len({scene["memory"]["name"] for scene in scenes}) != len(scenes):
        raise ValueError("Choose a unique spoken memory name for each painting")

    roles = []
    path = "perception/RolesRound"
    sources = dict(re.findall(r'const val (\w+) = "([^"]+)"', kotlin(path)))
    for _, body in cases(path, "RoleClue"):
        source = re.search(r"R.drawable.\w+, (" + quoted + r"|\w+)", body)[1]
        ordinal = re.search(r"aliyah = (\d)", body)
        emphasis = re.search(r'emphasis = "([^"]+)"', body)
        roles.append(dict(image=image(body), group=re.search(r"RoleGroup\.(\w+)", body)[1],
                          name=words(body.split("Reading(")[1])[0], source=sources.get(source, source.strip('"')),
                          ordinal=int(ordinal[1]) if ordinal else None, emphasis=emphasis[1] if emphasis else None,
                          dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body)))
    animals = []
    for _, body in cases("perception/Animal", "Animal"):
        clean, cm = re.search(r",\s*(true|false),\s*(\d+|null)\b", body).groups()
        animals.append(dict(image=image(body), name=words(body)[0], clean=json.loads(clean), cm=json.loads(cm),
                            dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body)))
    settings = [dict(id=key, food=words(body)[0], vessel=words(body)[2], image=image(body) if "R.drawable" in body else None,
                     dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body))
                for key, body in cases("perception/PlateRound", "TableSetting")]
    def blessing_items(path, answers, items):
        labels = {k: words(b)[0] for k, b in cases(path, answers)}
        result = []
        for _, body in cases(path, items):
            group = re.search(rf"{answers}\.(\w+)", body)[1]
            result.append(dict(image=image(body), name=words(body)[0], group=group, blessing=labels[group],
                               dates=re.findall(r"Occasion\.(\w+)", body), portions=re.findall(r"Parasha\.(\w+)", body)))
        return result

    foods = blessing_items("blessings/BlessingsScreen", "Blessing", "Food")
    fragrances = blessing_items("blessings/Fragrance", "ScentBlessing", "Fragrance")

    gates = dict((k, words(b)[0]) for k, b in cases("gates/Gate", "Gate"))
    angles = dict(re.findall(r"Gate\.(\w+) -> (-?\d+)f", kotlin("tour/GateView")))
    tour = [dict(name=gates[key], image="gate_" + key.lower(), angle=int(angles[key]),
                 points=[int(v) for v in raw.split(",")])
            for key, raw in re.findall(r"Gate\.(\w+) to points\((.*?)\)", kotlin("tour/TourMap"))]
    temple = []
    for key, b in cases("temple/TempleRound", "CourtGate"):
        name = words(b)[0]
        temple.append(dict(name=f"({name})" if "extra = true" in b else name,
                           wall=b.split(",")[0].split(".")[-1], alias=words(b)[2] if "alias =" in b else None))
    cities = []
    for key, b in cases("refuge/RefugeRound", "RefugeCity"):
        west, x, y = b.rsplit(", ", 3)[1:]
        name, _, region, clue, _ = words(b)
        cities.append(dict(name=name, region=region, clue=clue, west=json.loads(west), x=int(x), y=int(y)))
    result = dict(scenes=scenes, animals=animals, roles=roles, settings=settings, foods=foods, fragrances=fragrances, tour=tour,
                  temple=temple, cities=cities, anatomy=anatomy())
    counts = {k: len(v) for k, v in result.items()}
    if counts != dict(scenes=35, animals=14, roles=15, settings=7, foods=17, fragrances=17,
                      tour=8, temple=13, cities=6, anatomy=5):
        raise ValueError(f"Check the visual curriculum against spec.md, parsed {counts}")
    return result


if __name__ == "__main__":
    destination = Path(sys.argv[1])
    destination.mkdir(parents=True, exist_ok=True)
    (destination / "visual.json").write_text(
        json.dumps(library(), ensure_ascii=False, separators=(",", ":")) + "\n", encoding="utf-8")
