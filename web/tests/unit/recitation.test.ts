import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { Reading } from "../../src/core/reading";
import {
  SLOW_SPEED,
  VOICE_SAMPLE_RATE,
  changeSpeed,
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

describe("slow speech", () => {
  test("is longer at the same pitch and volume", () => {
    const tone = Float32Array.from(
      { length: VOICE_SAMPLE_RATE },
      (_, i) => 0.8 * Math.sin((2 * Math.PI * 200 * i) / VOICE_SAMPLE_RATE),
    );
    const slow = changeSpeed(tone, SLOW_SPEED);
    expect(slow.length).toBe(Math.floor(tone.length / 0.667));
    let rises = 0;
    let energy = 0;
    for (let i = 1; i < slow.length; i += 1) {
      if (slow[i - 1] < 0 && slow[i] >= 0) rises += 1;
      energy += slow[i] ** 2;
    }
    expect((rises * VOICE_SAMPLE_RATE) / slow.length).toBeCloseTo(200, -1);
    expect(Math.sqrt(energy / slow.length)).toBeCloseTo(0.8 / Math.SQRT2, 1);
  });

  test("leaves regular speed and tiny clips untouched", () => {
    const clip = new Float32Array(800).fill(0.3);
    expect(changeSpeed(clip, 1)).toBe(clip);
    expect(changeSpeed(clip, SLOW_SPEED)).toBe(clip);
  });
});
