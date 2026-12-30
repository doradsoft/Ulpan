import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  DEFAULT_FILTER,
  filterEligibleCards,
  searchGameTitles,
} from "../../src/core/catalog";
import { HEBREW_MONTHS_ENUM, HebrewDay } from "../../src/core/hebrewCalendar";
import type { CatalogData, GameFilterState } from "../../src/core/types";

const catalog: CatalogData = JSON.parse(
  readFileSync("public/generated/data/catalog.json", "utf8"),
);
const today = new HebrewDay(5786, HEBREW_MONTHS_ENUM.HESHVAN, 11);

function eligible(filter: Partial<GameFilterState>) {
  return filterEligibleCards(catalog, { ...DEFAULT_FILTER, ...filter }, today, {
    dates: [],
    portions: [],
  });
}

function search(query: string, filter: Partial<GameFilterState> = {}) {
  return searchGameTitles(eligible(filter), query).map((card) => card.id);
}

describe("Home game search", () => {
  test("Normalizes both sides and matches partial titles, never subtitles", () => {
    const cards = [
      { ...catalog.cards[0], title: "  הַמִּשְׂחָק    Shapes  ", subtitle: "בדיקה" },
    ];
    for (const query of ["", "  ְ  ּ", "המשחק shapes", "מִשְׂחָק  ShA", "  shAPEs  "])
      expect(searchGameTitles(cards, query)).toEqual(cards);
    expect(searchGameTitles(cards, "בדיקה")).toEqual([]);
  });

  test("Returns single series members and each cross-listed game once", () => {
    expect(search("שְׁבָרִים")).toEqual(["FRACTIONS", "SCALES"]);
    expect(search("מאזני שברים")).toEqual(["SCALES"]);
    expect(search("זרם, מתח והספק")).toEqual(["ELECTRIC_POWER"]);
  });

  test("Emergency is eligible in every service and counted once alongside road safety", () => {
    const services = ["IDF", "POLICE", "MDA", "FIRE_RESCUE"];
    for (const topic of services) {
      const selectedTopics = [topic];
      expect(eligible({ selectedTopics }).map((card) => card.id)).toEqual([
        "EMERGENCY",
        `${topic}_RANKS`,
        ...(["MDA", "FIRE_RESCUE"].includes(topic) ? [] : [`${topic}_UNITS`]),
        ...(topic === "IDF" ? [] : [`${topic}_MAP`]),
        `${topic}_DEPOT`,
      ]);
      expect(search("מחסן", { selectedTopics, age: 1 })).toEqual([
        `${topic}_DEPOT`,
      ]);
      expect(search("דרגות", { selectedTopics, age: 1 })).toEqual([]);
      expect(search("חירום", { selectedTopics })).toEqual(["EMERGENCY"]);
      expect(search("זהירות בדרכים", { selectedTopics })).toEqual([]);
      expect(search("חירום", { selectedTopics, age: 0 })).toEqual([]);
    }
    const selectedTopics = ["SAFETY", ...services];
    const pool = eligible({ selectedTopics });
    expect(pool.length).toBe(15);
    expect(new Set(pool.map((card) => card.id)).size).toBe(15);
    expect(pool.map((card) => card.id)).toContain("ROAD_SAFETY");
    expect(search("חירום", { selectedTopics })).toEqual(["EMERGENCY"]);
  });

  test("Results obey the current age, Hebrew calendar, category and language selections", () => {
    expect(search("שברים", { age: 0 })).toEqual([]);
    expect(search("שברים", { seasonal: true })).toEqual(["FRACTIONS"]);
    expect(search("שברים", { selectedTopics: ["TANAKH"] })).toEqual([]);
    expect(search("אנגלית בבית")).toEqual(["LANG_DAILY"]);
    expect(
      search("אנגלית בבית", {
        languages: { primary: "צרפתית", secondary: null },
      }),
    ).toEqual([]);
  });
});
