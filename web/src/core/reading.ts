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
  readonly speaker: string;
  readonly syllables: CharRange[];
  readonly sounds: CharRange[];
  readonly words: CharRange[];

  constructor(
    spelling: string,
    pronunciation: string,
    cue?: string,
    speaker = "noa",
  ) {
    this.spelling = spelling;
    this.pronunciation = pronunciation;
    this.text = spelling.replace(/\|/g, "");
    this.ipa = pronunciation.replace(/\|/g, "");
    this.cue = cue;
    this.speaker = speaker;
    this.syllables = parseMarkedRanges(spelling);
    this.sounds = parseMarkedRanges(pronunciation);
    this.words = parseMarkedRanges(this.text);
  }

  get key(): string {
    return `${this.speaker}\u0000${this.spelling}\u0000${this.pronunciation}\u0000${this.cue ?? ""}`;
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

  /** One word of the line as its own utterance, so that it is heard whole and without the line's intonation. */
  word(index: number): Reading {
    const marks = /^[^\p{L}\p{N}]+|[^\p{L}\p{N}\p{M}]+$/gu;
    const spelling = this.spelling.split(" ")[index];
    const ipa = this.pronunciation.split(" ")[index].replace(/[.,!?;:]+$/, "");
    return new Reading(
      spelling.replace(marks, ""),
      ipa,
      undefined,
      this.speaker,
    );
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

// NumberReading.kt reads detached numerals independently of the pictured noun.
type SpokenPart = [string, string];
const units: SpokenPart[] = [
  ["א|חת", "ʔa|χˈat"],
  ["שת|יים", "ʃtˈa|jim"],
  ["ש|לוש", "ʃa|lˈoʃ"],
  ["אר|בע", "ʔˈaʁ|ba"],
  ["ח|מש", "χa|mˈeʃ"],
  ["שש", "ʃˈeʃ"],
  ["ש|בע", "ʃˈe|va"],
  ["שמו|נה", "ʃmˈo|ne"],
  ["ת|שע", "tˈe|ʃa"],
];
const tens: SpokenPart[] = [
  ["ע|שר", "ʔˈe|seʁ"],
  ["עש|רים", "ʔes|ʁˈim"],
  ["שלו|שים", "ʃlo|ʃˈim"],
  ["אר|ב|עים", "ʔaʁ|ba|ʔˈim"],
  ["ח|מי|שים", "χa|mi|ʃˈim"],
  ["שי|שים", "ʃi|ʃˈim"],
  ["שב|עים", "ʃiv|ʔˈim"],
  ["שמו|נים", "ʃmo|nˈim"],
  ["תש|עים", "tiʃ|ʔˈim"],
];

function compoundUnit(digit: number): SpokenPart {
  if (digit === 2) return ["שתים", "ʃtˈejm"];
  if (digit === 3) return ["שלוש", "ʃlˈoʃ"];
  return units[digit - 1];
}

export function spokenNumber(n: number): Reading {
  if (!Number.isInteger(n) || Math.abs(n) > 999)
    throw new RangeError("Numeral outside the lesson range");
  if (n === 0) return new Reading("א|פס", "ʔˈe|fes");
  if (n < 0) {
    const pos = spokenNumber(-n);
    return new Reading(`מינוס ${pos.spelling}`, `mˈinus ${pos.pronunciation}`);
  }
  const parts: SpokenPart[] = [];
  const hundreds = Math.floor(n / 100);
  if (hundreds === 1) parts.push(["מ|אה", "me|ʔˈa"]);
  if (hundreds === 2) parts.push(["מא|ת|יים", "ma|tˈa|jim"]);
  if (hundreds > 2) parts.push(compoundUnit(hundreds), ["מ|אות", "me|ʔˈot"]);
  const append = ([word, ipa]: SpokenPart, last: boolean) => {
    parts.push(parts.length && last ? [`ו|${word}`, `ve|${ipa}`] : [word, ipa]);
  };
  const rest = n % 100;
  const digit = n % 10;
  if (rest >= 11 && rest <= 19) {
    append(compoundUnit(digit), true);
    parts.push(["עש|רה", "ʔes|ʁˈe"]);
  } else {
    if (rest >= 10) append(tens[Math.floor(rest / 10) - 1], digit === 0);
    if (digit) append(units[digit - 1], true);
  }
  return new Reading(
    parts.map((p) => p[0]).join(" "),
    parts.map((p) => p[1]).join(" "),
  );
}
