import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import type { Level } from "../../src/core/types";
import {
  type SetName,
  ShofarRun,
  blasts,
  shofarQuestion,
  shofarRounds,
} from "../../src/games/engines/shofar";

const levels = [0, 1, 2, 3] as Level[];
const sets: SetName[] = ["תשר״ת", "תש״ת", "תר״ת"];
let time = 0;
function blow(run: ShofarRun, length: number) {
  time = Math.round(time + 5); // Pauses are free.
  expect(run.press(time)).toBe(true);
  return run.release(time + length);
}
const sizes = (run: ShofarRun) => run.notes.map((n) => n.length);

describe("קול השופר", () => {
  test("Levels deal sets of different kinds, and every question is voiced", () => {
    const { readings } = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    for (const level of levels)
      for (let i = 0; i < 30; i++) {
        const rounds = shofarRounds(level);
        const plain = rounds.filter((r) => r.mode !== "echo");
        expect(new Set(plain.map((r) => r.name)).size).toBe(plain.length);
        expect(rounds.map((r) => r.mode)).toEqual(
          (
            [
              ["guided", "guided", "guided"],
              ["guided", "guided", "echo"],
              ["guided", "guided", "guided", "echo"],
              ["memory", "memory", "memory", "echo", "echo"],
            ] as const
          )[level].slice(),
        );
        if (level > 1)
          expect(plain.map((r) => r.name).sort()).toEqual([...sets].sort());
        if (level === 1)
          expect(rounds.some((r) => r.name === "תשר״ת")).toBe(false);
        for (const round of rounds) {
          expect(Boolean(readings[shofarQuestion(round)])).toBe(true);
          expect(Boolean(readings[round.name])).toBe(true);
        }
      }
  });

  test("A תקיעה is never shorter than the longest middle that the game accepts", () => {
    for (const level of [1, 2, 3] as Level[])
      for (const name of sets) {
        const run = new ShofarRun(name, level);
        expect(run.targetUnits).toBe(name === "תשר״ת" ? 18 : 9);
        expect(blow(run, run.target - 0.02)).toBe("short");
        expect(run.part).toBe(0);
        expect(blow(run, run.target + 0.01)).toBe("note");
        let middle = 0;
        while (run.parts[run.part] !== "tekiah") {
          const length = run.limit(run.part) - 0.001;
          middle += length;
          expect(blow(run, length)).toBe("note");
        }
        expect(middle).toBeLessThanOrEqual(run.target);
        expect(run.target - middle).toBeLessThanOrEqual(0.02);
        const kept = sizes(run);
        expect(blow(run, run.target - 0.02)).toBe("short");
        expect(sizes(run)).toEqual(kept);
        expect(blow(run, run.target + 0.01)).toBe("done");
        expect(run.press(time)).toBe(false);
      }
  });

  test("A groan or a sob that is too long resets the middle and keeps the first תקיעה", () => {
    const run = new ShofarRun("תשר״ת", 2);
    blow(run, 5.5);
    blow(run, 0.6);
    expect(blow(run, 0.95)).toBe("long");
    expect(sizes(run)).toEqual([1, 0, 0, 0]);
    for (let i = 0; i < 3; i++) blow(run, 0.6);
    for (let i = 0; i < 8; i++) blow(run, 0.1);
    expect(sizes(run)).toEqual([1, 3, 8, 0]);
    // It happens while the finger is still down, and lifting it adds nothing.
    run.press(1000);
    expect(run.tick(1000.29)).toBe(null);
    expect(run.tick(1000.31)).toBe("long");
    expect(run.release(1001)).toBe(null);
    expect(sizes(run)).toEqual([1, 0, 0, 0]);
    expect(run.part).toBe(1);
  });

  test("A sob is not a groan, and more than nine sobs are welcome", () => {
    const groans = new ShofarRun("תש״ת", 1);
    blow(groans, 3.2);
    blow(groans, 0.7);
    expect(blow(groans, 0.2)).toBe("short");
    expect(sizes(groans)).toEqual([1, 1, 0]);
    const sobs = new ShofarRun("תר״ת", 1);
    blow(sobs, 3.2);
    for (let i = 0; i < 9; i++) blow(sobs, 0.1);
    expect(blow(sobs, 0.1)).toBe("extra");
    expect(sizes(sobs)).toEqual([1, 9, 0]);
    expect(blow(sobs, 3.2)).toBe("done");
  });

  test("For toddlers a long sound ends by itself and counts", () => {
    const run = new ShofarRun("שברים", 0);
    expect(blow(run, 4)).toBe("note");
    expect(run.notes[0][0]).toBeCloseTo(0.6);
    expect(blow(run, 0.05)).toBe("note");
    expect(blow(run, 1)).toBe("done");
  });

  test("The example is a set that the game would accept", () => {
    for (const level of levels)
      for (const name of [...sets, "תקיעה", "שברים", "תרועה"] as SetName[]) {
        const run = new ShofarRun(name, level);
        const { notes, ended, sounding } = run.example(60);
        expect(ended).toBe(true);
        expect(sounding).toBe(false);
        expect(run.example(0.01).sounding).toBe(true);
        expect(notes.map((n) => n.length)).toEqual(
          run.parts.map((kind) => blasts[kind].count),
        );
        for (const length of notes.flat())
          expect(blow(run, length + 0.001) === "long").toBe(false);
        expect(run.done).toBe(true);
      }
  });

  test("The blast is one mono breath that outlasts every תקיעה", () => {
    const file = readFileSync("public/generated/audio/shofar.wav");
    expect(file.readUInt16LE(22)).toBe(1);
    expect((file.length - 44) / 2 / file.readUInt32LE(24)).toBeGreaterThan(8);
  });
});
