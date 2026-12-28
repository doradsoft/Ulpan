import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  type Point,
  type Shape,
  type TangramData,
  type Tile,
  complete,
  dealTangrams,
  place,
  polygon,
  regions,
  transformTile,
} from "../../src/games/engines/tangram";

const data: TangramData = JSON.parse(
  readFileSync("public/generated/data/tangram.json", "utf8"),
);

describe("Tangram", () => {
  test("All shared silhouettes can be completed on both levels in reverse piece order", () => {
    expect(data.shapes.map((s) => regions(s).size)).toEqual([
      32, 32, 16, 8, 8, 16, 16,
    ]);
    for (const level of [2, 3] as const) {
      const session = dealTangrams(data, level);
      expect(new Set(session.map(({ target }) => target.name)).size).toBe(
        level === 2 ? 3 : 4,
      );
      for (const target of data.targets) {
        expect(target.solution.length).toBe(7);
        const puzzle = dealTangrams({ ...data, targets: [target] }, level)[0];
        expect(puzzle.mask.size).toBe(128);
        let tiles = puzzle.initial;
        if (level === 3) {
          expect((tiles[6].pose & 4) === (target.solution[6][2] & 4)).toBe(
            false,
          );
          tiles = transformTile(tiles, 6, "flip");
        }
        for (let i = 6; i >= 0; i--) {
          const [x, y, k] = target.solution[i];
          if (level === 3)
            for (let r = 0; r < 3 && tiles[i].pose !== k; r++)
              tiles = transformTile(tiles, i, "turn");
          expect(tiles[i].pose).toBe(k);
          const next = place(puzzle, tiles, i, [x, y]);
          expect(Boolean(next)).toBe(true);
          tiles = next!;
          expect(complete(puzzle, tiles)).toBe(i === 0);
        }
      }
    }
  });
  test("Reflection happens before the clockwise turn and only the parallelogram flips", () => {
    const pieces = data.shapes.map(() => ({ pose: 0 }));
    expect(transformTile(pieces, 4, "flip")).toBe(pieces);
    const flipped = transformTile(pieces, 6, "flip");
    const turned = transformTile(flipped, 6, "turn");
    expect(polygon(data.shapes[6], turned[6].pose, [3, 1])).toEqual([
      [5, 5],
      [5, 3],
      [3, 1],
      [3, 3],
    ]);
    let current = flipped;
    for (let i = 0; i < 4; i++) current = transformTile(current, 6, "turn");
    expect(current).toEqual(flipped);
  });
  test("One quarter-cell overlap is illegal. A shared diagonal is legal", () => {
    const shapes: Shape[] = [
      [
        [0, 0],
        [1, 0],
        [0, 1],
      ],
      [
        [0, 0],
        [1, 0],
        [1, 1],
      ],
    ];
    const puzzle = {
      ...dealTangrams(data, 2)[0],
      shapes,
      mask: regions([
        [0, 0],
        [1, 0],
        [1, 1],
        [0, 1],
      ]),
    };
    const original: Tile[] = [{ pose: 0, at: [0, 0] }, { pose: 0 }];
    expect(place(puzzle, original, 1, [0, 0])).toBe(null);
    expect(place(puzzle, original, 0, [-1, 0])).toBe(null);
    expect(place(puzzle, original, 0, [0.5, 0])).toBe(null);
    expect(
      Boolean(place(puzzle, transformTile(original, 1, "turn"), 1, [0, 0])),
    ).toBe(true);
    expect(original[1].at).toBe(undefined);
  });
  test("A reflected house uses different seams, can move a placed tile and still wins", () => {
    const target = data.targets.find((t) => t.name === "בית")!;
    const puzzle = dealTangrams({ ...data, targets: [target] }, 2)[0];
    const alternative: Tile[] = target.solution.map(([x, y, k], i) => {
      const original = polygon(data.shapes[i], k, [x, y]);
      const mirrored: Shape = original.map(([px, py]) => [8 - px, py]);
      const at: Point = [Math.min(...mirrored.map((p) => p[0])), y];
      const expected = [...regions(mirrored)].sort().join();
      for (let pose = 0; pose < (i === 6 ? 8 : 4); pose++) {
        if (
          [...regions(polygon(data.shapes[i], pose, at))].sort().join() ===
          expected
        )
          return { pose, at };
      }
      throw new Error("Missing mirror pose");
    });
    expect(complete(puzzle, alternative)).toBe(true);
    expect(alternative[5].at).toEqual([4, 6]);
    const placed = place(puzzle, puzzle.initial, 5, [2, 6])!;
    expect(place(puzzle, placed, 5, [4, 6])![5].at).toEqual([4, 6]);
    expect(placed[5].at).toEqual([2, 6]);
    expect(complete(puzzle, transformTile(alternative, 5, "lift"))).toBe(false);
  });
});
