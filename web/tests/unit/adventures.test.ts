import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { languageCards } from "../../src/core/languages";
import {
  getServerCatalog,
  getServerStudyUnits,
} from "../../src/core/serverData";
import {
  type AdventurePack,
  adventureDeal,
  basketMatches,
  opener,
  placementMatches,
  storyMatches,
} from "../../src/games/engines/adventures/deal";
import { GAME_ENGINE_REGISTRY } from "../../src/games/registry";

const pack: AdventurePack = JSON.parse(
  readFileSync("public/generated/data/adventures.json", "utf8"),
).languages[0];

describe("English in context", () => {
  test("all three catalog routes, local artwork, study units and speech cues are bundled", () => {
    const manifest = JSON.parse(
      readFileSync("public/generated/asset-manifest.json", "utf8"),
    );
    const { readings } = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    for (const instruction of [
      "הניחו את החפץ במקום המתאים",
      "הכינו את הסל ללקוח",
      "בחרו את התמונה המתאימה",
      "סדרו את התמונות לפי הסיפור",
    ]) {
      expect(readings[instruction][0].replaceAll("|", "")).toBe(instruction);
    }
    for (const card of Object.values(pack.cards)) {
      expect(languageCards.get(card)?.id).toBe(pack.id);
      expect(GAME_ENGINE_REGISTRY[card]).toBe("adventure");
      expect(
        getServerCatalog().cards.find((c) => c.id === card)?.levels,
      ).toEqual([1, 2, 3]);
      expect(typeof getServerStudyUnits()[card]?.title).toBe("string");
    }
    const scenes = pack.stories.flatMap((s) => s.scenes);
    for (const item of [...pack.words, ...scenes])
      expect(readings[item.he]?.[0].replaceAll("|", "")).toBe(item.he);
    for (const stem of [
      "lang_room_bg",
      "lang_table",
      "lang_customer",
      ...[...pack.words, ...scenes].map((word) => word.art),
    ]) {
      expect(typeof manifest[`art/${stem}.webp`]).toBe("string");
    }
    const ids = new Set(pack.words.map((w) => w.id));
    for (const line of [...pack.shop, ...pack.room])
      expect(ids.has(line.item)).toBe(true);
    expect(pack.speaker).toBe("ljspeech");
    for (const text of [
      "on",
      "under",
      "next to",
      "Which item?",
      "How many?",
      ...[...pack.words, ...pack.room, ...scenes].map((word) => word.text),
      ...pack.stories.flatMap((s) => [s.question, s.title]),
      ...pack.shop.flatMap((s) => [s.text, s.which, s.howMany]),
    ]) {
      expect(pack.pronunciations[text]?.trim().length).toBeGreaterThan(0);
    }
  });

  test("the room scores both dimensions, baskets accept only exact quantities in any order", () => {
    for (const line of pack.room) {
      expect(placementMatches(line, line.item, line.place)).toBe(true);
      expect(placementMatches(line, "other", line.place)).toBe(false);
      expect(
        placementMatches(line, line.item, line.place === "on" ? "under" : "on"),
      ).toBe(false);
    }
    for (const line of pack.shop) {
      const other = pack.shop.find((l) => l.item !== line.item)!;
      const lines = [line, other];
      const exact = lines.flatMap((l) => Array(l.count).fill(l.item)).reverse();
      expect(basketMatches(lines, exact)).toBe(true);
      expect(basketMatches(lines, exact.slice(1))).toBe(false);
      expect(basketMatches(lines, [...exact, "extra"])).toBe(false);
      expect(basketMatches(lines, [...exact.slice(1), line.item])).toBe(false);
    }
  });

  test("every story has a single pictured answer and one complete chronological solution", () => {
    for (const story of pack.stories) {
      const order = story.scenes.map((scene) => scene.item);
      expect(new Set(order).size).toBe(3);
      expect(order).toContain(story.answer);
      expect(story.questionHe.length).toBeGreaterThan(0);
      expect(storyMatches(story, order)).toBe(true);
      expect(storyMatches(story, order.slice(0, 2))).toBe(false);
      expect(storyMatches(story, [...order].reverse())).toBe(false);
      expect(storyMatches(story, [order[0], order[0], order[2]])).toBe(false);
    }
  });

  test("seeded deals vary openings, use every level's item and round limits and stay solvable", () => {
    let state = 927;
    const rng = () => {
      state = (state * 16807) % 2147483647;
      return state / 2147483647;
    };
    for (const card of Object.values(pack.cards)) {
      expect(adventureDeal(pack, card, 0, rng)).toEqual([]);
      for (const level of [1, 2, 3] as const) {
        const starts = new Set<string>();
        for (let i = 0; i < 12; i++) {
          const boards = adventureDeal(pack, card, level, rng);
          starts.add(opener(boards[0]));
          expect(boards.length).toBe(
            level + (card === pack.cards.story ? 1 : 2),
          );
          expect(new Set(boards.map(opener)).size).toBe(boards.length);
          for (const board of boards) {
            if (board.kind === "story") {
              const story = board.story;
              expect(board.options.map((scene) => scene.item)).toContain(
                story.answer,
              );
              expect(
                storyMatches(
                  story,
                  board.tiles.map((s) => s.item),
                ),
              ).toBe(false);
              continue;
            }
            const ids = board.tray.map((w) => w.id);
            expect(new Set(ids).size).toBe(level + 1);
            expect(board.lines.length).toBe(level === 3 ? 2 : 1);
            expect(new Set(board.lines.map((line) => line.item)).size).toBe(
              board.lines.length,
            );
            for (const line of board.lines) expect(ids).toContain(line.item);
            if (board.kind === "room") {
              const places = board.lines.map((line) => line.place);
              expect(new Set(places).size).toBe(places.length);
              if (level === 1) expect(places.includes("next")).toBe(false);
            } else {
              expect(
                board.lines.every(
                  (line) => line.count >= 1 && line.count <= level + 1,
                ),
              ).toBe(true);
              expect(
                ids.every((id) => pack.shop.some((line) => line.item === id)),
              ).toBe(true);
            }
          }
        }
        expect(starts.size).toBeGreaterThan(1);
      }
    }
  });
});
