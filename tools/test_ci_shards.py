import json
import os
import tempfile
import unittest
from copy import deepcopy
from pathlib import Path
from types import SimpleNamespace
from unittest.mock import patch

import ci_shards as ci
import dirty_tests as runner
import impact

HEAD = "a" * 40
SOURCE = "android/app/src/main/java/com/doradsoft/ulpan/Shelf.kt"
UNIT = "android/app/src/androidTest/java/com/doradsoft/ulpan/ShelfTest.kt"
FILES = {SOURCE: "0" * 64, UNIT: "1" * 64}
CASES = {"ShelfTest#pause": UNIT, "ShelfTest#pick": UNIT}
A, B = CASES
PROFILE = ["android36", "540x1200", "210"]


def report(case, number, ms=200):
    return {"head": HEAD, "number": number, "profile": PROFILE,
            "report": f"{case}\tpassed\tAAE=\ta/Shelf\tms={ms}\n"}


class CIShardsTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.path = Path(temp.name)
        self.matrix = [{"number": 1, "cases": A}, {"number": 2, "cases": B}]
        self.first = self.path / "shard-1.json"
        self.second = self.path / "shard-2.json"
        runner.write_json(self.first, report(A, 1))
        runner.write_json(self.second, report(B, 2))
        self.args = SimpleNamespace(device=[], full=False, plan=False)

    def collect(self):
        return ci.collect(self.path, HEAD, self.matrix, CASES)

    def test_exact_cover_regardless_of_download_order(self):
        raw, times, profile = self.collect()
        self.assertEqual(PROFILE, profile)
        self.assertEqual({A: 200, B: 200}, times)
        self.assertEqual({A: [SOURCE], B: [SOURCE]}, runner.decode_hits(raw, {"a/Shelf": SOURCE})[0])

    def test_bad_shard_inputs_never_count_as_complete(self):
        good = report(B, 2)
        for bad in [dict(good, head="b"*40), dict(good, number=1), dict(good, profile=["other"]),
                    report(A, 2), report(B, 2, 0), dict(good, report=""), dict(good, report=good["report"]*2),
                    dict(good, report=good["report"].replace("passed", "skipped"))]:
            with self.subTest(result=bad), self.assertRaises(ValueError):
                runner.write_json(self.second, bad)
                self.collect()
        self.second.unlink()
        with self.assertRaises(ValueError):
            self.collect()
        runner.write_json(self.second, good)
        with self.assertRaises(ValueError):
            ci.collect(self.path, HEAD, self.matrix, [A, B, "extra"])
        runner.write_json(self.path / "shard-3.json", good)
        with self.assertRaises(ValueError):
            self.collect()

    def test_overlap_rejected_even_when_each_shard_matches_its_assignment(self):
        runner.write_json(self.second, report(A, 2))
        self.matrix[1]["cases"] = A
        with self.assertRaisesRegex(ValueError, "Overlapping"):
            self.collect()

    def test_partial_and_zero_selection_keep_previous_probes_and_times(self):
        previous = impact.update("device", FILES, CASES, None, {A: [SOURCE], B: [SOURCE]}, HEAD)
        previous["profile"] = PROFILE
        previous["timings"] = {B: {"meanMs": 111, "samples": 2}}
        runner.retain_probes(previous, None, {A: "AgM=", B: "BAU="})
        previous["tests"][A]["passed"] = False
        previous_b = deepcopy(previous["tests"][B])
        self.second.unlink()
        (self.path / "classes.tsv").write_text(f"a/Shelf\t{SOURCE}\n", encoding="utf-8")
        with patch.object(ci, "RESULTS", self.path), patch.object(runner, "EVIDENCE", self.path), \
                patch.object(runner, "output", return_value=HEAD), patch.object(runner, "gradle") as gradle, \
                patch.object(runner, "run") as run, patch.object(ci, "selection") as select, \
                patch.dict(os.environ, {"SHARD_MATRIX": json.dumps(self.matrix[:1])}):
            select.return_value = (FILES, CASES, previous, {A: ["previous failure"]}, self.matrix[:1])
            ci.merge(self.args)
            saved = run.call_args.kwargs["verified_trees"][ci.DEVICE]
            self.assertEqual("AAE=", saved["tests"][A]["probes"])
            self.assertEqual(previous_b, saved["tests"][B])
            self.assertEqual(111, saved["timings"][B]["meanMs"])
            self.assertEqual(200, saved["timings"][A]["meanMs"])
            self.assertFalse(impact.select("device", FILES, CASES, saved))

            # Stale matrix must not cause a second run to accept stale results.
            select.return_value = (FILES, CASES, saved, {}, [])
            with self.assertRaisesRegex(ValueError, "plan differs"):
                ci.merge(self.args)
            self.first.unlink()
            os.environ["SHARD_MATRIX"] = "[]"
            ci.merge(self.args)
            self.assertEqual(saved, run.call_args.kwargs["verified_trees"][ci.DEVICE])
            gradle.assert_called_once_with(":app:impactMap")

    def test_one_emulator_runs_only_assigned_cases_and_writes_no_binaries(self):
        self.first.unlink()
        self.second.unlink()
        with patch.object(ci, "RESULTS", self.path), patch.object(runner, "output", return_value=HEAD), \
                patch.object(runner, "kotlin_tests", return_value=CASES), patch.object(runner, "gradle"), \
                patch.object(runner, "run_device", return_value=report(B, 1)["report"]) as device, \
                patch.dict(os.environ, {"ANDROID_HOME": "sdk", "SHARD_CASES": B, "SHARD_NUMBER": "1"}):
            ci.run_shard("phone")
            self.assertEqual(([B], False), device.call_args.args[1:])
            self.assertEqual([self.first], list(self.path.iterdir()))
            self.assertEqual(HEAD, json.loads(self.first.read_text())["head"])
            os.environ["SHARD_CASES"] = B + "," + B
            with self.assertRaises(ValueError):
                ci.run_shard("phone")

    def test_merge_requires_passing_host_results_without_running_any_tests(self):
        with patch.object(runner, "BASELINES", self.path), patch.object(runner, "EVIDENCE", self.path), \
                patch.object(runner, "output", return_value=HEAD), patch.object(runner, "inputs", return_value=FILES), \
                patch.object(runner, "python_tests", return_value=CASES), patch.object(runner, "kotlin_tests", return_value=CASES), \
                patch.object(runner, "run_python") as python, patch.object(runner, "gradle") as gradle:
            with self.assertRaisesRegex(ValueError, "host job"):
                runner.run(self.args, verified_trees={ci.DEVICE: {}})
            python.assert_not_called()
            gradle.assert_not_called()

    def test_plan_exports_empty_or_selected_matrix_to_actions(self):
        with patch.object(ci, "selection") as selection:
            for matrix, cases in [([], {}), (self.matrix[:1], {A: ["new test"]})]:
                out = self.path / f"p{len(cases)}"
                with patch.dict(os.environ, {"GITHUB_OUTPUT": str(out), "GITHUB_STEP_SUMMARY": str(self.path / "md")}):
                    selection.return_value = (FILES, CASES, None, cases, matrix)
                    ci.plan(False)
                    values = dict(row.split("=", 1) for row in out.read_text().splitlines())
                    self.assertEqual(matrix, json.loads(values["matrix"]))
                    self.assertEqual(len(matrix), int(values["count"]))
