import type { Level } from "./types";

export interface CharRange {
  start: number; // inclusive
  end: number; // exclusive
}

function parseMarkedRanges(marked: string): CharRange[] {
  let index = 0;
  const result: CharRange[] = [];
  for (const part of marked.split(" ")) {
    for (const syllable of part.split("|")) {
      if (syllable.length > 0) {
        result.push({ start: index, end: index + syllable.length });
        index += syllable.length;
      }
    }
    index += 1; // space separator
  }
  return result;
}

export class Reading {
  readonly text: string;
  readonly ipa: string;
  readonly spelling: string;
  readonly pronunciation: string;
  readonly cue?: string;
  readonly syllables: CharRange[];
  readonly sounds: CharRange[];
  readonly words: CharRange[];

  constructor(spelling: string, pronunciation: string, cue?: string) {
    this.spelling = spelling;
    this.pronunciation = pronunciation;
    this.text = spelling.replace(/\|/g, "");
    this.ipa = pronunciation.replace(/\|/g, "");
    this.cue = cue;
    this.syllables = parseMarkedRanges(spelling);
    this.sounds = parseMarkedRanges(pronunciation);
    this.words = parseMarkedRanges(this.text);
  }

  get key(): string {
    return `${this.text}\u0000${this.ipa}\u0000${this.cue ?? ""}`;
  }

  highlightAt(
    syllableIndex: number,
    level: Level,
    byLetter = false,
  ): CharRange | null {
    const syl = this.syllables[syllableIndex];
    if (!syl) return null;
    if (byLetter || level < 2) return syl;
    const word = this.words.find(
      (w) => syl.start >= w.start && syl.start < w.end,
    );
    return word ?? syl;
  }

  static spelled(display: string, names: Reading[]): Reading {
    const parts: string[] = [];
    const ipas: string[] = [];
    let cursor = 0;
    let nameIdx = 0;
    for (const ch of display) {
      if (ch === " " || ch === "״" || ch === '"') {
        cursor += 1;
        continue;
      }
      const r = names[nameIdx];
      if (r) {
        parts.push(ch);
        ipas.push(r.ipa.replace(/ /g, ","));
        nameIdx += 1;
      }
      cursor += 1;
    }
    void cursor;
    return new Reading(parts.join(" "), ipas.join(" "));
  }
}

export function lookupReading(
  text: string,
  readingsMap?: Record<string, [string, string]>,
  answersMap?: Record<string, [string, string]>,
): Reading | null {
  const clean = text.replace(/\|/g, "").trim();
  const direct = readingsMap?.[clean] ?? answersMap?.[clean];
  if (direct) {
    return new Reading(direct[0], direct[1]);
  }
  return null;
}

const SPOKEN_DIGITS: Array<[string, string]> = [
  ["א|פס", "ʔˈe|fes"],
  ["א|חת", "ʔa|χˈat"],
  ["ש|תיים", "ʃtˈa|jim"],
  ["ש|לוש", "ʃa|lˈoʃ"],
  ["אר|בע", "ʔaʁ|bˈa"],
  ["ח|מש", "χa|mˈeʃ"],
  ["שש", "ʃˈeʃ"],
  ["ש|בע", "ʃˈe|va"],
  ["ש|מו|נה", "ʃmo|nˈe"],
  ["ת|שע", "tˈe|ʃa"],
  ["ע|שר", "ʔˈe|seʁ"],
  ["א|חת עש|רה", "ʔa|χˈat ʔes|ʁˈe"],
  ["ש|תים עש|רה", "ʃtˈejm ʔes|ʁˈe"],
];

export function spokenNumber(
  n: number,
  readingsMap?: Record<string, [string, string]>,
  answersMap?: Record<string, [string, string]>,
): Reading {
  const str = String(n);
  const found = lookupReading(str, readingsMap, answersMap);
  if (found) return found;
  if (n >= 0 && n < SPOKEN_DIGITS.length) {
    const [sp, ip] = SPOKEN_DIGITS[n];
    return new Reading(str, ip.replace(/\|/g, ""));
  }
  if (n < 0) {
    const pos = spokenNumber(-n, readingsMap, answersMap);
    return new Reading(str, `mˈinus ${pos.ipa}`);
  }
  return new Reading(str, SPOKEN_DIGITS[0][1].replace(/\|/g, ""));
}
