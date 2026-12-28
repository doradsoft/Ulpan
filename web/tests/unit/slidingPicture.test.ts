import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import type { VisualCurriculumJson } from "../../src/games/clientData";
import {
  dragDistance,
  neighbors,
  restored,
  scramble,
  slide,
  tileCrop,
} from "../../src/games/engines/slidingPicture";

describe("Sliding paintings", () => {
  test("All 8, 32 and 80 step walks are reversible, nontrivial and never immediately backtrack", () => {
    let seed = 152;
    const sample = () => {
      seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
      return seed / 2 ** 32;
    };
    for (const [level, size, steps] of [
      [1, 3, 8],
      [2, 4, 32],
      [3, 5, 80],
    ] as const) {
      const deals = new Set<string>();
      for (let i = 0; i < 100; i++) {
        const deal = scramble(
          level,
          i === 0 ? () => 0 : i === 1 ? () => 0.99999 : sample,
        );
        expect(deal.size).toBe(size);
        expect(deal.undo.length).toBe(steps);
        let tiles = deal.tiles;
        expect(tiles.length).toBe(size * size);
        expect(restored(tiles)).toBe(false);
        deals.add(tiles.join(","));
        const blank = tiles.indexOf(size * size - 1);
        for (const near of neighbors(size, blank))
          expect(restored(slide(tiles, size, near))).toBe(false);
        let previous = -1;
        for (const at of deal.undo.slice().reverse()) {
          const current = tiles.indexOf(size * size - 1);
          const horizontal = Math.abs((at % size) - (current % size));
          const vertical = Math.abs(
            Math.floor(at / size) - Math.floor(current / size),
          );
          expect(horizontal + vertical).toBe(1);
          expect(at === previous).toBe(false);
          previous = current;
          tiles = slide(tiles, size, at);
        }
        expect(restored(tiles)).toBe(true);
      }
      expect(deals.size).toBeGreaterThan(40);
    }
  });

  test("Tap accepts only orthogonal neighbors and leaves history intact", () => {
    const tiles = [0, 1, 8, 3, 4, 2, 6, 7, 5];
    expect(neighbors(3, 2)).toEqual([1, 5]);
    for (const invalid of [-1, 0, 2, 3, 4, 6, 7, 8, 9])
      expect(slide(tiles, 3, invalid)).toBe(tiles);
    expect(slide(tiles, 3, 5)).toEqual([0, 1, 2, 3, 4, 8, 6, 7, 5]);
    expect(slide(tiles, 3, 1)).toEqual([0, 8, 1, 3, 4, 2, 6, 7, 5]);
    expect(tiles[2]).toBe(8);
  });

  test("Drags follow the physical axis toward the blank", () => {
    expect(dragDistance(4, 6, 5, -36, 1)).toBe(36);
    expect(dragDistance(4, 4, 5, 40, -1)).toBe(40);
    expect(dragDistance(4, 1, 5, 1, 59)).toBe(59);
    expect(dragDistance(4, 9, 5, -2, -74)).toBe(74);
    expect(dragDistance(4, 3, 4, 42, 0)).toBe(0);
    expect(dragDistance(4, 6, 5, 42, 0)).toBe(0);
    expect(dragDistance(4, 6, 5, -40, 40)).toBe(0);
    expect(dragDistance(4, 6, 5, 0, 40)).toBe(0);
    expect(dragDistance(4, 0, 5, 40, 40)).toBe(0);
  });

  test("All shared paintings have a story and a centered crop without stretching", () => {
    expect(tileCrop({ width: 800, height: 450 }, 3, 0)).toEqual([
      175, 0, 150, 150,
    ]);
    expect(tileCrop({ width: 450, height: 800 }, 3, 8)).toEqual([
      300, 475, 150, 150,
    ]);
    const library: VisualCurriculumJson = JSON.parse(
      readFileSync("public/generated/data/visual.json", "utf8"),
    );
    expect(library.scenes.length).toBeGreaterThan(3);
    for (const scene of library.scenes) {
      expect(scene.story.length).toBeGreaterThan(0);
      expect(existsSync(`public/generated/art/${scene.image}.webp`)).toBe(true);
      for (const size of [3, 4, 5]) {
        const [left, top, width, height] = tileCrop(scene, size, 0);
        const [right, bottom] = tileCrop(scene, size, size * size - 1);
        expect(width).toBeGreaterThan(0);
        expect(height).toBe(width);
        expect(left).toBeGreaterThanOrEqual(0);
        expect(top).toBeGreaterThanOrEqual(0);
        expect(left + right + width).toBeCloseTo(scene.width);
        expect(top + bottom + height).toBeCloseTo(scene.height);
      }
    }
  });
});
