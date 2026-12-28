import { expect, test } from "bun:test";
import {
  type Fold,
  type Mosaic,
  type Painting,
  assess,
  between,
  dealSymmetry,
  many,
  nextAxis,
  none,
  rotatePaper,
  single,
  stroke,
  tryFold,
  wheel,
} from "../../src/games/engines/symmetry";

function generator(seed: number) {
  let state = seed;
  return () => {
    state = (Math.imul(state, 1664525) + 1013904223) >>> 0;
    return state / 2 ** 32;
  };
}

test("each age calls for a different transformation, including a real mirror choice", () => {
  const ways = new Set<string>();
  for (let seed = 0; seed < 48; seed++) {
    const random = generator(seed);
    const baby = dealSymmetry(0, random);
    expect(baby.map((r) => r.kind === "half" && r.pieces.length)).toEqual([
      2, 3, 3,
    ]);
    for (const r of baby) {
      if (r.kind !== "half") throw Error("Expected halves");
      expect(
        r.pieces.filter((p) => p.twin === r.twin && p.reversed).length,
      ).toBe(1);
    }
    const last = baby[2];
    expect(
      last.kind === "half" &&
        last.pieces.some((p) => p.twin === last.twin && !p.reversed),
    ).toBe(true);
    const little = dealSymmetry(1, random);
    const big = dealSymmetry(2, random);
    const teen = dealSymmetry(3, random);
    expect(little.every((r) => r.kind === "paint" && r.way === "side")).toBe(
      true,
    );
    expect(big.map((r) => (r.kind === "paint" ? r.way : r.kind))).toEqual([
      "water",
      "fold",
      "slant",
      "fold",
    ]);
    const order = teen.map((r) => (r.kind === "paint" ? r.way : r.kind));
    expect(order.slice(0, 3)).toEqual(["fold", "quarters", "fold"]);
    expect(["halfTurn", "thirdTurn"]).toContain(order[3]);
    for (const r of [...little, ...big, ...teen]) {
      if (r.kind !== "paint") continue;
      ways.add(r.way);
      expect(
        r.source.every((j, i) => r.source[j] === j && r.want[j] === r.want[i]),
      ).toBe(true);
      let put: Painting = {};
      for (let k = 0; k < r.cells.length; k++) {
        const i = assess(r, put).next;
        if (i === undefined) break;
        put = stroke(r, put, [i], r.want[r.source[i]]);
      }
      expect(assess(r, put).done).toBe(true);
      expect(Object.keys(put).length).toBeGreaterThanOrEqual(4);
    }
  }
  expect(ways.size).toBe(6);
});

test("a full wrong drawing is marked and a single stroke can clean it without touching the example", () => {
  const sea = dealSymmetry(2)[0] as Mosaic;
  const all = sea.source.map((_, i) => i);
  const put = stroke(sea, {}, all, "p");
  const { done, wrong, full } = assess(sea, put);
  expect(done).toBe(false);
  expect(full).toBe(true);
  expect(wrong).toEqual(all.filter((i) => i >= 32 && sea.want[i] !== "p"));
  expect(Object.keys(put).length).toBe(32);
  expect(stroke(sea, put, all.slice(32), "p")).toEqual({});
});

test("each wheel repeats only after a half or a third of a turn and has no mirror axis", () => {
  for (const turns of [2, 3] as const)
    for (let seed = 1; seed <= 32; seed++) {
      const board = wheel(turns, generator(seed));
      const n = board.cells.length / 3;
      expect(n).toBe(turns === 2 ? 8 : 9);
      expect(new Set(board.want).size).toBe(turns + 1);
      const rings = [0, 1, 2].map((i) =>
        board.want.slice(i * n, (i + 1) * n).split(""),
      );
      for (let shift = 0; shift < n; shift++) {
        expect(
          rings.every((r) => r.every((c, i) => c === r[(n + shift - i) % n])),
        ).toBe(false);
        expect(
          rings.every((r) => r.every((c, i) => c === r[(i + shift) % n])),
        ).toBe(shift % (n / turns) === 0);
      }
    }
});

test("mirroring the outline verifies every declared axis on all rotated paper shapes", () => {
  for (const sheet of [...many, ...single, ...none])
    for (const by of [0, 15, 150, 345]) {
      const paper = rotatePaper(sheet, by);
      for (let angle = 0; angle < 180; angle += 3) {
        const x = Math.cos((angle * Math.PI) / 90);
        const y = Math.sin((angle * Math.PI) / 90);
        const same = paper.outline.every(([a, b]) =>
          paper.outline.some(
            ([u, v]) => Math.hypot(a * x + b * y - u, a * y - b * x - v) < 0.01,
          ),
        );
        expect(same).toBe(paper.axes.includes(angle));
      }
    }
});
test("one axis suffices in BIG, while TEEN requires every distinct axis and supports none", () => {
  expect(between(179, 2)).toBe(3);
  for (const sheet of [...single, ...none, ...many]) {
    const r: Fold = { kind: "fold", all: true, start: 7, paper: sheet };
    let found: number[] = [];
    for (const axis of sheet.axes) {
      expect(nextAxis(r, found)).toBe(axis);
      expect(tryFold(r, axis + 7, found).axis).toBe(undefined);
      const ok = tryFold(r, axis + 3, found);
      expect(ok.solved).toBe(false);
      found = ok.found;
      expect(tryFold(r, axis + 180, found).found).toEqual(found);
      if (sheet.axes.length === 1)
        expect(tryFold({ ...r, all: false }, axis + 3, []).solved).toBe(true);
    }
    expect(found.length).toBe(sheet.axes.length);
    expect(nextAxis(r, found)).toBe(undefined);
  }
});
