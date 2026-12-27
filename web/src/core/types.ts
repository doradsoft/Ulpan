export type Level = 0 | 1 | 2 | 3;

export const LEVEL_IDS = ["BABY", "LITTLE", "BIG", "TEEN"] as const;
export type LevelId = (typeof LEVEL_IDS)[number];

export interface AgeGuidance {
  label: string;
  range: string;
  description: string;
}

export interface TopicMeta {
  id: string;
  category: string;
  name: string;
}

export interface CardMeta {
  id: string;
  title: string;
  subtitle: string;
  progress: string;
  levels: Level[];
  topics: string[];
  dates: string[];
  portions: string[];
  art: string;
  fill: string;
  edge: string;
  screen: string;
}

export interface SeriesMeta {
  id: string;
  title: string;
  subtitle: string;
  art: string;
  fill: string;
  edge: string;
  games: string[];
}

export interface CatalogData {
  topics: TopicMeta[];
  cards: CardMeta[];
  series: SeriesMeta[];
  ages: AgeGuidance[];
}

export interface LanguageSelection {
  primary: string;
  secondary: string | null;
}

export interface GameFilterState {
  seasonal: boolean;
  age: Level | null; // null = הכל (unrestricted)
  selectedTopics: string[]; // empty = unrestricted
  languages: LanguageSelection;
}

export type LibraryRowItem =
  | { kind: "game"; card: CardMeta }
  | { kind: "series"; series: SeriesMeta; matchingGames: CardMeta[] };

export interface StudyPassage {
  source: string;
  text: string;
}

export interface StudyCardItem {
  title: string;
  subtitle?: string;
  detail: string;
  art?: string[];
  ltr?: boolean;
}

export interface StudyUnitEntry {
  title: string;
  diagram: string;
  caption: string;
  explanation: string;
  passages: StudyPassage[];
  details?: string[];
  cards?: StudyCardItem[];
}
