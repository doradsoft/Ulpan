import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import { Reading } from "../../src/core/reading";
import {
  type SearchBoard,
  type WordSearchData,
  buildSearch,
  dealWordSearch,
  line,
  match,
} from "../../src/games/engines/wordSearch";

const data: WordSearchData = JSON.parse(
  readFileSync("public/generated/data/word_search.json", "utf8"),
);

describe("Hebrew word search", () => {
  test("All twelve themes have distinct, illustrated, speakable words that fit each level", () => {
    expect(new Set(data.themes.map((t) => t.theme)).size).toBe(12);
    expect(data.themes.flatMap((t) => t.words).length).toBe(102);
    for (const topic of data.themes) {
      expect(new Set(topic.words.map((w) => w.word)).size).toBe(
        topic.words.length,
      );
      for (const { word, art, spelling, ipa } of topic.words) {
        expect(existsSync(`public/generated/art/${art}.webp`)).toBe(true);
        const reading = new Reading(spelling, ipa);
        expect(reading.text).toBe(word);
        expect(reading.ipa.length).toBeGreaterThan(0);
        expect(reading.sounds.length).toBe(reading.syllables.length);
      }
    }
    for (const level of [1, 2, 3] as const) {
      const boards = dealWordSearch(data, level);
      expect(boards.length).toBe(3);
      expect(new Set(boards.map((b) => b.theme)).size).toBe(3);
    }
  });

  test("Every topic produces different solvable grids, placements and words at all levels", () => {
    let seed = 157;
    const random = () => {
      seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
      return seed / 2 ** 32;
    };
    let overlaps = 0;
    for (const theme of data.themes) {
      for (const level of [1, 2, 3] as const) {
        const grids = new Set<string>();
        const positions = new Set<string>();
        const selections = new Set<string>();
        for (let trial = 0; trial < 8; trial++) {
          const board = buildSearch(theme, level, random);
          const { letters, size, words, placements } = board;
          expect(size).toBe(2 * level + 3);
          expect(letters.length).toBe(size * size);
          expect(letters.every((ch) => /^[א-ת]$/.test(ch))).toBe(true);
          expect(new Set(words.map((w) => w.word)).size).toBe(level + 2);
          expect(placements.length).toBe(words.length);
          grids.add(letters.join(""));
          positions.add(JSON.stringify(placements));
          selections.add(
            words
              .map((w) => w.word)
              .sort()
              .join(","),
          );
          const occupied = placements.flat();
          if (new Set(occupied).size < occupied.length) overlaps++;
          const diagonal = placements.some((p) => p[1] - p[0] === size - 1);
          expect(diagonal).toBe(level === 3);
          for (const [index, cells] of placements.entries()) {
            expect(cells.map((at) => letters[at]).join("")).toBe(
              words[index].word,
            );
            expect(match(board, cells[0], cells[cells.length - 1])).toEqual({
              index,
              cells,
            });
          }
        }
        expect(grids.size).toBeGreaterThan(1);
        expect(positions.size).toBeGreaterThan(1);
        expect(selections.size).toBeGreaterThan(1);
      }
    }
    expect(overlaps).toBeGreaterThan(0);
  });

  test("Only physical right-to-left, downward and TEEN down-left runs are legal", () => {
    expect(line(5, 4, 0)).toEqual([4, 3, 2, 1, 0]);
    expect(line(7, 1, 29)).toEqual([1, 8, 15, 22, 29]);
    expect(line(9, 8, 72)).toEqual([8, 16, 24, 32, 40, 48, 56, 64, 72]);
    expect(line(5, 0, 4)).toEqual([]);
    expect(line(5, 5, 4)).toEqual([]);
    expect(line(5, 4, 12)).toEqual([]);
    expect(line(7, 6, 18)).toEqual([]);
    expect(line(9, 8, 23)).toEqual([]);
    expect(line(9, 0, 20)).toEqual([]);
    expect(line(9, 81, 0)).toEqual([]);
  });

  test("Shared letters, a real alternate occurrence and an exact Hebrew final form all count", () => {
    const words = data.themes.flatMap((t) => t.words);
    const board: SearchBoard = {
      size: 5,
      theme: "פירות",
      words: ["תמרים", "תפוח"].map(
        (word) => words.find((w) => w.word === word)!,
      ),
      letters: [..."םירמתאאאאפאאאאואאאאחאחופת"],
      placements: [
        [4, 3, 2, 1, 0],
        [4, 9, 14, 19],
      ],
    };
    expect(match(board, 4, 0)).toEqual({ index: 0, cells: [4, 3, 2, 1, 0] });
    expect(match(board, 4, 19)).toEqual({ index: 1, cells: [4, 9, 14, 19] });
    expect(match(board, 24, 21)).toEqual({ index: 1, cells: [24, 23, 22, 21] });
    expect(match(board, 21, 24)).toBe(undefined);
    board.letters[0] = "מ";
    expect(match(board, 4, 0)).toBe(undefined);
  });
});
