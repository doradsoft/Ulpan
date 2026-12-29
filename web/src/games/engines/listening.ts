import type { Level } from "@/core/types";

export type Spoken = [text: string, ipa: string];
/** Where the player is: 0 in the sea or quiet, 1 on dry land or making noise. */
export type Place = 0 | 1;

export interface Call {
  spoken: Spoken;
  /** The place that this call asks for. */
  target: Place;
  /** How long a call that asks for no move still tempts the player. */
  hold: number;
  /** The syllable from which a move already counts as an answer. */
  key: number;
  art?: string;
  /** The caller jumps to the wrong side. */
  trick?: boolean;
  /** The time from a move to the next call. */
  rest?: number;
  /** Only sounds like a side, so the player stays. */
  decoy?: boolean;
}

/** All times are in milliseconds. A window of 0 waits for the player and repeats a missed call. */
export interface Pace {
  window: number;
  /** The least time of the noise, which then has to stop. 0 when the player stays in place. */
  noise: number;
  hush: number;
}

/** Everything but the window and the number of calls is by stage. */
interface SeaPace {
  window: number;
  calls: number;
  rests: number[][];
  things: number[];
  tricks: number[];
  decoys: number[];
  starts: number[];
  nots: number[];
}

interface Verse {
  source: string;
  levels: Level[];
  trap?: boolean;
  phrases: [string, string, 0 | 1 | 2][];
}

export interface ListeningData {
  sea: {
    sides: [Spoken, Spoken];
    things: { word: Spoken; art: string; side: Place }[];
    /** Words that sound like each side. */
    decoys: [Spoken[], Spoken[]];
    /** False starts before each side. */
    starts: [Spoken[], Spoken[]];
    /** Each side as "not" the other one. */
    nots: [Spoken, Spoken];
    paces: SeaPace[];
  };
  haman: {
    paces: { window: number; hold: number; noise: number; hush: number }[];
    bait: number;
    names: { word: Spoken; art: string; haman?: boolean }[];
    verses: Verse[];
  };
}

export interface ListeningRound {
  calls: Call[];
  pace: Pace;
  start: Place;
  source?: string;
}

export const QUIET = 400;
const syllables = (text: string) => text.split(/[| ]/).length;

function shuffled<T>(items: readonly T[], random: () => number): T[] {
  const result = [...items];
  for (let i = result.length - 1; i > 0; i--) {
    const j = Math.floor(random() * (i + 1));
    [result[i], result[j]] = [result[j], result[i]];
  }
  return result;
}

/** Sides for one run. Staying is as much an answer as jumping, but never three times in a row. */
export function dealSides(
  count: number,
  level: Level,
  random: () => number,
  least = 2,
) {
  if (level === 0)
    return Array.from({ length: count }, (_, i) => (i % 2) as Place);
  for (;;) {
    const sides = Array.from(
      { length: count },
      () => (random() < 0.5 ? 0 : 1) as Place,
    );
    const stays = sides.map((side, i) => side === (i ? sides[i - 1] : 1));
    const total = stays.filter(Boolean).length;
    if (
      total >= least &&
      count - total >= 3 &&
      !stays.some((stay, i) => stay && stays[i + 1] && stays[i + 2])
    )
      return sides;
  }
}

