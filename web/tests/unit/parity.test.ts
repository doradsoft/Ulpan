import { describe, expect, test } from "bun:test";
import fs from "node:fs";
import path from "node:path";
import {
  DEFAULT_FILTER,
  buildHomeSections,
  computeCarouselLayout,
  filterEligibleCards,
} from "../../src/core/catalog";
import { DealHistory } from "../../src/core/dealHistory";
import {
  HEBREW_MONTHS_ENUM,
  HebrewDay,
  copyrightYears,
  hebrewYearLabel,
} from "../../src/core/hebrewCalendar";
import { Reading, spokenNumber } from "../../src/core/reading";
import type { CatalogData } from "../../src/core/types";
import { dealAddition } from "../../src/games/engines/AdditionFractionsEngine";
import { applyPrefixLockedTyping } from "../../src/games/engines/TypingEngine";
import { GAME_ENGINE_REGISTRY } from "../../src/games/registry";
import {
  VOICE_SAMPLE_RATE,
  buildApplauseSamples,
  buildNoaInputText,
  noaFrameIndex,
  postProcessNoaWaveform,
} from "../../src/speech/noaMath";

const {
  TISHRI,
  HESHVAN,
  KISLEV,
  TEVET,
  ADAR_1,
  ADAR,
  NISAN,
  IYAR,
  SIVAN,
  TAMUZ,
  AV,
  ELUL,
} = HEBREW_MONTHS_ENUM;

describe("HebrewDay & Israeli Parasha parity (Android ParashaTest vectors)", () => {
  const expectParasha = (
    y: number,
    m: number,
    d: number,
    ...readings: string[]
  ) => {
    const hd = new HebrewDay(y, m, d);
    expect(hd.parashot).toEqual(readings);
  };

  test("sundayThroughShabbatShareOneReading", () => {
    for (let day = 11; day <= 17; day += 1) {
      expectParasha(5786, HESHVAN, day, "VAYERA");
    }
    expectParasha(5786, HESHVAN, 18, "CHAYEI_SARA");
    expectParasha(5786, AV, 18, "EIKEV");
    expectParasha(5786, AV, 25, "REEH");
    expectParasha(5786, ELUL, 2, "SHOFTIM");
  });

  test("allSixIsraeliPairsOccurIn5786", () => {
    expectParasha(5786, ADAR, 25, "VAYAKHEL", "PEKUDEI");
    expectParasha(5786, IYAR, 1, "TAZRIA", "METZORA");
    expectParasha(5786, IYAR, 8, "ACHAREI_MOT", "KEDOSHIM");
    expectParasha(5786, IYAR, 22, "BEHAR", "BECHUKOTAI");
    expectParasha(5786, TAMUZ, 26, "MATOT", "MASEI");
    expectParasha(5786, ELUL, 23, "NITZAVIM", "VAYELECH");
  });

  test("leapYearHasTwoAdarsAndCanStillHavePairedReadings", () => {
    expectParasha(5787, ADAR_1, 6, "TERUMAH");
    expectParasha(5787, ADAR_1, 27, "VAYAKHEL");
    expectParasha(5787, ADAR, 4, "PEKUDEI");
    expectParasha(5787, IYAR, 1, "KEDOSHIM");
    expectParasha(5787, TAMUZ, 26, "MATOT", "MASEI");
    expect(() => new HebrewDay(5786, ADAR_1, 1)).toThrow();
  });

  test("israelResumesAfterSevenDaysOfPesachAndOneDayOfShavuot", () => {
    expectParasha(5778, NISAN, 15);
    expectParasha(5778, NISAN, 22, "SHEMINI");
    expectParasha(5778, IYAR, 20, "BEHAR");
    expectParasha(5778, IYAR, 27, "BECHUKOTAI");
    expectParasha(5782, NISAN, 22, "ACHAREI_MOT");
    expectParasha(5782, TAMUZ, 24, "MATOT");
    expectParasha(5782, AV, 2, "MASEI");
    expectParasha(5786, NISAN, 17);
    expectParasha(5786, NISAN, 24, "SHEMINI");
    expectParasha(5786, SIVAN, 7, "NASO");
    expectParasha(5786, TAMUZ, 5, "CHUKAT");
    expectParasha(5786, TAMUZ, 12, "BALAK");
  });

  test("lateElulCanPointToHaazinuVayelechOrRoshHashana", () => {
    expectParasha(5784, ELUL, 29, "HAAZINU");
    expectParasha(5785, TISHRI, 3, "HAAZINU");
    expectParasha(5785, ADAR, 22, "VAYAKHEL");
    expectParasha(5785, ADAR, 29, "PEKUDEI");
    expectParasha(5785, ELUL, 27, "NITZAVIM");
    expectParasha(5785, ELUL, 29, "VAYELECH");
    expectParasha(5786, TISHRI, 5, "VAYELECH");
    expectParasha(5786, TISHRI, 12, "HAAZINU");
    expectParasha(5786, ELUL, 29);
    expectParasha(5787, TISHRI, 1);
    expectParasha(5787, TISHRI, 8, "HAAZINU");
  });

  test("festivalsReplaceTheWeeklyPortionAndSimchatTorahClosesTheCycleEvenMidweek", () => {
    expectParasha(5785, TISHRI, 10);
    expectParasha(5785, TISHRI, 17);
    expectParasha(5785, TISHRI, 22, "VEZOT_HABERACHA");
    expectParasha(5785, TISHRI, 23, "BERESHIT");
    expectParasha(5787, TISHRI, 15);
    expectParasha(5787, TISHRI, 16, "VEZOT_HABERACHA");
    expectParasha(5787, TISHRI, 22, "VEZOT_HABERACHA");
    expectParasha(5787, TISHRI, 29, "BERESHIT");
  });

  test("civilToHebrewConversionAndSimultaneousHanukkahTevet", () => {
    const rh5786 = HebrewDay.fromCivilDate(new Date(2025, 8, 23));
    expect([rh5786.year, rh5786.month, rh5786.day]).toEqual([5786, TISHRI, 1]);

    // 5785 has short Kislev (353 or 383? Wait: check 5784 which had 29-day Kislev!)
    const tevet3_5784 = new HebrewDay(5784, TEVET, 3);
    expect(tevet3_5784.occasions.has("HANUKKAH")).toBe(true);
    expect(tevet3_5784.occasions.has("TEVET")).toBe(true);

    const kislev25 = new HebrewDay(5786, KISLEV, 25);
    expect(kislev25.occasions.has("HANUKKAH")).toBe(true);
  });
});

