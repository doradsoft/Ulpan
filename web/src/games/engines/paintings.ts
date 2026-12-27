import {
  type HebrewDay,
  preferMatching,
  shuffleArray,
} from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { VisualCurriculumJson } from "@/games/clientData";

export type SceneData = VisualCurriculumJson["scenes"][number];
export type SceneDetail = SceneData["details"][number];
type Crop = SceneData["memory"];

export function pickSeasonalScenes(
  scenes: SceneData[],
  day: HebrewDay,
): SceneData[] {
  return preferMatching(scenes, day, (s, d) =>
    d.matches(s.dates, s.portions),
  ).slice(0, 3);
}

// Physical coordinates stay anchored to the painting's top left, even in RTL.
function frame(scene: SceneData, detail: Crop, rx: number, ry: number): Crop {
  return {
    name: detail.name,
    x: Math.max(rx, Math.min(scene.width - rx, detail.x)),
    y: Math.max(ry, Math.min(scene.height - ry, detail.y)),
    rx,
    ry,
  };
}

export function clueCrop(scene: SceneData, detail: SceneDetail): Crop {
  const radius = Math.min(
    Math.max(detail.rx, detail.ry) * 1.28,
    scene.width / 2,
    scene.height / 2,
  );
  return frame(scene, detail, radius, radius);
}

// Keep the reviewed primary crop and rotate the same extra crops as the native clients.
export function memoryCrops(scene: SceneData): Crop[] {
  const crops = [scene.memory];
  const names = new Set([scene.memory.name]);
  for (const d of scene.details) {
    if (names.has(d.name)) continue;
    names.add(d.name);
    crops.push(
      frame(
        scene,
        d,
        Math.min(Math.max(d.rx, 40), Math.floor(scene.width / 5)),
        Math.min(Math.max(d.ry, 36), Math.floor(scene.height / 4)),
      ),
    );
  }
  return crops;
}

export interface MemoryTile {
  uid: string;
  pairId: string;
  scene: SceneData;
  crop: Crop;
}

export function dealMemoryBoards(
  vis: VisualCurriculumJson,
  level: Level,
  today: HebrewDay,
): MemoryTile[][] {
  const pairs = [2, 4, 6, 10][level];
  let stock = shuffleArray(vis.scenes);
  const used = new Set<string>();
  return [0, 1, 2].map((board) => {
    // Reserve one opening pair for a different reading, then rotate unseen scenes.
    const featured =
      board === 0
        ? stock.filter((s) => today.matches(s.dates, s.portions))
        : [];
    const other = stock.filter((s) => !featured.includes(s));
    const prefix = featured.slice(0, pairs - 1);
    const chosen = [
      ...prefix,
      ...other,
      ...featured.slice(prefix.length),
    ].slice(0, pairs);
    stock = [...stock.filter((s) => !chosen.includes(s)), ...chosen];

    // Every scene keeps its unique primary name as an available fallback.
    const reserved = new Set(chosen.map((s) => s.memory.name));
    const taken = new Set<string>();
    const tiles = chosen.flatMap((scene) => {
      const options = shuffleArray(memoryCrops(scene)).filter(
        (c) =>
          !taken.has(c.name) &&
          (c.name === scene.memory.name || !reserved.has(c.name)),
      );
      const crop = options.find((c) => !used.has(c.name)) ?? options[0];
      taken.add(crop.name);
      used.add(crop.name);
      const pairId = scene.image;
      return ["a", "b"].map((side) => ({
        scene,
        crop,
        pairId,
        uid: `${pairId}-${side}`,
      }));
    });
    return shuffleArray(tiles);
  });
}
