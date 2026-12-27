import { shuffleArray } from "@/core/hebrewCalendar";
import type { AdventureDeck } from "@/core/languages";
import type { Level } from "@/core/types";

export type Word = { id: string; text: string; he: string; art: string };
export type Place = "on" | "under" | "next";
type Line = { item: string; text: string; he: string };
export type Instruction = Line & { place: Place };
export type Request = Line & { count: number; which: string; howMany: string };
export type Scene = Line & { art: string };
export interface Story {
  id: string;
  title: string;
  he: string;
  text: string;
  question: string;
  questionHe: string;
  answer: string;
  scenes: Scene[];
}

export interface AdventurePack {
  id: string;
  locale: string;
  rtl: boolean;
  speaker: string;
  pronunciations: Record<string, string>;
  cards: Record<AdventureDeck, string>;
  words: Word[];
  room: Instruction[];
  shop: Request[];
  stories: Story[];
}

export type Board =
  | { kind: "room"; lines: Instruction[]; tray: Word[] }
  | { kind: "shop"; lines: Request[]; tray: Word[] }
  | { kind: "story"; story: Story; options: Scene[]; tiles: Scene[] };

type Random = () => number;

// Shuffle the two story tasks independently. The ordering tray must require a move.
function tiles(scenes: Scene[], rng: Random) {
  const shuffled = shuffleArray(scenes, rng);
  if (shuffled.every((scene, i) => scene === scenes[i])) shuffled.reverse();
  return shuffled;
}

function requests<T extends Line>(
  lines: T[],
  words: Word[],
  level: Level,
  rng: Random,
  matches: (a: T, b: T) => boolean,
) {
  const rest = shuffleArray(lines, rng);
  const used = new Set<string>();
  const rounds = [];
  for (let i = 0; i < level + 2; i++) {
    const chosen: T[] = [];
    for (let j = 0; j < (level === 3 ? 2 : 1); j++) {
      const allowed = (line: T) => !chosen.length || matches(chosen[0], line);
      let index = rest.findIndex(
        (line) => !used.has(line.item) && allowed(line),
      );
      if (index < 0) index = rest.findIndex(allowed);
      if (index < 0) throw new Error("Not enough distinct requests");
      const [line] = rest.splice(index, 1);
      chosen.push(line);
      used.add(line.item);
    }
    const ids = new Set(chosen.map((line) => line.item));
    const targets = words.filter((word) => ids.has(word.id));
    const extras = shuffleArray(
      words.filter((word) => !ids.has(word.id)),
      rng,
    );
    const tray = shuffleArray([...targets, ...extras].slice(0, level + 1), rng);
    rounds.push({ lines: chosen, tray });
  }
  return rounds;
}

export function adventureDeal(
  pack: AdventurePack,
  card: string,
  level: Level,
  rng: Random = Math.random,
): Board[] {
  if (!level) return [];
  if (pack.cards.story === card) {
    return shuffleArray(pack.stories, rng)
      .slice(0, level + 1)
      .map((story) => ({
        kind: "story",
        story,
        options: shuffleArray(story.scenes, rng),
        tiles: tiles(story.scenes, rng),
      }));
  }
  if (pack.cards.shop === card) {
    const eligible = pack.shop.filter((line) => line.count <= level + 1);
    const goods = new Set(eligible.map((line) => line.item));
    return requests(
      eligible,
      pack.words.filter((word) => goods.has(word.id)),
      level,
      rng,
      (a, b) => a.item !== b.item,
    ).map((round) => ({ kind: "shop", ...round }));
  }
  if (pack.cards.room === card) {
    return requests(
      pack.room.filter((line) => level > 1 || line.place !== "next"),
      pack.words,
      level,
      rng,
      (a, b) => a.item !== b.item && a.place !== b.place,
    ).map((round) => ({ kind: "room", ...round }));
  }
  return [];
}

export function opener(board: Board) {
  return board.kind === "story" ? board.story.id : board.lines[0].text;
}

export function placementMatches(line: Instruction, id: string, place: Place) {
  return line.item === id && line.place === place;
}

export function basketMatches(lines: Request[], picked: string[]) {
  return (
    lines.reduce((sum, line) => sum + line.count, 0) === picked.length &&
    lines.every(
      (line) => picked.filter((id) => id === line.item).length === line.count,
    )
  );
}

export function storyMatches(story: Story, order: string[]) {
  return (
    order.length === story.scenes.length &&
    order.every((id, i) => story.scenes[i].item === id)
  );
}
