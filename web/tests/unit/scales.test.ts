import { expect, test } from "bun:test";
import math from "../../public/generated/data/math.json";
import type { MathCurriculumJson } from "../../src/games/clientData";
import { dealScales } from "../../src/games/engines/scales";

test("every level compares real fractions, with equivalent forms and both winning sides", () => {
  for (const level of [1, 2, 3] as const) {
    for (let run = 0; run < 60; run++) {
      const rounds = dealScales(math as MathCurriculumJson, level);
      expect(rounds.length).toBe(5);
      const pairs = new Set<string>();
      const sides = new Set<number>();
      let equal = 0;
      for (const { n, d, rightN: b, rightD: c } of rounds) {
        expect(
          n > 0 &&
            b > 0 &&
            n < d &&
            b < c &&
            Math.max(c, d) <= [0, 4, 6, 10][level],
        ).toBe(true);
        const delta = n * c - b * d;
        sides.add(Math.sign(delta));
        const small = Math.min(n * (2520 / d), b * (2520 / c));
        const large = Math.max(n * (2520 / d), b * (2520 / c));
        pairs.add(`${small}-${large}`);
        if (!delta) {
          equal++;
          expect(c === d).toBe(false);
        } else if (level === 3) {
          expect(c === d).toBe(false);
          expect(6 * Math.abs(delta)).toBeLessThanOrEqual(d * c);
        }
      }
      expect(pairs.size).toBe(5);
      expect(sides.size).toBe(3);
      expect(equal).toBeLessThanOrEqual(level === 1 ? 1 : 2);
    }
  }
});
