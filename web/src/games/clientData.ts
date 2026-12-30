"use client";

export interface HebrewCurriculumJson {
  portions: string[];
  occasions: string[];
  labels: Record<string, string>;
  topics: Record<
    string,
    {
      source: string;
      symbol: string;
      item: string;
      items: Array<{ symbol: string; item: string }>;
      words: string[];
    }
  >;
  letters: Record<string, { name: string; ipa: string; strokes: number[][] }>;
  signs: Record<string, [string, string, string]>;
  examples: Array<[string, string, string]>;
  readings: Record<string, [string, string]>;
  answers: Record<string, [string, string]>;
  articulation: Array<{
    id: number;
    mnemonic: string;
    name: string;
    x: number;
    y: number;
  }>;
}

export interface VisualCurriculumJson {
  scenes: Array<{
    image: string;
    story: string;
    caption: string;
    alt: string;
    width: number;
    height: number;
    dates: string[];
    portions: string[];
    memory: { name: string; x: number; y: number; rx: number; ry: number };
    details: Array<{
      x: number;
      y: number;
      rx: number;
      ry: number;
      name: string;
      edit?: string;
      hue?: string;
      args?: number[];
    }>;
  }>;
  animals: Array<{
    image: string;
    name: string;
    clean: boolean;
    cm: number | null;
    dates: string[];
    portions: string[];
  }>;
  roles: Array<{
    image: string;
    group: "KOHEN" | "LEVI" | "YISRAEL";
    name: string;
    source: string;
    ordinal: number | null;
    emphasis: string | null;
    dates: string[];
    portions: string[];
  }>;
  settings: Array<{
    id: string;
    food: string;
    vessel: string;
    image: string | null;
    dates: string[];
    portions: string[];
  }>;
  foods: Array<{
    image: string;
    name: string;
    group: string;
    blessing: string;
    dates: string[];
    portions: string[];
  }>;
  fragrances: Array<{
    image: string;
    name: string;
    group: "TREE" | "HERB" | "MIXED";
    blessing: string;
  }>;
  tour: Array<{ name: string; image: string; angle: number; points: number[] }>;
  temple: Array<{ name: string; wall: string; alias: string | null }>;
  cities: Array<{
    name: string;
    region: string;
    clue: string;
    west: boolean;
    x: number;
    y: number;
  }>;
}

export interface MathCurriculumJson {
  counts: Array<{
    id: string;
    amount: number;
    label: string;
    source: string;
    dates: string[];
    portions: string[];
  }>;
  colors: Array<{
    id: string;
    rgb: number;
    image: string;
    label: string;
    item: string;
    dates: string[];
    portions: string[];
  }>;
  fractions: Array<{ n: number; d: number; label: string }>;
  weights: Array<{ n: number; d: number; label: string }>;
}

export interface MountStation {
  id: string;
  scene: string;
  walk: string;
  plan: string;
  /** Plan coordinates measured from the physical top left, regardless of UI direction. */
  x: number;
  y: number;
  clue: string;
  source: string;
}

export interface SacredCurriculumJson {
  mount: MountStation[];
  degrees: string[];
  camps: string[];
  banners: string[][];
  formations: Record<
    string,
    { title: string; source: string; question: string }
  >;
}

export interface MatterCurriculumJson {
  materials: Array<{
    name: string;
    ipa: string;
    symbol: string;
    melt: number;
    boil: number;
  }>;
  paints: Array<{ name: string; ipa: string; hex: string }>;
  recipes: string[][];
  blocks: Array<{
    group: number;
    period: number;
    columns: number;
    elements: Array<{
      name: string;
      ipa: string;
      symbol: string;
      number: number;
    }>;
  }>;
}

export interface ClassificationBookEntry {
  question: string;
  source: string;
  groups: Array<{
    name: string;
    symbol: string;
    items: Array<{ name: string; image?: string; symbol?: string }>;
  }>;
}

const jsonPromises = new Map<string, Promise<unknown>>();
const textPromises = new Map<string, Promise<string>>();

export function loadGeneratedJson<T>(filename: string): Promise<T> {
  const existing = jsonPromises.get(filename);
  if (existing) return existing as Promise<T>;
  const p = fetch(`/generated/data/${filename}`).then((r) => {
    if (!r.ok) throw new Error(`Failed loading ${filename}: ${r.status}`);
    return r.json() as Promise<T>;
  });
  jsonPromises.set(filename, p);
  return p;
}

export function loadGeneratedText(filename: string): Promise<string> {
  const existing = textPromises.get(filename);
  if (existing) return existing;
  const p = fetch(`/generated/data/${filename}`)
    .then((r) => {
      if (!r.ok) throw new Error(`Failed loading ${filename}: ${r.status}`);
      return r.text();
    })
    .catch((error) => {
      textPromises.delete(filename);
      throw error;
    });
  textPromises.set(filename, p);
  return p;
}
