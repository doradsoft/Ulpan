import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import { DEFAULT_FILTER, cardMatchesFilter } from "../../src/core/catalog";
import { HEBREW_MONTHS_ENUM, HebrewDay } from "../../src/core/hebrewCalendar";
import {
  getServerCatalog,
  getServerPicturesUnion,
} from "../../src/core/serverData";
import type {
  HebrewCurriculumJson,
  VisualCurriculumJson,
} from "../../src/games/clientData";
import {
  clueCrop,
  dealMemoryBoards,
  memoryCrops,
  pickSeasonalScenes,
} from "../../src/games/engines/paintings";

const visual: VisualCurriculumJson = JSON.parse(
  readFileSync("public/generated/data/visual.json", "utf8"),
);
const { NISAN, SIVAN } = HEBREW_MONTHS_ENUM;
const pesach = new HebrewDay(5786, NISAN, 15);
const shavuot = new HebrewDay(5786, SIVAN, 6);
const shemot = HebrewDay.fromCivilDate(new Date(2026, 0, 5));

describe("Bible On Site paintings", () => {
  test("the first twenty Exodus chapters ship with captioned artwork, playable edits and readable detail crops", () => {
    const manifest = JSON.parse(
      readFileSync("public/generated/asset-manifest.json", "utf8"),
    );
    const hebrew: HebrewCurriculumJson = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    for (let chapter = 1; chapter <= 20; chapter++) {
      const id = `shemot_${chapter}`;
      const file = `art/${id}.webp`;
      expect(typeof manifest[file]).toBe("string");
      expect(existsSync(`public/generated/${file}`)).toBe(true);
      const scene = visual.scenes.find((s) => s.image === id);
      if (!scene) throw new Error(`Missing painting: ${id}`);
      expect(scene.story).toContain("שמות");
      expect(scene.alt.length).toBeGreaterThan(0);
      expect(scene.caption.length).toBeGreaterThan(0);
      if (chapter === 13) expect(scene.portions).toEqual(["BESHALACH"]);
      expect(
        new Set(scene.details.filter((d) => d.edit).map((d) => d.name)).size,
      ).toBeGreaterThanOrEqual(6);
      const clues = scene.details.map((d) => clueCrop(scene, d));
      for (const crop of [...clues, ...memoryCrops(scene)]) {
        const reading = hebrew.readings[crop.name] ?? hebrew.answers[crop.name];
        expect(reading?.[1]?.length).toBeGreaterThan(0);
        expect(crop.rx).toBeGreaterThan(0);
        expect(crop.ry).toBeGreaterThan(0);
        expect(crop.x - crop.rx).toBeGreaterThanOrEqual(0);
        expect(crop.y - crop.ry).toBeGreaterThanOrEqual(0);
        expect(crop.x + crop.rx).toBeLessThanOrEqual(scene.width);
        expect(crop.y + crop.ry).toBeLessThanOrEqual(scene.height);
      }
    }
  });

  test("the picture filter and deals use each matching portion or festival", () => {
    const union = getServerPicturesUnion();
    const cards = getServerCatalog().cards.filter((c) =>
      c.portions.includes("@pictures"),
    );
    expect(cards.map((c) => c.id).sort()).toEqual([
      "DIFFERENCE",
      "HIDDEN",
      "JIGSAW",
      "MEMORY",
      "SLIDING_PICTURE",
    ]);
    const filter = { ...DEFAULT_FILTER, seasonal: true };
    const double = HebrewDay.fromCivilDate(new Date(2026, 2, 9));
    expect(double.parashot).toEqual(["VAYAKHEL", "PEKUDEI"]);
    for (const card of cards) {
      for (const portion of double.parashot) {
        expect(
          cardMatchesFilter(card, filter, double, {
            dates: [],
            portions: [portion],
          }),
        ).toBe(true);
      }
    }
    for (const day of [shemot, pesach, shavuot]) {
      for (const card of cards) {
        expect(cardMatchesFilter(card, filter, day, union)).toBe(true);
      }
      const matches = visual.scenes.filter((s) =>
        day.matches(s.dates, s.portions),
      );
      const chosen = pickSeasonalScenes(visual.scenes, day);
      expect(new Set(chosen).size).toEqual(3);
      expect(chosen.some((s) => s.image.startsWith("shemot_"))).toBe(true);
      for (const featured of chosen.slice(0, matches.length))
        expect(matches).toContain(featured);
    }
  });

  test("memory rotates fresh scenes across all three boards and deals two tiles per named detail", () => {
    const names = visual.scenes.map((s) => s.memory.name);
    expect(new Set(names).size).toEqual(names.length);
    for (const level of [0, 1, 2, 3] as const) {
      const pairs = [2, 4, 6, 10][level];
      const boards = dealMemoryBoards(visual, level, shemot);
      expect(boards.length).toBe(3);
      expect(new Set(boards.flat().map((t) => t.scene.image)).size).toBe(
        3 * pairs,
      );
      for (const board of boards) {
        expect(new Set(board.map((t) => t.uid)).size).toBe(2 * pairs);
        expect(new Set(board.map((t) => t.crop.name)).size).toBe(pairs);
        for (const tile of board) {
          expect(
            board.filter(
              (t) => t.pairId === tile.pairId && t.crop.name === tile.crop.name,
            ).length,
          ).toBe(2);
          expect(
            memoryCrops(tile.scene).find((c) => c.name === tile.crop.name),
          ).toEqual(tile.crop);
          expect(
            board.some(
              (other) =>
                other.pairId !== tile.pairId &&
                other.scene.memory.name === tile.crop.name,
            ),
          ).toBe(false);
        }
      }
    }
  });

  test("the opening board reserves one pair from another reading even when nearly all paintings match", () => {
    const scenes = visual.scenes.map((scene, i) => ({
      ...scene,
      dates: [],
      portions: i === 0 ? [] : ["SHEMOT"],
    }));
    const [opening] = dealMemoryBoards({ ...visual, scenes }, 3, shemot);
    expect(opening.filter((t) => t.scene === scenes[0]).length).toBe(2);
  });
});
