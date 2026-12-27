import subprocess
import tempfile
import unittest
from unittest.mock import patch
from pathlib import Path

from app_version import current, display, encode


class AppVersionTest(unittest.TestCase):
    def test_compact_codes_and_rollover(self):
        for version, build in [
            ("0.14.1", 1401), ("0.14.99", 1499), ("0.15.0", 1500),
            ("0.99.99", 9999), ("1.0.0", 10000), ("12.34.56", 123456),
        ]:
            self.assertEqual(encode(version), build)
            self.assertEqual(display(build), version)
        self.assertEqual(display(encode("0.14.99") + 1), "0.15.0")
        self.assertEqual(display(encode("0.99.99") + 1), "1.0.0")

    def test_invalid_components_cannot_alias_another_version(self):
        for version in ["01.2.3", "0.014.1", "0.14.01", "1.100.0", "1.0.100", "0.-1.0",
                        "1.2", "1.2.3.4", "1.2.3-rc", "1.2.3+4"]:
            with self.subTest(version=version), self.assertRaises(ValueError):
                encode(version)
        for build in [0, -1, 2_100_000_001]:
            with self.assertRaises(ValueError):
                display(build)

    def test_one_increment_per_main_commit_and_a_stable_retry(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)

            def git(*args):
                subprocess.run(["git", "-c", "user.name=Test", "-c", "user.email=test@example.org",
                                "-c", "commit.gpgSign=false", *args], cwd=root, check=True, capture_output=True)

            def commit(version=None):
                if version:
                    (root / "VERSION").write_text(version + "\n", encoding="utf-8")
                    git("add", "VERSION")
                git("commit", "--allow-empty", "-m", "Test build")

            git("init", "-b", "main")
            commit()
            git("switch", "-c", "topic")
            commit("0.14.1")
            commit()
            git("switch", "main")
            git("merge", "--no-ff", "-m", "Merge", "topic")
            self.assertEqual(current(root), ("0.14.1", 1401))
            commit()
            for _ in range(2):
                self.assertEqual(current(root), ("0.14.2", 1402))
            commit("0.15.0")
            self.assertEqual(current(root), ("0.15.0", 1500))
            commit()
            self.assertEqual(current(root), ("0.15.1", 1501))
            commit("0.15.1")
            with self.assertRaisesRegex(ValueError, "advance beyond"):
                current(root)

    def test_incomplete_history_is_never_published_with_a_guessed_number(self):
        with patch("app_version.subprocess.check_output", return_value="true\n"):
            with self.assertRaisesRegex(ValueError, "unshallow"):
                current()
