import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

type Triple = [top: number, left: number, right: number];
export interface Pyramid {
  rows: number;
  values: number[];
  triples: Triple[];
  given: boolean[];
}
export interface Fact {
  target: number;
  a: number;
  b: number;
  op: "+" | "−";
}

export function offset(row: number) {
  return (row * (row + 1)) / 2;
}

// Choose a step using only the revealed numbers. A parent needs its two
// children, a child needs its parent and the other child.
export function deduction(
  triples: Triple[],
  known: boolean[],
  preferred?: number,
) {
  let first: Fact | undefined;
  for (const [top, left, right] of triples) {
    if (Number(known[top]) + Number(known[left]) + Number(known[right]) !== 2)
      continue;
    const fact: Fact = known[top]
      ? {
          target: known[left] ? right : left,
          a: top,
          b: known[left] ? left : right,
          op: "−",
        }
      : { target: top, a: left, b: right, op: "+" };
    if (preferred === undefined || fact.target === preferred) return fact;
    first ??= fact;
  }
  return first;
}

function recoverable(triples: Triple[], given: boolean[]) {
  const known = given.slice();
  for (
    let step = deduction(triples, known);
    step;
    step = deduction(triples, known)
  ) {
    known[step.target] = true;
  }
  return known.every(Boolean);
}

function mask(rows: number, triples: Triple[], random: () => number) {
  const base = offset(rows - 1);
  const cells = Array.from({ length: offset(rows) }, (_, i) => i);
  if (rows === 3) return cells.map((i) => i >= base);
  // Remove one base brick first, so no addition-only solution is possible.
  // A second omission strictly between the peak and bottom ensures both
  // kinds of locations are in play regardless of the remaining shuffle.
  const bottom = base + Math.floor(random() * rows);
  const middle = 1 + Math.floor(random() * (offset(rows - 2) - 1));
  const given = cells.map((i) => i !== bottom && i !== middle);
  for (const i of shuffleArray(cells, random)) {
    if (!given[i]) continue;
    given[i] = false;
    if (!recoverable(triples, given)) given[i] = true;
  }
  return given;
}

export function dealPyramids(level: Level, random = Math.random): Pyramid[] {
  const rows = level === 3 ? 5 : level === 2 ? 4 : 3;
  const max = rows === 5 ? 15 : rows === 4 ? 9 : 4;
  const base = offset(rows - 1);
  const triples: Triple[] = [];
  for (let row = rows - 2; row >= 0; row--)
    for (let x = 0; x <= row; x++) {
      const left = offset(row + 1) + x;
      triples.push([offset(row) + x, left, left + 1]);
    }
  // Sample four distinct bases without allocating a list of all 15^5 possibilities.
  const used = new Set<number>();
  return Array.from({ length: 4 }, () => {
    let code = Math.floor(random() * (max ** rows - used.size));
    for (const taken of [...used].sort((a, b) => a - b))
      if (code >= taken) code++;
    used.add(code);
    const values = Array<number>(offset(rows));
    for (let x = 0; x < rows; x++) {
      values[base + x] = 1 + (code % max);
      code = Math.floor(code / max);
    }
    for (const [top, left, right] of triples)
      values[top] = values[left] + values[right];
    return { rows, triples, values, given: mask(rows, triples, random) };
  });
}

export interface Work {
  known: boolean[];
  selected: number;
  drafts: string[];
  errors: boolean[];
}

export function begin(board: Pyramid): Work {
  return {
    known: board.given,
    selected: deduction(board.triples, board.given)!.target,
    drafts: board.values.map(() => ""),
    errors: board.values.map(() => false),
  };
}

export function edit(work: Work, key: string): Work {
  const { selected } = work;
  if (work.known[selected] || selected < 0) return work;
  const old = work.drafts[selected];
  let value: string;
  if (key === "Backspace") value = old.slice(0, -1);
  else if (key === "Delete") value = "";
  else if (/^[0-9]$/.test(key)) {
    const prefix = work.errors[selected] || old === "0" ? "" : old;
    if (prefix.length >= 3) return work;
    value = prefix + key;
  } else return work;
  const drafts = work.drafts.slice();
  drafts[selected] = value;
  const errors = work.errors.slice();
  errors[selected] = false;
  return { ...work, drafts, errors };
}

export function check(board: Pyramid, work: Work): Work {
  const { selected } = work;
  if (work.known[selected] || !work.drafts[selected]) return work;
  if (Number(work.drafts[selected]) !== board.values[selected]) {
    const errors = work.errors.slice();
    errors[selected] = true;
    return { ...work, errors };
  }
  const known = work.known.slice();
  known[selected] = true;
  return {
    ...work,
    known,
    selected: deduction(board.triples, known)?.target ?? -1,
  };
}
