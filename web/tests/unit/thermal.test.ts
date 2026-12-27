import { expect, test } from "bun:test";
import matter from "../../public/generated/data/matter.json";
import {
  divider,
  moveDivider,
  numericGuide,
  thermalRound,
} from "../../src/games/engines/thermal";

test("untouched and exact values are neutral, including below freezing", () => {
  expect(numericGuide(null, -114)).toBe(null);
  expect(numericGuide(-114, -114)).toBe(null);
  expect(numericGuide(-113, -114)?.arrow).toBe("↓");
  expect(numericGuide(-113, -114)?.label).toBe("גבוה מדי");
  expect(numericGuide(-115, -114)?.arrow).toBe("↑");
  expect(numericGuide(-115, -114)?.label).toBe("נמוך מדי");
});

test("every substance starts with independently adjustable dividers away from their targets", () => {
  for (const item of matter.materials) {
    for (const fraction of [0, 0.45, 0.5, 0.99]) {
      const { startMelt, startBoil, low, high } = thermalRound(
        item,
        () => fraction,
      );
      const tolerance = Math.max(1, Math.round((high - low) * 0.02));
      expect(startMelt - low).toBeGreaterThan(0);
      expect(high - startBoil).toBeGreaterThan(0);
      expect(startBoil - startMelt).toBeGreaterThan(0);
      expect(Math.abs(startMelt - item.melt)).toBeGreaterThan(tolerance);
      expect(Math.abs(startBoil - item.boil)).toBeGreaterThan(tolerance);
    }
  }
});

test("water rejects swapped and crossed dividers, snaps only on release and stays locked", () => {
  const ice = divider(-20);
  expect(moveDivider(ice, -20, 0, -40, 99, 3, true)).toBe(ice);
  const wrong = moveDivider(ice, 100, 0, -40, 99, 3, true);
  expect(wrong.value).toBe(99);
  expect(wrong.locked).toBe(false);
  const near = moveDivider(wrong, 2, 0, -40, 99, 3, false);
  expect(near.locked).toBe(false);
  const correct = moveDivider(near, 2, 0, -40, 99, 3, true);
  expect(correct.value).toBe(0);
  expect(correct.locked).toBe(true);
  expect(moveDivider(correct, -8, 0, -40, 99, 3, true)).toBe(correct);
  expect(moveDivider(divider(118), 0, 100, 1, 141, 3, true).locked).toBe(false);
  expect(moveDivider(divider(118), 101, 100, 1, 141, 3, true).value).toBe(100);
});
