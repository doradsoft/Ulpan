import index from "../../public/generated/data/language-index.json";
import type { LanguageSelection } from "./types";

export type LanguageDeck = "daily" | "conversation" | "parasha";
export type AdventureDeck = "room" | "story" | "shop";
export interface LanguageIndexEntry {
  id: string;
  label: string;
  cards: Record<LanguageDeck, string>;
  adventures?: Record<AdventureDeck, string>;
}

export function languageRoutes(packs: readonly LanguageIndexEntry[]) {
  const routes = new Map<string, LanguageIndexEntry>();
  for (const pack of packs) {
    for (const id of [
      ...Object.values(pack.cards),
      ...Object.values(pack.adventures ?? {}),
    ]) {
      if (routes.has(id)) throw new Error(`Duplicate language card: ${id}`);
      routes.set(id, pack);
    }
  }
  return routes;
}

export const languageCards = languageRoutes(index);
export const availableLanguages = index.map((pack) => pack.label);

export function selectedLanguage(selection: LanguageSelection, label: string) {
  return selection.primary === label || selection.secondary === label;
}

export function hasLanguageLessons(selection: LanguageSelection) {
  return availableLanguages.some((label) => selectedLanguage(selection, label));
}
