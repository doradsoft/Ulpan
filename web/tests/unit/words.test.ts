import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import type { Level } from "../../src/core/types";
import {
  DAYS,
  type Pick as PickRound,
  type Place,
  type WordBank,
  canPick,
  creationArt,
  dealWords,
  destinations,
} from "../../src/games/engines/wordsAndOrder";

const bank: WordBank = JSON.parse(
  readFileSync("public/generated/data/words.json", "utf-8"),
);
const voice = JSON.parse(
  readFileSync("public/generated/data/hebrew.json", "utf-8"),
);
const expected: Record<string, number[]> = {
  OPPOSITES: [5, 4, 4, 4],
  SYNONYMS: [0, 4, 4, 5],
  PLURALS: [3, 3, 5, 0],
  GENDER_NUMBERS: [0, 4, 4, 5],
  WORD_ROOTS: [0, 0, 4, 5],
  CREATION: [7, 7, 7, 0],
  PRAYER_ORDER: [4, 4, 4, 5],
  SHABBAT_HAVDALAH: [4, 4, 3, 6],
  SHABBAT_MELACHOT: [0, 3, 4, 4],
  BEIN_ADAM: [4, 5, 4, 5],
};

describe("Word, order and illustrated games", () => {
  test("All supported difficulty levels have the native round count, spoken questions and reachable solutions", () => {
    for (const [id, totals] of Object.entries(expected)) {
      totals.forEach((n, l) => {
        if (!n) return;
        for (let trial = 0; trial < 8; trial++) {
          const rounds = dealWords(id, l as Level, bank);
          expect(rounds.length).toBe(n);
          for (const r of rounds) {
            const prompts =
              r.kind === "pick" && r.layout === "bubbles"
                ? r.cards.map((c) => c.text)
                : [r.question];
            for (const q of prompts)
              expect(Boolean(voice.readings[q] ?? voice.answers[q])).toBe(true);
            if (r.kind === "place") {
              const placed = new Map<number, number>();
              const count = r.cards.filter((c) => c.to.length > 0).length;
              expect(count).toBeGreaterThan(0);
              for (let j = 0; j < count; j++) {
                const next = r.cards.findIndex(
                  (_, i) => destinations(r, placed, i).length,
                );
                expect(next).toBeGreaterThanOrEqual(0);
                const target = destinations(r, placed, next)[0];
                expect(Boolean(r.slots[target].text)).toBe(true);
                placed.set(next, target);
                expect(destinations(r, placed, next)).toEqual([]);
              }
            } else if (r.kind === "pick") {
              const seen: number[] = [];
              for (const i of r.required) {
                expect(canPick(r, seen, i)).toBe(true);
                seen.push(i);
                expect(canPick(r, seen, i)).toBe(false);
              }
              expect(r.cards.some((_, i) => canPick(r, seen, i))).toBe(false);
            } else if (r.kind === "reel") {
              for (const o of r.orders) {
                expect(o.words.includes(o.answer)).toBe(true);
                expect(o.words[0] === o.answer).toBe(false);
                expect(new Set(o.words).size).toBe(4);
              }
            }
          }
        }
      });
    }
  });

  test("Scene coordinates, vocabulary and illustrated comics use the shared artwork", () => {
    const images = new Set<string>();
    for (const s of bank.scenes) {
      expect(s.colors.length).toBe(6);
      expect(s.layers.length).toBeGreaterThan(0);
      for (const layer of s.layers) images.add(layer.pic);
    }
    for (const c of bank.comics) {
      expect(c.movers.length).toBe(c.labels.length);
      expect(c.targets.length).toBeGreaterThan(0);
      for (const [pic] of c.targets)
        expect(Boolean(bank.names[pic])).toBe(true);
      for (const [pic] of [
        ...c.before,
        ...c.movers,
        ...c.still,
        ...c.targets,
        ...c.after,
        ...c.end,
      ])
        images.add(pic);
      images.add(c.thought);
    }
    for (const item of [...bank.orders, ...Object.values(bank.magic).flat()])
      images.add(item.pic);
    for (const k of DAYS.flat()) images.add(creationArt[k] ?? `organism_${k}`);
    const missing = [...images].filter(
      (pic) =>
        !existsSync(
          `public/generated/art/${pic.startsWith("organism_") ? pic : `object_${pic}`}.webp`,
        ),
    );
    expect(missing).toEqual([]);
  });

  test("Each root letter can fall exactly once, including missing or doubled letters", () => {
    for (const root of bank.roots) {
      const slots = new Set<number>();
      for (const [word, pattern] of root.openings) {
        expect(pattern.length).toBe(word.length);
        for (const [i, ch] of [...pattern].entries()) {
          if (ch === "-") continue;
          expect(word[i].replace("ם", "מ").replace("ן", "נ")).toBe(
            root.letters[+ch],
          );
          slots.add(+ch);
        }
      }
      expect(slots.size).toBe(root.letters.length);
      expect(root.strays.some((w) => root.family.includes(w))).toBe(false);
    }
  });

  test("Creation retains only the placed layers and accepts a zero stamp count on day two", () => {
    const days = dealWords("CREATION", 2, bank) as PickRound[];
    const world: string[] = [];
    for (const [i, r] of days.entries()) {
      expect(r.world).toEqual(world);
      expect(r.stampCount).toBe([1, 0, 2, 1, 1, 1, undefined][i]);
      for (const [j, c] of r.cards.entries()) {
        expect(world.includes(c.pic!)).toBe(false);
        expect(canPick(r, [], j)).toBe(DAYS[i].includes(c.pic!));
      }
      world.push(...r.required.map((j) => r.cards[j].pic!));
    }
    expect(world).toContain("adam");
    expect(world).toContain("land");
    expect(days[6].required).toEqual([]);
  });

  test("Only BIG day six deals the ten twilight discoveries, with two separate opinions", () => {
    const { question, gifts, additions } = bank.twilight;
    expect(gifts.map((gift) => gift.name)).toEqual([
      "פי הארץ",
      "פי הבאר",
      "פי האתון",
      "הקשת",
      "המן",
      "המטה",
      "השמיר",
      "הכתב",
      "המכתב",
      "הלוחות",
    ]);
    expect(new Set(gifts.map((gift) => gift.art)).size).toBe(10);
    for (const { art } of gifts)
      expect(existsSync(`public/generated/art/${art}.svg`)).toBe(true);
    expect(additions.length).toBe(2);
    expect(additions[0]).toContain("ויש אומרים גם המזיקין");
    expect(additions[1]).toContain("ויש אומרים גם הצבת");
    for (const text of [
      question,
      ...additions,
      ...gifts.flatMap((g) => [g.name, g.detail]),
    ]) {
      expect(Boolean(voice.readings[text]?.[1])).toBe(true);
    }
    for (const level of [0, 1, 2] as const) {
      const days = dealWords("CREATION", level, bank) as PickRound[];
      expect(days.flatMap((d, i) => (d.twilight ? [i] : []))).toEqual(
        level === 2 ? [5] : [],
      );
      expect(days[5].done).toContain("טוב מאד");
      expect(days[6].done).toContain("וישבת");
    }
    const orders = new Set<string>();
    for (let i = 0; i < 6; i++) {
      const day = dealWords("CREATION", 2, bank)[5] as PickRound;
      const lights = day.twilight!.gifts;
      expect(lights.map((g) => g.art).sort()).toEqual(
        gifts.map((g) => g.art).sort(),
      );
      orders.add(lights.map((g) => g.art).join(","));
    }
    expect(orders.size).toBeGreaterThan(1);
  });

  test("Amidah accepts both neighbors of the cantor’s separate blessing and excludes non-day slips", () => {
    const rounds = dealWords("PRAYER_ORDER", 3, bank) as Place[];
    const leader = rounds
      .flatMap((r) => r.cards)
      .find((c) => c.text.includes("שליח ציבור"))!;
    expect(leader.to.map((i) => rounds[0].slots[i].text)).toEqual([
      "גאולה",
      "רפואה",
    ]);
    const fast = rounds[4];
    expect(fast.cards.find((c) => c.text.includes("יחיד"))?.to).toEqual([15]);
    expect(fast.cards.find((c) => c.text === "על הניסים")?.to).toEqual([]);
  });

  test("Shabbat table, candle customs, spice shelves, and holiday havdalah follow their own rules", () => {
    const table = dealWords("SHABBAT_HAVDALAH", 0, bank)[3] as Place;
    const cover = table.cards.findIndex((c) => c.pic === "challah_cover");
    const loaves = table.cards.findIndex((c) => c.pic === "challah");
    expect(destinations(table, new Map(), cover)).toEqual([]);
    expect(
      destinations(
        table,
        new Map([[loaves, table.cards[loaves].to[0]]]),
        cover,
      ),
    ).toEqual(table.cards[loaves].to);
    const rounds = dealWords("SHABBAT_HAVDALAH", 3, bank);
    for (const i of [0, 4]) {
      const r = rounds[i] as PickRound;
      expect(r.cards[r.required[0]].text).toBe(
        r.caption?.includes("אשכנז") ? "הדלקה" : "ברכה",
      );
      expect(canPick(r, [], r.required[1])).toBe(false);
    }
    for (const i of [1, 5]) {
      const r = rounds[i] as Place;
      expect(new Set(r.cards.flatMap((c) => c.to)).size).toBe(
        r.caption?.includes("אשכנז") ? 1 : 3,
      );
    }
    const festival = rounds[3] as PickRound;
    expect(festival.required.map((i) => festival.cards[i].text)).toEqual([
      "יין",
      "קידוש",
      "נר",
      "הבדלה",
      "זמן",
    ]);
    expect(
      canPick(
        festival,
        [],
        festival.cards.findIndex((c) => c.pic === "spice_box"),
      ),
    ).toBe(false);
  });
});
