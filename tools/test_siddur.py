"""Check the shipped prayer text against the places used by the game."""
import re
import unittest
from collections import defaultdict

from build_siddur import ASSETS, BLESSINGS, pages


class SiddurTextTest(unittest.TestCase):
    def test_annotated_pages_are_readable_on_their_own(self):
        for row in (ASSETS / "siddur.tsv").read_text(encoding="utf-8").splitlines():
            rite, _, service, _, title, text = row.split("\t")
            with self.subTest(rite=rite, service=service, section=title):
                self.assertNotRegex(text, r"[<>]|https?://")
                self.assertRegex(text, "[א-ת]")
                depth = 0
                for mark in re.findall(r"[\[\]]", text):
                    depth += 1 if mark == "[" else -1
                    self.assertGreaterEqual(depth, 0)
                self.assertEqual(depth, 0)

    def test_weekday_slips_have_their_places_in_all_three_rites(self):
        books = defaultdict(lambda: defaultdict(str))
        for row in (ASSETS / "siddur.tsv").read_text(encoding="utf-8").splitlines():
            rite, _, service, _, title, text = row.split("\t")
            if title.startswith("עמידה · "):
                books[rite, service][title.removeprefix("עמידה · ")] += re.sub("[^א-ת]", "", text)
        for rite in ("ashkenaz", "sefard", "mizrach"):
            for service in ("shacharit", "mincha", "arvit"):
                with self.subTest(rite=rite, service=service):
                    prayers = books[rite, service]
                    self.assertEqual(tuple(prayers), BLESSINGS)
                    self.assertIn("מגןאברהם", prayers["אבות"])
                    self.assertIn("מברךהשנים", prayers["ברכת השנים"])
                    self.assertIn("יעלהויבוא", prayers["עבודה"].replace("יבא", "יבוא"))
                    self.assertIn("עלהנסים", prayers["הודאה"].replace("ניסים", "נסים"))
                    if service == "mincha":
                        self.assertIn("עננו", prayers["שומע תפילה"])
                    if service == "arvit":
                        self.assertIn("חוננתנו", prayers["דעת"])

    def test_long_instruction_remains_distinct_after_a_page_break(self):
        instruction = "לפני התפילה " * 70
        output = list(pages([f"<small>{instruction}</small>", "<b>מוֹדֶה</b> אֲנִי"]))
        self.assertGreater(len(output), 1)
        self.assertTrue(all(part.startswith("[") for part in output))
        self.assertTrue(output[-1].endswith(r"]\nמוֹדֶה אֲנִי"))
        self.assertEqual(sum(page.count("התפילה") for page in output), 70)
