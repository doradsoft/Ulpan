import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export interface SearchWord {
  word: string;
  art: string;
  spelling: string;
  ipa: string;
}
export interface Theme {
  theme: string;
  words: SearchWord[];
}
export interface WordSearchData {
  themes: Theme[];
}
export interface SearchBoard extends Theme {
  size: number;
  letters: string[];
  placements: number[][];
}
export interface Mark {
  index: number;
  cells: number[];
}

const letters = "אבגדהוזחטיכךלמםנןסעפףצץקרשת";

// Physical positions start in the upper left regardless of the page direction.
export function line(size: number, from: number, to: number): number[] {
  if (from < 0 || to < 0 || from >= size * size || to >= size * size) return [];
  const left = (from % size) - (to % size);
  const down = Math.floor(to / size) - Math.floor(from / size);
  if (left < 0 || down < 0 || (left && down && (size !== 9 || left !== down)))
    return [];
  const stride = (down ? size : 0) - (left ? 1 : 0);
  return Array.from(
    { length: Math.max(left, down) + 1 },
    (_, i) => from + i * stride,
  );
}

function runs(size: number, length: number, stride: number) {
  const result: number[][] = [];
  for (let start = 0; start < size ** 2; start++) {
    const cells = line(size, start, start + (length - 1) * stride);
    if (cells.length === length) result.push(cells);
  }
  return result;
}

export function buildSearch(
  theme: Theme,
  level: Level,
  random = Math.random,
): SearchBoard {
  const size = Math.max(1, level) * 2 + 3;
  const count = Math.max(1, level) + 2;
  const fitting = theme.words.filter((item) => item.word.length <= size);
  const words = shuffleArray(fitting, random).slice(0, count);
  const strides = shuffleArray([-1, size], random);
  if (size === 9) strides.unshift(size - 1);
  // Try different directions first, including a down-left run on the 9×9
  // board. Backtrack when an early choice leaves no room for a later word.
  const candidates = words.map(({ word }, i) => {
    const first = strides[i % strides.length];
    return [first, ...strides.filter((d) => d !== first)].flatMap((stride) =>
      shuffleArray(runs(size, word.length, stride), random),
    );
  });
  const placements: number[][] = [];
  function place(i: number, grid: string[]): string[] | undefined {
    if (i === words.length) return grid;
    const { word } = words[i];
    for (const cells of candidates[i]) {
      if (
        !cells.some((at) => !grid[at]) ||
        cells.some((at, j) => grid[at] && grid[at] !== word[j])
      )
        continue;
      const next = grid.slice();
      for (const [j, at] of cells.entries()) next[at] = word[j];
      placements[i] = cells;
      const filled = place(i + 1, next);
      if (filled) return filled;
    }
  }
  const grid = place(0, Array<string>(size ** 2).fill(""));
  if (!grid) throw new Error("Cannot fit the selected words");
  // Avoid teaching children that a particular list position is the diagonal.
  const order = shuffleArray(
    words.map((_, i) => i),
    random,
  );
  return {
    theme: theme.theme,
    words: order.map((i) => words[i]),
    size,
    placements: order.map((i) => placements[i]),
    letters: grid.map(
      (ch) => ch || letters[Math.floor(random() * letters.length)],
    ),
  };
}

export function dealWordSearch(data: WordSearchData, level: Level) {
  return shuffleArray(data.themes)
    .slice(0, 3)
    .map((theme) => buildSearch(theme, level));
}

// Score the letters the child actually marked, including a second occurrence
// made by the random filler. Never substitute the authored placement.
export function match(
  board: SearchBoard,
  from: number,
  to: number,
): Mark | undefined {
  const cells = line(board.size, from, to);
  if (cells.length < 2) return;
  const text = cells.map((at) => board.letters[at]).join("");
  const index = board.words.findIndex((w) => w.word === text);
  if (index >= 0) return { index, cells };
}
