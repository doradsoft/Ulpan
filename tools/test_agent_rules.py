import re
import tempfile
import unittest
from pathlib import Path

from agent_rules import COPIES, ROOT, render, stale


class AgentRulesTest(unittest.TestCase):
    def test_every_agent_has_the_current_rules(self):
        self.assertEqual({}, stale())

    def test_links_lead_to_files_from_every_copy(self):
        source = (ROOT / "AGENTS.md").read_text(encoding="utf-8")
        for path in COPIES:
            for link in re.findall(r"\]\((?!https?:)([^)#]+)", render(source, path)):
                self.assertTrue(((ROOT / path).parent / link).exists(), f"{path}: {link}")

    def test_a_missing_or_edited_copy_is_found(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / "AGENTS.md").write_text("[spec](spec.md)", encoding="utf-8")
            (root / "GEMINI.md").write_text("old", encoding="utf-8")
            self.assertEqual(set(COPIES), set(stale(root)))
            (root / "GEMINI.md").write_text(render("[spec](spec.md)", "GEMINI.md"), encoding="utf-8")
            self.assertNotIn("GEMINI.md", stale(root))

    def test_rules_fit_the_smallest_limit_of_an_agent(self):
        # Antigravity cuts a rule file at 24,000 bytes. Codex stops at 32 KiB.
        for path in COPIES:
            self.assertLess((ROOT / path).stat().st_size, 24_000, path)


if __name__ == "__main__":
    unittest.main()
