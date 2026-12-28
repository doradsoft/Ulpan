import type { Metadata } from "next";
import type { AgeGuidance, CardMeta, CatalogData, SeriesMeta } from "./types";

export const SITE_URL =
  process.env.NEXT_PUBLIC_SITE_URL || "https://ulpan.games";
export const PLAY_URL =
  "https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw";
export const APP_STORE_URL = "https://apps.apple.com/il/app/id6849685047";
const SITE_NAME = "אולפן";

// What parents and teachers call the games of each category in catalog.json.
const KINDS: Record<string, string> = {
  חשבון: "משחק חשבון",
  "יום-יום": "משחק למידה",
  עברית: "משחק בעברית",
  תורה: "משחק תורה",
  הסטוריה: "משחק היסטוריה",
  לוגיקה: "משחק חשיבה",
  מדעים: "משחק מדעים",
  גאוגרפיה: "משחק גאוגרפיה",
  ביולוגיה: "משחק ביולוגיה",
  כימיה: "משחק כימיה",
  טקסונומיה: "משחק טבע",
  אלקטרוניקה: "משחק אלקטרוניקה",
  "לימוד שפות": "משחק אנגלית",
};

export const gamePath = (card: CardMeta) => `/game/${card.id.toLowerCase()}/`;
export const seriesPath = (series: SeriesMeta) =>
  `/series/${series.id.toLowerCase()}/`;

/** The category that Home files the game under first. */
export function gameCategory(card: CardMeta, catalog: CatalogData): string {
  const topic = catalog.topics.find((t) => t.id === card.topics[0]);
  if (!topic || !KINDS[topic.category]) {
    throw new Error(`No search wording for the category of ${card.id}`);
  }
  return topic.category;
}

const sentence = (text: string) => (/[?!.]$/.test(text) ? text : `${text}.`);

/** Such as "מגיל שלוש וחצי עד גיל עשר וחצי". The levels of a game are consecutive. */
export function gameAges(card: CardMeta, ages: AgeGuidance[]): string {
  const youngest = ages[Math.min(...card.levels)].description;
  const last = Math.max(...card.levels);
  if (youngest === ages[last].description) return youngest;
  const from = youngest.split(" עד ")[0];
  return last === ages.length - 1
    ? `${from} ומעלה`
    : `${from} עד ${ages[last].description.split(" עד ")[1]}`;
}

/** Schema.org's form of the same ages, such as 3.5-10.5 or 3.5- */
export function gameAgeRange(card: CardMeta, ages: AgeGuidance[]): string {
  const bounds = (level: number) =>
    ages[level].range.replaceAll("½", ".5").replace("+", "–").split("–");
  return `${bounds(Math.min(...card.levels))[0]}-${bounds(Math.max(...card.levels))[1]}`;
}

export function gameTitle(card: CardMeta, catalog: CatalogData): string {
  const youngest = Math.min(...card.levels);
  const audience =
    youngest === 3 ? "לנוער" : youngest === 2 ? "לילדים ולנוער" : "לילדים";
  const kind = KINDS[gameCategory(card, catalog)];
  return `${card.title}${card.title.endsWith("?") ? "" : ":"} ${kind} ${audience}`;
}

export function gameDescription(card: CardMeta, catalog: CatalogData): string {
  return `${sentence(card.subtitle)} ${KINDS[gameCategory(card, catalog)]} ${gameAges(card, catalog.ages)}, עם קריינות והסבר קצר. משחקים בדפדפן, בלי הרשמה ובלי פרסומות.`;
}

export function pageMetadata({
  title,
  absoluteTitle = false,
  description,
  path,
  image = "/og/home.jpg",
}: {
  title: string;
  absoluteTitle?: boolean;
  description: string;
  path: string;
  image?: string;
}): Metadata {
  return {
    title: absoluteTitle ? { absolute: title } : title,
    description,
    alternates: { canonical: path },
    openGraph: {
      type: "website",
      locale: "he_IL",
      siteName: SITE_NAME,
      title,
      description,
      url: path,
      images: [{ url: image, width: 1200, height: 630 }],
    },
    twitter: { card: "summary_large_image" },
  };
}

const PUBLISHER = {
  "@type": "Organization",
  "@id": "https://dorad.fyi/#organization",
  name: "DoradSoft",
  url: "https://dorad.fyi/",
};

export function siteJsonLd(description: string) {
  return {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "WebSite",
        "@id": `${SITE_URL}/#website`,
        url: `${SITE_URL}/`,
        name: SITE_NAME,
        alternateName: ["Ulpan", "ulpan.games"],
        inLanguage: "he",
        publisher: PUBLISHER,
      },
      {
        "@type": "SoftwareApplication",
        "@id": `${SITE_URL}/#app`,
        url: `${SITE_URL}/`,
        name: SITE_NAME,
        alternateName: "Ulpan",
        description,
        image: `${SITE_URL}/generated/icons/icon-512.png`,
        inLanguage: "he",
        applicationCategory: "EducationalApplication",
        operatingSystem: "Web, Android 8.0+, iOS 17.0+",
        isAccessibleForFree: true,
        offers: { "@type": "Offer", price: 0, priceCurrency: "ILS" },
        downloadUrl: [PLAY_URL, APP_STORE_URL],
        publisher: PUBLISHER,
      },
    ],
  };
}

const breadcrumbs = (steps: Array<[name: string, path: string]>) => ({
  "@type": "BreadcrumbList",
  itemListElement: steps.map(([name, path], i) => ({
    "@type": "ListItem",
    position: i + 1,
    name,
    item: SITE_URL + path,
  })),
});

export function gameJsonLd(
  card: CardMeta,
  catalog: CatalogData,
  series: SeriesMeta | undefined,
) {
  const url = SITE_URL + gamePath(card);
  return {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": ["Game", "LearningResource"],
        "@id": `${url}#game`,
        url,
        name: card.title,
        description: card.subtitle,
        image: `${SITE_URL}/og/${card.id.toLowerCase()}.jpg`,
        inLanguage: "he",
        learningResourceType: "Game",
        typicalAgeRange: gameAgeRange(card, catalog.ages),
        about: catalog.topics
          .filter((t) => card.topics.includes(t.id))
          .map((t) => t.name),
        isAccessibleForFree: true,
        isPartOf: { "@id": `${SITE_URL}/#website` },
        publisher: PUBLISHER,
      },
      breadcrumbs([
        [SITE_NAME, "/"],
        ...(series
          ? [[series.title, seriesPath(series)] as [string, string]]
          : []),
        [card.title, gamePath(card)],
      ]),
    ],
  };
}

export function seriesJsonLd(series: SeriesMeta, cards: CardMeta[]) {
  return {
    "@context": "https://schema.org",
    "@graph": [
      {
        "@type": "ItemList",
        name: series.title,
        description: series.subtitle,
        itemListElement: cards.map((card, i) => ({
          "@type": "ListItem",
          position: i + 1,
          name: card.title,
          url: SITE_URL + gamePath(card),
        })),
      },
      breadcrumbs([
        [SITE_NAME, "/"],
        [series.title, seriesPath(series)],
      ]),
    ],
  };
}
