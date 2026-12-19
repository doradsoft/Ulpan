import unittest

from shard_plan import plan, update


class ShardPlanTest(unittest.TestCase):
    def test_empty_selection_skips_emulators_and_small_selections_use_one(self):
        self.assertEqual([], plan([], update(None, {"old": 500_000})))
        self.assertEqual([["one"]], plan(["one"], update(None, {"one": 500_000})))
        self.assertEqual([["a", "b"]], plan(["b", "a"]))

    def test_cold_full_run_is_bounded_reproducible_and_disjoint(self):
        cases = [f"GameTest#case{i:02}" for i in range(79)]
        shards = plan(cases)
        self.assertEqual([14, 13, 13, 13, 13, 13], list(map(len, shards)))
        self.assertEqual([cases[i::6] for i in range(6)], shards)
        self.assertEqual(shards, plan(reversed(cases)))
        self.assertEqual(cases, sorted(case for shard in shards for case in shard))
        self.assertEqual(6, len(plan([str(i) for i in range(250)])))

    def test_longest_first_balances_skew_without_adding_unselected_cases(self):
        history = update(None, {"a": 20_000, "b": 90_000, "c": 100_000, "d": 30_000, "old": 500_000})
        self.assertEqual([["a", "c"], ["b", "d"]], plan(list("abcd"), history))

    def test_small_assignment_folds_into_least_loaded_peer(self):
        history = update(None, {"a": 250_000, "b": 140_000, "c": 50_000})
        self.assertEqual([["a"], ["b", "c"]], plan(history, history))
        history = update(None, {"a": 200_000, "b": 60_000})
        self.assertEqual([["a"], ["b"]], plan(history, history))

    def test_missing_and_invalid_history_fall_back_per_test(self):
        cases = [str(i) for i in range(16)]
        for bad in (None, [], "bad", {}, {"meanMs": True, "samples": 2},
                    {"meanMs": 100, "samples": False}, {"meanMs": 0, "samples": 2},
                    {"meanMs": 100, "samples": 21}, {"meanMs": 300, "samples": "1"}):
            self.assertEqual(plan(cases), plan(cases, bad))
            self.assertEqual(plan(cases), plan(cases, dict.fromkeys(cases, bad)))
            history = {"a": {"meanMs": 175_000, "samples": 1}, "b": bad}
            self.assertEqual(update(None, {"a": 175_000, "b": 800}), update(history, {"b": 800}))

    def test_rolling_mean_keeps_unrun_cases_and_caps_history(self):
        history = update(None, {"a": 1000, "b": 300})
        current = update(history, {"a": 1001})
        self.assertEqual({"meanMs": 1001, "samples": 2}, current["a"])
        self.assertEqual(history["b"], current["b"])
        self.assertEqual({"meanMs": 1000, "samples": 1}, history["a"])
        for _ in range(25):
            history = update(history, {"a": 1000})
        self.assertEqual({"meanMs": 1100, "samples": 20}, update(history, {"a": 3000})["a"])

    def test_invalid_selections_and_new_samples_are_rejected(self):
        for cases in (["a", "a"], [" "], ["a", None]):
            with self.assertRaises(ValueError):
                plan(cases)
        for bad in (0, -1, True, "123", 1.5, None):
            with self.assertRaises(ValueError):
                update({}, {"case": bad})
