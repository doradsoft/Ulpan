"""Bundle the existing offline Hebrew lessons for the Swift client."""
import json
from pathlib import Path
import re
import sys

SRC = Path("android/app/src/main/java/com/doradsoft/ulpan")


def source(file):
    return (SRC / (file + ".kt")).read_text(encoding="utf-8")


def twilight():
    lesson = source("creation/TwilightLesson")
    intro, gifts = lesson.split("val twilightGifts")
    question, *additions = re.findall(r'Reading\("([^"]+)"', intro)
    cards = re.findall(r'TwilightGift\(R\.drawable\.(\w+),\s*Reading\("([^"]+)",\s*"[^"]+"\),\s*'
                       r'Reading\("([^"]+)",', gifts)
    if len(additions) != 2 or len(cards) != 10:
        raise ValueError("Expected the ten creations and two additional opinions in Avot 5:6")
    return dict(question=question.replace("|", ""),
                additions=[item.replace("|", "") for item in additions],
                gifts=[dict(art=art, name=name.replace("|", ""), detail=detail.replace("|", ""))
                       for art, name, detail in cards])


def data():
    portions = re.findall(r'(\b[A-Z_]+)\("([^"]+)"\)', source("Parasha").split("object IsraelParasha")[0])
    occasions = re.findall(r'(\b[A-Z_]+)\("([^"]+)", \{', source("Game").split("enum class Occasion(")[1].split("operator fun")[0])
    assert len(portions) == 54 and len(occasions) == 10
    labels = dict(portions + occasions)
    lessons = source("StudyTopic")
    topics = {}

    def topic(key, label, items_raw, words):
        items = [dict(symbol=s, item=i) for s, i in (entry.split(":", 1) for entry in items_raw.split(","))]
        row = dict(source=label, symbol=items[0]["symbol"], item=items[0]["item"], items=items, words=words.split())
        topics[key] = row

    for key, items_raw, words in re.findall(r'(\w+) -> portion\("([^"]+)",\s*"([^"]+)"\)', lessons):
        topic(key, "פרשת " + labels[key], items_raw, words)
    for key, block in re.findall(r"Occasion\.([A-Z_]+) -> (.*?)(?=\n    Occasion\.|\n\})", lessons, re.S):
        for label, items_raw, words in re.findall(r'topic\((label|"[^"]+"), "([^"]+)",\s*"([^"]+)"\)', block):
            name = labels[key] if label == "label" else label.strip('"')
            topic("TESHUVA" if name == "עשרת ימי תשובה" else key, name, items_raw, words)
    topic("FALLBACK", *re.search(r'add\(topic\("([^"]+)", "([^"]+)",\s*"([^"]+)"\)\)', lessons).groups())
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

    # The pin numbers are fixed. Only the order of the questions is shuffled.
    spec = Path("spec.md").read_text(encoding="utf-8")
    table = spec.split("## Articulation ", 1)[1].split("| Pin |", 1)[1].split("\n\n", 1)[0]
    articulation = []
    for row in table.splitlines()[2:]:
        pin, mnemonic, name, x, y = (field.strip() for field in row.strip("|").split("|"))
        articulation.append(dict(id=int(pin), mnemonic=mnemonic, name=name, x=float(x), y=float(y)))
    assert [group["id"] for group in articulation] == [1, 2, 3, 4, 5]
    assert all(0 < g["x"] < 1 and 0 < g["y"] < 1 for g in articulation)
    pins = re.findall(r'^    [A-Z_]+\("([^"]+)", "([^"]+)", ([0-9.]+)f, ([0-9.]+)f\)',
                      source("articulation/Articulation"), re.M)
    assert [(m, name, float(x), float(y)) for m, name, x, y in pins] == [
        (g["mnemonic"], g["name"], g["x"], g["y"]) for g in articulation
    ], "Android articulation groups and pin positions must match spec.md"

    # Keep spelling and sound boundaries for each syllable. Ignore interpolated prompts
    # which only have a concrete spelling after a board has been dealt.
    readings = {}
    phonemes = json.loads(Path("android/app/src/main/assets/noa.json").read_text(encoding="utf-8"))["phoneme_id_map"]
    # A label may be a homograph of a regular word. Letters and vowel signs
    # have dedicated entries, independent of the order of the source files.
    special_names = {(s, ipa) for _, s, ipa in signs.values()}
    special_names.update((letter["name"], letter["ipa"]) for letter in letters.values())

    def add(spelling, ipa, *, label=False):
        if "$" not in spelling + ipa:
            assert [w.count("|") for w in spelling.split()] == [w.count("|") for w in ipa.split()], spelling
            assert set(ipa.replace("|", "")) <= phonemes.keys(), (spelling, ipa)
            assert not ipa.endswith(("?", ".")), spelling  # Noa supplies sentence punctuation
            for word in ipa.split():
                assert all(re.search("[aeiou]", syllable) for syllable in word.split("|")), (spelling, word)
                assert not re.search("ˈ(?![aeiou])", word), (spelling, word)
                if "|" in word:
                    assert word.count("ˈ") == 1, (spelling, word)
            if label or (spelling, ipa) not in special_names:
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
    for spelling, ipa in sorted(special_names):
        add(spelling, ipa, label=True)

    assets = SRC.parents[3] / "assets"
    for entry in json.loads((assets / "languages.json").read_text(encoding="utf8"))["readings"]:
        add(entry["marked"], entry["ipa"])
    # Keep option labels separate from the vocabulary of complete prompts.
    # A symbol can expand to several words, or represent a different reading.
    answers = {}
    for row in (assets / "quiz_readings.tsv").read_text(encoding="utf8").splitlines():
        text, ipa = row.split("\t")
        answers[text] = [text, ipa]
    for row in (assets / "answer_labels.tsv").read_text(encoding="utf8").splitlines():
        label, spelling, ipa = row.split("\t")
        answers[label] = [spelling, ipa]
    for row in (assets / "problem_lines.tsv").read_text(encoding="utf8").splitlines():
        key, spelling, ipa = row.split("\t")
        if key in {"david", "uri", "yosef", "yaakov", "meir", "yoel", "noam", "amit", "itai", "alon"}:
            answers[spelling.replace("|", "")] = [spelling, ipa]
    for spelling, ipa in answers.values():
        assert len(spelling.split()) == len(ipa.split()), spelling
        assert set(ipa.replace("|", "")) <= phonemes.keys(), (spelling, ipa)
    for row in (assets / "quiz_capitals.tsv").read_text(encoding="utf8").splitlines():
        key, name, sound = row.split("\t")[2:5]
        if key == "city":
            add(f"מ|הי עיר ה|בי|רה של {name}?", f"ma|hˈi ʔˈiʁ ha|bi|ʁˈa ʃˈel {sound}")
        else:
            add(f"{name} היא עיר ה|בי|רה של אי|זו מ|די|נה?",
                f"{sound} hˈi ʔˈiʁ ha|bi|ʁˈa ʃˈel ʔˈej|zo me|di|nˈa")
    for row in (assets / "continents.tsv").read_text(encoding="utf8").splitlines():
        name, sound, area, area_sound, _ = row.split("\t")
        add(name, sound)
        add(area, area_sound)

    # Recreate composed prompts using the same stressed word parts as Kotlin.
    for name in ("SliceRound", "Basket"):
        template, spoken = re.search(
            r'Reading\(\s*"([^"]+\$\{part.spelling\}[^"]+)",\s*"([^"]+\$\{part.pronunciation\}[^"]+)"',
            source("fractions/" + name)
        ).groups()
        for part, sound in re.findall(r'Fraction\(\d+, \d+, "([^"]+)", "([^"]+)"',
                                      source("fractions/Fractions") + source("fractions/ScalesRound") + source("fractions/" + name)):
            add(template.replace("${part.spelling}", part), spoken.replace("${part.pronunciation}", sound))
    shelf = source("moving/ShelfGame")
    cups = re.findall(r'"([^"]+)" to "([^"]+)"', shelf.split("private val cupNumbers = listOf(")[1])
    assert len(cups) == 11
    for number, sound in cups:
        add(number + " גבי|עי יו|גורט", sound + " ɡvi|ʔˈej jˈo|ɡuʁt")
    numbers = source("addition/NumberReading")
    parts = re.findall(r'"([^"]+)" to "([^"]+)"', numbers)
    for number, sound in parts:
        add(number, sound)
    for number, sound in [("שתי", "ʃtˈej"), *parts[2:10], ("א|חת עש|רה", "ʔa|χˈat ʔes|ʁˈe"),
                          ("שתים עש|רה", "ʃtˈejm ʔes|ʁˈe")]:
        add(number + " ב|נ|נות", sound + " ba|na|nˈot")
        add(number + " בי|צים", sound + " bej|tsˈim")
    for file in ("first_zion", "chief_rabbis"):
        for row in (SRC.parents[3] / "assets" / (file + ".tsv")).read_text(encoding="utf8").splitlines():
            names = row.split("\t")[2:]
            for spelling, sound in zip(names[::2], names[1::2]):
                add(spelling, sound)
            add(" ".join(names[::2]), " ".join(names[1::2]))
    return dict(portions=list(dict(portions)), occasions=list(dict(occasions)), labels=labels,
                topics=topics, letters=letters, signs=signs, examples=examples, readings=readings,
                articulation=articulation, answers=answers, twilight=twilight())


if __name__ == "__main__":
    output = Path(sys.argv[1])
    output.mkdir(parents=True, exist_ok=True)
    (output / "hebrew.json").write_text(
        json.dumps(data(), ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
    )