/** Stage 0 to 2 of ים יבשה. The player starts every run on dry land. */
export function dealSea(
  data: ListeningData["sea"],
  level: Level,
  stage: number,
  random = Math.random,
): ListeningRound {
  const pace = data.paces[level];
  const least = Math.max(2, pace.decoys[stage] + 1);
  const sides = dealSides(pace.calls, level, random, least);
  const places = sides.map((_, i) => i);
  // A decoy sounds like the other side, where the player must not go.
  const stays = places.filter((i) => sides[i] === (i ? sides[i - 1] : 1));
  const decoys = new Set(shuffled(stays, random).slice(0, pace.decoys[stage]));
  const free = shuffled(
    places.filter((i) => !decoys.has(i)),
    random,
  );
  const starts = new Set(free.splice(0, pace.starts[stage]));
  const nots = new Set(free.splice(0, pace.nots[stage]));
  const things = new Set(free.splice(0, pace.things[stage]));
  const tricks = new Set(shuffled(places, random).slice(0, pace.tricks[stage]));
  const pools = [0, 1].map((side) =>
    shuffled(
      data.things.filter((thing) => thing.side === side),
      random,
    ),
  );
  const sounds = data.decoys.map((words) => shuffled(words, random));
  const one = <T>(items: T[]) => items[Math.floor(random() * items.length)];
  return {
    start: 1,
    pace: { window: pace.window, noise: 0, hush: 0 },
    calls: sides.map((target, i) => {
      const thing = things.has(i) ? pools[target].pop() : undefined;
      let spoken = thing?.word ?? data.sides[target];
      if (decoys.has(i)) spoken = sounds[1 - target].pop() ?? spoken;
      else if (starts.has(i)) spoken = one(data.starts[target]);
      else if (nots.has(i)) spoken = data.nots[target];
      const last = spoken[0].lastIndexOf(" ");
      return {
        spoken,
        art: thing?.art,
        target,
        hold: pace.window,
        // A move counts only once the caller really names the side.
        key: last < 0 ? 0 : syllables(spoken[0].slice(0, last)),
        trick: tricks.has(i),
        rest: one(pace.rests[stage]),
        decoy: decoys.has(i),
      };
    }),
  };
}

/** Names for toddlers, and whole verses from קטנים. */
export function dealHaman(
  data: ListeningData["haman"],
  level: Level,
  random = Math.random,
): ListeningRound[] {
  const { window, hold, noise, hush } = data.paces[level];
  const pace = { window, noise, hush };
  const phrase = (spoken: Spoken, kind: 0 | 1 | 2, art?: string): Call => ({
    spoken,
    target: kind === 1 ? 1 : 0,
    hold: kind === 2 ? data.bait : hold,
    key: kind === 1 ? syllables(spoken[0]) - 2 : syllables(spoken[0]),
    art,
  });
  if (level === 0) {
    const haman = data.names.filter((name) => name.haman)[0];
    return [1, 2, 2].map((count) => {
      const calls = shuffled(
        data.names.filter((name) => !name.haman),
        random,
      ).map((name) => phrase(name.word, 0, name.art));
      const spots = shuffled([1, 2, 3], random)
        .slice(0, count)
        .sort((a, b) => b - a);
      for (const spot of spots)
        calls.splice(spot, 0, phrase(haman.word, 1, haman.art));
      return { calls, pace, start: 0 as const };
    });
  }
  const pool = shuffled(
    data.verses.filter((verse) => verse.levels.includes(level)),
    random,
  );
  const verses = pool
    .filter((verse) => !verse.trap)
    .slice(0, level === 3 ? 2 : 3);
  // One verse sounds like המן and never names him.
  const trap = pool.find((verse) => verse.trap);
  if (trap) verses.splice(random() < 0.5 ? 1 : 2, 0, trap);
  return verses.map(({ source, phrases }) => ({
    source,
    pace,
    start: 0,
    calls: phrases.map(([text, ipa, kind]) => phrase([text, ipa], kind)),
  }));
}

export type Phase =
  | "ready"
  | "listen"
  | "open"
  | "react"
  | "noise"
  | "hush"
  | "rest"
  | "missed"
  | "done";

/**
 * One run of calls. Each call names the place where the player has to be, and
 * the first mistake sends the run back to its beginning. Shared by both games.
 */
export class CallRun {
  phase: Phase = "ready";
  index = 0;
  place: Place;
  /** Changes whenever a call has to be heard again. */
  attempt = 0;
  private left = 0;
  private quiet = 0;
  private before: Place;
  private moved = false;

  constructor(public round: ListeningRound) {
    this.place = this.before = round.start;
  }

  get call() {
    return this.round.calls[this.index];
  }
  get patient() {
    return this.round.pace.window === 0;
  }
  get timed() {
    return ["react", "noise", "hush", "rest"].includes(this.phase);
  }

