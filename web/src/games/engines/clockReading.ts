import { Reading, spokenNumber } from "@/core/reading";

function phrase(...parts: Reading[]): Reading {
  return new Reading(
    parts.map((part) => part.spelling).join(" "),
    parts.map((part) => part.pronunciation).join(" "),
  );
}

function prefix(letter: string, sound: string, value: Reading) {
  return new Reading(
    `${letter}|${value.spelling}`,
    `${sound}|${value.pronunciation}`,
  );
}

const exact = new Reading("ב|דיוק", "be|dijˈuk");
const minutesWord = new Reading("ד|קות", "da|kˈot");
const quarter = new Reading("ר|בע", "ʁˈe|va");

function hourAndMinutes(hour: number, minute: number, literal: boolean) {
  const h = spokenNumber(hour);
  if (minute === 0) return phrase(h, exact);
  if (!literal) {
    if (minute === 15) return phrase(h, prefix("ו", "ve", quarter));
    if (minute === 30) return phrase(h, new Reading("ו|ח|צי", "va|χˈe|tsi"));
    if (minute > 30) {
      const until =
        minute === 45
          ? quarter
          : phrase(spokenNumber(60 - minute), minutesWord);
      return phrase(until, prefix("ל", "le", spokenNumber((hour % 12) + 1)));
    }
  }
  return phrase(h, prefix("ו", "ve", spokenNumber(minute)), minutesWord);
}

function period(hour: number) {
  if (hour < 5 || hour >= 22) return new Reading("ב|לי|לה", "ba|lˈaj|la");
  if (hour < 12) return new Reading("ב|בו|קר", "ba|bˈo|keʁ");
  if (hour < 14) return new Reading("ב|צה|ר|יים", "ba|tsoho|ʁˈa|jim");
  if (hour < 18)
    return new Reading("א|חר ה|צה|ר|יים", "ʔa|χˈaʁ ha|tsoho|ʁˈa|jim");
  return new Reading("ב|ע|רב", "ba|ʔˈe|ʁev");
}

// Compose the visible time and the offline voice together. The station sign
// must read its 24-hour value without giving away the 12-hour conversion.
export function clockReading(
  minutes: number,
  full = false,
  station = false,
): Reading {
  const normalized = ((minutes % 1440) + 1440) % 1440;
  const hour = Math.floor(normalized / 60);
  const base = hourAndMinutes(
    station ? hour : hour % 12 || 12,
    normalized % 60,
    station,
  );
  return full && !station ? phrase(base, period(hour)) : base;
}

export const dialInstructions = {
  read: new Reading("מה ה|ש|עה?", "mˈa ha|ʃa|ʔˈa"),
  set: new Reading("כוו|נו את ה|ש|עון", "kav|nˈu ʔet ha|ʃa|ʔˈon"),
  hours: new Reading(
    "ה|ני|חו את ה|ש|עות ב|מ|קו|מן",
    "ha|nˈi|χu ʔet ha|ʃa|ʔˈot bi|me|ko|mˈan",
  ),
  minutes: new Reading(
    "ה|ני|חו את ה|ד|קות ב|מ|קו|מן",
    "ha|nˈi|χu ʔet ha|da|kˈot bi|me|ko|mˈan",
  ),
  hands: new Reading("ה|ני|חו את ה|מ|חו|גים", "ha|nˈi|χu ʔet ha|ma|χu|ɡˈim"),
};

export function clockInstruction(
  action: "setting" | "fixing" | "station" | "hands",
  target: Reading,
) {
  switch (action) {
    case "station":
      return phrase(
        new Reading(
          "כוו|נו ש|עון של שתים עש|רה ש|עות ל|פי שלט ה|ת|ח|נה",
          "kav|nˈu ʃa|ʔˈon ʃˈel ʃtˈejm ʔes|ʁˈe ʃa|ʔˈot le|fˈi ʃˈelet ha|ta|χa|nˈa",
        ),
        target,
      );
    case "fixing":
      return phrase(
        new Reading(
          "תק|נו את ה|ש|עון כך ש|יר|אה",
          "tak|nˈu ʔet ha|ʃa|ʔˈon kˈaχ ʃe|jaʁ|ʔˈe",
        ),
        target,
      );
    case "hands":
      return phrase(dialInstructions.hands, target);
    case "setting":
      return phrase(dialInstructions.set, prefix("ל־", "le", target));
  }
}
