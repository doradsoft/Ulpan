import { shuffleArray } from "@/core/hebrewCalendar";
import type { LanguageDeck, LanguageIndexEntry } from "@/core/languages";
import type { Level } from "@/core/types";
import type { LanguageVoice } from "@/speech/WebBoardReader";

export interface LanguageItem {
  text: string;
  he: string;
  meanings?: Record<string, string>;
  art: string;
  source?: string;
  portion?: string;
}

export interface LanguagePack extends LanguageIndexEntry, LanguageVoice {
  instructions: Record<LanguageExercise["kind"], string>;
  rtl: boolean;
  daily: LanguageItem[];
  parasha: LanguageItem[];
  conversation: LanguageItem[];
}

export type LanguageExercise =
  | { kind: "picture"; target: LanguageItem; choices: LanguageItem[] }
  | { kind: "spell"; target: LanguageItem }
  | { kind: "sentence"; target: LanguageItem; tiles: string[] };

type Random = () => number;

export function spellingMatches(text: string, target: string) {
  return text.trim().toLowerCase() === target.toLowerCase();
}

/** Never send a learner's free-form draft to speech or substitute the expected answer. */
export function spellingMeaning(pack: LanguagePack, draft: string) {
  return [...pack.daily, ...pack.parasha].find((item) =>
    spellingMatches(draft, item.text),
  )?.he;
}

export function sentenceMatches(
  exercise: Extract<LanguageExercise, { kind: "sentence" }>,
  order: readonly number[],
) {
  return (
    order.length === exercise.tiles.length &&
    new Set(order).size === order.length &&
    order.every((i) => exercise.tiles[i] !== undefined) &&
    order.map((i) => exercise.tiles[i]).join(" ") === exercise.target.text
  );
}

function rearrange<T>(input: readonly T[], rng: Random): T[] {
  const result = shuffleArray(input, rng);
  if (result.every((v, i) => v === input[i])) {
    const other = result.findIndex((value) => value !== result[0]);
    if (other > 0) [result[0], result[other]] = [result[other], result[0]];
  }
  return result;
}

function picture(
  pool: readonly LanguageItem[],
  target: LanguageItem,
  count: number,
  rng: Random,
): LanguageExercise {
  const choices = [target];
  for (const item of shuffleArray(pool, rng)) {
    if (
      choices.some(
        (c) => c.art === item.art || c.text === item.text || c.he === item.he,
      )
    )
      continue;
    choices.push(item);
    if (choices.length === count) break;
  }
  return { kind: "picture", target, choices: shuffleArray(choices, rng) };
}

function sentence(target: LanguageItem, rng: Random): LanguageExercise {
  return {
    kind: "sentence",
    target,
    tiles: rearrange(target.text.split(/\s+/), rng),
  };
}

export function languageDeal(
  pack: LanguagePack,
  id: string,
  level: Level,
  parashot: readonly string[],
  rng: Random = Math.random,
): LanguageExercise[] {
  const deck = (Object.keys(pack.cards) as LanguageDeck[]).find(
    (key) => pack.cards[key] === id,
  );
  if (!deck || level === 0 || (deck === "conversation" && level === 1))
    return [];
  const count = level + 2;
  if (deck === "conversation") {
    return shuffleArray(pack.conversation, rng)
      .slice(0, count)
      .map((item) => sentence(item, rng));
  }

  const pool = pack[deck];
  const weekly = (item: LanguageItem) =>
    item.portion && parashot.includes(item.portion);
  const priority = shuffleArray(pool, rng).sort(
    (a, b) => Number(!!weekly(b)) - Number(!!weekly(a)),
  );
  // Favor this week's stories without always starting with the same word.
  const words = shuffleArray(priority.slice(0, count), rng);
  const pictures = words.map((word) => picture(pool, word, level + 1, rng));
  if (level === 1) return pictures;
  const spelling = rearrange(words, rng).map(
    (target): LanguageExercise => ({
      kind: "spell",
      target,
    }),
  );
  return [...pictures, ...spelling];
}

export function reviewExercises(
  pack: LanguagePack,
  missed: readonly LanguageExercise[],
  rng: Random = Math.random,
): LanguageExercise[] {
  return rearrange([...new Set(missed)], rng).map((exercise) => {
    const { target } = exercise;
    if (exercise.kind === "picture") {
      return picture(
        target.portion ? pack.parasha : pack.daily,
        target,
        exercise.choices.length,
        rng,
      );
    }
    if (exercise.kind === "sentence") return sentence(target, rng);
    return exercise;
  });
}