  start(round = this.round) {
    this.round = round;
    this.index = 0;
    this.place = round.pace.noise ? this.place : round.start;
    this.listen();
  }

  private listen() {
    this.phase = "listen";
    this.moved = false;
    this.before = this.round.pace.noise ? 0 : this.place;
    this.attempt++;
  }

  /** A call that was cut in the middle is heard again from its start. */
  rewind() {
    if (this.phase !== "listen" && this.phase !== "open") return;
    this.phase = "listen";
    this.moved = false;
    if (!this.round.pace.noise) this.place = this.before;
  }

  /** The word that asks for a move began. */
  open() {
    if (this.phase === "listen" && this.call.target !== this.before)
      this.phase = "open";
  }

  /** The whole call was heard. */
  spoken() {
    if (this.phase !== "listen" && this.phase !== "open") return;
    if (this.moved) return this.pass();
    this.phase = "react";
    this.left =
      this.call.target === this.before
        ? this.call.hold
        : this.round.pace.window;
  }

  move(to: Place) {
    if (to === this.place) return;
    this.place = to;
    if (this.phase === "listen") this.miss();
    else if (this.phase === "open" || this.phase === "react") {
      if (to === this.call.target && to !== this.before) {
        this.moved = true;
        if (this.phase === "react") this.pass();
      } else if (!this.round.pace.noise || to === 1) this.miss();
    } else if (this.phase === "rest") this.miss();
  }

  private miss() {
    this.phase = "missed";
  }

  /** After a mistake. Toddlers hear the same call again, and everyone else goes back to the start. */
  retry(round?: ListeningRound) {
    if (this.phase !== "missed") return;
    if (!this.patient) return this.start(round);
    if (!this.round.pace.noise) this.place = this.before;
    this.listen();
  }

  private pass() {
    const { noise } = this.round.pace;
    this.phase = noise ? "noise" : "rest";
    this.left = noise || (this.call.rest ?? 0);
  }

  private next() {
    if (this.index + 1 === this.round.calls.length) {
      this.phase = "done";
      return;
    }
    this.index++;
    this.listen();
  }

  tick(ms: number) {
    if (!this.timed) return;
    this.left -= ms;
    const { hush } = this.round.pace;
    if (this.phase === "hush") {
      this.quiet = this.place ? 0 : this.quiet + ms;
      if (this.quiet >= QUIET) this.next();
      else if (hush && this.left <= 0 && this.place) this.miss();
    } else if (this.left > 0) return;
    else if (this.phase === "noise") {
      this.phase = "hush";
      this.left = hush;
      this.quiet = 0;
    } else if (this.phase === "rest") this.next();
    else if (this.call.target === this.before) this.next();
    else if (!this.patient) this.miss();
  }
}

/** Turns shakes, swings and taps into noise that lasts as long as they do. */
export class Rattle {
  private last = Number.NEGATIVE_INFINITY;
  private until = Number.NEGATIVE_INFINITY;
  private ways = new Map<string, { from: number; way: number }>();

  /** One change of direction. A single one may be an accident. */
  pulse(now: number) {
    if (now - this.last < 450) this.until = now + 420;
    this.last = now;
  }

  /** A tap or a key. */
  burst(now: number) {
    this.until = Math.max(this.until, now + 800);
  }

  /** Follows a pointer along one axis, and counts every turn of at least `least` pixels. */
  follow(axis: string, at: number, least: number, now: number) {
    const seen = this.ways.get(axis);
    if (!seen) {
      this.ways.set(axis, { from: at, way: 0 });
      return;
    }
    const step = at - seen.from;
    if (seen.way * step > 0) seen.from = at;
    else if (Math.abs(step) >= least) {
      if (seen.way) this.pulse(now);
      this.ways.set(axis, { from: at, way: Math.sign(step) });
    }
  }

  lift() {
    this.ways.clear();
  }

  on(now: number) {
    return now < this.until;
  }
}
