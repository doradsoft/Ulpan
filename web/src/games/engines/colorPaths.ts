import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export interface ColorBoard {
  size: number;
  paths: number[][];
}
export interface ColorPathsData {
  boards: ColorBoard[];
}
export interface Drawing {
  routes: number[][];
  active: number;
}

export function dealColorPaths(data: ColorPathsData, level: Level) {
  const size = 3 + Math.max(1, level);
  return shuffleArray(data.boards.filter((b) => b.size === size))
    .slice(0, 4)
    .map((board) => ({
      board,
      colors: shuffleArray([0, 1, 2, 3, 4]).slice(0, board.paths.length),
    }));
}

export function blankDrawing(board: ColorBoard): Drawing {
  return { routes: board.paths.map(() => []), active: -1 };
}

export function endpoint(board: ColorBoard, cell: number) {
  return board.paths.findIndex((p) => p[0] === cell || p.at(-1) === cell);
}

function joined(example: number[], route: number[]) {
  return (
    route.length > 1 &&
    ((route[0] === example[0] && route.at(-1) === example.at(-1)) ||
      (route[0] === example.at(-1) && route.at(-1) === example[0]))
  );
}

function neighbor(size: number, a: number, b: number) {
  return (
    Math.abs((a % size) - (b % size)) +
      Math.abs(Math.floor(a / size) - Math.floor(b / size)) ===
    1
  );
}

// Score only from the endpoints and the partition. The interior of the
// example route is deliberately irrelevant to scoring.
export function progress(board: ColorBoard, { routes }: Drawing) {
  const used = new Set<number>();
  let connected = 0;
  let valid = routes.length === board.paths.length;
  const area = board.size * board.size;
  for (const [i, route] of routes.entries()) {
    if (board.paths[i] && joined(board.paths[i], route)) connected++;
    for (const [j, cell] of route.entries()) {
      if (
        !Number.isInteger(cell) ||
        cell < 0 ||
        cell >= area ||
        used.has(cell) ||
        (j > 0 && !neighbor(board.size, route[j - 1], cell))
      )
        valid = false;
      used.add(cell);
    }
  }
  const paired = valid && connected === board.paths.length;
  const gaps = paired
    ? Array.from({ length: area }, (_, i) => i).filter((i) => !used.has(i))
    : [];
  return { connected, gaps, solved: paired && gaps.length === 0 };
}

function replace(
  drawing: Drawing,
  i: number,
  route: number[],
  done = false,
): Drawing {
  const routes = drawing.routes.slice();
  routes[i] = route;
  return { routes, active: done ? -1 : i };
}

function step(board: ColorBoard, drawing: Drawing, to: number) {
  const { routes, active } = drawing;
  if (active < 0 || to < 0 || to >= board.size ** 2) return drawing;
  const route = routes[active];
  if (!neighbor(board.size, route.at(-1)!, to)) return drawing;
  if (to === route.at(-2)) return replace(drawing, active, route.slice(0, -1));
  const dot = endpoint(board, to);
  if ((dot >= 0 && dot !== active) || routes.some((r) => r.includes(to)))
    return drawing;
  return replace(drawing, active, [...route, to], dot === active);
}

// An explicit tap can start again from either dot or reopen a path at an
// intermediate cell. Merely dragging across another route never selects it.
export function tap(board: ColorBoard, drawing: Drawing, at: number) {
  const next = step(board, drawing, at);
  if (next !== drawing) return next;
  const dot = endpoint(board, at);
  if (dot >= 0) return replace(drawing, dot, [at]);
  const i = drawing.routes.findIndex((route) => route.includes(at));
  if (i < 0) return drawing;
  const route = drawing.routes[i];
  return replace(drawing, i, route.slice(0, route.indexOf(at) + 1));
}

// Interpolate only an unambiguous straight line and stop on the first
// obstruction. Never round a diagonal jump to an invented corner.
export function trace(board: ColorBoard, drawing: Drawing, to: number) {
  const { size } = board;
  if (drawing.active < 0 || to < 0 || to >= size * size) return drawing;
  const from = drawing.routes[drawing.active].at(-1)!;
  const horizontal = Math.floor(from / size) === Math.floor(to / size);
  if (from === to || (!horizontal && from % size !== to % size)) return drawing;
  const stride = Math.sign(to - from) * (horizontal ? 1 : size);
  let current = drawing;
  for (let at = from + stride; ; at += stride) {
    const next = step(board, current, at);
    if (next === current || at === to || next.active < 0) return next;
    current = next;
  }
}

export function hintPair(board: ColorBoard, drawing: Drawing) {
  if (drawing.active >= 0) return drawing.active;
  const open = board.paths.findIndex(
    (path, i) => !joined(path, drawing.routes[i]),
  );
  if (open >= 0) return open;
  // All pairs are connected but a shortcut may have left uncovered cells.
  return board.paths.findIndex((path, i) => {
    const route = drawing.routes[i];
    return (
      route.length !== path.length ||
      path.some(
        (at, j) => at !== (route[0] === path[0] ? route[j] : route.at(-1 - j)),
      )
    );
  });
}