describe("Copyright years", () => {
  test("Hebrew year labels", () => {
    expect(
      [5700, 5715, 5716, 5787, 5790, 5800, 5801].map(hebrewYearLabel),
    ).toEqual(["ת״ש", "תשט״ו", "תשט״ז", "תשפ״ז", "תש״צ", "ת״ת", "תת״א"]);
  });

  test("a range starts at Rosh Hashanah 5788", () => {
    const on = (day: number) =>
      copyrightYears(HebrewDay.fromCivilDate(new Date(2027, 9, day)).year);
    expect(on(1)).toBe("תשפ״ז");
    expect(on(2)).toBe("תשפ״ז - תשפ״ח");
  });
});

describe("Speech & Reading alignment parity", () => {
  test("syllable vs word highlighting by age band", () => {
    const r = new Reading("חב|רו כל עו|גה", "χab|ʁˈu kol ʔu|ɡˈa");
    expect(r.text).toBe("חברו כל עוגה");
    expect(r.syllables.length).toBe(5);
    expect(r.highlightAt(0, 1)).toEqual({ start: 0, end: 2 }); // LITTLE -> syllable
    expect(r.highlightAt(0, 2)).toEqual({ start: 0, end: 4 }); // BIG -> whole word "חברו"
  });

  test("leading boundary shift and hum boost on blanks", () => {
    expect(buildNoaInputText("קמץ", "kamˈats")).toBe(" kamˈats.");
    expect(buildNoaInputText("מה השעה?", "mˈa haʃaʔˈa")).toBe(" mˈa haʃaʔˈa?");
    expect(noaFrameIndex(0)).toBe(2);

    const r = new Reading("דני הלך ___ הביתה", "dˈani halˈaχ mmm habˈajta");
    const raw = new Float32Array(1000).fill(0.1);
    // Quiet hum in middle span [300, 700)
    for (let i = 300; i < 700; i += 1) raw[i] = 0.02;
    const spans = [
      { start: 0, end: 150 },
      { start: 150, end: 300 },
      { start: 300, end: 700 },
      { start: 700, end: 1000 },
    ];
    const processed = postProcessNoaWaveform(raw, r.text, r.syllables, spans);
    // Center of hum span should be boosted relative to unboosted 0.02 * (0.9003/0.1) = ~0.18
    expect(Math.abs(processed[500])).toBeGreaterThan(0.35);

    const fullApplause = new Float32Array(VOICE_SAMPLE_RATE * 2).fill(0.5);
    const stageClip = buildApplauseSamples(fullApplause, "STAGE");
    expect(stageClip.length).toBe(Math.floor((VOICE_SAMPLE_RATE * 760) / 1000));
    expect(stageClip[0]).toBeCloseTo(0.4, 2); // 80% gain
    expect(stageClip[stageClip.length - 1]).toBe(0); // faded out
  });
});

