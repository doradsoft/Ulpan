import { expect, test } from "bun:test";
import { existsSync } from "node:fs";
import manifest from "../../public/generated/asset-manifest.json";
import dictionary from "../../public/generated/data/word_art.json";
import { answerPictures, wordPictures } from "../../src/core/wordArt";

test("word pictures prefer the exact expression and match only reviewed whole forms", () => {
  const forms = {
    תפוח: "apple",
    תפוחים: "apple",
    מים: "water",
    פנס: "flashlight",
    "תפוח מים": "phrase",
  };
  expect(wordPictures("תַּ|פּוּחַ מַיִם!", forms)).toEqual(["phrase"]);
  expect(wordPictures("הנה תַּ|פּוּחַ, תפוחים... מַיִם ופנס", forms)).toEqual([
    "apple",
    "water",
  ]);
  expect(wordPictures("מים, פנס, תפוח", forms)).toEqual([
    "water",
    "flashlight",
  ]);
  expect(wordPictures("שמיים והתפוח ומים", forms)).toEqual([]);
  expect(wordPictures("___!?־", forms)).toEqual([]);
  expect(wordPictures("", forms)).toEqual([]);
  expect(wordPictures("תַּפּוּחַ")).toEqual(["object_apple"]);
  expect(wordPictures("מַ|יִם")).toEqual(["object_vocab_water"]);
});

test("one short illustration per option, or none at all", () => {
  expect(answerPictures(["תפוח מים", "כדור", "פנס"])).toEqual([
    "object_apple",
    "object_ball",
    "object_flashlight",
  ]);
  expect(answerPictures(["מים", "___"])).toEqual([]);
  expect(answerPictures(["מים", "תפוח ".repeat(7)])).toEqual([]);
});

test("all reviewed illustrations are part of the generated offline assets", () => {
  expect(Object.hasOwn(manifest, "data/word_art.json")).toBe(true);
  for (const stem of new Set(Object.values(dictionary))) {
    const filename = `art/${stem}.webp`;
    expect(Object.hasOwn(manifest, filename)).toBe(true);
    expect(existsSync(`public/generated/${filename}`)).toBe(true);
  }
});
