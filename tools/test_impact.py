import unittest
from copy import deepcopy

from impact import select, update


APP = "android/app/src/main/java/com/doradsoft/ulpan/"
GAME, SPEECH = APP + "Game.kt", APP + "speech/Reading.kt"
UNIT = "android/app/src/test/java/com/doradsoft/ulpan/"
FIRST, SECOND = UNIT + "GameTest.kt", UNIT + "ReadingTest.kt"
A, B, C = "app.GameTest#start", "app.GameTest#toggle", "app.ReadingTest#say"
TESTS = {A: FIRST, B: FIRST, C: SECOND}
FILES = dict.fromkeys([GAME, SPEECH, FIRST, SECOND], "a" * 64)
EVIDENCE = {A: [GAME], B: [SPEECH, GAME], C: [SPEECH]}
HEAD = "1" * 40
NEW = "b" * 64


class ImpactTest(unittest.TestCase):
    def setUp(self):
        self.base = update("jvm", FILES, TESTS, None, EVIDENCE, HEAD)

    def test_only_an_unchanged_complete_snapshot_can_skip_everything(self):
        self.assertEqual({}, select("jvm", FILES, TESTS, self.base))
        for change in ({"suite": "device"}, {"complete": False}, {"schema": 2}, {"schema": True},
                       {"snapshot": "not a commit"}, {"files": {GAME: "bad"}}, {"tests": []}):
            chosen = select("jvm", FILES, TESTS, self.base | change)
            self.assertEqual(TESTS.keys(), chosen.keys())
        for invalid in (None, {}, [], "truncated"):
            self.assertEqual(TESTS.keys(), select("jvm", FILES, TESTS, invalid).keys())

    def test_corrupt_or_dangling_coverage_cannot_narrow_selection(self):
        for bad in ({"covers": GAME}, {"covers": [None]}, {"covers": ["missing.kt"]},
                    {"passed": 1}, {"source": "missing.kt"}):
            base = deepcopy(self.base)
            base["tests"][C].update(bad)
            self.assertEqual(TESTS.keys(), select("jvm", FILES | {GAME: NEW}, TESTS, base).keys())

    def test_coverage_unions_test_sources_and_preserves_every_reason(self):
        chosen = select("jvm", FILES | {SPEECH: NEW, FIRST: NEW}, TESTS, self.base)
        self.assertEqual(TESTS.keys(), chosen.keys())
        self.assertEqual(2, len(chosen[B]))
        self.assertEqual(sorted(chosen[B]), chosen[B])
        self.assertEqual({A, B}, select("jvm", FILES | {FIRST: NEW}, TESTS, self.base).keys())
        self.assertEqual({B, C}, select("jvm", FILES | {SPEECH: NEW}, TESTS, self.base).keys())

    def test_new_or_renamed_tests_run_and_obsolete_rows_are_removed(self):
        new, moved = "app.NewTest#new", UNIT + "NewTest.kt"
        files = FILES.copy()
        files[moved] = files.pop(FIRST)
        tests = {new: moved, B: moved, C: SECOND}
        self.assertEqual({new, B}, select("jvm", files, tests, self.base).keys())
        baseline = update("jvm", files, tests, self.base, {new: [GAME], B: [GAME]}, HEAD)
        self.assertEqual(tests.keys(), baseline["tests"].keys())
        self.assertEqual({new}, select("jvm", FILES, TESTS | {new: SECOND}, self.base).keys())

    def test_unmapped_files_shared_helpers_and_packaged_resources_widen_selection(self):
        for path in (APP + "New.kt", UNIT + "Fixtures.kt", "docs/index.html", "android/app/build.gradle.kts",
                     "android/app/src/main/res/drawable/logo.png", "tools/impact.py"):
            self.assertEqual(TESTS.keys(), select("jvm", FILES | {path: NEW}, TESTS, self.base).keys())
        self.base["tests"][C]["covers"] = []
        self.base["tests"][B]["covers"] = [GAME]
        self.assertEqual(TESTS.keys(), select("jvm", FILES | {SPEECH: NEW}, TESTS, self.base).keys())

    def test_product_deletion_uses_the_old_hits_and_rename_checks_both_paths(self):
        files = FILES.copy()
        digest = files.pop(SPEECH)
        self.assertEqual({B, C}, select("jvm", files, TESTS, self.base).keys())
        files[APP + "Moved.kt"] = digest
        self.assertEqual(TESTS.keys(), select("jvm", files, TESTS, self.base).keys())

    def test_failed_test_runs_again_and_missing_evidence_cannot_advance_baseline(self):
        self.base["tests"][C]["passed"] = False
        self.assertEqual({C}, select("jvm", FILES, TESTS, self.base).keys())
        for evidence in ({}, {C: ["unknown"]}, {C: [], "extra": []}, {C: SPEECH}):
            with self.assertRaises(ValueError):
                update("jvm", FILES, TESTS, self.base, evidence, HEAD)
        with self.assertRaises(ValueError):
            update("jvm", FILES, TESTS, None, {A: [GAME]}, HEAD)

    def test_partial_update_replaces_selected_hits_and_retains_untouched_rows(self):
        files = FILES | {GAME: NEW}
        with self.assertRaises(ValueError):
            update("jvm", files, TESTS, self.base, {A: [GAME]}, HEAD)
        base = update("jvm", files, TESTS, self.base, {A: [GAME, GAME], B: [GAME]}, "2" * 40)
        self.assertEqual([GAME], base["tests"][A]["covers"])
        self.assertEqual(self.base["tests"][C], base["tests"][C])
        self.assertEqual({C}, select("jvm", files | {SPEECH: NEW}, TESTS, base).keys())
        self.assertEqual({}, select("jvm", files, TESTS, base))
        self.assertIn(SPEECH, self.base["tests"][B]["covers"])

    def test_device_and_python_use_their_own_sources(self):
        for suite, product, source in (
            ("device", GAME, "android/app/src/androidTest/java/Case.kt"),
            ("python", "tools/play_internal.py", "tools/test_play_internal.py"),
        ):
            files = dict.fromkeys([product, source], NEW)
            tests = {"one": source, "two": source}
            base = update(suite, files, tests, None, {"one": [product], "two": []}, HEAD)
            self.assertEqual({"one"}, select(suite, files | {product: "c" * 64}, tests, base).keys())
            self.assertEqual(tests.keys(), select(suite, files | {source: "d" * 64}, tests, base).keys())
