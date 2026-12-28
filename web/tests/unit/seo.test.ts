import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  gameAgeRange,
  gameAges,
  gameDescription,
  gameTitle,
} from "../../src/core/seo";
import type { CatalogData } from "../../src/core/types";

const catalog: CatalogData = JSON.parse(
  readFileSync("public/generated/data/catalog.json", "utf-8"),
);
const card = (id: string) => catalog.cards.find((c) => c.id === id)!;

describe("Search wording", () => {
  test("titles name the subject and the audience", () => {
    expect(gameTitle(card("FRACTIONS"), catalog)).toBe(
      "שברים: משחק חשבון לילדים",
    );
    expect(gameTitle(card("CLOCK"), catalog)).toBe(
      "מה השעה? משחק למידה לילדים",
    );
    expect(gameTitle(card("HORMONES"), catalog)).toBe(
      "הורמונים ובלוטות: משחק ביולוגיה לנוער",
    );
  });

  test("ages follow the levels of the game", () => {
    const ages = (id: string) => [
      gameAges(card(id), catalog.ages),
      gameAgeRange(card(id), catalog.ages),
    ];
    expect(ages("FACE_PARTS")).toEqual([
      "מגיל שנה וחצי עד גיל שלוש וחצי",
      "1.5-3.5",
    ]);
    expect(ages("GATES")).toEqual([
      "מגיל שנה וחצי עד גיל עשר וחצי",
      "1.5-10.5",
    ]);
    expect(ages("FRACTIONS")).toEqual(["מגיל שלוש וחצי ומעלה", "3.5-"]);
    expect(ages("HORMONES")).toEqual(["מגיל עשר וחצי ומעלה", "10.5-"]);
  });

  test("every game has its own title and description", () => {
    for (const text of [gameTitle, gameDescription]) {
      const all = catalog.cards.map((c) => text(c, catalog));
      expect(new Set(all).size).toBe(all.length);
    }
    for (const c of catalog.cards) {
      const levels = c.levels.map(Number);
      expect(Math.max(...levels) - Math.min(...levels)).toBe(levels.length - 1);
    }
  });
});
