import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { VisualCurriculumJson } from "@/games/clientData";

export type Fragrance = VisualCurriculumJson["fragrances"][number];

export const fragrancePrompts = {
  instruction: "חברו כל ריח לברכה שלו",
  source: "ביום חול, מריחים כל פריט בנפרד כדי ליהנות מריחו",
  afterPick: { right: "מה מברכים?", left: "בחרו מה להריח" },
  solved: "יפה מאוד! מצאתם את הברכות המתאימות",
  complete: "יישר כוח! סיימתם את כל לוחות הריח",
  next: "ללוח הבא",
};

export function fragranceBoards(
  items: readonly Fragrance[],
  level: Level,
  rng: () => number = Math.random,
): Fragrance[][] {
  if (level === 0) return [];
  const groups: Fragrance["group"][] = ["TREE", "HERB"];
  if (level === 3) groups.push("MIXED");
  const boards = Array.from({ length: 4 }, (): Fragrance[] => []);
  for (const group of groups) {
    const pool = items.filter((item) => item.group === group);
    if (!pool.length) throw new Error(`Missing fragrance group ${group}`);
    let deck: Fragrance[] = [];
    let previous: Fragrance | undefined;
    for (const board of boards) {
      if (!deck.length) {
        deck = shuffleArray(pool, rng);
        // Shorter pools refill only after all their examples have appeared.
        if (deck.length > 1 && deck[0] === previous) {
          [deck[0], deck[1]] = [deck[1], deck[0]];
        }
      }
      previous = deck.shift()!;
      board.push(previous);
    }
  }
  return boards;
}
