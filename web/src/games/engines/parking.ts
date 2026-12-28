import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export type Car = [x: number, y: number, length: 2 | 3, vertical: 0 | 1];
export type Move = [index: number, distance: number];
export interface ParkingLot {
  cars: Car[];
  moves: Move[];
}
export interface ParkingData {
  boards: ParkingLot[];
}

export const side = 6;

export function dealParking(data: ParkingData, level: Level) {
  const [min, max] = level === 3 ? [7, 11] : level === 2 ? [4, 6] : [2, 3];
  const eligible = data.boards.filter(
    ({ moves }) => moves.length >= min && moves.length <= max,
  );
  return shuffleArray(eligible)
    .slice(0, 4)
    .sort((a, b) => a.moves.length - b.moves.length);
}

export function escaped(cars: Car[]) {
  const [x, y, length, vertical] = cars[0];
  return !vertical && y === 2 && x + length === side;
}

function occupied(cars: Car[]) {
  const cells = new Uint8Array(side * side);
  for (const [x, y, length, vertical] of cars) {
    const step = vertical ? side : 1;
    for (let n = 0; n < length; n++) cells[x + y * side + n * step] = 1;
  }
  return cells;
}

// Stop at the first occupied cell in each direction, even on a long swipe.
function limits([x, y, length, vertical]: Car, cells: Uint8Array) {
  const first = x + y * side;
  const step = vertical ? side : 1;
  const start = vertical ? y : x;
  let min = 0;
  let max = 0;
  while (start + min > 0 && !cells[first + (min - 1) * step]) min--;
  while (start + length + max < side && !cells[first + (length + max) * step])
    max++;
  return { min, max };
}

export function travel(cars: Car[], index: number) {
  return limits(cars[index], occupied(cars));
}

function shifted(cars: Car[], index: number, distance: number) {
  const next = cars.slice();
  const [x, y, length, vertical] = cars[index];
  next[index] = [
    x + (vertical ? 0 : distance),
    y + (vertical ? distance : 0),
    length,
    vertical,
  ];
  return next;
}

export function slideCar(cars: Car[], index: number, distance: number) {
  const { min, max } = travel(cars, index);
  const bounded = Math.max(min, Math.min(max, distance));
  const steps = Math.sign(bounded) * Math.round(Math.abs(bounded));
  return steps ? shifted(cars, index, steps) : cars;
}

// Each car always occupies the same row or column, so one base-six digit
// per car identifies a position within this lot.
function position(cars: Car[]) {
  return cars.reduce(
    (key, [x, y, , vertical]) => key * side + (vertical ? y : x),
    0,
  );
}

// A complete straight slide is one move, regardless of distance. Search
// from the live board so a hint also works after a detour or undo.
export function shortestPath(start: Car[]): Move[] | null {
  if (escaped(start)) return [];
  const queue: { cars: Car[]; previous: number; move?: Move }[] = [
    { cars: start, previous: -1 },
  ];
  const seen = new Set([position(start)]);
  for (let head = 0; head < queue.length; head++) {
    const { cars, move } = queue[head];
    const cells = occupied(cars);
    for (let i = 0; i < cars.length; i++) {
      // Consecutive slides of one vehicle collapse to a single slide.
      if (move?.[0] === i) continue;
      const { min, max } = limits(cars[i], cells);
      for (let d = min; d <= max; d++) {
        if (d === 0) continue;
        const next = shifted(cars, i, d);
        const key = position(next);
        if (seen.has(key)) continue;
        if (escaped(next)) {
          const path: Move[] = [[i, d]];
          for (let p = head; p > 0; p = queue[p].previous)
            path.push(queue[p].move!);
          return path.reverse();
        }
        seen.add(key);
        queue.push({ cars: next, previous: head, move: [i, d] });
      }
    }
  }
  return null;
}
