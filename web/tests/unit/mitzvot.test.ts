import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import { createElement } from "react";
import { renderToStaticMarkup } from "react-dom/server";
import { mitzvotDeals } from "../../src/games/engines/MitzvotEngine";
import {
  Stage,
  type Tile,
  placeTile,
  seq,
} from "../../src/games/engines/mitzvot/Board";
import { rows, straight } from "../../src/games/engines/mitzvot/Hanukkiah";
import { creatures, verdict } from "../../src/games/engines/mitzvot/Signs";
import { booklet, waits } from "../../src/games/engines/mitzvot/Table";
import { separation, years } from "../../src/games/engines/mitzvot/Terumot";
import { ways } from "../../src/games/engines/mitzvot/Tzitzit";
import type { GameEngineProps } from "../../src/games/types";

const counts: Record<string, number[]> = {
  MEZUZAH: [0, 4, 3, 4],
  TZITZIT: [0, 3, 4, 5],
  TEFILLIN: [0, 0, 4, 5],
  AFTER_BLESSING: [0, 4, 6, 6],
  KOSHER_KITCHEN: [3, 4, 4, 5],
  KOSHER_SIGNS: [0, 5, 5, 5],
  TERUMOT: [0, 3, 3, 4],
  HANUKKIAH: [3, 3, 4, 4],
};
describe("Mitzvot boards", () => {
  test("all age variants render their native rounds, with recorded prompts and offline art", () => {
    const dict = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    const missing = new Set<string>();
    for (const [id, expected] of Object.entries(counts))
      expected.forEach((n, level) => {
        if (!n) return;
        const rounds = mitzvotDeals[id](level);
        expect(rounds.length).toBe(n);
        for (const round of rounds) {
          if (!dict.readings[round.question] && !dict.answers[round.question])
            missing.add(round.question);
          if (
            round.narration &&
            !dict.readings[round.narration] &&
            !dict.answers[round.narration]
          )
            missing.add(round.narration);
          const game = {
            reader: {},
            hintActive: true,
            level,
          } as GameEngineProps;
          const html = renderToStaticMarkup(
            createElement(Stage, { round, total: n, game }),
          );
          expect(
            html.includes("<button") || html.includes('type="range"'),
          ).toBe(true);
          for (const [, src] of html.matchAll(
            /src="(\/generated\/art\/[^"]+)"/g,
          ))
            if (!existsSync(`public${src}`)) missing.add(src);
        }
      });
    expect([...missing]).toEqual([]);
  });
  test("a complete side fixes the lighting direction, including both starts on the eighth night", () => {
    for (const night of seq(8).map((i) => i + 1)) {
      const left = seq(night).map((i) => 8 - night + i);
      const right = seq(night).reverse();
      for (const order of [left, right]) {
        for (let i = 0; i <= night; i++)
          expect(
            rows(night, order, order.slice(0, i)).some(
              (row) => row.join() === order.join(),
            ),
          ).toBe(true);
      }
    }
    expect(rows(3, [0, 1, 2], [0])).toEqual([]);
    expect(rows(4, [0, 7], [])).toEqual([]);
    expect(rows(8, seq(8), [0, 1, 7])).toEqual([]);
    expect(straight([1, 1, 1, 1, 2, 1, 1, 1, 1])).toBe(true);
    expect(straight([2, 2, 2, 2, 2, 2, 2, 2, 2])).toBe(false);
  });
  test("a stamp requires evidence, including tradition for birds", () => {
    const animal = (id: string) => creatures.find((c) => c.art === id)!;
    expect(verdict(animal("pig"), [])).toBe(null);
    expect(verdict(animal("pig"), [0])).toBe(null);
    expect(verdict(animal("pig"), [1])).toBe(false);
    expect(verdict(animal("salmon"), [1])).toBe(true);
    expect(verdict(animal("shark"), [0])).toBe(null);
    expect(verdict(animal("bird_unknown"), seq(4))).toBe(null);
    expect(verdict(animal("bird_unknown"), seq(5))).toBe(false);
    expect(verdict(animal("rooster"), seq(5))).toBe(true);
  });
  test("a single booklet covers the meal, respecting measures, order of drinks and swallowed foods", () => {
    expect(booklet([["bread"], ["egg"]], 2)).toEqual(["ברכת המזון"]);
    expect(booklet([["grapes"], ["apple"], ["egg"]], 2)).toEqual([
      "על העץ",
      "בורא נפשות",
    ]);
    expect(booklet([["juice"], ["milk"]], 3)).toEqual(["על הגפן"]);
    expect(booklet([["water"], ["juice"]], 3)).toEqual([
      "בורא נפשות",
      "על הגפן",
    ]);
    expect(
      booklet(
        [
          ["water", "little"],
          ["cake", "slow"],
        ],
        3,
      ),
    ).toEqual(["לא מברכים"]);
    expect(booklet([["juice"], ["figs"]], 1)).toEqual(["מעין שלוש"]);
    expect(booklet([["rice"]], 3)).toEqual(["בורא נפשות"]);
  });
  test("two identical measures can be put next to either solid first", () => {
    const cards: [Tile, number][] = [
      [["כזית"], 0],
      [["כזית"], 1],
      [["רביעית"], 2],
    ];
    const placed = placeTile(cards, [0, 1, 2], [], 0, 1);
    expect(placed).toEqual([1, 0, 2]);
    expect(placeTile(cards, placed!, [0], 1, 1)).toBe(null);
    expect(placeTile(cards, placed!, [0], 1, 0)).toEqual(placed);
    expect(placeTile(cards, placed!, [0], 2, 0)).toBe(null);
  });
  test("doubt omits the blessing, the final deeds are interchangeable", () => {
    expect(years).toEqual([0, 0, 1, 0, 0, 1, 2]);
    expect(separation(1)).toEqual([[0], [1], [2], [3, 5]]);
    expect(separation(2)).toEqual([[0], [2], [3, 5]]);
    expect(separation(3)).toEqual([[0], [1], [2], [4, 5]]);
  });
  test("customs retain their distinct waiting periods and tekhelet patterns", () => {
    expect(waits).toEqual([6, 3, 1]);
    expect(ways.map((w) => w.ends)).toEqual([1, 2, 4, 2]);
    expect(ways[0].groups.join("")).toBe(`w${"b".repeat(19)}w`);
    expect(ways[1].groups.join("")).toBe("wbwbwbw".repeat(4));
    expect(ways[2].groups.join("")).toBe(`${"wwwbbb".repeat(3)}www`);
    expect(ways[3].groups.join("")).toBe(`${"wwwbbb".repeat(6)}www`);
  });
});
