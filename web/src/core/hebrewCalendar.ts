export const HEBREW_MONTHS_ENUM = {
  TISHRI: 0,
  HESHVAN: 1,
  KISLEV: 2,
  TEVET: 3,
  SHEVAT: 4,
  ADAR_1: 5,
  ADAR: 6,
  NISAN: 7,
  IYAR: 8,
  SIVAN: 9,
  TAMUZ: 10,
  AV: 11,
  ELUL: 12,
} as const;

export const PARASHA_IDS = [
  "BERESHIT",
  "NOACH",
  "LECH_LECHA",
  "VAYERA",
  "CHAYEI_SARA",
  "TOLDOT",
  "VAYETZEI",
  "VAYISHLACH",
  "VAYESHEV",
  "MIKETZ",
  "VAYIGASH",
  "VAYECHI",
  "SHEMOT",
  "VAERA",
  "BO",
  "BESHALACH",
  "YITRO",
  "MISHPATIM",
  "TERUMAH",
  "TETZAVEH",
  "KI_TISA",
  "VAYAKHEL",
  "PEKUDEI",
  "VAYIKRA",
  "TZAV",
  "SHEMINI",
  "TAZRIA",
  "METZORA",
  "ACHAREI_MOT",
  "KEDOSHIM",
  "EMOR",
  "BEHAR",
  "BECHUKOTAI",
  "BAMIDBAR",
  "NASO",
  "BEHAALOTCHA",
  "SHLACH",
  "KORACH",
  "CHUKAT",
  "BALAK",
  "PINCHAS",
  "MATOT",
  "MASEI",
  "DEVARIM",
  "VAETCHANAN",
  "EIKEV",
  "REEH",
  "SHOFTIM",
  "KI_TETZE",
  "KI_TAVO",
  "NITZAVIM",
  "VAYELECH",
  "HAAZINU",
  "VEZOT_HABERACHA",
] as const;

export const OCCASION_ORDER = [
  "SUKKOT",
  "SIMCHAT_TORAH",
  "HANUKKAH",
  "PESACH",
  "TEVET",
  "ADAR",
  "JERUSALEM_DAY",
  "SHAVUOT",
  "THREE_WEEKS",
  "HIGH_HOLIDAYS",
] as const;

const DEFAULT_OCCASION_LABELS: Record<string, string> = {
  SUKKOT: "סוכות",
  SIMCHAT_TORAH: "שמחת תורה",
  HANUKKAH: "חנוכה",
  PESACH: "פסח",
  TEVET: "עשרה בטבת",
  ADAR: "אדר",
  JERUSALEM_DAY: "יום ירושלים",
  SHAVUOT: "שבועות",
  THREE_WEEKS: "שלושת השבועות",
  HIGH_HOLIDAYS: "ימים נוראים",
};

const HEBREW_DAYS = [
  "",
  "א׳",
  "ב׳",
  "ג׳",
  "ד׳",
  "ה׳",
  "ו׳",
  "ז׳",
  "ח׳",
  "ט׳",
  "י׳",
  "י״א",
  "י״ב",
  "י״ג",
  "י״ד",
  "ט״ו",
  "ט״ז",
  "י״ז",
  "י״ח",
  "י״ט",
  "כ׳",
  "כ״א",
  "כ״ב",
  "כ״ג",
  "כ״ד",
  "כ״ה",
  "כ״ו",
  "כ״ז",
  "כ״ח",
  "כ״ט",
  "ל׳",
];

/** A year without its thousands, such as תשפ״ז for 5787. */
export function hebrewYearLabel(year: number): string {
  const rest = year % 1000;
  const hundreds = Math.floor(rest / 100);
  const tail = rest % 100;
  // 15 and 16 are written ט״ו and ט״ז.
  const special = tail === 15 || tail === 16;
  const tens = special ? 0 : Math.floor(tail / 10);
  const units = special ? "" : ["", ..."אבגדהוזחט"][tail % 10];
  const letters = [
    "ת".repeat(Math.floor(hundreds / 4)),
    ["", ..."קרש"][hundreds % 4],
    ["", ..."יכלמנסעפצ"][tens],
    special ? (tail === 15 ? "טו" : "טז") : units,
  ].join("");
  return letters.length > 1
    ? `${letters.slice(0, -1)}״${letters.slice(-1)}`
    : `${letters}׳`;
}

export const FIRST_COPYRIGHT_YEAR = 5787;

/** The first year alone, then a range once a later Hebrew year begins. */
export function copyrightYears(year: number): string {
  const first = hebrewYearLabel(FIRST_COPYRIGHT_YEAR);
  return year > FIRST_COPYRIGHT_YEAR
    ? `${first} - ${hebrewYearLabel(year)}`
    : first;
}

export function isHebrewLeapYear(year: number): boolean {
  return (((7 * year + 1) % 19) + 19) % 19 < 7;
}

