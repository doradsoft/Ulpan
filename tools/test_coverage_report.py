import unittest
from xml.etree import ElementTree

from coverage_report import PREFIX, added_lines, report


class CoverageReportTest(unittest.TestCase):
    def test_git_ranges_exclude_deleted_lines_and_context(self):
        diff = """diff --git a/X.kt b/X.kt
--- a/X.kt
+++ b/X.kt
@@ -3 +3 @@ fun test()
@@ -8,3 +8,0 @@
@@ -16 +13,2 @@
diff --git a/New.kt b/New.kt
--- /dev/null
+++ b/New.kt
@@ -0,0 +1,2 @@
"""
        self.assertEqual({"X.kt": {3, 13, 14}, "New.kt": {1, 2}}, added_lines(diff))

    def test_badge_and_patch_use_line_counts_across_files_including_untested_code(self):
        first, second = PREFIX + "Game.kt", PREFIX + "Other.kt"
        files = {first: {"executable": [1, 3, 8], "covered": [1, 3]},
                 second: {"executable": [4], "covered": []}}
        result = report(files, {first: {1, 2}, second: {4}}, "a" * 40, "b" * 40)
        self.assertIn("50.00%", ElementTree.fromstring(result["coverage.svg"]).attrib["aria-label"])
        self.assertIn("1 of 2 executable lines", result["README.md"])
        self.assertIn("Other.kt#L4", result["README.md"])
        self.assertIn("DA:3,1\nDA:8,0\nLF:3\nLH:2", result["lcov.info"])
        self.assertIn("No executable lines", report(files, {}, "a" * 40, "b" * 40)["README.md"])

    def test_invalid_hits_cannot_produce_a_badge(self):
        for files in [{}, {PREFIX + "X.kt": {"executable": [1], "covered": [2]}}]:
            with self.assertRaises(ValueError):
                report(files, {}, "a" * 40, "")
