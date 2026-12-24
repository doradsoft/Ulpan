import re
import unittest
from pathlib import Path

SOURCES = Path(__file__).resolve().parents[1] / "android/app/src/main/java"
# Older boards whose plain taps only read something, move a piece or turn a page.
EXEMPT = {"PegSolitaireRound", "ClockHandsRound", "ClockRound", "HebrewCalendarRound", "LogicGatesScreen",
          "NumberLogicScreen", "PaintRound", "ProblemsScreen", "QuizScreen", "SeriesScreen", "ShelfScreen",
          "TemperatureRound", "Typing"}


class AnswerHoldTest(unittest.TestCase):
    def test_answers_of_a_round_use_the_shared_hold_to_read(self):
        rounds = {p.stem: p.read_text(encoding="utf-8") for p in SOURCES.rglob("*.kt")}
        rounds = {name: text for name, text in rounds.items() if re.search(r"\) : Challenge\b", text)}
        self.assertIn("RhymeRound", rounds)
        plain = {name for name, text in rounds.items() if ".clickable" in text} - EXEMPT
        self.assertEqual(set(), plain, "Use answerClick, so that holding an answer reads it")


if __name__ == "__main__":
    unittest.main()
