import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  applyPrefixLockedTyping,
  englishRows,
  hebrewRows,
  insertedText,
} from "../../src/games/engines/writing";

test("all letter keys have a spoken name including each distinct final form", () => {
  const { letterNames } = JSON.parse(
    readFileSync("public/generated/data/languages.json", "utf8"),
  );
  for (const [rows, alphabet, names] of [
    [hebrewRows, "אבגדהוזחטיכלמנסעפצקרשתךםןףץ", letterNames.HEBREW],
    [englishRows, "abcdefghijklmnopqrstuvwxyz", letterNames.ENGLISH],
  ] as const) {
    expect(Array.from(rows.join("")).sort()).toEqual(
      Array.from(alphabet).sort(),
    );
    for (const ch of alphabet) {
      expect(names[ch].marked.length).toBeGreaterThan(0);
      expect(names[ch].ipa.length).toBeGreaterThan(0);
    }
  }
  for (const ch of "ךםןףץ")
    expect(letterNames.HEBREW[ch].marked.replaceAll("|", "")).toContain(
      "סופית",
    );
});

test("Hebrew accepts pointing and outside whitespace but keeps internal separators and exact finals", () => {
  expect(
    applyPrefixLockedTyping("יום טוב", 0, " \u200Fי֣וֹם טוֹב\u200E  ", ""),
  ).toEqual({
    draft: "יום טוב",
    lockedLen: 7,
    hasWrongChar: false,
  });
  expect(applyPrefixLockedTyping("יום טוב", 3, "יום ", "יום").draft).toBe(
    "יום ",
  );
  expect(applyPrefixLockedTyping("יום־טוב", 0, "יום־טוב", "").lockedLen).toBe(
    7,
  );
  expect(applyPrefixLockedTyping("יום־טוב", 0, "יום טוב", "")).toEqual({
    draft: "יום ",
    lockedLen: 3,
    hasWrongChar: true,
  });
  expect(applyPrefixLockedTyping("יום", 0, "יומ", "").hasWrongChar).toBe(true);
});

test("a wrong scalar blocks typing and replacement until removed, even when pasting a correction", () => {
  const wrong = applyPrefixLockedTyping("מים", 1, "מ🐳ים", "מ");
  expect(wrong).toEqual({ draft: "מ🐳", lockedLen: 1, hasWrongChar: true });
  expect(applyPrefixLockedTyping("מים", 1, "מים", wrong.draft)).toEqual(wrong);
  expect(applyPrefixLockedTyping("מים", 1, "", wrong.draft).draft).toBe("מ");
  expect(applyPrefixLockedTyping("מים", 1, "מים", "מ").lockedLen).toBe(3);
});

test("speech follows committed insertions only, including repeats and mid-word replacements", () => {
  expect(insertedText("", "apple")).toBe("apple");
  expect(insertedText("aple", "apple")).toBe("p");
  expect(insertedText("apple", "apple")).toBe("");
  expect(insertedText("apple", "ale")).toBe("");
  expect(insertedText("aple", "axle")).toBe("x");
  expect(insertedText("שר", "שער")).toBe("ע");
  expect(insertedText("ש", "ש🐳")).toBe("🐳");
});