/** Elapsed days from the Sunday before the first molad, with 1,080 parts per hour. */
export function hebrewNewYearElapsedDays(year: number): number {
  const months = Math.floor((235 * year - 234) / 19);
  const hour = 1080;
  const molad = 5 * hour + 204 + months * (708 * hour + 793);
  let date = 1 + Math.floor(molad / (24 * hour));
  const time = molad % (24 * hour);
  if (
    time >= 18 * hour ||
    (date % 7 === 2 && !isHebrewLeapYear(year) && time >= 9 * hour + 204) ||
    (date % 7 === 1 && isHebrewLeapYear(year - 1) && time >= 15 * hour + 589)
  ) {
    date += 1;
  }
  const dow = date % 7;
  return dow === 0 || dow === 3 || dow === 5 ? date + 1 : date;
}

function monthLengths(year: number): {
  months: number[];
  start: number;
  next: number;
  shortKislev: boolean;
} {
  const start = hebrewNewYearElapsedDays(year);
  const next = hebrewNewYearElapsedDays(year + 1);
  const length = next - start;
  const shortKislev = length % 10 === 3;
  const months = [
    30, // 0 Tishri
    length % 10 === 5 ? 30 : 29, // 1 Heshvan
    shortKislev ? 29 : 30, // 2 Kislev
    29, // 3 Tevet
    30, // 4 Shevat
    length > 355 ? 30 : 0, // 5 Adar I (0 in common year)
    29, // 6 Adar / Adar II
    30, // 7 Nisan
    29, // 8 Iyar
    30, // 9 Sivan
    29, // 10 Tamuz
    30, // 11 Av
    29, // 12 Elul
  ];
  return { months, start, next, shortKislev };
}

function computeIsraeliReadings(
  month: number,
  day: number,
  months: number[],
  start: number,
  next: number,
): string[] {
  if (month === 0 && day === 22) return ["VEZOT_HABERACHA"];
  const prefixDays = months.slice(0, month).reduce((a, b) => a + b, 0);
  const today = start + prefixDays + day - 1;
  const shabbat = today + 6 - (today % 7);
  const ordinal = shabbat - (shabbat >= next ? next : start) + 1;
  if (ordinal <= 22) {
    if (
      ordinal === 1 ||
      ordinal === 2 ||
      ordinal === 10 ||
      (ordinal >= 15 && ordinal <= 21)
    ) {
      return [];
    }
    if (ordinal === 22) return ["VEZOT_HABERACHA"];
    if (ordinal === 5 || ordinal === 6) return ["VAYELECH"];
    return ["HAAZINU"];
  }
  const nisanStart = months.slice(0, 7).reduce((a, b) => a + b, 0);
  const pesach = start + nisanStart + 14;
  if (shabbat >= pesach && shabbat <= pesach + 6) return [];

  let index = Math.floor((ordinal - 23) / 7) - (shabbat > pesach ? 1 : 0);
  const pairs: string[] = [];
  if (months[5] === 0) {
    if (start % 7 !== 4 || pesach % 7 !== 0) pairs.push("VAYAKHEL");
    pairs.push("TAZRIA", "ACHAREI_MOT");
    if (pesach % 7 !== 6) pairs.push("BEHAR");
  }
  if (months[5] === 0 || start % 7 === 6 || pesach % 7 === 4)
    pairs.push("MATOT");
  if (next % 7 === 4 || next % 7 === 6) pairs.push("NITZAVIM");

  for (const first of pairs) {
    const at = PARASHA_IDS.indexOf(first as (typeof PARASHA_IDS)[number]);
    if (at < 0 || index < at) break;
    if (index === at) return [first, PARASHA_IDS[index + 1]];
    index += 1;
  }
  return [PARASHA_IDS[index]];
}

// Anchor: 1 Tishri 5786 === Gregorian 2025-09-23 (Tuesday).
const ANCHOR_UTC_DAYS = Math.floor(Date.UTC(2025, 8, 23) / 86_400_000);
const ANCHOR_HEBREW_ELAPSED = hebrewNewYearElapsedDays(5786);
const GREGORIAN_TO_HEBREW_OFFSET = ANCHOR_HEBREW_ELAPSED - ANCHOR_UTC_DAYS;

export class HebrewDay {
  readonly year: number;
  readonly month: number;
  readonly day: number;
  readonly parashot: string[];
  readonly occasions: Set<string>;

