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

function search(query: string, filter: Partial<GameFilterState> = {}) {
  const cards = filterEligibleCards(
    catalog,
    { ...DEFAULT_FILTER, ...filter },
    today,
    { dates: [], portions: [] },
  );
  return searchGameTitles(cards, query).map((card) => card.id);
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
