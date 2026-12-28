import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import type { Level } from "../../src/core/types";
import {
  type LightRun,
  idle,
  lightRules,
  lightStep,
  newSequence,
  stepDelay,
} from "../../src/games/engines/lightSequence";

const tap = (light: number, next = 1) => ({
  type: "tap" as const,
  light,
  next,
});
const tick = (state: LightRun) => lightStep(state, { type: "tick" });
const start = (sequence: number[]) =>
  lightStep(idle, { type: "start", sequence });

function demonstrate(starting: LightRun, level: Level = 2) {
  let state = starting.phase === "won" ? tick(starting) : starting;
  expect(state.phase).toBe("lead");
  for (const light of starting.sequence) {
    state = tick(state);
    expect(state.phase).toBe("flash");
    expect(state.lit).toBe(light);
    expect(stepDelay(state, level)).toBe(lightRules(level).flash);
    expect(lightStep(state, tap(light))).toBe(state);
    state = tick(state);
    expect(state.lit).toBe(null);
    expect(stepDelay(state, level)).toBe(180);
    expect(lightStep(state, tap(light))).toBe(state);
  }
  state = tick(state);
  expect(state.phase).toBe("input");
  expect(state.index).toBe(0);
  return state;
}

describe("Lights and sounds", () => {
  test("Each age starts with its own count and speed, including a gap between identical lights", () => {
    for (const [level, count, initial, flash] of [
      [1, 3, 2, 600],
      [2, 4, 3, 450],
      [3, 6, 4, 330],
    ] as const) {
      expect(lightRules(level)).toEqual({ count, initial, flash });
      const repeated = newSequence(level, () => 0.999);
      expect(repeated).toEqual(Array(initial).fill(count - 1));
      demonstrate(start(repeated), level);
    }
  });
  test("Each success keeps the prefix, adds one step and scores only the fully remembered length", () => {
    let state = start([1, 0, 0]);
    for (let i = 0; i < 6; i++) {
      const prefix = state.sequence;
      state = demonstrate(state);
      for (const light of prefix) state = lightStep(state, tap(light, i % 4));
      expect(state.phase).toBe("won");
      expect(state.sequence).toEqual([...prefix, i % 4]);
      expect(state.score).toBe(prefix.length);
    }
    state = lightStep(demonstrate(state), tap(1));
    expect(state.index).toBe(1);
    state = lightStep(state, tap(2));
    expect(state.phase).toBe("miss");
    expect(state.lit).toBe(2);
    expect(tick(state).lit).toBe(null);
    expect(state.score).toBe(8);
    expect(lightStep(state, tap(0))).toBe(state);
    expect(lightStep(state, { type: "start", sequence: [0, 1, 2] }).score).toBe(
      0,
    );
  });
  test("Replay, pausing during recall and pausing mid-flash restart the current demonstration", () => {
    const sequence = [0, 2, 3];
    const recall = lightStep(demonstrate(start(sequence)), tap(0));
    const replay = lightStep(recall, { type: "replay" });
    expect(demonstrate(replay).sequence).toEqual(sequence);
    for (const state of [recall, tick(replay)]) {
      const paused = lightStep(state, { type: "pause" });
      expect(paused.lit).toBe(null);
      expect(stepDelay(paused, 2)).toBe(null);
      expect(tick(paused)).toBe(paused);
      const resume = lightStep(paused, { type: "resume" });
      expect(demonstrate(resume).sequence).toEqual(sequence);
    }
  });
  test("The six exported effects are distinct mono WAV samples and the prompt is voiced", () => {
    const clips = new Set<string>();
    for (let n = 0; n < 6; n++) {
      const file = readFileSync(`public/generated/audio/light_${n}.wav`);
      expect(file.toString("ascii", 0, 4)).toBe("RIFF");
      expect(file.readUInt16LE(22)).toBe(1);
      expect(file.readUInt32LE(24)).toBe(22050);
      clips.add(file.subarray(44).toString("base64"));
    }
    expect(clips.size).toBe(6);
    const data = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    expect(Boolean(data.readings["זכרו את סדר האורות"])).toBe(true);
  });
});
