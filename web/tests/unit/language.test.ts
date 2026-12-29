import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  DEFAULT_FILTER,
  buildHomeSections,
  filterEligibleCards,
} from "../../src/core/catalog";
import { HebrewDay, PARASHA_IDS } from "../../src/core/hebrewCalendar";
import { languageRoutes, selectedLanguage } from "../../src/core/languages";
import { Reading, lookupReading } from "../../src/core/reading";
import {
  getServerCatalog,
  getServerStudyUnits,
} from "../../src/core/serverData";
import type { HebrewCurriculumJson } from "../../src/games/clientData";
import {
  type LanguagePack,
  languageDeal,
  reviewExercises,
  sentenceMatches,
  spellingMatches,
  spellingMeaning,
} from "../../src/games/engines/language";
import { localVoice } from "../../src/speech/localVoice";
import { buildNoaInputText, tokenizeNoaInput } from "../../src/speech/noaMath";

const packs: LanguagePack[] = JSON.parse(
  readFileSync("public/generated/data/languages.json", "utf8"),
).languages;
const pack = packs.find((p) => p.id === "ENGLISH")!;
const ids = ["LANG_DAILY", "LANG_TALK", "LANG_TORAH"];

describe("English pack", () => {
  test("the bundled English voice covers every target and tile without reusing Hebrew clips", () => {
    const model = JSON.parse(
      readFileSync("public/generated/audio/noa.json", "utf8"),
    );
    expect(pack.speaker).toBe("ljspeech");
    expect(model.speaker_id_map[pack.speaker!]).toBe(1);
    const prompts = new Set([
      ...pack.daily.map((item) => item.text),
      ...pack.parasha.map((item) => item.text),
      ...pack.conversation.flatMap(({ text }) => [text, ...text.split(" ")]),
    ]);
    for (const text of prompts) {
      const ipa = pack.pronunciations?.[text];
      if (!ipa) throw new Error(`Missing pronunciation for ${text}`);
      const reading = new Reading(text, ipa, undefined, pack.speaker);
      expect(reading.sounds.length).toBe(reading.words.length);
      expect(reading.key === new Reading(text, ipa).key).toBe(false);
      const input = buildNoaInputText(text, ipa, pack.speaker);
      expect(input.at(-2) === " ").toBe(!ipa.includes(" "));
      expect(
        tokenizeNoaInput(input, model.phoneme_id_map).length,
      ).toBeGreaterThan(4);
    }
  });

  test("additional packs resolve by their own card IDs, deck names and labels", () => {
    const other = {
      ...pack,
      id: "EXTRA",
      label: "נוספת",
      cards: { daily: "HOUSE", conversation: "DISCUSS", parasha: "WEEK" },
    };
    const routes = languageRoutes([pack, other]);
    expect(routes.get("DISCUSS")?.id).toBe(other.id);
    expect(routes.get("LANG_TORAH")?.id).toBe(pack.id);
    expect(
      selectedLanguage(
        { primary: pack.label, secondary: other.label },
        other.label,
      ),
    ).toBe(true);
    expect(languageDeal(other, "HOUSE", 2, [])[0].target.source).toBe(
      undefined,
    );
    expect(!!languageDeal(other, "WEEK", 2, [])[0].target.source).toBe(true);
    expect(languageDeal(other, "DISCUSS", 2, [])[0].kind).toBe("sentence");
    expect(languageDeal(other, "LANG_TALK", 2, [])).toEqual([]);
    expect(() => languageRoutes([pack, pack])).toThrow();
  });

  test("the catalog, study units, local images and Hebrew previews ship together", () => {
    const manifest = JSON.parse(
      readFileSync("public/generated/asset-manifest.json", "utf8"),
    );
    const hebrew: HebrewCurriculumJson = JSON.parse(
      readFileSync("public/generated/data/hebrew.json", "utf8"),
    );
    expect(pack.locale).toBe("en-US");
    expect(pack.rtl).toBe(false);
    const cards = getServerCatalog().cards.filter((c) => ids.includes(c.id));
    expect(cards.length).toBe(3);
    for (const card of cards) {
      expect(card.levels).toEqual(card.id === "LANG_TALK" ? [2, 3] : [1, 2, 3]);
      expect(typeof getServerStudyUnits()[card.id]?.title).toBe("string");
    }
    for (const pool of [pack.daily, pack.parasha, pack.conversation]) {
      expect(new Set(pool.map((item) => item.text)).size).toBe(pool.length);
      expect(pool.length).toBeGreaterThanOrEqual(5);
      for (const item of pool) {
        expect(typeof manifest[`art/${item.art}.webp`]).toBe("string");
      }
    }
    for (const item of pack.parasha) {
      expect(PARASHA_IDS).toContain(item.portion);
      expect(!!item.source).toBe(true);
    }
    for (const text of [
      ...Object.values(pack.instructions),
      ...[...pack.daily, ...pack.parasha].map((item) => item.he),
      ...pack.conversation.flatMap((phrase) =>
        phrase.text.split(" ").map((word) => phrase.meanings![word]),
      ),
    ]) {
      expect(lookupReading(text, hebrew.readings, hebrew.answers)?.text).toBe(
        text,
      );
    }
  });

  test("Only a known submitted spelling gets its Hebrew meaning, independent of the expected word", () => {
    for (const word of [...pack.daily, ...pack.parasha])
      expect(spellingMeaning(pack, ` ${word.text.toUpperCase()} `)).toBe(
        word.he,
      );
    expect(spellingMeaning(pack, "a private unknown spelling")).toBe(undefined);
    expect(spellingMeaning(pack, "  ")).toBe(undefined);
  });

  test("either language selection enables each eligible game once for random play", () => {
    const all = [...ids, "LANG_ROOM", "LANG_SHOP", "LANG_STORY"].sort();
    const catalog = getServerCatalog();
    const list = (
      primary: string,
      secondary: string | null,
      age: 0 | 1 | 2,
    ) => {
      const filter = {
        ...DEFAULT_FILTER,
        languages: { primary, secondary },
        age,
      };
      const cards = filterEligibleCards(catalog, filter, HebrewDay.today(), {
        dates: [],
        portions: [],
      });
      const sections = buildHomeSections(catalog, cards, filter);
      expect(cards.some((c) => !ids.includes(c.id))).toBe(true);
      const languageCards = cards.filter((c) => all.includes(c.id));
      if (!languageCards.length) {
        expect(
          sections.find((s) => s.category === "לימוד שפות")?.rows.length ?? 0,
        ).toBe(0);
      }
      return languageCards.map((c) => c.id).sort();
    };
    expect(list("אנגלית", null, 2)).toEqual(all);
    expect(list("ערבית", "אנגלית", 2)).toEqual(all);
    expect(list("ערבית", "רוסית", 2)).toEqual([]);
    expect(list("אנגלית", null, 0)).toEqual([]);
    expect(list("אנגלית", null, 1)).toEqual(
      all.filter((id) => id !== "LANG_TALK"),
    );
  });

  test("match distinct pictures before spelling the same words in another order", () => {
    for (const id of ["LANG_DAILY", "LANG_TORAH"]) {
      for (const level of [1, 2, 3] as const) {
        const count = level + 2;
        const weekly = pack.parasha[0].portion!;
        const openings = new Set<string>();
        for (let seed = 0; seed < 24; seed++) {
          let draw = seed + 1;
          const stages = languageDeal(pack, id, level, [weekly], () => {
            draw = (draw * 16807) % 2147483647;
            return draw / 2147483647;
          });
          openings.add(stages[0].target.text);
          expect(stages.length).toBe(level === 1 ? 3 : count * 2);
          const pictures = stages.slice(0, count);
          const words = pictures.map((s) => s.target.text);
          expect(new Set(words).size).toBe(count);
          if (id === "LANG_TORAH")
            expect(pictures.some((s) => s.target.portion === weekly)).toBe(
              true,
            );
          for (const stage of pictures) {
            if (stage.kind !== "picture") throw new Error("Expected picture");
            expect(stage.choices.length).toBe(level + 1);
            expect(new Set(stage.choices.map((c) => c.art)).size).toBe(
              level + 1,
            );
            expect(
              stage.choices.filter((c) => c.text === stage.target.text).length,
            ).toBe(1);
          }
          if (level > 1) {
            const spelling = stages.slice(count);
            expect(spelling.every((s) => s.kind === "spell")).toBe(true);
            const next = spelling.map((s) => s.target.text);
            expect(words.join() === next.join()).toBe(false);
            expect(words.sort()).toEqual(next.sort());
          }
        }
        expect(openings.size).toBeGreaterThan(1);
      }
    }
    expect(spellingMatches("  AppLE ", "apple")).toBe(true);
    expect(spellingMatches("apple!", "apple")).toBe(false);
  });

  test("review each distinct missed exercise once, even when two target the same word", () => {
    const main = languageDeal(pack, "LANG_DAILY", 2, []);
    const picture = main[0];
    const spelling = main.find(
      (s) => s.kind === "spell" && s.target === picture.target,
    )!;
    const review = reviewExercises(
      pack,
      [picture, picture, spelling],
      () => 0.999,
    );
    expect(review.map((s) => s.kind)).toEqual(["spell", "picture"]);
    expect(review.every((s) => s.target === picture.target)).toBe(true);
  });

  test("word order preserves punctuation and either identical tile is valid", () => {
    for (const level of [2, 3] as const) {
      const stages = languageDeal(pack, "LANG_TALK", level, []);
      expect(new Set(stages.map((s) => s.target.text)).size).toBe(level + 2);
      for (const stage of stages) {
        if (stage.kind !== "sentence") throw new Error("Expected sentence");
        expect(stage.tiles.join(" ") === stage.target.text).toBe(false);
        expect(stage.tiles.slice().sort()).toEqual(
          stage.target.text.split(" ").sort(),
        );
      }
    }
    const repeated = {
      kind: "sentence" as const,
      target: { text: "One by one by one.", he: "אחד אחד", art: "" },
      tiles: ["by", "one.", "One", "one", "by"],
    };
    expect(sentenceMatches(repeated, [2, 0, 3, 4, 1])).toBe(true);
    expect(sentenceMatches(repeated, [2, 4, 3, 0, 1])).toBe(true);
    expect(sentenceMatches(repeated, [2, 0, 3, 0, 1])).toBe(false);
    expect(sentenceMatches(repeated, [2, 0, 3, 4])).toBe(false);
  });

  test("the locale is preferred but only on-device voices are eligible", () => {
    const voice = (lang: string, localService: boolean) =>
      ({ lang, localService }) as SpeechSynthesisVoice;
    const remote = voice("en-US", false);
    const gb = voice("en-GB", true);
    const us = voice("en-US", true);
    expect(localVoice([remote, voice("he-IL", true)], "en-US")).toBe(undefined);
    expect(localVoice([remote, gb], "en-US")).toBe(gb);
    expect(localVoice([remote, gb, us], "en-US")).toBe(us);
  });
});
