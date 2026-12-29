import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { Equipment } from "./services";

export interface Position {
  boxes: number[];
  player: number;
}

export interface Board extends Position {
  rows: string[];
  targets: number[];
  path: string;
}

export interface Excerpt {
  source: string;
  words: string[];
  holes: number[];
}

export interface WarehouseData {
  boards: Board[];
  verses: Excerpt[];
}

export const steps = {
  R: { dx: 1, dy: 0, key: "ArrowRight", label: "ימינה" },
  D: { dx: 0, dy: 1, key: "ArrowDown", label: "למטה" },
  L: { dx: -1, dy: 0, key: "ArrowLeft", label: "שמאלה" },
  U: { dx: 0, dy: -1, key: "ArrowUp", label: "למעלה" },
};
export type Step = keyof typeof steps;
export const directions = Object.keys(steps) as Step[];

export function wordSlots(verse: Excerpt, count: number) {
  const holes = verse.holes.slice(0, count).sort((a, b) => a - b);
  return { holes, words: holes.map((i) => verse.words[i]) };
}

export function dealWarehouse(
  data: WarehouseData,
  level: Level,
  equipment?: Equipment[],
) {
  const verses = shuffleArray(data.verses);
  // The witness pushes box i to target i. Vary the labels together, never
  // permute the destinations separately from their corresponding crates.
  const stock =
    equipment &&
    shuffleArray([
      ...new Map(equipment.map((item) => [item.shelf, item])).values(),
    ]);
  if (stock && stock.length < level)
    throw new Error("Not enough distinct shelves");
  return shuffleArray(
    data.boards.filter((b) => b.boxes.length === Math.max(level, 1)),
  )
    .slice(0, 4)
    .sort((a, b) => a.path.length - b.path.length)
    .map((board, i) => ({
      board,
      cargo:
        stock && board.boxes.map((_, box) => stock[(i + box) % stock.length]),
      verse: verses[i],
      ...wordSlots(verses[i], board.boxes.length),
    }));
}

export type Round = ReturnType<typeof dealWarehouse>[number];

export function adjacent(from: number, to: number, width: number) {
  const dx = (to % width) - (from % width);
  const dy = Math.floor(to / width) - Math.floor(from / width);
  return directions.find((d) => steps[d].dx === dx && steps[d].dy === dy);
}

export function swipe(
  dx: number,
  dy: number,
  threshold: number,
): Step | undefined {
  if (Math.max(Math.abs(dx), Math.abs(dy)) < threshold) return;
  if (Math.abs(dx) > Math.abs(dy) * 1.2) return dx > 0 ? "R" : "L";
  if (Math.abs(dy) > Math.abs(dx) * 1.2) return dy > 0 ? "D" : "U";
}

function floor(rows: string[], at: number, d: Step) {
  const width = rows[0].length;
  const x = (at % width) + steps[d].dx;
  const y = Math.floor(at / width) + steps[d].dy;
  return rows[y]?.[x] === "." ? y * width + x : -1;
}

// Invalid steps are identity operations, so they never consume undo history.
export function walk(board: Board, state: Position, d: Step): Position {
  const player = floor(board.rows, state.player, d);
  if (player < 0) return state;
  const i = state.boxes.indexOf(player);
  if (i < 0) return { player, boxes: state.boxes };
  const beyond = floor(board.rows, player, d);
  if (beyond < 0 || state.boxes.includes(beyond)) return state;
  const boxes = state.boxes.slice();
  boxes[i] = beyond;
  return { player, boxes };
}

export function delivered(board: Board, state: Position, labels?: string[]) {
  return board.targets.every((at, i) => {
    const box = state.boxes.indexOf(at);
    return box >= 0 && (!labels || labels[i] === labels[box]);
  });
}

// Work backwards from a target on an empty floor. A push requires room
// for both the crate and the player behind it. This rules out dead corners
// and entire inaccessible rows before searching combinations of boxes.
function potentialOrigins(board: Board, target: number) {
  const cells = new Set([target]);
  for (const at of cells) {
    for (const d of directions) {
      const prior = floor(board.rows, at, d);
      if (prior >= 0 && floor(board.rows, prior, d) >= 0) cells.add(prior);
    }
  }
  return cells;
}

// Breadth-first search on the current layout. Keep box order in the state
// key because two boxes at the same positions can carry different labels.
export function warehouseHint(
  board: Board,
  state: Position,
  labels?: string[],
): Step | "undo" | undefined {
  if (delivered(board, state, labels)) return;
  const origins = board.targets.map((t) => potentialOrigins(board, t));
  const viable = (p: Position) =>
    p.boxes.every((at, i) =>
      origins.some(
        (cells, j) => (!labels || labels[i] === labels[j]) && cells.has(at),
      ),
    );
  if (!viable(state)) return "undo";
  const area = board.rows.length * board.rows[0].length;
  const key = (p: Position) =>
    p.boxes.reduce((id, at) => id * area + at, p.player);
  const seen = new Set([key(state)]);
  const queue: { position: Position; first?: Step }[] = [{ position: state }];
  for (let head = 0; head < queue.length; head++) {
    const { position, first } = queue[head];
    for (const d of directions) {
      const next = walk(board, position, d);
      if (next === position) continue;
      const k = key(next);
      if (seen.has(k)) continue;
      if (next.boxes !== position.boxes) {
        if (delivered(board, next, labels)) return first ?? d;
        if (!viable(next)) continue;
      }
      seen.add(k);
      queue.push({ position: next, first: first ?? d });
    }
  }
  return "undo";
}
