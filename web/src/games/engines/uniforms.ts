import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { Service } from "./services";

/** The middle, the size and the turn of a place, in parts of the figure. */
export type Spot = [
  x: number,
  y: number,
  width: number,
  height: number,
  turn: number,
];
/** The left, the top and the size of the part of the figure that is shown. */
export type View = [x: number, y: number, width: number, height: number];

export interface Worn {
  spot: string;
  art: string;
}

/** Berets, tags or pins that are worn in the same place. */
export interface InsigniaSet {
  name: string;
  question: string;
  levels: number[];
  cloth: string;
  spot: string;
  view: string;
  /** What everybody wears under the insignia. */
  worn?: Worn;
  /** The look describes the insignia without naming its unit. */
  units: { name: string; look: string; art: string; cloth?: string }[];
}

/** What one unit wears. */
export interface Kit {
  name: string;
  question: string;
  cloth: string;
  /** The air force and the navy have officer ranks in their own colors. */
  ranks?: string[];
  items: (Worn & { look: string })[];
}

export interface Uniform {
  question: string;
  mixed?: string;
  cloth: string;
  /** What everybody wears, and where. What has no pictures comes from a kit. */
  places: { name: string; spot: string; arts?: string[] }[];
  kits: Kit[];
  /** Ranks are worn on both shoulders. */
  spots: Record<string, Spot[]>;
  views: Record<string, View>;
}

export interface UniformItem extends Worn {
  /** What is read, which never names the unit. */
  label: string;
  /** The place or the figure that it belongs to. It is missing when nobody here wears it. */
  home?: number;
}

export interface UniformRound {
  /** An item goes to its place, or to the figure that wears it. */
  kind: "places" | "dress" | "line" | "mixed";
  question: string;
  view: string;
  figures: { name?: string; art: string; worn?: Worn }[];
  items: UniformItem[];
}

const people = 3;

/** The sets of insignia and the kits that a level plays. */
export const uniformSets = (service: Service, level: Level): InsigniaSet[] =>
  service.insignia.filter((set) => set.levels.includes(level));

export const targetCount = (round: UniformRound): number =>
  round.kind === "places" ? round.items.length : round.figures.length;

export const completes = (round: UniformRound, placed: number[]): boolean =>
  round.items.every((item, i) => item.home === undefined || placed.includes(i));

// The unit on parade is this many steps after the dressed one, so it also comes back only after all the others.
const stride = Math.random();

/** The unit of the first stage, which is never the dressed one. */
export const paradeOf = (kits: Kit[], own: Kit): Kit =>
  kits[
    (kits.indexOf(own) + 1 + Math.floor(stride * (kits.length - 1))) %
      kits.length
  ];

const beret = (kit: Kit) => kit.items[0].art;

export function dealUniform(
  service: Service,
  level: Level,
  rng: () => number = Math.random,
  set = shuffleArray(uniformSets(service, level), rng)[0],
  kit?: Kit,
): UniformRound[] {
  const uniform = service.uniform!;
  const { kits } = uniform;
  const teen = level === 3;
  const own = kit ?? shuffleArray(kits, rng)[0];
  const others = shuffleArray(
    kits.filter((k) => k !== own),
    rng,
  );
  const faces = () =>
    shuffleArray(
      Array.from({ length: people }, (_, i) => i),
      rng,
    );
  const figure = (cloth: string, face: number) => `figure_${cloth}_${face}`;

  const parade = own && paradeOf(kits, own);
  const places = shuffleArray(
    uniform.places.flatMap(({ name, spot, arts: usual }) => {
      const arts = (spot === "rank" && parade?.ranks) || usual;
      const art = arts
        ? shuffleArray(arts, rng)[0]
        : parade.items.find((item) => item.spot === spot)?.art;
      return art ? [{ label: name, spot, art }] : [];
    }),
    rng,
  ).map((item, home) => ({ ...item, home }));
  const rounds: UniformRound[] = [
    {
      kind: "places",
      question: uniform.question,
      view: "whole",
      figures: [{ art: figure(parade?.cloth ?? uniform.cloth, faces()[0]) }],
      items: places,
    },
  ];

  if (own) {
    // Every distractor competes with something that the unit does wear.
    const rivals: UniformItem[] = [];
    const count = teen ? 6 - own.items.length : 2;
    for (let i = 0; rivals.length < count; i++) {
      const { spot } = own.items[i % own.items.length];
      const taken = [...own.items, ...rivals].map((item) => item.art);
      const rival = others
        .flatMap((k) => k.items)
        .find((item) => item.spot === spot && !taken.includes(item.art))!;
      rivals.push({ label: rival.look, spot, art: rival.art });
    }
    rounds.push({
      kind: "dress",
      question: own.question,
      view: "whole",
      figures: [{ art: figure(own.cloth, faces()[0]) }],
      items: shuffleArray(
        [
          ...own.items.map(({ look, spot, art }) => ({
            label: look,
            spot,
            art,
            home: 0,
          })),
          ...rivals,
        ],
        rng,
      ),
    });
  }

  // Two insignia of the older players belong to nobody in the line.
  const units = shuffleArray(set.units, rng);
  const lines = kits.length ? 1 : 2;
  for (let line = 0; line < lines; line++) {
    const turn = [...units.slice(line * people), ...units.slice(0, line * 3)];
    const face = faces();
    rounds.push({
      kind: "line",
      question: set.question,
      view: set.view,
      figures: turn.slice(0, people).map((unit, i) => ({
        name: unit.name,
        art: figure(unit.cloth ?? set.cloth, face[i]),
        worn: set.worn,
      })),
      items: shuffleArray(
        turn.slice(0, teen ? 5 : people).map((unit, i) => ({
          label: unit.look,
          spot: set.spot,
          art: unit.art,
          home: i < people ? i : undefined,
        })),
        rng,
      ),
    });
  }

  if (teen && uniform.mixed) {
    // Two units with the same beret could swap it, so each beret appears once.
    const trio = others
      .filter((k, i) => others.findIndex((o) => beret(o) === beret(k)) === i)
      .slice(0, people);
    const face = faces();
    rounds.push({
      kind: "mixed",
      question: uniform.mixed,
      view: "half",
      figures: trio.map((k, i) => ({
        name: k.name,
        art: figure(k.cloth, face[i]),
      })),
      items: shuffleArray(
        trio.flatMap((k, home) =>
          k.items
            .slice(0, 2)
            .map(({ look, spot, art }) => ({ label: look, spot, art, home })),
        ),
        rng,
      ),
    });
  }
  return rounds;
}
