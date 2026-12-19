"""Bundle the existing offline Hebrew lessons for the Swift client."""
import json
from pathlib import Path
import re
import sys

SRC = Path("android/app/src/main/java/com/doradsoft/ulpan")


def source(file):
    return (SRC / (file + ".kt")).read_text(encoding="utf-8")


def data():
    portions = re.findall(r'(\b[A-Z_]+)\("([^"]+)"\)', source("Parasha").split("object IsraelParasha")[0])
    occasions = re.findall(r'(\b[A-Z_]+)\("([^"]+)", \{', source("Game").split("enum class Occasion(")[1].split("operator fun")[0])
    assert len(portions) == 54 and len(occasions) == 10
    labels = dict(portions + occasions)
    lessons = source("StudyTopic")
    topics = {}

    def topic(key, label, symbol, item, words):
        row = dict(source=label, symbol=symbol, item=item, words=words.split())
        topics[key] = row

    for key, symbol, item, words in re.findall(r'(\w+) -> portion\("([^"]+)", "([^"]+)", "([^"]+)"\)', lessons):
        topic(key, "פרשת " + labels[key], symbol, item, words)
    for key, block in re.findall(r"Occasion\.([A-Z_]+) -> (.*?)(?=\n    Occasion\.|\n\})", lessons, re.S):
        for label, symbol, item, words in re.findall(r'topic\((label|"[^"]+"), "([^"]+)", "([^"]+)", "([^"]+)"\)', block):
            name = labels[key] if label == "label" else label.strip('"')
            topic("TESHUVA" if name == "עשרת ימי תשובה" else key, name, symbol, item, words)
    topic("FALLBACK", *re.search(r'add\(topic\("([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)"\)', lessons).groups())
    assert set(topics) == set(labels) | {"TESHUVA", "FALLBACK"}

    letters = {}
    for letter, name, ipa, paths in re.findall(
        r"""TraceLetter\('(.)', "([^"]+)", "([^"]+)",(.*?)(?=\n    TraceLetter|\n\))""",
        source("writing/TraceLetters"), re.S
    ):
        strokes = [list(map(int, re.findall(r"\d+", s))) for s in re.findall(r"stroke\(([^)]+)\)", paths)]
        assert strokes and all(len(p) >= 4 and len(p) % 2 == 0 for p in strokes)
        letters[letter] = dict(name=name, ipa=ipa, strokes=strokes)
    assert len(letters) == 27

    signs = {name: [code, label, ipa] for name, code, label, ipa in re.findall(
        r"""([A-Z_]+)\('(.)', Reading\("([^"]+)", "([^"]+)"\)""", source("niqqud/Niqqud")
    )}
    examples = re.findall(r'PointedText\("([^"]+)", "([^"]+)", "([^"]+)"\)', source("niqqud/PointedText"))
    assert len(signs) == 12 and len(examples) >= 10

    # Keep spelling and sound boundaries for each syllable. Ignore interpolated prompts
    # which only have a concrete spelling after a board has been dealt.
    readings = {}
    phonemes = json.loads(Path("android/app/src/main/assets/noa.json").read_text(encoding="utf-8"))["phoneme_id_map"]

    def add(spelling, ipa):
        if "$" not in spelling + ipa:
            assert len(re.split(r"[ |]", spelling)) == len(re.split(r"[ |]", ipa)), spelling
            assert set(ipa.replace("|", "")) <= phonemes.keys(), (spelling, ipa)
            readings.setdefault(spelling.replace("|", ""), [spelling, ipa])

    for spelling, ipa in re.findall(r'"([^"]+)" to "([^"]+)"', source("writing/WordReadings")):
        add(spelling, ipa)
    for letter in letters.values():
        add("כת|בו את ה|אות " + letter["name"], "kit|vˈu ʔˈet ha|ʔˈot " + letter["ipa"])
    missing = {w for row in topics.values() for w in row["words"] if w not in readings}
    assert not missing, missing
    for path in sorted(SRC.rglob("*.kt")):
        for spelling, ipa in re.findall(r'\bReading\(\s*"([^"\\]+)",\s*"([^"\\]+)"', path.read_text(encoding="utf-8")):
            add(spelling, ipa)
    for _, spelling, ipa in examples:
        add(spelling, ipa)
    for spelling, ipa, extra in re.findall(
        r'Wall\.[A-Z]+, "([^"]+)", "([^"]+)"(, extra = true)?', source("temple/TempleRound")
    ):
        add(f"({spelling})" if extra else spelling, ipa)
    for spelling, ipa, vessel, sounds in re.findall(
        r'\b[A-Z_]+\("([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)"', source("perception/PlateRound")
    ):
        add(f"הת|אי|מו כל {spelling} ל|{vessel} ל|פי ה|גו|דל",
            f"hat|ʔˈi|mu kol {ipa} la|{sounds} le|fˈi ha|ɡˈo|del")
    # Some lesson constructors accept spelling and stressed IPA as separate parameters.
    for path in sorted(SRC.rglob("*.kt")):
        for spelling, ipa in re.findall(
            r'"([^"\\\n]*[א-ת][^"\\\n]*)",\s*"([^"\\\n]*ˈ[^"\\\n]*)"', path.read_text(encoding="utf-8")
        ):
            if set(ipa.replace("|", "")) <= phonemes.keys():
                add(spelling, ipa)
    return dict(portions=list(dict(portions)), occasions=list(dict(occasions)), labels=labels,
                topics=topics, letters=letters, signs=signs, examples=examples, readings=readings)


if __name__ == "__main__":
    output = Path(sys.argv[1])
    output.mkdir(parents=True, exist_ok=True)
    (output / "hebrew.json").write_text(
        json.dumps(data(), ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
    )