describe("Home Series 3-state filtering & carousel math", () => {
  test("computeCarouselLayout honors narrow, ultra-narrow foldable, and wide caps", () => {
    expect(computeCarouselLayout(260).slots).toBe(2); // Foldable 280px cover floor
    expect(computeCarouselLayout(360).slots).toBe(2);
    expect(computeCarouselLayout(900).wide).toBe(true);
    expect(computeCarouselLayout(1300).cardWidth).toBeLessThanOrEqual(270);
  });

  test("3-state series rule: 0 omit, 1 single card, 2+ series card", () => {
    const catalog: CatalogData = {
      ages: [],
      topics: [{ id: "T1", category: "חשבון", name: "שברים" }],
      cards: [
        {
          id: "G1",
          title: "משחק 1",
          subtitle: "א",
          progress: "לוח",
          levels: [1, 2],
          topics: ["T1"],
          dates: [],
          portions: [],
          art: "logo_fractions",
          fill: "FFE2D5",
          edge: "DA9379",
          screen: "Math",
        },
        {
          id: "G2",
          title: "משחק 2",
          subtitle: "ב",
          progress: "לוח",
          levels: [2, 3],
          topics: ["T1"],
          dates: [],
          portions: [],
          art: "logo_scales",
          fill: "FFE2D5",
          edge: "DA9379",
          screen: "Math",
        },
      ],
      series: [
        {
          id: "S1",
          title: "סדרה",
          subtitle: "תת",
          art: "logo_fractions",
          fill: "FFE2D5",
          edge: "DA9379",
          games: ["G1", "G2"],
        },
      ],
    };
    const day = new HebrewDay(5786, TISHRI, 5);
    // Age 2 -> both match -> 1 Series card
    const both = filterEligibleCards(
      catalog,
      { ...DEFAULT_FILTER, age: 2 },
      day,
      { dates: [], portions: [] },
    );
    const secBoth = buildHomeSections(catalog, both, {
      ...DEFAULT_FILTER,
      age: 2,
    });
    expect(secBoth[0].rows[0].items[0].kind).toBe("series");

    // Age 1 -> only G1 matches -> 1 regular game card
    const one = filterEligibleCards(
      catalog,
      { ...DEFAULT_FILTER, age: 1 },
      day,
      { dates: [], portions: [] },
    );
    const secOne = buildHomeSections(catalog, one, {
      ...DEFAULT_FILTER,
      age: 1,
    });
    expect(secOne[0].rows[0].items[0].kind).toBe("game");

    // Age 0 -> 0 match -> section omitted
    const zero = filterEligibleCards(
      catalog,
      { ...DEFAULT_FILTER, age: 0 },
      day,
      { dates: [], portions: [] },
    );
    expect(
      buildHomeSections(catalog, zero, { ...DEFAULT_FILTER, age: 0 }),
    ).toEqual([]);
    DealHistory.resetForTests();
  });
});

