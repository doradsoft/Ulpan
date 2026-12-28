import { describe, expect, test } from "bun:test";
import {
  begin,
  check,
  dealPyramids,
  deduction,
  edit,
  offset,
} from "../../src/games/engines/sumPyramid";

describe("Sum pyramids", () => {
  test("Every deal has four distinct bases even with a constant RNG and the correct row and value ranges", () => {
    for (const random of [() => 0, () => 0.999999]) {
      for (const [level, rows, max] of [
        [1, 3, 4],
        [2, 4, 9],
        [3, 5, 15],
      ] as const) {
        const deal = dealPyramids(level, random);
        const bottom = (rows * (rows - 1)) / 2;
        expect(
          new Set(deal.map((p) => p.values.slice(bottom).join(","))).size,
        ).toBe(4);
        for (const { values, given, triples } of deal) {
          expect(given.filter(Boolean).length).toBe(rows);
          expect(values.length).toBe((rows * (rows + 1)) / 2);
          expect(triples.length).toBe(bottom);
          expect(values.every((n) => Number.isInteger(n) && n > 0)).toBe(true);
          expect(values.slice(bottom).every((n) => n <= max)).toBe(true);
          if (level === 1)
            expect(given).toEqual([false, false, false, true, true, true]);
          else {
            expect(given.slice(bottom)).toContain(false);
            expect(given.slice(1, bottom)).toContain(false);
          }
          for (let row = 0; row < rows - 1; row++) {
            for (let col = 0; col <= row; col++) {
              const parent = (row * (row + 1)) / 2 + col;
              const left = parent + row + 1;
              expect(values[parent]).toBe(values[left] + values[left + 1]);
            }
          }
        }
      }
    }
  });
  test("The clues alone yield all hidden numbers, with subtraction necessary above LITTLE", () => {
    let seed = 159;
    const random = () => {
      seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
      return seed / 2 ** 32;
    };
    for (const level of [1, 2, 3] as const) {
      const masks = new Set<string>();
      for (let run = 0; run < 80; run++)
        for (const board of dealPyramids(level, random)) {
          const { rows, given, values, triples } = board;
          expect(given.filter(Boolean).length).toBe(rows);
          masks.add(given.map(Number).join(""));
          const recovered = values.map((v, i) => (given[i] ? v : 0));
          const known = given.slice();
          let subtracted = false;
          for (
            let step = deduction(triples, known);
            step;
            step = deduction(triples, known)
          ) {
            const { a, b, op, target } = step;
            expect(known[a] && known[b] && !known[target]).toBe(true);
            if (op === "−") subtracted = true;
            recovered[target] =
              op === "+"
                ? recovered[a] + recovered[b]
                : recovered[a] - recovered[b];
            known[target] = true;
          }
          expect(recovered).toEqual(values);
          expect(subtracted).toBe(level > 1);
          if (level > 1) {
            // An addition can only yield a parent. A missing bottom brick
            // forces subtraction independently of the order of the other steps.
            expect(given.slice(offset(rows - 1))).toContain(false);
          }
        }
      if (level > 1) expect(masks.size).toBeGreaterThan(10);
    }
  });
  test("Hints favor the selected inferable brick, and checking is explicit, correctable and locks a success", () => {
    const board = dealPyramids(1, () => 0)[0];
    let work = begin(board);
    expect(deduction(board.triples, work.known, 2)?.target).toBe(2);
    expect(deduction(board.triples, work.known, 0)?.target).toBe(1);
    work = { ...work, selected: 2 };
    expect(check(board, work)).toBe(work);
    const mistake = check(board, edit(work, "0"));
    expect(mistake.errors[2]).toBe(true);
    expect(mistake.known[2]).toBe(false);
    expect(edit(mistake, "Backspace").drafts[2]).toBe("");
    const edited = edit(mistake, "2");
    expect(edited.drafts[2]).toBe("2");
    expect(edited.known[2]).toBe(false);
    const correct = check(board, edited);
    expect(correct.errors[2]).toBe(false);
    expect(correct.known[2]).toBe(true);
    const locked = { ...correct, selected: 2 };
    expect(edit(locked, "Delete")).toBe(locked);
    expect(edit(locked, "1")).toBe(locked);
    expect(check(board, locked)).toBe(locked);
  });
  test("The last correct check completes the pyramid, including a three-digit peak", () => {
    for (const board of dealPyramids(3, () => 0.999999)) {
      let work = begin(board);
      for (
        let steps = 0;
        steps < board.values.length && work.selected >= 0;
        steps++
      ) {
        const { selected } = work;
        for (const key of String(board.values[selected]))
          work = edit(work, key);
        expect(work.known[selected]).toBe(false);
        work = check(board, work);
        expect(work.known[selected]).toBe(true);
      }
      expect(work.known.every(Boolean)).toBe(true);
      expect(work.selected).toBe(-1);
      expect(board.values[0]).toBeGreaterThan(99);
    }
  });
});
