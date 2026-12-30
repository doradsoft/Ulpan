import json
import re
import unittest
from pathlib import Path


MAIN = Path(__file__).resolve().parents[1] / "android/app/src/main"
SRC = MAIN / "java/com/doradsoft/ulpan"
PACKS = json.loads((MAIN / "assets/languages.json").read_text(encoding="utf-8"))


class LanguagePacksTest(unittest.TestCase):
    def test_decks_match_the_language_picker_catalog_and_study_pages(self):
        catalog = (SRC / "Game.kt").read_text(encoding="utf-8")
        selector = catalog.split("enum class StudyLanguage(")[1].split("}")[0]
        labels = dict(re.findall(r'(\w+)\("([^"]+)"\)', selector))
        units = json.loads((MAIN / "assets/study.json").read_text(encoding="utf-8"))
        bindings = {}
        for pack in PACKS["languages"]:
            self.assertEqual(labels[pack["id"]], pack["label"])
            self.assertIs(type(pack["rtl"]), bool)
            self.assertRegex(pack["locale"], r"^[a-z]{2,3}(-[a-zA-Z0-9]+)*$")
            for deck, card in pack["cards"].items():
                self.assertNotIn(card, bindings)
                self.assertIn(card, units)
                bindings[card] = pack["id"]
                self.assertGreaterEqual(len(pack[deck]), 5)
        self.assertEqual(len(PACKS["languages"]), len(set(bindings.values())))
        adventures = json.loads((MAIN / "assets/adventures.json").read_text(encoding="utf-8"))
        for pack in adventures["languages"]:
            self.assertIn(pack["id"], bindings.values())
            for card in pack["cards"].values():
                self.assertNotIn(card, bindings)
                self.assertIn(card, units)
                bindings[card] = pack["id"]
        declarations = re.findall(r'^    (\w+)\("[^"]+", "[^"]+", (?:(?!\n    [A-Z_]+\(")[\s\S])*?studyLanguage = StudyLanguage\.(\w+)',
                                  catalog.split("enum class Game(")[1].split("private constructor")[0], re.M)
        self.assertEqual(dict(declarations), bindings)

    def test_spoken_key_names_match_the_hebrew_tracing_models_and_english_alphabet(self):
        names = PACKS["letterNames"]
        trace = (SRC / "writing/TraceLetters.kt").read_text(encoding="utf8")
        rows = re.findall(r"""TraceLetter\('(.)', "([^"]+)", "([^"]+)",""", trace)
        self.assertEqual(27, len(rows))
        self.assertEqual({letter: {"marked": label, "ipa": ipa} for letter, label, ipa in rows}, names["HEBREW"])
        self.assertEqual(set("abcdefghijklmnopqrstuvwxyz"), names["ENGLISH"].keys())
        supported = json.loads((MAIN / "assets/noa.json").read_text(encoding="utf8"))["phoneme_id_map"]
        for letter, record in names["ENGLISH"].items():
            self.assertEqual(letter.upper(), record["marked"])
            self.assertTrue(record["ipa"])
            self.assertTrue(set(record["ipa"]) <= supported.keys())
        self.assertEqual(26, len({record["ipa"] for record in names["ENGLISH"].values()}))

    def test_english_works_without_an_installed_voice(self):
        voice = json.loads((MAIN / "assets/noa.json").read_text(encoding="utf-8"))
        english = next(p for p in PACKS["languages"] if p["id"] == "ENGLISH")
        self.assertEqual(english["speaker"], "ljspeech")
        self.assertNotEqual(voice["speaker_id_map"][english["speaker"]], voice["speaker_id_map"]["noa"])
        targets = {row["text"] for deck in english["cards"] for row in english[deck]}
        targets.update(word for row in english["conversation"] for word in row["text"].split())
        self.assertEqual(targets, english["pronunciations"].keys())
        for text, ipa in english["pronunciations"].items():
            self.assertEqual(len(text.split()), len(ipa.split()), text)
            self.assertEqual(ipa, " ".join(ipa.split()), text)
            self.assertTrue(set(ipa) <= voice["phoneme_id_map"].keys(), text)

    def test_every_board_has_distinct_choices_artwork_and_readings(self):
        readings = {r["marked"].replace("|", "") for r in PACKS["readings"]}
        self.assertEqual(len(readings), len(PACKS["readings"]))
        paintings = (SRC / "pictures/PictureRound.kt").read_text(encoding="utf-8")
        for pack in PACKS["languages"]:
            self.assertEqual(set(pack["instructions"]), {"picture", "spell", "sentence"})
            self.assertTrue(set(pack["instructions"].values()) <= readings)
            for deck in pack["cards"]:
                entries = pack[deck]
                for field in ("text", "he", "art"):
                    if deck == "conversation" and field == "art":
                        continue
                    values = [row[field].casefold().strip() for row in entries]
                    self.assertTrue(all(values))
                    self.assertEqual(len(values), len(set(values)), (deck, field))
                for row in entries:
                    art = row["art"]
                    self.assertTrue((MAIN / f"res/drawable-nodpi/{art}.webp").is_file(), art)
                    self.assertEqual(" ".join(row["text"].split()), row["text"])
                    if deck == "conversation":
                        self.assertGreater(len(set(row["text"].split())), 1)
                        self.assertEqual(set(row["text"].split()), set(row["meanings"]))
                        self.assertTrue(set(row["meanings"].values()) <= readings)
                    else:
                        self.assertIn(row["he"], readings)
                    if deck == "parasha":
                        picture = paintings.split(f"R.drawable.{art},", 1)[1].split("setOf(Parasha.", 1)[1]
                        self.assertIn(row["portion"], picture.split(")", 1)[0].replace("Parasha.", "").split(", "))
                        self.assertTrue(row["source"].strip())


if __name__ == "__main__":
    unittest.main()