  constructor(year: number, month: number, day: number) {
    if (!Number.isInteger(year) || year < 1 || year > 99999) {
      throw new RangeError(`Invalid Hebrew year: ${year}`);
    }
    const { months, start, next, shortKislev } = monthLengths(year);
    if (month < 0 || month >= months.length || day < 1 || day > months[month]) {
      throw new RangeError(`Invalid Hebrew date: ${year}/${month}/${day}`);
    }
    this.year = year;
    this.month = month;
    this.day = day;
    this.parashot = computeIsraeliReadings(month, day, months, start, next);

    const dates = new Set<string>();
    if (month === 0 && day >= 11 && day <= 21) dates.add("SUKKOT");
    if (month === 0 && day === 22) dates.add("SIMCHAT_TORAH");
    if (
      (month === 2 && day >= 25) ||
      (month === 3 && day <= (shortKislev ? 3 : 2))
    ) {
      dates.add("HANUKKAH");
    }
    if (month === 7 && day >= 9 && day <= 21) dates.add("PESACH");
    if (month === 3 && day >= 3 && day <= 10) dates.add("TEVET");
    if ((month === 4 && day === 30) || month === 5 || month === 6)
      dates.add("ADAR");
    if (month === 8 && day === 28) dates.add("JERUSALEM_DAY");
    if (month === 9 && day === 6) dates.add("SHAVUOT");
    if ((month === 10 && day >= 17) || (month === 11 && day <= 9))
      dates.add("THREE_WEEKS");
    if (
      (month === 11 && day === 30) ||
      month === 12 ||
      (month === 0 && day <= 10)
    ) {
      dates.add("HIGH_HOLIDAYS");
    }
    this.occasions = dates;
  }

  static fromCivilDate(civil: Date = new Date()): HebrewDay {
    const utcDays = Math.floor(
      Date.UTC(civil.getFullYear(), civil.getMonth(), civil.getDate()) /
        86_400_000,
    );
    const elapsed = utcDays + GREGORIAN_TO_HEBREW_OFFSET;
    let year = 5786 + Math.floor((elapsed - ANCHOR_HEBREW_ELAPSED) / 365.2468);
    while (hebrewNewYearElapsedDays(year + 1) <= elapsed) year += 1;
    while (hebrewNewYearElapsedDays(year) > elapsed) year -= 1;

    const { months, start } = monthLengths(year);
    let rem = elapsed - start;
    for (let m = 0; m < months.length; m += 1) {
      const len = months[m];
      if (len === 0) continue;
      if (rem < len) {
        return new HebrewDay(year, m, rem + 1);
      }
      rem -= len;
    }
    throw new Error(`Could not resolve HebrewDay for ${civil.toISOString()}`);
  }

  static today(): HebrewDay {
    return HebrewDay.fromCivilDate(new Date());
  }

  matches(dates: string[], portions: string[]): boolean {
    if (dates.includes("*")) return this.occasions.size > 0;
    if (portions.includes("*")) return this.parashot.length > 0;
    return (
      dates.some((d) => this.occasions.has(d)) ||
      portions.some((p) => this.parashot.includes(p))
    );
  }

  formatSummary(labels: Record<string, string> = {}): string {
    const monthNames = [
      "תשרי",
      "חשוון",
      "כסלו",
      "טבת",
      "שבט",
      "אדר א׳",
      isHebrewLeapYear(this.year) ? "אדר ב׳" : "אדר",
      "ניסן",
      "אייר",
      "סיוון",
      "תמוז",
      "אב",
      "אלול",
    ];
    const parts = [`${HEBREW_DAYS[this.day]} ב${monthNames[this.month]}`];
    const firstOcc = OCCASION_ORDER.find((o) => this.occasions.has(o));
    if (firstOcc) {
      const title =
        labels[firstOcc] ?? DEFAULT_OCCASION_LABELS[firstOcc] ?? firstOcc;
      if (firstOcc === "ADAR") {
        if (this.day === 30) parts.push("ראש חודש אדר");
      } else {
        const early =
          (firstOcc === "TEVET" && this.day < 10) ||
          ((firstOcc === "PESACH" || firstOcc === "SUKKOT") && this.day < 15);
        parts.push(early ? `לקראת ${title}` : title);
      }
    }
    if (this.parashot.length > 0) {
      const pNames = this.parashot.map((p) => labels[p] ?? p);
      parts.push(`פרשת ${pNames.join("־")}`);
    }
    return parts.join("  ·  ");
  }
}

export function preferMatching<T>(
  items: readonly T[],
  day: HebrewDay | null | undefined,
  matches: (item: T, day: HebrewDay) => boolean,
  rng: () => number = Math.random,
): T[] {
  const mixed = shuffleArray(items, rng);
  if (!day) return mixed;
  return [
    ...mixed.filter((x) => matches(x, day)),
    ...mixed.filter((x) => !matches(x, day)),
  ];
}

export function shuffleArray<T>(
  items: readonly T[],
  rng: () => number = Math.random,
): T[] {
  const arr = [...items];
  for (let i = arr.length - 1; i > 0; i -= 1) {
    const j = Math.floor(rng() * (i + 1));
    [arr[i], arr[j]] = [arr[j], arr[i]];
  }
  return arr;
}
