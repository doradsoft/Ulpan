import { describe, expect, test } from "bun:test";
import { pageAfterDrag } from "../../src/components/pageTurn";

describe("Hebrew page turns", () => {
  test("a top-bound month advances up and returns down without wrapping", () => {
    for (const count of [1, 12, 13]) {
      for (let page = 0; page < count; page++) {
        expect(pageAfterDrag(page, count, 7, -36, "vertical")).toBe(
          Math.min(page + 1, count - 1),
        );
        expect(pageAfterDrag(page, count, 4, 300, "vertical")).toBe(
          Math.max(page - 1, 0),
        );
        for (const [dx, dy] of [
          [0, -35],
          [62, 62],
          [140, -52],
          [-44, 0],
        ]) {
          expect(pageAfterDrag(page, count, dx, dy, "vertical")).toBe(page);
        }
      }
    }
  });

  test("a rightward drag advances just one leaf, leftward returns", () => {
    for (const count of [2, 12, 13]) {
      for (let page = 0; page < count - 1; page++) {
        expect(pageAfterDrag(page, count, 360, -9)).toBe(page + 1);
        expect(pageAfterDrag(page + 1, count, -36, 8)).toBe(page);
      }
    }
  });

  test("first, last and single pages never wrap", () => {
    for (const count of [1, 2, 12, 13]) {
      expect(pageAfterDrag(0, count, -70, 0)).toBe(0);
      expect(pageAfterDrag(count - 1, count, 70, 0)).toBe(count - 1);
    }
  });

  test("a tap, short movement or vertical scroll leaves the page in place", () => {
    for (const [dx, dy] of [
      [0, 0],
      [25, 3],
      [-14, 4],
      [55, 55],
      [-45, 70],
    ]) {
      expect(pageAfterDrag(5, 12, dx, dy)).toBe(5);
    }
  });
});
