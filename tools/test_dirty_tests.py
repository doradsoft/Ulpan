import io
import json
import subprocess
import tempfile
import unittest
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

import dirty_tests


class DirtyRunnerTest(unittest.TestCase):
    def test_groups_kotlin_synthetic_classes_by_compiler_source_file(self):
        classes = {"a/Foo": "Foo.kt", "a/Foo$1": "Foo.kt", "a/BarKt": "Bar.kt"}
        report = "a.Test#first\tpassed\tAAE=\ta/Foo$1\ta/Foo\na.Test#second\tpassed\tAgM=\ta/BarKt\n"
        evidence, probes = dirty_tests.decode_hits(report, classes)
        self.assertEqual({"a.Test#first": ["Foo.kt"], "a.Test#second": ["Bar.kt"]}, evidence)
        self.assertEqual({"a.Test#first": "AAE=", "a.Test#second": "AgM="}, probes)

    def test_rejects_missing_or_unsuccessful_coverage(self):
        classes = {"a/Foo": "Foo.kt"}
        for row in ("failed\tAAE=\ta/Foo", "skipped\tAAE=\ta/Foo", "passed", "passed\tAAE=\ta/Unknown",
                    "passed\t\ta/Foo", "passed\tinvalid!\ta/Foo", "passed\tAAE=\ta/Foo\na.Test#case\tpassed\tAAE=\ta/Foo"):
            with self.subTest(row=row), self.assertRaises(ValueError):
                dirty_tests.decode_hits("a.Test#case\t" + row, classes)

    def test_partial_probe_update_and_corrupt_cases_are_retried(self):
        paths = {"Foo.kt": "a" * 64}
        tests = {"first": "Foo.kt", "second": "Foo.kt"}
        tree = dirty_tests.impact.update("jvm", paths, tests, None, dict.fromkeys(tests, ["Foo.kt"]), "a" * 40)
        dirty_tests.retain_probes(tree, None, {"first": "AAE=", "second": "AgM="})
        changed = dirty_tests.impact.update("jvm", paths, tests, tree, {"first": ["Foo.kt"]}, "b" * 40)
        dirty_tests.retain_probes(changed, tree, {"first": "BAU="})
        self.assertEqual("BAU=", changed["tests"]["first"]["probes"])
        self.assertEqual(tree["tests"]["second"], changed["tests"]["second"])
        with tempfile.TemporaryDirectory() as repo, patch("dirty_tests.subprocess.run") as git:
            git.return_value.returncode = 0
            path = Path(repo) / "jvm.json"
            for value in (None, "", "wrong", "AAE="):
                changed["tests"]["first"]["probes"] = value
                dirty_tests.write_json(path, changed)
                selected = dirty_tests.impact.select("jvm", paths, tests, dirty_tests.read_baseline(path))
                self.assertEqual({"first"}, set(selected))

    def test_no_dirty_cases_still_publish_lines_from_saved_probes(self):
        with tempfile.TemporaryDirectory() as repo, patch("dirty_tests.ROOT", Path(repo)), \
                patch("dirty_tests.EVIDENCE", Path(repo)), patch("dirty_tests.BASELINES", Path(repo)), \
                patch("dirty_tests.output", return_value="a" * 40), patch("dirty_tests.subprocess.run") as git, \
                patch("dirty_tests.python_tests", return_value={"case": "test.py"}), \
                patch("dirty_tests.kotlin_tests", return_value={"case": "test.py"}), \
                patch("dirty_tests.gradle") as gradle:
            git.return_value.returncode = 0
            kotlin = "android/app/src/main/java/a/Foo.kt"
            source = Path(repo) / kotlin
            source.parent.mkdir(parents=True)
            source.write_text("class Foo {\n fun x() = 1\n}\n", encoding="utf-8")
            files = dict.fromkeys([kotlin, "test.py"], "a" * 64)
            for suite in ("python", "jvm"):
                tree = dirty_tests.impact.update(suite, files, {"case": "test.py"}, None, {"case": [kotlin]}, "a" * 40)
                if suite == "jvm":
                    dirty_tests.retain_probes(tree, None, {"case": "AQI="})
                dirty_tests.write_json(Path(repo) / f"{suite}.json", tree)

            def analyze(*_):
                self.assertEqual("jvm/case\tAQI=\n", (Path(repo) / "probes.tsv").read_text(encoding="utf-8"))
                (Path(repo) / "lines.tsv").write_text(f"{kotlin}\t1,2,99\t2,99\n", encoding="utf-8")

            gradle.side_effect = analyze
            with patch("dirty_tests.inputs", return_value=files), patch.dict("os.environ", {"GITHUB_STEP_SUMMARY": ""}):
                dirty_tests.run(SimpleNamespace(device=[], plan=False, full=False))
            gradle.assert_called_once_with(":app:impactLines")
            self.assertEqual({kotlin: {"executable": [1, 2], "covered": [2]}},
                             json.loads((Path(repo) / "lines.json").read_text(encoding="utf-8")))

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
                 "android/app/src/androidTest/java/com/doradsoft/ulpan/HomeTest.kt", "tools/test_android.sh"]
        self.assertEqual({cases[0]}, dirty_tests.inputs("jvm", cases).keys())
        self.assertEqual({cases[0], cases[3], cases[4]}, dirty_tests.inputs("device", cases).keys())
        self.assertEqual({cases[2]}, dirty_tests.inputs("python", cases).keys())

    def test_instrumentation_timeout_includes_last_case_even_if_logcat_hangs(self):
        adb = ["adb", "-s", "emulator-5554"]
        progress = "earlier" + "." * 5000 + "LastTest"
        for output, logs, expected in [(progress, "AndroidRuntime crash", "AndroidRuntime crash"),
                                       (progress.encode(), subprocess.TimeoutExpired("logcat", 10), "Could not read logcat")]:
            timeout = subprocess.TimeoutExpired("instrument", dirty_tests.INSTRUMENTATION_TIMEOUT, output=output)
            with self.subTest(logs=logs), patch("sys.stderr", new_callable=io.StringIO) as err, \
                    patch("dirty_tests.subprocess.check_output", side_effect=[timeout, logs]) as command:
                with self.assertRaisesRegex(RuntimeError, "emulator-5554: instrumentation timed out"):
                    dirty_tests.instrument(adb, [])
                self.assertEqual(dirty_tests.INSTRUMENTATION_TIMEOUT, command.call_args_list[0].kwargs["timeout"])
                self.assertIn("logcat", command.call_args.args[0])
                self.assertLessEqual(command.call_args.kwargs["timeout"], 10)
                self.assertIn("LastTest", err.getvalue())
                self.assertNotIn("earlier", err.getvalue())
                self.assertIn(expected, err.getvalue())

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