describe("TYPING prefix-lock & exported catalog parity", () => {
  test("applyPrefixLockedTyping locks correct prefix, allows at most 1 wrong scalar, strips niqqud, and rejects >48 UTF-16 proposals", () => {
    // Strip niqqud & lock correct prefix
    const s1 = applyPrefixLockedTyping("שבת", 0, "שַׁב", "");
    expect(s1).toEqual({ draft: "שב", lockedLen: 2, hasWrongChar: false });

    // Cannot delete locked prefix
    const s2 = applyPrefixLockedTyping("שבת", s1.lockedLen, "ש", s1.draft);
    expect(s2).toEqual({ draft: "שב", lockedLen: 2, hasWrongChar: false });

    // At most one wrong char retained after locked prefix
    const s3 = applyPrefixLockedTyping("שבת", s2.lockedLen, "שבםל", s2.draft);
    expect(s3).toEqual({ draft: "שבם", lockedLen: 2, hasWrongChar: true });

    // Deleting the wrong char restores clean locked prefix
    const s4 = applyPrefixLockedTyping("שבת", s3.lockedLen, "שב", s3.draft);
    expect(s4).toEqual({ draft: "שב", lockedLen: 2, hasWrongChar: false });

    // Over 48 UTF-16 units ignored
    const huge = `שבת${"א".repeat(60)}`;
    const s5 = applyPrefixLockedTyping("שבת", s4.lockedLen, huge, s4.draft);
    expect(s5).toEqual({ draft: "שב", lockedLen: 2, hasWrongChar: false });
  });

  test("every shared lesson has a board on the web and no extra games are registered", () => {
    const catalogPath = path.resolve(
      process.cwd(),
      "public/generated/data/catalog.json",
    );
    const catalog = JSON.parse(
      fs.readFileSync(catalogPath, "utf8"),
    ) as CatalogData;
    const ids = catalog.cards.map((c) => c.id).sort();
    expect(Object.keys(GAME_ENGINE_REGISTRY).sort()).toEqual(ids);
    const rows = buildHomeSections(catalog, catalog.cards, DEFAULT_FILTER);
    const reachable = rows.flatMap((section) =>
      section.rows.flatMap((row) =>
        row.items.flatMap((item) =>
          item.kind === "game"
            ? [item.card.id]
            : item.matchingGames.map((c) => c.id),
        ),
      ),
    );
    expect([...new Set(reachable)].sort()).toEqual(ids);
  });
});

describe("Native illustrated and numeric addition", () => {
  test("five distinct deals obey each band's operand, total and answer limits", () => {
    const heb = JSON.parse(
      fs.readFileSync(
        path.resolve("public/generated/data/hebrew.json"),
        "utf8",
      ),
    );
    for (const level of [0, 1, 2, 3] as const)
      for (const numbers of [false, true]) {
        const [minSum, maxSum, lo, hi] = [
          [2, 5, 1, 4],
          [4, 10, 1, 7],
          numbers ? [20, 99, 10, 89] : [11, 18, 1, 10],
          numbers ? [200, 999, 100, 899] : [19, 30, 4, 15],
        ][level];
        for (let run = 0; run < 12; run++) {
          const rounds = dealAddition(
            level,
            numbers,
            new HebrewDay(5786, ADAR, 25),
            heb,
          );
          expect(rounds.length).toBe(5);
          expect(new Set(rounds.map((r) => r.symbol)).size).toBe(5);
          expect(
            new Set(
              rounds.map(({ a, b }) =>
                level ? a + b : [a, b].sort().join("+"),
              ),
            ).size,
          ).toBe(5);
          for (const { a, b, choices } of rounds) {
            expect(
              a + b >= minSum &&
                a + b <= maxSum &&
                Math.min(a, b) >= lo &&
                Math.max(a, b) <= hi,
            ).toBe(true);
            expect(choices.filter((v) => v === a + b).length).toBe(1);
            expect(new Set(choices).size).toBe([2, 3, 4, 4][level]);
            expect(choices.every((v) => v >= 1 && v <= maxSum)).toBe(true);
          }
        }
      }
  });
  test("read-along covers three-digit numerals and the compound forms", () => {
    expect(spokenNumber(12).text).toBe("שתים עשרה");
    expect(spokenNumber(203).text).toBe("מאתיים ושלוש");
    expect(spokenNumber(319).text).toBe("שלוש מאות ותשע עשרה");
    expect(spokenNumber(999).text).toBe("תשע מאות תשעים ותשע");
    for (let i = 1; i <= 999; i++)
      expect(spokenNumber(i).syllables.length).toBe(
        spokenNumber(i).sounds.length,
      );
  });
});
