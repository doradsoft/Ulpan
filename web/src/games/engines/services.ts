import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { InsigniaSet, Uniform } from "./uniforms";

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
  insignia: InsigniaSet[];
  /** Only the services that have unit games. */
  uniform?: Uniform;
  equipment: Equipment[];
}

export interface ServiceSlot {
  name: string;
  art: string;
}

/** Three ranks of one track. */
export function dealService(
  service: Service,
  level: Level,
  rng: () => number = Math.random,
  title = shuffleArray(service.tracks, rng)[0].name,
) {
  const ordered = level === 3;
  const track = service.tracks.find((t) => t.name === title)!;
  const drawn = shuffleArray(track.ranks, rng).slice(0, 3);
  // Only the numbered staircase uses the official order of the track.
  const slots: ServiceSlot[] = ordered
    ? track.ranks.filter((r) => drawn.includes(r))
    : drawn;
  const tray = shuffleArray(slots, rng);
  // Avoid presenting an already completed ordering exercise.
  if (ordered && tray.every((item, i) => item === slots[i]))
    tray.push(tray.shift()!);
  return {
    question: ordered
      ? "סדרו את הדרגות מהנמוכה לגבוהה"
      : "התאימו לכל סמל את שם הדרגה",
    slots,
    tray,
    ordered,
    title,
  };
}

export type ServiceRound = ReturnType<typeof dealService>;
