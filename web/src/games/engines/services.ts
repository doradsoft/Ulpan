import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export const serviceNames: Record<string, string> = {
  IDF: "צה״ל",
  POLICE: "משטרה",
  MDA: "מד״א",
  FIRE_RESCUE: "כיבוי אש",
};

export interface Equipment {
  name: string;
  icon: string;
  shelf: string;
}

export interface RankTrack {
  name: string;
  /** From the lowest rank to the highest. */
  ranks: { name: string; art: string }[];
}

/** Where a figure wears an insignia, as fractions of the square picture. */
export interface Wear {
  figure: string;
  x: number;
  y: number;
  size: number;
}

/** Berets, tags or pins that are worn in the same place. */
export interface InsigniaSet {
  name: string;
  question: string;
  levels: number[];
  wear: Wear;
  /** The look describes the insignia without naming its unit. */
  units: { name: string; look: string; art: string }[];
}

export interface Service {
  tracks: RankTrack[];
  insignia: InsigniaSet[];
  equipment: Equipment[];
}

export interface ServiceSlot {
  name: string;
  look?: string;
  art: string;
}

/** The names of the tracks or the sets of insignia that a level plays, one in each deal. */
export const serviceGroups = (
  service: Service,
  ranks: boolean,
  level: Level,
): string[] =>
  (ranks
    ? service.tracks
    : service.insignia.filter((set) => set.levels.includes(level))
  ).map((group) => group.name);

export function dealService(
  service: Service,
  ranks: boolean,
  level: Level,
  rng: () => number = Math.random,
  group = shuffleArray(serviceGroups(service, ranks, level), rng)[0],
) {
  const advanced = level === 3;
  if (!ranks) {
    const set = service.insignia.find((s) => s.name === group)!;
    // Two insignia of the older players belong to nobody on the board.
    const drawn = shuffleArray(set.units, rng).slice(0, advanced ? 5 : 3);
    const slots: ServiceSlot[] = drawn.slice(0, 3);
    return {
      question: set.question,
      slots,
      tray: shuffleArray<ServiceSlot>(drawn, rng),
      ordered: false,
      title: set.name,
      wear: set.wear,
    };
  }
  const track = service.tracks.find((t) => t.name === group)!;
  const drawn = shuffleArray(track.ranks, rng).slice(0, 3);
  // Only the numbered staircase uses the official order of the track.
  const slots: ServiceSlot[] = advanced
    ? track.ranks.filter((r) => drawn.includes(r))
    : drawn;
  const tray = shuffleArray(slots, rng);
  // Avoid presenting an already completed ordering exercise.
  if (advanced && tray.every((item, i) => item === slots[i]))
    tray.push(tray.shift()!);
  return {
    question: advanced
      ? "סדרו את הדרגות מהנמוכה לגבוהה"
      : "התאימו לכל סמל את שם הדרגה",
    slots,
    tray,
    ordered: advanced,
    title: track.name,
    wear: undefined as Wear | undefined,
  };
}

export type ServiceRound = ReturnType<typeof dealService>;
