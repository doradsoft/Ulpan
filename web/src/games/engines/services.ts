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

export interface Service {
  tracks: RankTrack[];
  units: { name: string; role: string; parent: string }[];
  equipment: Equipment[];
}

export interface ServiceSlot {
  name: string;
  clue?: string;
  art?: string;
}

export function dealService(
  service: Service,
  ranks: boolean,
  level: Level,
  rng: () => number = Math.random,
) {
  const advanced = level === 3;
  let slots: ServiceSlot[];
  let track: RankTrack | undefined;
  if (ranks) {
    // Every rank opens the way to its own track, so long tracks come up more often.
    const pool = service.tracks.flatMap((t) => t.ranks.map(() => t));
    track = pool[Math.floor(rng() * pool.length)];
    const drawn = shuffleArray(track.ranks, rng).slice(0, 3);
    // Only the numbered staircase uses the official order of the track.
    slots = advanced ? track.ranks.filter((r) => drawn.includes(r)) : drawn;
  } else {
    const units = shuffleArray(service.units, rng);
    const distinct = new Map<string, ServiceSlot>();
    for (const unit of units) {
      const clue = advanced ? unit.parent : unit.role;
      if (!distinct.has(clue)) distinct.set(clue, { name: unit.name, clue });
      if (distinct.size === 3) break;
    }
    slots = [...distinct.values()];
  }
  // Avoid presenting an already completed ordering exercise.
  const tray = shuffleArray(slots, rng);
  if (ranks && advanced && tray.every((item, i) => item === slots[i]))
    tray.push(tray.shift()!);
  const question = ranks
    ? advanced
      ? "סדרו את הדרגות מהנמוכה לגבוהה"
      : "התאימו לכל סמל את שם הדרגה"
    : advanced
      ? "לאיזו מסגרת שייכת כל יחידה?"
      : "התאימו כל יחידה לתפקיד שלה";
  return {
    question,
    slots,
    tray,
    ordered: ranks && advanced,
    track: track?.name,
  };
}

export type ServiceRound = ReturnType<typeof dealService>;
