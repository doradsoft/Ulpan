import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import {
  type CrosswordData,
  blankEditor,
  clueComplete,
  dealCrosswords,
  erase,
  hintCell,
  keys,
  layout,
  selectCell,
  selectClue,
  typeLetters,
} from "../../src/games/engines/arrowCrossword";

const data: CrosswordData = JSON.parse(
  readFileSync("public/generated/data/arrow_crossword.json", "utf8"),
);

describe("Arrow crosswords", () => {
  test("All 30 layouts have distinct clues, matching crossings, exact physical coordinates and playable keys", () => {
    expect(data.boards.length).toBe(30);
    expect(new Set(keys).size).toBe(27);
    for (const board of data.boards) {
      const { size, entries, routes, answers, members } = layout(board);
      expect(entries.length).toBe(size === 6 ? 4 : 6);
      expect(new Set(entries.map((e) => e.at)).size).toBe(entries.length);
      for (const [i, { at, down, word, clue, art }] of entries.entries()) {
        expect(answers[at]).toBe("");
        expect(clue.length).toBeGreaterThan(0);
        if (size === 6)
          expect(existsSync(`public/generated/art/${art}.webp`)).toBe(true);
        expect(routes[i].length).toBe(word.length);
        for (const [j, cell] of routes[i].entries()) {
          expect(cell >= 0 && cell < size ** 2).toBe(true);
          expect(cell % size).toBe((at % size) - (down ? 0 : j + 1));
          expect(Math.floor(cell / size)).toBe(
            Math.floor(at / size) + (down ? j + 1 : 0),
          );
          expect(answers[cell]).toBe(word[j]);
          expect(keys.includes(word[j])).toBe(true);
        }
      }
      const crossings = members.filter((group) => group.length > 1);
      expect(crossings.length).toBeGreaterThan(0);
      for (const cross of crossings) {
        expect(cross.length).toBe(2);
        expect(entries[cross[0]].down).toBe(!entries[cross[1]].down);
      }
    }
  });
  test("Each level deals three different boards from its own pool", () => {
    for (const level of [2, 3] as const) {
      const rounds = dealCrosswords(data, level);
      const size = level === 3 ? 7 : 6;
      expect(data.boards.filter((b) => b.size === size).length).toBe(15);
      expect(new Set(rounds.map((g) => JSON.stringify(g.entries))).size).toBe(
        3,
      );
      for (const grid of rounds) expect(grid.size).toBe(size);
    }
  });
  test("Letters advance past filled crossings and every answer must be correct to finish", () => {
    for (const board of data.boards) {
      const grid = layout(board);
      let state = blankEditor(grid);
      for (const [i, route] of grid.routes.entries()) {
        state = selectClue(grid, state, i);
        for (const cell of route) {
          if (state.letters[cell]) continue;
          expect(state.cell).toBe(cell);
          expect(hintCell(grid, state)).toBe(cell);
          state = typeLetters(grid, state, grid.answers[cell]);
        }
        expect(clueComplete(grid, state, i)).toBe(true);
      }
      expect(state.letters).toEqual(grid.answers);
      expect(hintCell(grid, state)).toBe(undefined);
      const cell = grid.members.findIndex((group) => group.length === 2);
      const picked = selectCell(grid, state, cell);
      const other = selectCell(grid, picked, cell);
      expect(picked.entry !== other.entry).toBe(true);
      const missing = erase(grid, other);
      expect(clueComplete(grid, missing, picked.entry)).toBe(false);
      expect(clueComplete(grid, missing, other.entry)).toBe(false);
      expect(hintCell(grid, missing)).toBe(cell);
      expect(typeLetters(grid, missing, grid.answers[cell]).letters).toEqual(
        grid.answers,
      );
    }
  });
  test("Only the correct ending consonant turns into its final form", () => {
    for (const [ch, ending] of [
      ["כ", "ך"],
      ["מ", "ם"],
      ["נ", "ן"],
      ["פ", "ף"],
      ["צ", "ץ"],
    ]) {
      const grid = layout({
        size: 5,
        entries: [
          { at: 4, down: false, word: `א${ending}`, clue: "", art: "" },
        ],
      });
      let state = blankEditor(grid);
      expect(typeLetters(grid, state, "abc")).toBe(state);
      state = typeLetters(grid, state, "א");
      expect(state.cell).toBe(2);
      const bad = typeLetters(grid, state, ch === "כ" ? "נ" : "כ");
      expect(bad.letters[2]).toBe(ch === "כ" ? "נ" : "כ");
      expect(clueComplete(grid, bad, 0)).toBe(false);
      const corrected = typeLetters(grid, bad, ch);
      expect(corrected.letters[2]).toBe(ending);
      expect(clueComplete(grid, corrected, 0)).toBe(true);
      const deleted = erase(grid, state);
      expect(deleted.cell).toBe(3);
      expect(deleted.letters[3]).toBe("");
      expect(erase(grid, state, false)).toBe(state);
    }
  });
  test("A full pasted answer can overwrite an earlier error without filling another clue", () => {
    const grid = layout(data.boards[0]);
    const initial = blankEditor(grid);
    const error = typeLetters(grid, initial, "ת");
    const pasted = typeLetters(grid, error, grid.entries[0].word);
    expect(clueComplete(grid, pasted, 0)).toBe(true);
    expect(pasted.letters.filter(Boolean).length).toBe(
      grid.entries[0].word.length,
    );
    expect(hintCell(grid, pasted) !== undefined).toBe(true);
  });
  test("A left-edge wrap, a duplicate clue and a conflicting crossing are rejected", () => {
    const sample = {
      ...data.boards[0].entries[0],
      at: 1,
      word: "לו",
      down: false,
    };
    expect(() => layout({ size: 5, entries: [sample] })).toThrow();
    const clue = { ...sample, at: 8 };
    expect(() => layout({ size: 5, entries: [clue, clue] })).toThrow();
    expect(() =>
      layout({
        size: 5,
        entries: [clue, { ...sample, at: 2, word: "אב", down: true }],
      }),
    ).toThrow();
  });
});
