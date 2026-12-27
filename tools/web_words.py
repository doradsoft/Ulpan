"""Export the native word banks, scene coordinates and lesson cards for the web."""

from pathlib import Path
import re


VISUAL = Path(__file__).resolve().parents[1] / "ios/Ulpan/Visual"


def swift(name):
    return (VISUAL / f"{name}Game.swift").read_text(encoding="utf-8")


def strings(content):
    return re.findall(r'"([^"]*)"', content)


def group(source, name):
    match = re.search(rf"\blet {name} = \[(.*?)\](?=\s*(?:\n|$))", source, re.S)
    if not match:
        raise ValueError(f"Missing Swift array {name}")
    return match[1]


def stories(source):
    deep = re.search(r"var deep: Bool { \[(.*?)\]", source)[1]
    return [
        dict(
            deep=f".{name}" in deep,
            bits=[strings(bit) for bit in re.findall(r"OppositeBit\((.*?)\)", line)],
        )
        for name, line in re.findall(r"case \.(\w+): (\[OppositeBit.*)", source)
    ]


def scenes(source):
    def pose(values):
        parts = values.split(", ")
        props = dict(part.split(": ") for part in parts[3:])
        return [float(v) for v in parts[:3]] + [
            float(props.get(key, 0 if key == "turn" else 1))
            for key in ("sx", "sy", "alpha", "turn")
        ]

    result = []
    for line, body in re.findall(r"OppositeScene\(([^\n]*)\n(.*?)\]\)", source, re.S):
        a, b, *colors = strings(line)
        layers = []
        for layer in re.findall(r"OppositeLayer.*", body):
            poses = [pose(v) for v in re.findall(r"OppositePose\((.*?)\)", layer)]
            layers.append(dict(pic=strings(layer)[0], start=poses[0], end=poses[-1]))
        result.append(dict(a=a, b=b, colors=colors, layers=layers))
    return result


def comics(source):
    def actors(name, raw):
        body = re.search(rf"{name}: \[(.*?)\]", raw)[1]
        return [
            [pic, float(x), float(y), float(h)]
            for pic, x, y, h in re.findall(
                r'FriendsActor\("(\w+)", ([\d.]+), ([\d.]+), ([\d.]+)\)', body
            )
        ]

    simple = group(source, "simple").split(", ")
    result = []
    for name, raw in re.findall(r"let (\w+) = FriendsStory\((.*?)\n    \)", source, re.S):
        question, ref, miss = strings(raw)[:3]
        result.append(
            dict(
                simple=name in simple,
                question=question,
                source=ref,
                miss=miss,
                backdrop=re.search(r"backdrop: \.(\w+)", raw)[1],
                thought=re.search(r'thought: "(\w+)"', raw)[1],
                labels=re.findall(r'FriendsMover\(name: "(.*?)"', raw),
                **{
                    key: actors(key, raw)
                    for key in ("before", "still", "targets", "movers", "after", "end")
                },
            )
        )
    return result


def data():
    opp, syn, root, plural, gender, friends, work, creation = map(
        swift,
        ("Opposites", "Synonyms", "Roots", "Plurals", "Gender", "Friends", "Melachot", "Creation"),
    )
    bank = dict(scenes=scenes(opp), opposites=stories(opp), synonyms=stories(syn))
    for key in ("traits", "ideas", "high", "rich", "daily"):
        pairs = strings(group(opp if key in ("traits", "ideas") else syn, key))
        bank[key] = list(zip(pairs[::2], pairs[1::2]))
    bank["roots"] = [
        dict(
            letters=letters,
            deep=deep == "true",
            family=strings(family),
            strays=strings(strays),
            openings=re.findall(r'word: "(.*?)", pattern: "(.*?)"', opening),
        )
        for letters, deep, opening, family, strays in re.findall(
            r'RootFamily\("(\w+)", deep: (\w+), \[(.*?)\], family: \[(.*?)\], strays: \[(.*?)\]\)',
            root,
        )
    ]
    verbs = root.split("enum RootBinyan:")[1]
    bank["buildings"] = [
        [label, strings(re.search(rf"case \.{key}: \[(.*?)\]", verbs)[1])]
        for key, label in re.findall(r'(\w+) = "(\w+)"', verbs.split("var verbs:")[0])
    ]
    bank["things"] = [strings(line) for line in re.findall(r"PluralThings\(picture: .*", plural)]
    bank["magic"] = {}
    for key in (
        "regularIm",
        "regularOt",
        "body",
        "masculineOt",
        "feminineIm",
        "timeTwo",
        "timeMany",
        "special",
        "agreeing",
    ):
        bank["magic"][key] = [
            dict(
                pic=strings(line)[0],
                two="two: true" in line,
                parts=re.findall(r'PluralPart\("([^"]+)", "([^"]+)", \.(\w+)\)', line),
            )
            for line in group(plural, key).splitlines()
            if "PluralSpell(" in line
        ]
    for key in ("male", "female"):
        bank[key] = dict(re.findall(r'(\d+): "(.*?)"', group(gender, key)))
    bank["orders"] = [
        dict(
            amount=int(amount),
            male=male == "true",
            pic=pic,
            word=word,
            before=side == "before",
            group=kind,
        )
        for amount, male, pic, side, word, kind in re.findall(
            r'ReelOrder\((\d+), (\w+), "(\w+)", (\w+): "(.*?)", \.(\w+)\)', gender
        )
    ]
    for key in ("simple", "tricky"):
        bank[key] = [
            [strings(line) for line in row.splitlines() if "MelachotThing(" in line]
            for row in group(gender, key).split("], [")
        ]
    bank["comics"] = comics(friends)
    bank["names"] = dict(re.findall(r'"(\w+)": "(.*?)"', group(friends, "names")))
    for key, source in (("harm", friends), ("allFamilies", work)):
        bank[key] = [strings(row) for row in group(source, key).splitlines() if strings(row)]
    for key in ("kind", "steps"):
        bank[key] = strings(group(friends, key))
    for key, source in (
        ("signed", friends),
        ("unsigned", friends),
        ("wasted", friends),
        ("used", friends),
        ("movable", work),
        ("still", work),
    ):
        bank[key] = [
            strings(piece) for piece in re.findall(r"MelachotThing\((.*?)\)", group(source, key))
        ]
    bank["workNames"] = [
        strings(row) for row in re.findall(r'\(MelachotThing\(.*?\), ".*?"\)', work)
    ]
    bank["creation"] = dict(
        questions=strings(group(creation, "questions")),
        verses=strings(group(creation, "verses")),
        names=dict(re.findall(r'case \.(\w+): "([^"]+)"', creation.split("var picture")[0])),
        homes={
            item: [float(x), float(y), float(h)]
            for item, x, y, h in re.findall(r"\(\.(\w+), ([\d.]+), ([\d.]+), ([\d.]+)\)", creation)
        },
    )
    minimum = dict(
        scenes=13,
        opposites=7,
        synonyms=5,
        roots=24,
        buildings=7,
        comics=17,
        workNames=8,
        orders=36,
        magic=9,
        simple=2,
        tricky=3,
        things=8,
        harm=3,
        allFamilies=4,
    )
    for key, count in minimum.items():
        if len(bank[key]) < count:
            raise ValueError(f"Incomplete web word bank {key} ({len(bank[key])} of {count})")
    return bank
