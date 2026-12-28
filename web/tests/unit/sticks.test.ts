import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { instructions } from "../../src/games/engines/MatchsticksGame";
import {
  countSticks,
  dealMatchsticks,
  equationMask,
  exerciseField,
  fishRound,
  grid,
  hasStick,
  moveStick,
  movedCount,
  startingPlaces,
  stickMask,
} from "../../src/games/engines/sticks";

function random(seed: number) {
  let state = seed;
  return () => {
    state = (Math.imul(1664525, state) + 1013904223) >>> 0;
    return state / 2 ** 32;
  };
}

describe("Matchsticks by age", () => {
  test("native sequence and hints solve each generated challenge in budget", () => {
    const voice = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    const schedule = [
      [],
      ["exercise:1", "squares:1", "exercise:1"],
      ["exercise:1", "squares:2", "exercise:1", "triangles:2"],
      ["exercise:2", "squares:3", "product:2", "fish:3"],
    ];
    for (const level of [1, 2, 3] as const) {
      const squares = new Set<bigint>();
      for (let seed = 0; seed <= 40; seed++) {
        const rounds = dealMatchsticks(level, random(seed));
        expect(rounds.map((r) => `${r.kind}:${r.moves}`)).toEqual(
          schedule[level],
        );
        expect(Boolean(rounds[1].remove)).toBe(level === 2);
        squares.add(rounds[1].start);
        if (level === 2) expect(rounds[2].places.length).toBeGreaterThan(23);
        for (const r of rounds) {
          const { question, order, completion } = instructions(r);
          for (const q of [question, order, completion])
            expect(Boolean(voice.readings[q])).toBe(true);
          expect(r.right(r.start)).toBe(false);
          expect(r.right(r.goal)).toBe(true);
          expect(countSticks(r.start & ~r.goal)).toBe(r.moves);
          expect(countSticks(r.goal & ~r.start)).toBe(r.remove ? 0 : r.moves);
          const first = startingPlaces(r);
          let at = first;
          for (let step = 1; step <= r.moves; step++) {
            const m = stickMask(at);
            const from = r.places.findIndex((_, i) => hasStick(m & ~r.goal, i));
            const to = r.places.findIndex((_, i) => hasStick(r.goal & ~m, i));
            at = moveStick(r, at, from, to)!;
            expect(movedCount(first, at)).toBe(step);
            expect(r.right(stickMask(at))).toBe(step === r.moves);
          }
          expect(stickMask(at)).toBe(r.goal);
        }
      }
      expect(squares.size).toBeGreaterThan(12);
    }
  });

  test("check the actual equation, including alternate solutions, digits and long sums", () => {
    const f = exerciseField([1, 1, 1], false);
    expect(f.right(equationMask(6, 4, 4, "+"))).toBe(false);
    expect(f.right(equationMask(8, 4, 4, "-"))).toBe(true);
    expect(f.right(equationMask(0, 4, 4, "+"))).toBe(true);
    expect(f.right(equationMask(5, 4, 9, "+") ^ (1n << 17n))).toBe(true);
    expect(f.numbers(equationMask(5, 4, 9, "+") ^ (1n << 21n))).toBe(null);
    const long = exerciseField([2, 2, 2], false);
    expect(long.places.length).toBe(44);
    expect(long.right(equationMask(49, 15, 34, "-"))).toBe(true);
    expect(long.right(equationMask(49, 15, 34, "+"))).toBe(false);
    expect(long.right(equationMask(19, 21, 40, "+"))).toBe(true);
  });

  test("large and small shapes count and no unconnected edges are accepted", () => {
    for (const [kind, size, count] of [
      ["squares", 2, 5],
      ["triangles", 3, 13],
      ["squares", 3, 14],
    ] as const) {
      const f = grid(kind, size);
      const all = f.faces.reduce((m, face) => m | face.mask, 0n);
      expect(f.clean(all)).toBe(count);
      const one = f.faces[0].mask;
      expect(f.clean(one)).toBe(1);
      expect(f.clean(one | ((all ^ one) & -(all ^ one)))).toBe(0);
    }
    const f = fishRound();
    expect(countSticks(f.start)).toBe(8);
    expect(countSticks(f.start & ~f.goal)).toBe(3);
  });

  test("only the same stick can move again when the budget is spent", () => {
    const r = dealMatchsticks(1, random(7))[0];
    const first = startingPlaces(r);
    const empty = r.places.findIndex((_, i) => !hasStick(r.start, i));
    expect(moveStick(r, first, first[0], first[1])).toBe(null);
    const at = moveStick(r, first, first[0], empty)!;
    expect(moveStick(r, at, first[1], first[0])).toBe(null);
    expect(moveStick(r, at, empty, first[0])).toEqual(first);
    const remove = dealMatchsticks(2, random(9))[1];
    const initial = startingPlaces(remove);
    expect(
      moveStick(
        remove,
        initial,
        initial[0],
        remove.places.findIndex((_, i) => !hasStick(remove.start, i)),
      ),
    ).toBe(null);
    expect(moveStick(remove, initial, initial[0], -1)?.[0]).toBe(-1);
  });
});
