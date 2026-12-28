import { describe, expect, test } from "bun:test";
import {
  type Slots,
  balanced,
  completion,
  dealTriangles,
  place,
  suggestion,
  totals,
} from "../../src/games/engines/magicTriangle";

describe("Magic triangles", () => {
  test("All scales and translations preserve each witness and an independently balanced solution with a different sum", () => {
    let seed = 160;
    const random = () => {
      seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
      return seed / 2 ** 32;
    };
    for (const level of [2, 3] as const) {
      const teen = level === 3;
      const n = teen ? 9 : 6;
      const alternate = teen ? [7, 1, 6, 9, 2, 4, 8, 3, 5] : [4, 2, 6, 1, 5, 3];
      const transforms = new Set<string>();
      const openers = new Set<string>();
      for (let session = 0; session < 40; session++) {
        const boards = dealTriangles(level, random);
        expect(boards.length).toBe(4);
        const current = new Set<string>();
        openers.add(boards[0].tray.join(","));
        for (const [round, board] of boards.entries()) {
          const sorted = board.tray.slice().sort((a, b) => a - b);
          const scale = sorted[1] - sorted[0];
          const shift = sorted[0] - scale;
          expect(scale >= 1 && scale <= 3 && shift >= 0 && shift <= 5).toBe(
            true,
          );
          expect(scale === 1 && shift === 0).toBe(round === 0);
          const key = `${scale},${shift}`;
          transforms.add(key);
          current.add(key);
          const transform = (value: number) => value * scale + shift;
          expect(sorted).toEqual(
            Array.from({ length: n }, (_, i) => transform(i + 1)),
          );
          const other = alternate.map(transform);
          expect(balanced(board, board.witness)).toBe(true);
          expect(balanced(board, other)).toBe(true);
          const extra = (1 + n / 3) * shift;
          expect(totals(board.witness)).toEqual(
            Array(3).fill((teen ? 17 : 9) * scale + extra),
          );
          expect(totals(other)).toEqual(
            Array(3).fill((teen ? 23 : 12) * scale + extra),
          );
        }
        expect(current.size).toBe(4);
      }
      expect(transforms.size).toBe(18);
      expect(openers.size).toBeGreaterThan(10);
    }
  });
  test("The clockwise totals share every corner, including the top", () => {
    expect(totals([5, null, 2, null, 3, null])).toEqual([7, 5, 8]);
    expect(totals([2, null, null, 4, null, null, 9, null, null])).toEqual([
      6, 13, 11,
    ]);
    expect(totals([1, 2, 3, 4, 5, 6])).toEqual([6, 12, 12]);
  });
  test("A number can be placed, swapped, displaced and returned without changing any earlier board", () => {
    const board = dealTriangles(2)[0];
    const blank: Slots = Array(6).fill(null);
    const first = place(board, blank, 2, 0);
    const both = place(board, first, 4, 1);
    const swapped = place(board, both, 4, 0);
    expect(first).toEqual([2, null, null, null, null, null]);
    expect(both).toEqual([2, 4, null, null, null, null]);
    expect(swapped).toEqual([4, 2, null, null, null, null]);
    expect(place(board, swapped, 6, 1)).toEqual([4, 6, null, null, null, null]);
    expect(place(board, swapped, 2, "tray")).toEqual([
      4,
      null,
      null,
      null,
      null,
      null,
    ]);
    expect(place(board, swapped, 4, -1)).toBe(swapped);
    expect(place(board, swapped, 7, 0)).toBe(swapped);
    expect(place(board, swapped, 4, 0)).toBe(swapped);
    expect(balanced(board, blank)).toBe(false);
    expect(balanced(board, [1, 1, 1, 1, 1, 1])).toBe(false);
    expect(balanced(board, [1, 2, 3, 4, 5, 6])).toBe(false);
  });
  test("A hint preserves valid alternate placements and offers an example for an impossible partial arrangement", () => {
    const board = dealTriangles(2)[0];
    const partial = [4, 2, 6, null, 5, null];
    const solution = completion(board, partial)!;
    expect(solution).toEqual([4, 2, 6, 1, 5, 3]);
    expect(suggestion(board, partial, 3)).toEqual({
      target: 5,
      value: 3,
      compatible: true,
    });
    expect(suggestion(board, solution)).toBe(undefined);
    const impossible = [1, 2, 3, 4, 5, null];
    expect(completion(board, impossible)).toBe(undefined);
    expect(suggestion(board, impossible)).toEqual({
      target: 1,
      value: 5,
      compatible: false,
    });
  });
});
