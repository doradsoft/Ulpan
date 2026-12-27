import { expect, test } from "bun:test";
import { DealHistory } from "../../src/core/dealHistory";

function next(key: string, ...candidates: string[][]) {
  let calls = 0;
  const rounds = DealHistory.dealFreshRounds(
    key,
    (round) => round,
    () => candidates[Math.min(calls++, candidates.length - 1)],
  );
  return { rounds, calls };
}

test("a changed later question does not outweigh a different opening exercise", () => {
  DealHistory.resetForTests();
  expect(next("TYPING:2", ["A", "B"]).calls).toBe(1);
  expect(next("TYPING:2", ["A", "C"], ["D", "C"])).toEqual({
    rounds: ["D", "C"],
    calls: 2,
  });
  expect(next("TYPING:3", ["D", "C"]).calls).toBe(1);
  expect(next("QUIZ:WORD_RELATIONS:2", ["D", "C"]).calls).toBe(1);
});

test("a forced opener keeps the changed deal and retries only a bounded number of times", () => {
  DealHistory.resetForTests();
  const key = "STORY:TRAVEL:2";
  next(key, ["A", "B"]);
  const fixed = next(key, ["A", "B"], ["A", "C"], ["A", "B"]);
  expect(fixed.rounds).toEqual(["A", "C"]);
  expect(fixed.calls).toBeLessThanOrEqual(6);
  expect(next(key, ["A", "C"]).calls).toBeLessThanOrEqual(6);
  expect(next("EMPTY", []).rounds).toEqual([]);
  DealHistory.resetForTests();
  expect(next(key, ["A", "C"]).calls).toBe(1);
});

test("a small pool still favors switching exercises when both sequences were seen", () => {
  DealHistory.resetForTests();
  const key = "TEMP:2";
  next(key, ["H₂O", "Au"]);
  next(key, ["Au", "H₂O"]);
  expect(next(key, ["Au", "Hg"], ["H₂O", "Au"]).rounds).toEqual(["H₂O", "Au"]);
});
