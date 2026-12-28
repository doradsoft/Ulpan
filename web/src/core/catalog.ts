import type { HebrewDay } from "./hebrewCalendar";
import {
  availableLanguages,
  hasLanguageLessons,
  languageCards,
  selectedLanguage,
} from "./languages";
import type {
  CardMeta,
  CatalogData,
  GameFilterState,
  Level,
  LibraryRowItem,
  SeriesMeta,
  TopicMeta,
} from "./types";

export const DEFAULT_FILTER: GameFilterState = {
  seasonal: false,
  age: null,
  selectedTopics: [],
  languages: { primary: "אנגלית", secondary: null },
};

export const LEARNING_LANGUAGES = [
  ...new Set([
    "אנגלית",
    "ערבית",
    "צרפתית",
    "רוסית",
    "ספרדית",
    "אמהרית",
    ...availableLanguages,
  ]),
];

export interface PictureCalendarUnion {
  dates: string[];
  portions: string[];
}

export function resolveCardCalendar(
  card: CardMeta,
  picturesUnion: PictureCalendarUnion,
): { dates: string[]; portions: string[] } {
  const dates = card.dates.includes("@pictures")
    ? picturesUnion.dates
    : card.dates;
  const portions = card.portions.includes("@pictures")
    ? picturesUnion.portions
    : card.portions;
  return { dates, portions };
}

export function cardMatchesFilter(
  card: CardMeta,
  filter: GameFilterState,
  today: HebrewDay,
  picturesUnion: PictureCalendarUnion,
  implementedIds?: ReadonlySet<string>,
): boolean {
  if (implementedIds && !implementedIds.has(card.id)) return false;
  const pack = languageCards.get(card.id);
  if (pack && !selectedLanguage(filter.languages, pack.label)) return false;
  if (filter.age !== null && !card.levels.includes(filter.age)) return false;
  if (
    filter.selectedTopics.length > 0 &&
    !card.topics.some((t) => filter.selectedTopics.includes(t))
  ) {
    return false;
  }
  if (filter.seasonal) {
    const { dates, portions } = resolveCardCalendar(card, picturesUnion);
    const matchesDate = dates.includes("*")
      ? today.occasions.size > 0
      : dates.some((d) => today.occasions.has(d));
    const matchesPortion = portions.includes("*")
      ? today.parashot.length > 0
      : portions.some((p) => today.parashot.includes(p));
    if (!matchesDate && !matchesPortion) return false;
  }
  return true;
}

export function filterEligibleCards(
  catalog: CatalogData,
  filter: GameFilterState,
  today: HebrewDay,
  picturesUnion: PictureCalendarUnion,
  implementedIds?: ReadonlySet<string>,
): CardMeta[] {
  // PHYSICS and LOW_VOLTAGE share a single ELECTRIC_POWER entry in catalog.cards already;
  // deduplicate by id so cross-listed games are never double-weighted in random play.
  const seen = new Set<string>();
  const out: CardMeta[] = [];
  for (const card of catalog.cards) {
    if (
      !seen.has(card.id) &&
      cardMatchesFilter(card, filter, today, picturesUnion, implementedIds)
    ) {
      seen.add(card.id);
      out.push(card);
    }
  }
  return out;
}

function searchText(text: string) {
  return text
    .normalize("NFD")
    .replace(/\p{M}/gu, "")
    .trim()
    .replace(/\s+/gu, " ")
    .toLowerCase();
}

// Search the same distinct, eligible cards as random play, before series grouping.
export function searchGameTitles(cards: readonly CardMeta[], query: string) {
  const part = searchText(query);
  return part
    ? cards.filter((card) => searchText(card.title).includes(part))
    : cards;
}

export interface SubjectSection {
  category: string;
  rows: Array<{ topic: TopicMeta; items: LibraryRowItem[] }>;
}

