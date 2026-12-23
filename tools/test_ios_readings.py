import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]


class IosReadingsTest(unittest.TestCase):
    def test_every_reading_can_be_exported_for_ios(self):
        # The export fails when a syllable has no vowel, or when a word has two pronunciations.
        with tempfile.TemporaryDirectory() as output:
            run = subprocess.run([sys.executable, "ios/tools/hebrew.py", output], cwd=ROOT, capture_output=True, text=True)
        self.assertEqual(0, run.returncode, run.stderr[-600:])


if __name__ == "__main__":
    unittest.main()
