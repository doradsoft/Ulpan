import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export interface Clue {
  at: number;
  down: boolean;
  word: string;
  clue: string;
  art: string;
}
export interface Crossword {
  size: number;
  entries: Clue[];
}
export interface CrosswordData {
  boards: Crossword[];
}
export interface Layout extends Crossword {
  routes: number[][];
  answers: string[];
  members: number[][];
}
export interface Editor {
  entry: number;
  cell: number;
  letters: string[];
}

export const keys = "אבגדהוזחטיכלמנסעפצקרשתךםןףץ";
const finals: Record<string, string> = {
  כ: "ך",
  מ: "ם",
  נ: "ן",
  פ: "ף",
  צ: "ץ",
};

export function layout(board: Crossword): Layout {
  const { entries, size } = board;
  const answers = Array<string>(size ** 2).fill("");
  const members = answers.map(() => [] as number[]);
  const clues = new Set(entries.map((e) => e.at));
  if (clues.size !== entries.length) throw new Error("Duplicate clue");
  const routes = entries.map(({ word, down, at }, index) =>
    Array.from(word, (ch, i) => {
      const x = (at % size) - (down ? 0 : i + 1);
      const y = Math.floor(at / size) + (down ? i + 1 : 0);
      const cell = y * size + x;
      if (
        x < 0 ||
        y >= size ||
        at < 0 ||
        at >= size * size ||
        clues.has(cell) ||
        (answers[cell] && answers[cell] !== ch)
      )
        throw new Error("Invalid crossword layout");
      answers[cell] = ch;
      members[cell].push(index);
      return cell;
    }),
  );
  return { ...board, answers, members, routes };
}

export function dealCrosswords(data: CrosswordData, level: Level) {
  const size = level === 3 ? 7 : 6;
  return shuffleArray(data.boards.filter((b) => b.size === size))
    .slice(0, 3)
    .map(layout);
}

export function blankEditor(grid: Layout): Editor {
  return {
    entry: 0,
    cell: grid.routes[0][0],
    letters: grid.answers.map(() => ""),
  };
}

export function clueComplete(grid: Layout, state: Editor, entry: number) {
  return grid.routes[entry].every(
    (at) => grid.answers[at] === state.letters[at],
  );
}

export function selectClue(grid: Layout, state: Editor, entry: number): Editor {
  const route = grid.routes[entry];
  const cell =
    route.find((at) => state.letters[at] !== grid.answers[at]) ?? route[0];
  return { ...state, entry, cell };
}

export function selectCell(grid: Layout, state: Editor, cell: number): Editor {
  const choices = grid.members[cell];
  if (!choices?.length) return state;
  const previous = choices.indexOf(state.entry);
  const entry =
    previous < 0
      ? choices[0]
      : cell === state.cell
        ? choices[(previous + 1) % choices.length]
        : state.entry;
  return { ...state, entry, cell };
}

export function hintCell(grid: Layout, state: Editor) {
  if (state.letters[state.cell] !== grid.answers[state.cell]) return state.cell;
  for (let n = 0; n < grid.entries.length; n++) {
    const route = grid.routes[(state.entry + n) % grid.entries.length];
    const missing = route.find((at) => grid.answers[at] !== state.letters[at]);
    if (missing !== undefined) return missing;
  }
}

export function typeLetters(grid: Layout, state: Editor, text: string): Editor {
  const input = Array.from(text).filter((ch) => keys.includes(ch));
  if (!input.length) return state;
  const route = grid.routes[state.entry];
  // Pasting a complete answer also replaces any crossing already on screen.
  const offset = input.length === route.length ? 0 : route.indexOf(state.cell);
  const letters = state.letters.slice();
  let cell = state.cell;
  for (const [i, ch] of input.entries()) {
    if (offset + i >= route.length) break;
    cell = route[offset + i];
    const expected = grid.answers[cell];
    letters[cell] = finals[ch] === expected ? expected : ch;
  }
  if (letters[cell] === grid.answers[cell]) {
    const i = route.indexOf(cell);
    const pending = route
      .slice(i + 1)
      .concat(route.slice(0, i))
      .find((at) => letters[at] !== grid.answers[at]);
    if (pending !== undefined) cell = pending;
  }
  return { ...state, letters, cell };
}

export function erase(grid: Layout, state: Editor, backwards = true): Editor {
  const route = grid.routes[state.entry];
  const pos = route.indexOf(state.cell);
  const cell =
    backwards && !state.letters[state.cell] && pos > 0
      ? route[pos - 1]
      : state.cell;
  if (!state.letters[cell]) return state;
  const letters = state.letters.slice();
  letters[cell] = "";
  return { ...state, letters, cell };
}
