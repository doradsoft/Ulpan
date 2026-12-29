import type { Level } from "@/core/types";

/** The sides are always those of the boy who prays, never of the screen. */
export type Side = "left" | "right";
export type Move = { kind: "step"; side: Side } | { kind: "bow"; to: Bow };
export type Bow = Side | "middle";
export type Guide = "glow" | "prints" | "none";
export type OsehRound = { front: boolean; guide: Guide };

export type OsehRun = {
  phase: "back" | "bow" | "wait" | "return" | "done";
  /** Moves done in this phase. */
  count: number;
  /** How far back each foot is, in regular steps. */
  left: number;
  right: number;
  last: Side | null;
  mistakes: number;
};

/** A tiny step of the right foot, and then left, right and left until the feet are side by side. */
export const stepsBack: [Side, number][] = [
  ["right", 0.25],
  ["left", 1],
  ["right", 2],
  ["left", 2],
];
export const bows: Bow[] = ["left", "right", "middle"];
/** Long enough to hear and read the words of the last bow. */
export const waitMillis = 2800;

export const start: OsehRun = {
  phase: "back",
  count: 0,
  left: 0,
  right: 0,
  last: null,
  mistakes: 0,
};

export function osehRounds(level: Level): OsehRound[] {
  return level < 2
    ? [
        { front: false, guide: "glow" },
        { front: false, guide: "prints" },
        { front: false, guide: "none" },
      ]
    : [
        { front: false, guide: "prints" },
        { front: false, guide: "none" },
        { front: true, guide: "none" },
      ];
}

/** Where a foot goes now, or null when it is not its turn. The Shulchan Aruch starts with the left foot at once. */
export function target(run: OsehRun, side: Side): number | null {
  if (run.phase === "back") {
    const next = stepsBack[run.count];
    if (next[0] === side) return next[1];
    return run.count === 0 ? stepsBack[1][1] : null;
  }
  if (run.phase === "return" && run.last !== side)
    return run.count === 0 ? 1 : 0;
  return null;
}

/** The next movement, which a guide lights up. */
export function nextMove(run: OsehRun): Move | null {
  if (run.phase === "back")
    return { kind: "step", side: stepsBack[run.count][0] };
  if (run.phase === "bow") return { kind: "bow", to: bows[run.count] };
  if (run.phase === "return")
    return { kind: "step", side: run.last === "right" ? "left" : "right" };
  return null;
}

const again = (run: OsehRun): OsehRun => ({
  ...start,
  mistakes: run.mistakes + 1,
});

export function step(run: OsehRun, side: Side): OsehRun {
  if (run.phase === "wait" || run.phase === "done") return run;
  const to = target(run, side);
  if (to === null) return again(run);
  const skipped = run.phase === "back" && run.count === 0 && side === "left";
  const count = run.count + (skipped ? 2 : 1);
  const moved = { ...run, count, [side]: to, last: side };
  if (run.phase === "back" && count === stepsBack.length)
    return { ...moved, phase: "bow", count: 0, last: null };
  if (run.phase === "return" && count === 3) return { ...moved, phase: "done" };
  return moved;
}

export function bow(run: OsehRun, to: Bow): OsehRun {
  if (run.phase !== "bow") return run;
  if (bows[run.count] !== to) return again(run);
  const count = run.count + 1;
  return count === bows.length
    ? { ...run, phase: "wait", count: 0 }
    : { ...run, count };
}

export const waited = (run: OsehRun): OsehRun =>
  run.phase === "wait" ? { ...run, phase: "return", count: 0 } : run;
