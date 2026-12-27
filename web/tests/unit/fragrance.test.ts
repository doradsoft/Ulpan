import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { lookupReading } from "../../src/core/reading";
import {
  getServerCatalog,
  getServerStudyUnits,
} from "../../src/core/serverData";
import type {
  HebrewCurriculumJson,
  VisualCurriculumJson,
} from "../../src/games/clientData";
import {
  fragranceBoards,
  fragrancePrompts,
} from "../../src/games/engines/fragrance";
import { GAME_ENGINE_REGISTRY } from "../../src/games/registry";

const { fragrances }: VisualCurriculumJson = JSON.parse(
  readFileSync("public/generated/data/visual.json", "utf8"),
);
const formulas = {
  TREE: "בורא עצי בשמים",
  HERB: "בורא עשבי בשמים",
  MIXED: "בורא מיני בשמים",
};

describe("ברכות הריח", () => {
  test("the shared curriculum limits play and study to trees, herbs and blends", () => {
    expect(fragrances.length).toBe(13);
    expect(new Set(fragrances.map((f) => f.image)).size).toBe(13);
    expect(new Set(fragrances.map((f) => f.group))).toEqual(
      new Set(Object.keys(formulas)),
    );
    const study = getServerStudyUnits().FRAGRANCE;
    expect(study.cards?.map((card) => card.title)).toEqual(
      Object.values(formulas),
    );
    expect(JSON.stringify(study).includes("ריח טוב בפירות")).toBe(false);
  });

  test("the lesson, study pictures and spoken answers all ship offline", () => {
    const card = getServerCatalog().cards.find((c) => c.id === "FRAGRANCE");
    expect(card?.title).toBe("ברכות הריח");
    expect(card?.topics).toEqual(["MISHNA"]);
    expect(card?.levels).toEqual([1, 2, 3]);
    expect(GAME_ENGINE_REGISTRY.FRAGRANCE).toBe("lineMatching");
    const hebrew: HebrewCurriculumJson = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    const manifest = JSON.parse(
      readFileSync("public/generated/asset-manifest.json", "utf8"),
    );
    const study = getServerStudyUnits().FRAGRANCE;
    const studyImages = study.cards?.flatMap((item) => item.art ?? []) ?? [];
    expect(studyImages.length).toBeGreaterThan(0);
    for (const stem of [
      card?.art,
      ...studyImages,
      ...fragrances.map((f) => f.image),
    ]) {
      expect(
        typeof (manifest[`art/${stem}.webp`] ?? manifest[`art/${stem}.svg`]),
      ).toBe("string");
    }
    for (const f of fragrances) expect(f.blessing).toBe(formulas[f.group]);
    for (const label of [
      fragrancePrompts.instruction,
      ...Object.values(fragrancePrompts.afterPick),
      ...Object.values(formulas),
      ...fragrances.map((f) => f.name),
    ]) {
      expect(lookupReading(label, hebrew.readings, hebrew.answers)?.text).toBe(
        label,
      );
    }
  });

  test("each board deals one different pictured specimen for every supported blessing", () => {
    expect(fragranceBoards(fragrances, 0)).toEqual([]);
    for (const level of [1, 2, 3] as const) {
      const expected =
        level === 3 ? ["TREE", "HERB", "MIXED"] : ["TREE", "HERB"];
      const boards = fragranceBoards(fragrances, level);
      expect(boards.length).toBe(4);
      for (const board of boards) {
        expect(board.map((f) => f.group)).toEqual(expected);
        expect(new Set(board.map((f) => f.image)).size).toBe(expected.length);
      }
      for (const group of expected) {
        const pool = fragrances.filter((f) => f.group === group);
        const draw = boards.flat().filter((f) => f.group === group);
        expect(new Set(draw).size).toBe(Math.min(pool.length, 4));
        for (let i = 1; i < draw.length; ++i)
          expect(draw[i] === draw[i - 1]).toBe(false);
      }
      const first = (r: number) =>
        fragranceBoards(fragrances, level, () => r)[0];
      expect(first(0)[0] === first(0.999)[0]).toBe(false);
    }
  });

  test("short pools cannot repeat the last item when refilled", () => {
    const pool = ["TREE", "HERB"].flatMap((group) =>
      fragrances.filter((f) => f.group === group).slice(0, 2),
    );
    const rng = [0, 0.9, 0, 0.9];
    const boards = fragranceBoards(pool, 1, () => rng.shift()!);
    expect(boards[2]).toEqual(boards[0]);
    expect(boards[3]).toEqual(boards[1]);
  });
});
