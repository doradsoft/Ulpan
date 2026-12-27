import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { Reading } from "../../src/core/reading";
import {
  FAST_SPEED,
  VOICE_SAMPLE_RATE,
  speedUp,
} from "../../src/speech/noaMath";

const packs = ["adventures", "languages"].flatMap(
  (name) =>
    JSON.parse(readFileSync(`public/generated/data/${name}.json`, "utf8"))
      .languages as {
      speaker: string;
      pronunciations: Record<string, string>;
    }[],
);

describe("word by word", () => {
  test("every word of every line can be read without its punctuation", () => {
    for (const { speaker, pronunciations } of packs)
      for (const [line, ipa] of Object.entries(pronunciations)) {
        const reading = new Reading(line, ipa, undefined, speaker);
        expect(reading.words.length).toBe(ipa.split(" ").length);
        reading.words.forEach((range, index) => {
          const word = reading.word(index);
          expect(/^[A-Za-z]+$/.test(word.text)).toBe(true);
          expect(line.slice(range.start, range.end)).toContain(word.text);
          expect(/^[^\s.,!?]+$/.test(word.ipa)).toBe(true);
          expect(word.speaker).toBe(speaker);
        });
      }
  });
});

describe("fast speech", () => {
  test("is shorter at the same pitch and volume", () => {
    const tone = Float32Array.from(
      { length: VOICE_SAMPLE_RATE },
      (_, i) => 0.8 * Math.sin((2 * Math.PI * 200 * i) / VOICE_SAMPLE_RATE),
    );
    const fast = speedUp(tone, FAST_SPEED);
    expect(fast.length).toBe(Math.floor(tone.length / 1.75));
    let rises = 0;
    let energy = 0;
    for (let i = 1; i < fast.length; i += 1) {
      if (fast[i - 1] < 0 && fast[i] >= 0) rises += 1;
      energy += fast[i] ** 2;
    }
    expect((rises * VOICE_SAMPLE_RATE) / fast.length).toBeCloseTo(200, -1);
    expect(Math.sqrt(energy / fast.length)).toBeCloseTo(0.8 / Math.SQRT2, 1);
  });

  test("leaves regular speed and tiny clips untouched", () => {
    const clip = new Float32Array(800).fill(0.3);
    expect(speedUp(clip, 1)).toBe(clip);
    expect(speedUp(clip, FAST_SPEED)).toBe(clip);
  });
});
