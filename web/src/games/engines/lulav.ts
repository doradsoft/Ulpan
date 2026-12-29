import type { Level } from "@/core/types";

/** The ways of the lulav. The boy always faces east. */
export type Way = "east" | "south" | "west" | "north" | "up" | "down";
export type Custom = "ashkenaz" | "sepharad";
/** What helps: the next way glows, the whole order is written, or nothing. */
export type Guide = "glow" | "order" | "none";
export type LulavRound = { custom: Custom; guide: Guide; hallel: boolean };

/** Clockwise from the top of the screen, which is also the order of the number keys. */
export const ways: Way[] = ["up", "east", "south", "down", "west", "north"];

/** The Shulchan Aruch goes around to the right, and the Ari starts from the south. */
export const orders: Record<Custom, Way[]> = {
  ashkenaz: ["east", "south", "west", "north", "up", "down"],
  sepharad: ["south", "north", "east", "up", "down", "west"],
};
/** The verse has a word for every way, and nothing is waved at the Name, which follows the first word. */
export const hallelWords = ["הודו", "כי", "טוב", "כי", "לעולם", "חסדו"];
export const NAME = "לה׳";
export const waves = 3;
export const nameMillis = 1200;

export type LulavRun = {
  /** Ways that are complete. */
  step: number;
  /** Waves done in the present way. */
  waved: number;
  /** The Name is said now, and the hands rest. */
  resting: boolean;
  mistakes: number;
  /** Mistakes since the last right wave. */
  misses: number;
};
export const start: LulavRun = {
  step: 0,
  waved: 0,
  resting: false,
  mistakes: 0,
  misses: 0,
};

/** The two customs always come in pairs, and either may be first. */
export function lulavRounds(
  level: Level,
  random: () => number = Math.random,
): LulavRound[] {
  const customs: Custom[] =
    random() < 0.5 ? ["ashkenaz", "sepharad"] : ["sepharad", "ashkenaz"];
  const guides: Guide[] =
    level < 2 ? ["glow"] : level === 2 ? ["order", "none"] : ["none"];
  return guides.flatMap((guide) =>
    customs.map((custom) => ({ custom, guide, hallel: level === 3 })),
  );
}

export const finished = (run: LulavRun) => run.step === ways.length;
export const wanted = (run: LulavRun, round: LulavRound): Way | null =>
  run.resting || finished(run) ? null : orders[round.custom][run.step];

/** One wave out and back. A mistake keeps whatever was done. */
export function wave(run: LulavRun, round: LulavRound, way: Way): LulavRun {
  const next = wanted(run, round);
  if (!next) return run;
  if (next !== way)
    return { ...run, mistakes: run.mistakes + 1, misses: run.misses + 1 };
  if (run.waved + 1 < waves) return { ...run, waved: run.waved + 1, misses: 0 };
  return {
    ...run,
    step: run.step + 1,
    waved: 0,
    misses: 0,
    resting: round.hallel && run.step === 0,
  };
}

/** The ways on the screen, 60 degrees apart. */
export const directions: Record<Way, [number, number]> = {
  up: [0, -1],
  east: [0.866, -0.5],
  south: [0.866, 0.5],
  down: [0, 1],
  west: [-0.866, 0.5],
  north: [-0.866, -0.5],
};
export function nearest(x: number, y: number): Way {
  const along = (way: Way) => directions[way][0] * x + directions[way][1] * y;
  return ways.reduce((best, way) => (along(way) > along(best) ? way : best));
}

/** How far the hands go before a wave counts, and how close they return. The stage is 900 wide. */
export const OUT = 90;
export const BACK = 45;

/** One touch, which may hold many waves. */
export type Swing = { out: Way | null; idle: boolean; last: Way | null };
export const still: Swing = { out: null, idle: false, last: null };

/**
 * Follows the hands and tells which way was waved, at the return. A wrong way is told at once.
 * Swinging a little past the chest after a wave is not a wave to the other side.
 */
export function swing(
  now: Swing,
  x: number,
  y: number,
  next: Way | null,
): [Swing, Way | null] {
  const far = Math.hypot(x, y);
  if (now.out) {
    if (far > BACK) return [now, null];
    if (now.idle) return [{ ...now, out: null, idle: false }, null];
    return [{ out: null, idle: false, last: now.out }, now.out];
  }
  if (far < OUT) return [now, null];
  const out = nearest(x, y);
  if (out === next) return [{ ...now, out, idle: false }, null];
  const past =
    now.last !== null &&
    directions[out][0] === -directions[now.last][0] &&
    directions[out][1] === -directions[now.last][1];
  return [{ ...now, out, idle: true }, past || !next ? null : out];
}
