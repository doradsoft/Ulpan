import unittest

import perf_check as perf

FAST = {"openApp": 900, "returnHome": 100, "scrollLibrary": 40, "wheelLibrary": 55}


def frames(name, runs):
    return {"name": name, "metrics": {}, "sampledMetrics": {"frameDurationCpuMs": {"runs": runs}}}


class PerfCheckTest(unittest.TestCase):
    def report(self):
        return {"benchmarks": [
            {"name": "openApp", "metrics": {"timeToInitialDisplayMs": {"runs": [800, 900, 5000]}}, "sampledMetrics": {}},
            frames("returnHome", [[5, 90], [100, 4], [3, 700, 2]]),
            frames("scrollLibrary", [[40], [30], [50]]),
            frames("wheelLibrary", [[50, 15], [55, 20], [40, 80]]),
        ]}

    def test_only_a_single_missing_frame_trace_is_retryable(self):
        output = ("There was 1 failure:\n1) returnHome(com.doradsoft.ulpan.benchmark.HomeBenchmark)\n"
                  "java.lang.IllegalStateException: Observed no expect/actual slices in trace, "
                  f"please report bug and attach perfetto trace.\nTests run: {len(perf.CHECKS)},  Failures: 1\n")
        self.assertTrue(perf.missing_perfetto_frames(output))
        for failure in ("", f"OK ({len(perf.CHECKS)} tests)", output.replace("Failures: 1", "Failures: 2"),
                        output.replace(f"Tests run: {len(perf.CHECKS)}", "Tests run: 1"),
                        output.replace("no expect/actual slices", "a different exception")):
            self.assertFalse(perf.missing_perfetto_frames(failure))

    def test_reads_the_typical_longest_frame(self):
        self.assertEqual(FAST, perf.read(self.report()))

    def test_skips_a_few_iterations_without_frames_but_not_most_of_them(self):
        report = self.report()
        report["benchmarks"][1] = frames("returnHome", [[5, 90], [], [100, 4], [3, 700, 2]])
        self.assertEqual(FAST, perf.read(report))
        for runs in ([[100], []], [[], []], []):
            report["benchmarks"][1] = frames("returnHome", runs)
            with self.assertRaises(ValueError):
                perf.read(report)

    def test_rejects_missing_measurements(self):
        report = self.report()
        report["benchmarks"].pop()
        with self.assertRaises(ValueError):
            perf.read(report)

    def test_accepts_noise_and_improvements(self):
        for head in [FAST, dict(FAST, scrollLibrary=60), dict(FAST, returnHome=130), dict(FAST, openApp=500)]:
            self.assertEqual([], perf.judge(head, FAST)[1])

    def test_reports_a_slowdown_against_the_base(self):
        table, failures = perf.judge(dict(FAST, returnHome=200), FAST)
        self.assertIn("| 100 ms | 200 ms |", table)
        self.assertEqual(1, len(failures))

    def test_wheel_regression_is_independent_of_touch_scroll(self):
        table, failures = perf.judge(dict(FAST, wheelLibrary=85), FAST)
        self.assertIn("| 55 ms | 85 ms | 120 ms |", table)
        self.assertEqual(1, len(failures))
        self.assertIn("Wheel", failures[0])

    def test_limits_apply_without_a_base(self):
        over = {name: limit + 1 for name, (_, limit) in perf.CHECKS.items()}
        self.assertEqual(len(perf.CHECKS), len(perf.judge(over, None)[1]))
        self.assertEqual([], perf.judge(FAST, None)[1])


if __name__ == "__main__":
    unittest.main()
