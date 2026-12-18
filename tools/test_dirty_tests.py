import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import dirty_tests


class DirtyRunnerTest(unittest.TestCase):
    def test_groups_kotlin_synthetic_classes_by_compiler_source_file(self):
        classes = {"a/Foo": "Foo.kt", "a/Foo$1": "Foo.kt", "a/BarKt": "Bar.kt"}
        report = "a.Test#first\tpassed\ta/Foo$1\ta/Foo\na.Test#second\tpassed\ta/BarKt\n"
        self.assertEqual({"a.Test#first": ["Foo.kt"], "a.Test#second": ["Bar.kt"]},
                         dirty_tests.decode_hits(report, classes))

    def test_rejects_missing_or_unsuccessful_coverage(self):
        classes = {"a/Foo": "Foo.kt"}
        for row in ("failed\ta/Foo", "skipped\ta/Foo", "passed", "passed\ta/Unknown",
                    "passed\ta/Foo\na.Test#case\tpassed\ta/Foo"):
            with self.subTest(row=row), self.assertRaises(ValueError):
                dirty_tests.decode_hits("a.Test#case\t" + row, classes)

    def test_unrelated_history_and_invalid_json_cannot_skip_tests(self):
        with tempfile.TemporaryDirectory() as repo:
            tree = Path(repo) / "test.json"
            tree.write_text("{", encoding="utf-8")
            self.assertIsNone(dirty_tests.read_baseline(tree))
            data = {"snapshot": "a" * 40}
            tree.write_text(json.dumps(data), encoding="utf-8")
            with patch("dirty_tests.subprocess.run") as git:
                git.return_value.returncode = 1
                self.assertIsNone(dirty_tests.read_baseline(tree))
                git.return_value.returncode = 0
                self.assertEqual(data, dirty_tests.read_baseline(tree))

    def test_suite_inputs_include_offline_policy_and_exclude_unrelated_suites(self):
        cases = ["docs/index.html", "README.md", "tools/play_internal.py",
                 "android/app/src/androidTest/java/com/doradsoft/ulpan/HomeTest.kt"]
        self.assertEqual({cases[0]}, dirty_tests.inputs("jvm", cases).keys())
        self.assertEqual({cases[0], cases[3]}, dirty_tests.inputs("device", cases).keys())
        self.assertEqual({cases[2]}, dirty_tests.inputs("python", cases).keys())

    def test_test_discovery_rejects_unsupported_test_names(self):
        with tempfile.TemporaryDirectory() as repo, patch("dirty_tests.ROOT", Path(repo)):
            path = "android/app/src/test/java/a/FooTest.kt"
            source = Path(repo) / path
            source.parent.mkdir(parents=True)
            code = "package a\nclass FooTest {\n @Test(expected = Error::class) fun sample() {}\n}"
            source.write_text(code, encoding="utf-8")
            self.assertEqual({"a.FooTest#sample": path}, dirty_tests.kotlin_tests("jvm", [path]))
            source.write_text(code.replace("sample", "`a space`"), encoding="utf-8")
            with self.assertRaises(ValueError):
                dirty_tests.kotlin_tests("jvm", [path])
