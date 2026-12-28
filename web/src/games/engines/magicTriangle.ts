import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export interface Triangle {
  tray: number[];
  witness: number[];
}
export type Slots = (number | null)[];

// Positions start at the top and proceed clockwise. Include both corners
// in each sum, including the shared top corner of the final side.
export function totals(slots: Slots) {
  const span = slots.length / 3;
  return [0, span, 2 * span].map((start) => {
    let sum = 0;
    for (let i = 0; i <= span; i++)
      sum += slots[(start + i) % slots.length] ?? 0;
    return sum;
  });
}

export function balanced(board: Triangle, slots: Slots) {
  if (
    slots.length !== board.tray.length ||
    !board.tray.every((n) => slots.includes(n))
  )
    return false;
  const [right, bottom, left] = totals(slots);
  return right === bottom && bottom === left;
}

export function dealTriangles(level: Level, random = Math.random): Triangle[] {
  const base = level === 3 ? [1, 4, 9, 3, 5, 7, 2, 6, 8] : [1, 5, 3, 4, 2, 6];
  // Codes 0..17 encode (scale 1..3, shift 0..5); 0 keeps the starting set.
  const changes = shuffleArray(
    Array.from({ length: 17 }, (_, i) => i + 1),
    random,
  ).slice(0, 3);
  return [0, ...changes].map((code) => {
    const scale = 1 + Math.floor(code / 6);
    const shift = code % 6;
    const witness = base.map((n) => n * scale + shift);
    const board = { tray: shuffleArray(witness, random), witness };
    if (!balanced(board, witness)) throw new Error("Invalid magic triangle");
    return board;
  });
}

export function place(
  board: Triangle,
  slots: Slots,
  value: number,
  to: number | "tray",
): Slots {
  const from = slots.indexOf(value);
  if (!board.tray.includes(value)) return slots;
  const next = slots.slice();
  if (to === "tray") {
    if (from < 0) return slots;
    next[from] = null;
  } else {
    if (!Number.isInteger(to) || to < 0 || to >= slots.length || to === from)
      return slots;
    // A placed number swaps with the occupant. A new number from the tray
    // replaces it, making the displaced number available in the tray again.
    if (from >= 0) next[from] = slots[to];
    next[to] = value;
  }
  return next;
}

// Search the small remaining permutation, preserving all placed values.
// As soon as two sides are complete, discard unequal partial assignments.
export function completion(
  board: Triangle,
  slots: Slots,
): number[] | undefined {
  const work = slots.slice();
  const span = slots.length / 3;
  function solve(at: number): boolean {
    if (at === 2 * span + 1) {
      const [right, bottom] = totals(work);
      if (right !== bottom) return false;
    }
    if (at === work.length) return balanced(board, work);
    if (work[at] !== null) return solve(at + 1);
    for (const n of board.witness) {
      if (work.includes(n)) continue;
      work[at] = n;
      if (solve(at + 1)) return true;
      work[at] = null;
    }
    return false;
  }
  return solve(0) ? work.map((n) => n!) : undefined;
}

export function suggestion(board: Triangle, slots: Slots, selected?: number) {
  const compatible = completion(board, slots);
  const solution = compatible ?? board.witness;
  const preferred = selected === undefined ? -1 : solution.indexOf(selected);
  const target =
    preferred >= 0 && slots[preferred] !== selected
      ? preferred
      : solution.findIndex((value, i) => slots[i] !== value);
  if (target < 0) return;
  return { target, value: solution[target], compatible: !!compatible };
}
