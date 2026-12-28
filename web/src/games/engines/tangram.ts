import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export type Point = [number, number];
export type Shape = Point[];
export interface Target {
  name: string;
  outline: Shape;
  solution: [number, number, number][];
}
export interface TangramData {
  shapes: Shape[];
  targets: Target[];
}
export interface Tile {
  pose: number;
  at?: Point;
}
export interface Puzzle {
  shapes: Shape[];
  target: Target;
  initial: Tile[];
  mask: Set<string>;
}

export function offset(shape: Shape, [x, y]: Point): Shape {
  return shape.map(([a, b]) => [a + x, b + y]);
}

// Physical x grows right and y grows down. Reflect in the local frame before rotating.
export function polygon(shape: Shape, pose: number, at: Point = [0, 0]): Shape {
  const points: Shape = shape.map(([x, y]) => {
    if (pose >= 4) x = -x;
    for (let i = 0; i < pose % 4; i++) [x, y] = [-y, x];
    return [x, y];
  });
  return offset(points, [
    at[0] - Math.min(...points.map(([x]) => x)),
    at[1] - Math.min(...points.map(([, y]) => y)),
  ]);
}

export function centroid(shape: Shape): Point {
  // Every tangram piece is a triangle or parallelogram.
  return [0, 1].map(
    (axis) => shape.reduce((sum, pt) => sum + pt[axis], 0) / shape.length,
  ) as Point;
}

export function contains(shape: Shape, x: number, y: number) {
  let inside = false;
  for (let i = 0, j = shape.length - 1; i < shape.length; j = i++) {
    const [x1, y1] = shape[i];
    const [x2, y2] = shape[j];
    if (y1 > y !== y2 > y && x < x1 + ((x2 - x1) * (y - y1)) / (y2 - y1))
      inside = !inside;
  }
  return inside;
}

// Edges follow grid lines or either diagonal. Each of these interior points
// represents one whole quarter-cell, including around concave corners.
export function regions(shape: Shape) {
  const xs = shape.map(([x]) => x);
  const ys = shape.map(([, y]) => y);
  const out = new Set<string>();
  for (let y = Math.min(...ys); y < Math.max(...ys); y++)
    for (let x = Math.min(...xs); x < Math.max(...xs); x++)
      for (const [dx, dy] of [
        [0.5, 0.25],
        [0.75, 0.5],
        [0.5, 0.75],
        [0.25, 0.5],
      ])
        if (contains(shape, x + dx, y + dy)) out.add(`${x + dx},${y + dy}`);
  return out;
}

export function dealTangrams(
  data: TangramData,
  level: Level,
  random = Math.random,
): Puzzle[] {
  return shuffleArray(data.targets, random)
    .slice(0, level === 3 ? 4 : 3)
    .map((target) => ({
      shapes: data.shapes,
      target,
      mask: regions(target.outline),
      initial: target.solution.map(([, , pose], i) => ({
        pose:
          level === 3
            ? Math.floor(random() * 4) + (i === 6 && pose < 4 ? 4 : 0)
            : pose,
      })),
    }));
}

export function transformTile(
  tiles: Tile[],
  i: number,
  operation: "turn" | "flip" | "lift",
): Tile[] {
  if (operation === "flip" && i !== 6) return tiles;
  return tiles.map((tile, j) => {
    if (j !== i) return tile;
    const { pose } = tile;
    return {
      pose:
        operation === "turn"
          ? (pose & 4) + ((pose + 1) % 4)
          : operation === "flip"
            ? pose ^ 4
            : pose,
    };
  });
}

// Check a proposed move by replacing that one tile. No solution index, color
// or seam participates in scoring. An invalid drop preserves the old state.
export function place(
  puzzle: Puzzle,
  tiles: Tile[],
  i: number,
  at: Point,
): Tile[] | null {
  if (!tiles[i] || !at.every(Number.isInteger)) return null;
  const next = tiles.map((tile, j) => (i === j ? { ...tile, at } : tile));
  return coverage(puzzle, next) === null ? null : next;
}

function coverage(puzzle: Puzzle, tiles: Tile[]) {
  const occupied = new Set<string>();
  for (const [i, tile] of tiles.entries()) {
    if (!tile.at) continue;
    for (const region of regions(
      polygon(puzzle.shapes[i], tile.pose, tile.at),
    )) {
      if (!puzzle.mask.has(region) || occupied.has(region)) return null;
      occupied.add(region);
    }
  }
  return occupied.size;
}

export function complete(puzzle: Puzzle, tiles: Tile[]) {
  return (
    tiles.length === 7 &&
    tiles.every((t) => t.at) &&
    coverage(puzzle, tiles) === puzzle.mask.size
  );
}