/**
 * Build Home subject sections & topic rows preserving topic table order and
 * applying the 3-state Series grouping rule from spec.md:
 * - 0 matching games in series for this row -> omit series
 * - 1 matching game -> render as regular single game card
 * - 2+ matching games -> render one Series card at the position of its first member
 */
export function buildHomeSections(
  catalog: CatalogData,
  eligibleCards: readonly CardMeta[],
  filter: GameFilterState,
): SubjectSection[] {
  const eligibleById = new Map(eligibleCards.map((c) => [c.id, c]));
  const seriesByGame = new Map<string, SeriesMeta>();
  for (const s of catalog.series) {
    for (const gid of s.games) {
      seriesByGame.set(gid, s);
    }
  }

  const sectionsMap = new Map<
    string,
    Array<{ topic: TopicMeta; items: LibraryRowItem[] }>
  >();
  const categoryOrder: string[] = [];

  for (const topic of catalog.topics) {
    if (
      filter.selectedTopics.length > 0 &&
      !filter.selectedTopics.includes(topic.id)
    ) {
      continue;
    }
    // Keep the picker reachable even when neither selected language has lessons.
    if (
      topic.category === "לימוד שפות" &&
      !sectionsMap.has(topic.category) &&
      (filter.selectedTopics.length > 0 ||
        !hasLanguageLessons(filter.languages))
    ) {
      sectionsMap.set(topic.category, []);
      categoryOrder.push(topic.category);
    }
    const rowCards = eligibleCards.filter((c) => c.topics.includes(topic.id));
    if (rowCards.length === 0) continue;

    const rowCardIds = new Set(rowCards.map((c) => c.id));
    const emittedSeries = new Set<string>();
    const items: LibraryRowItem[] = [];

    for (const card of rowCards) {
      const ser = seriesByGame.get(card.id);
      if (!ser) {
        items.push({ kind: "game", card });
        continue;
      }
      if (emittedSeries.has(ser.id)) continue;
      emittedSeries.add(ser.id);

      // Keep series games that belong to this topic row and pass active filters, in series recommended order
      const matchingInRow = ser.games
        .filter((gid) => rowCardIds.has(gid))
        .map((gid) => eligibleById.get(gid)!)
        .filter(Boolean);

      if (matchingInRow.length === 0) continue;
      if (matchingInRow.length === 1) {
        items.push({ kind: "game", card: matchingInRow[0] });
      } else {
        items.push({
          kind: "series",
          series: ser,
          matchingGames: matchingInRow,
        });
      }
    }

    if (items.length === 0) continue;
    if (!sectionsMap.has(topic.category)) {
      sectionsMap.set(topic.category, []);
      categoryOrder.push(topic.category);
    }
    sectionsMap.get(topic.category)!.push({ topic, items });
  }

  return categoryOrder.map((category) => ({
    category,
    rows: sectionsMap.get(category)!,
  }));
}

/** Exact Home carousel slot formula from spec.md & Home.kt. */
export function computeCarouselLayout(
  usableWidthPx: number,
  wide = usableWidthPx >= 820,
): {
  wide: boolean;
  gap: number;
  slots: number;
  cardWidth: number;
} {
  const gap = wide ? 16 : 10;
  const minCard = wide ? 210 : 156;
  const slots = Math.max(
    2,
    Math.floor((usableWidthPx + gap) / (minCard + gap)),
  );
  const cardWidth = Math.min(
    270,
    Math.max(110, (usableWidthPx + gap) / slots - gap),
  );
  return { wide, gap, slots, cardWidth };
}

export function pickSupportedLevel(
  card: CardMeta,
  preferred: Level,
  filterAge: Level | null,
): Level {
  if (filterAge !== null && card.levels.includes(filterAge)) return filterAge;
  if (card.levels.includes(preferred)) return preferred;
  return (
    [...card.levels].sort(
      (a, b) => Math.abs(a - preferred) - Math.abs(b - preferred),
    )[0] ?? 2
  );
}
