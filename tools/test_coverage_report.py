import json
import tempfile
import unittest
from pathlib import Path
from xml.etree import ElementTree

from coverage_report import PREFIX, added_lines, combine, read_lines, report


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

    def test_ios_combines_simulators_and_skips_code_outside_the_app(self):
        def line(number, count, executable=True):
            return {"line": number, "isExecutable": executable, "executionCount": count}

        with tempfile.TemporaryDirectory() as temporary:
            paths = []
            for name, second in (("iphone", 0), ("ipad", 4)):
                paths.append(Path(temporary, name + ".json"))
                paths[-1].write_text(json.dumps({
                    "/Users/runner/work/Ulpan/Ulpan/ios/Ulpan/Home.swift":
                        [line(1, 0, False), line(2, 1), line(3, second), line(4, 0)],
                    "/Users/runner/work/Ulpan/Ulpan/ios/Pods/Other.swift": [line(1, 1)]}))
            files = combine([read_lines(path, "ios/Ulpan/") for path in paths])
        self.assertEqual({"ios/Ulpan/Home.swift": {"executable": [2, 3, 4], "covered": [2, 3]}}, files)
        result = report(files, {}, "a" * 40, "", "ios")
        self.assertIn("iOS line coverage", result["README.md"])
        self.assertIn("2 of 3 executable Swift lines", result["README.md"])

    def test_website_unit_tests_add_hits_only_to_published_lines(self):
        with tempfile.TemporaryDirectory() as temporary:
            browser, unit = Path(temporary, "browser.info"), Path(temporary, "unit.info")
            browser.write_text("SF:src/core/reading.ts\nDA:3,1\nDA:5,0\nDA:8,0\nend_of_record\n")
            unit.write_text("SF:src/core/reading.ts\nDA:4,2\nDA:5,7\nend_of_record\n"
                            "SF:src/core/serverData.ts\nDA:1,1\nend_of_record\n")
            files = combine([read_lines(path, "web/src/") for path in (browser, unit)])
        self.assertEqual({"web/src/core/reading.ts": {"executable": [3, 5, 8], "covered": [3, 5]}}, files)
