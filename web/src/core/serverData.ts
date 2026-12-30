import fs from "node:fs";
import path from "node:path";
import type { PictureCalendarUnion } from "./catalog";
import type { CatalogData, StudyUnitEntry } from "./types";

const GEN_DIR = path.join(process.cwd(), "public", "generated");

function readJson<T>(relPath: string): T {
  const full = path.join(GEN_DIR, relPath);
  return JSON.parse(fs.readFileSync(full, "utf8")) as T;
}

let cachedCatalog: CatalogData | null = null;
let cachedStudy: Record<string, StudyUnitEntry> | null = null;
let cachedHebrewLabels: Record<string, string> | null = null;
let cachedPicturesUnion: PictureCalendarUnion | null = null;
let cachedVectorStems: Set<string> | null = null;

export function getServerCatalog(): CatalogData {
  if (!cachedCatalog) {
    cachedCatalog = readJson<CatalogData>("data/catalog.json");
  }
  return cachedCatalog;
}

/** What Ulpan is, in the words of the home page's description, the about page and llms.txt. */
export function getSiteDescription(): string {
  return `אולפן הוא אוסף של ${getServerCatalog().cards.length} משחקי למידה בעברית לילדים ולנוער, מגיל שנה וחצי ומעלה: קריאה וניקוד, חשבון, תורה ופרשת השבוע, אנגלית, מדעים וגאוגרפיה. עם קריינות, בלי הרשמה ובלי פרסומות.`;
}

export function getServerStudyUnits(): Record<string, StudyUnitEntry> {
  if (!cachedStudy) {
    cachedStudy = readJson<Record<string, StudyUnitEntry>>("data/study.json");
  }
  return cachedStudy;
}

export function getServerHebrewLabels(): Record<string, string> {
  if (!cachedHebrewLabels) {
    const heb = readJson<{ labels: Record<string, string> }>(
      "data/hebrew.json",
    );
    cachedHebrewLabels = heb.labels;
  }
  return cachedHebrewLabels;
}

export function getServerPicturesUnion(): PictureCalendarUnion {
  if (!cachedPicturesUnion) {
    const vis = readJson<{
      scenes: Array<{ dates: string[]; portions: string[] }>;
    }>("data/visual.json");
    const dates = new Set<string>();
    const portions = new Set<string>();
    for (const s of vis.scenes) {
      for (const d of s.dates) dates.add(d);
      for (const p of s.portions) portions.add(p);
    }
    cachedPicturesUnion = {
      dates: Array.from(dates),
      portions: Array.from(portions),
    };
  }
  return cachedPicturesUnion;
}

export function getServerVectorLogoStems(): string[] {
  if (!cachedVectorStems) {
    const artDir = path.join(GEN_DIR, "art");
    const files = fs.existsSync(artDir) ? fs.readdirSync(artDir) : [];
    cachedVectorStems = new Set(
      files.filter((f) => f.endsWith(".svg")).map((f) => f.slice(0, -4)),
    );
  }
  return Array.from(cachedVectorStems);
}

export function getServerCreditsData(): Array<{ title: string; text: string }> {
  const sections: Array<{ title: string; text: string }> = [];
  const gatesPath = path.join(GEN_DIR, "data", "gates.txt");
  if (fs.existsSync(gatesPath)) {
    sections.push({
      title: "מקורות, איורים וקריינות",
      text: fs.readFileSync(gatesPath, "utf8"),
    });
  }
  const licDir = path.join(GEN_DIR, "licenses");
  for (const [file, label] of [
    ["AlHeperek.txt", "Al HaPerek Font License"],
    ["GveretLevin.txt", "Gveret Levin Font License (SIL OFL)"],
    ["FlipBook.txt", "DoradSoft Flip Book (MIT License)"],
    ["Siddur.txt", "מקורות הסידור"],
    ["onnxruntime-web-LICENSE", "ONNX Runtime Web (MIT License)"],
    ["onnxruntime-LICENSE", "ONNX Runtime License"],
  ]) {
    const p = path.join(licDir, file);
    if (fs.existsSync(p)) {
      sections.push({ title: label, text: fs.readFileSync(p, "utf8") });
    }
  }
  return sections;
}

export function getServerPrivacySections(): Array<{
  heading: string;
  paragraphs: string[];
}> {
  const p = path.join(GEN_DIR, "data", "privacy.html");
  const raw = fs.existsSync(p) ? fs.readFileSync(p, "utf8") : "";
  const mainBody = raw.split("<main>")[1]?.split("</main>")[0] ?? "";
  // The page shows the policy's links. Everything else becomes plain text.
  const keepLinks = (s: string) => s.replace(/<(?!\/?a[ >])[^>]+>/g, "").trim();
  const stripHtml = (s: string) =>
    s
      .replace(/<[^>]+>/g, "")
      .replace(/&quot;/g, '"')
      .replace(/&amp;/g, "&")
      .trim();

  const chunks = mainBody.split("<h2>");
  const result: Array<{ heading: string; paragraphs: string[] }> = [];
  for (const chunk of chunks) {
    const hasH2 = chunk.includes("</h2>");
    const heading = hasH2 ? stripHtml(chunk.split("</h2>")[0]) : "";
    const rest = hasH2 ? chunk.split("</h2>")[1] : chunk;
    const paragraphs = Array.from(rest.matchAll(/<p[^>]*>([\s\S]*?)<\/p>/g))
      .map((m) => keepLinks(m[1]))
      .filter(Boolean);
    if (heading === "התקדמות ואיפוס") {
      paragraphs.push(
        "בדפדפן ובגרסת ה־Web (PWA), קובצי המשחק ומודל הקול נשמרים במטמון המקומי של הדפדפן בלבד להפעלה מהירה ולמשחק אופליין. אפשר למחוק אותם בכל עת דרך הגדרות האתר בדפדפן או באמצעות כפתור ניקוי המטמון בתחתית מסך הבית.",
      );
    }
    if (heading || paragraphs.length > 0) {
      result.push({ heading, paragraphs });
    }
  }
  return result;
}
