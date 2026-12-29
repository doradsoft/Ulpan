import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

/** Three groans or nine sobs, each group as long as the תקיעה of its set. שולחן ערוך אורח חיים תק״צ, ג. */
export const blasts = {
  tekiah: { name: "תקיעה", count: 1, units: 9 },
  shevarim: { name: "שברים", count: 3, units: 3 },
  teruah: { name: "תרועה", count: 9, units: 1 },
} as const;
export type Blast = keyof typeof blasts;

const sets = {
  "תשר״ת": ["tekiah", "shevarim", "teruah", "tekiah"],
  "תש״ת": ["tekiah", "shevarim", "tekiah"],
  "תר״ת": ["tekiah", "teruah", "tekiah"],
  תקיעה: ["tekiah"],
  שברים: ["shevarim"],
  תרועה: ["teruah"],
} satisfies Record<string, Blast[]>;
export type SetName = keyof typeof sets;

/** guided shows where every sound goes, memory only names the set and echo plays it first. */
export type ShofarRound = {
  name: SetName;
  mode: "guided" | "memory" | "echo";
};

export function shofarQuestion({ name, mode }: ShofarRound) {
  return mode === "echo" ? "הקשיבו ותקעו" : `תקעו ${name}`;
}

export function shofarRounds(level: Level): ShofarRound[] {
  const as = (mode: ShofarRound["mode"]) => (name: SetName) => ({ name, mode });
  if (level === 0)
    return (["תקיעה", ...shuffleArray(["שברים", "תרועה"])] as SetName[]).map(
      as("guided"),
    );
  const names: SetName[] =
    level === 1 ? ["תש״ת", "תר״ת"] : ["תשר״ת", "תש״ת", "תר״ת"];
  return [
    ...shuffleArray(names).map(as(level === 3 ? "memory" : "guided")),
    ...shuffleArray(names)
      .slice(0, level === 3 ? 2 : 1)
      .map(as("echo")),
  ];
}

export type BlowResult = "note" | "done" | "short" | "extra" | "long";

/** A breath ends by itself, well after the longest תקיעה that a set asks for. */
export const BREATH = 8;

/** Times are in seconds. A sound counts by how long it was blown, and pauses are free. */
export class ShofarRun {
  readonly parts: readonly Blast[];
  /** The longest single sob. A groan is up to three of them. */
  readonly unit: number;
  /** For toddlers a long sound ends by itself and counts. */
  readonly gentle: boolean;
  /** The תקיעה is never shorter than everything between the two תקיעות, however it was blown. */
  readonly targetUnits: number;
  notes: number[][];
  part = 0;
  started: number | null = null;

  constructor(name: SetName, level: Level) {
    this.parts = sets[name];
    this.unit = [0.2, 0.35, 0.3, 0.25][level];
    this.gentle = level === 0;
    this.targetUnits =
      9 * Math.max(1, this.parts.filter((p) => p !== "tekiah").length);
    this.notes = this.parts.map(() => []);
  }

  get done() {
    return this.part === this.parts.length;
  }
  get target() {
    return this.targetUnits * this.unit;
  }
  limit(part: number) {
    const kind = this.parts[part];
    return kind === "tekiah" ? BREATH : blasts[kind].units * this.unit;
  }
  held(now: number) {
    return this.started === null ? 0 : Math.max(0, now - this.started);
  }

  press(now: number) {
    if (this.done || this.started !== null) return false;
    this.started = now;
    return true;
  }
  cancel() {
    this.started = null;
  }

  /** While blowing. Answers once, when a sound has become too long. */
  tick(now: number): BlowResult | null {
    if (this.started === null || this.held(now) <= this.limit(this.part))
      return null;
    this.started = null;
    if (this.parts[this.part] === "tekiah" || this.gentle)
      return this.land(this.limit(this.part));
    // A mistake in the middle keeps the first תקיעה. שולחן ערוך הרב תק״צ, ט״ו.
    const middle = this.parts.findIndex((p) => p !== "tekiah");
    this.notes = this.notes.map((n, i) => (i < middle ? n : []));
    this.part = middle;
    return "long";
  }

  release(now: number): BlowResult | null {
    if (this.started === null) return null;
    const late = this.tick(now);
    if (late) return late;
    const length = this.held(now);
    this.started = null;
    return this.land(length);
  }

  private land(length: number): BlowResult {
    const kind = this.parts[this.part];
    if (kind === "tekiah" && length < this.target)
      // Nobody has to count to exactly nine. More sobs may follow.
      return this.parts[this.part - 1] === "teruah" && length <= this.unit
        ? "extra"
        : "short";
    if (kind === "shevarim" && length <= this.unit && !this.gentle)
      return "short";
    this.notes[this.part].push(length);
    if (this.notes[this.part].length < blasts[kind].count) return "note";
    this.part++;
    return this.done ? "done" : "note";
  }

  /** What an example has sounded after some seconds. */
  example(seconds: number) {
    const notes: number[][] = this.parts.map(() => []);
    let at = 0;
    for (const [i, kind] of this.parts.entries()) {
      const { count, units } = blasts[kind];
      const length = kind === "tekiah" ? this.target : units * this.unit * 0.68;
      for (let n = 0; n < count; n++) {
        if (seconds < at) return { notes, sounding: false, ended: false };
        notes[i].push(Math.min(length, seconds - at));
        if (seconds < at + length)
          return { notes, sounding: true, ended: false };
        at += length + (n + 1 < count ? units * this.unit * 0.32 : 0.5);
      }
    }
    return { notes, sounding: false, ended: seconds >= at };
  }
}
