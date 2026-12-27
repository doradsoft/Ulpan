"""Check the shared pack as consumed on Android, iOS and the web."""
import json
import unittest
from pathlib import Path

MAIN = Path(__file__).resolve().parents[1] / "android/app/src/main"
ASSETS = MAIN / "assets"


def load(name):
    return json.loads((ASSETS / name).read_text(encoding="utf8"))


class AdventureTests(unittest.TestCase):
    def setUp(self):
        self.packs = load("adventures.json")["languages"]
        self.languages = {p["id"]: p for p in load("languages.json")["languages"]}

    def test_vocabulary_and_art(self):
        self.assertIn("ENGLISH", {p["id"] for p in self.packs})
        for p in self.packs:
            base = self.languages[p["id"]]
            for key in ("locale", "rtl", "speaker"):
                self.assertEqual(base[key], p[key])
            ids = {w["id"] for w in p["words"]}
            self.assertEqual(len(ids), len(p["words"]))
            self.assertEqual(len(ids), len({w["art"] for w in p["words"]}))
            for w in p["words"]:
                self.assertIn({k: w[k] for k in ("text", "he", "art")}, base["daily"])
            artwork = {w["art"] for w in p["words"]}
            artwork.update(s["art"] for row in p["stories"] for s in row["scenes"])
            artwork.update(["lang_customer", "lang_room_bg", "lang_table"])
            for art in artwork:
                self.assertTrue((MAIN / f"res/drawable-nodpi/{art}.webp").is_file(), art)

    def test_orders_and_questions(self):
        for p in self.packs:
            words = {w["id"] for w in p["words"]}
            products = {r["item"] for r in p["shop"]}
            self.assertTrue(products <= words)
            self.assertGreaterEqual(len(products), 10)
            for key, field, expected in (("room", "place", {"on", "under", "next"}),
                                         ("shop", "count", {1, 2, 3, 4})):
                pairs = [(row["item"], row[field]) for row in p[key]]
                self.assertCountEqual(pairs, [(item, n) for item in (words if key == "room" else products)
                                              for n in expected])
                self.assertEqual(len(pairs), len({row["text"] for row in p[key]}))
            self.assertGreaterEqual(len(p["stories"]), 8)
            self.assertEqual(len({s["id"] for s in p["stories"]}), len(p["stories"]))
            scenes = set()
            for story in p["stories"]:
                self.assertEqual(len(story["scenes"]), 3)
                for field in ("text", "he"):
                    self.assertEqual(story[field], " ".join(s[field] for s in story["scenes"]))
                self.assertTrue(story["questionHe"])
                items = {s["item"] for s in story["scenes"]}
                self.assertEqual(len(items), 3)
                self.assertTrue(items <= words)
                self.assertIn(story["answer"], items)
                scenes.update(items)
            self.assertGreaterEqual(len(scenes & products), 8)
            self.assertEqual(len(p["stories"]) * 3, len({s["art"] for row in p["stories"] for s in row["scenes"]}))

    def test_every_english_line_reaches_the_bundled_voice(self):
        p = next(p for p in self.packs if p["id"] == "ENGLISH")
        voice = load("noa.json")
        self.assertIn(p["speaker"], voice["speaker_id_map"])
        spoken = {"Which item?", "How many?", "on", "under", "next to"}
        for key in ("words", "room", "shop", "stories"):
            for row in p[key]:
                self.assertTrue(row["he"])
                spoken.add(row["text"])
                if key == "stories":
                    spoken.update([row["title"], row["question"]])
                    spoken.update(scene["text"] for scene in row["scenes"])
                if key == "shop":
                    spoken.update([row["which"], row["howMany"]])
        self.assertEqual(spoken, p["pronunciations"].keys())
        for text, ipa in p["pronunciations"].items():
            self.assertEqual(len(text.split()), len(ipa.split()), text)
            self.assertTrue(set(ipa) <= voice["phoneme_id_map"].keys(), text)
