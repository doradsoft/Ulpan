import type { Level } from "@/core/types";
import type { SceneData } from "./paintings";

export function slidingRules(level: Level) {
  if (level === 3) return { size: 5, steps: 80 };
  if (level === 2) return { size: 4, steps: 32 };
  return { size: 3, steps: 8 };
}

// Tile ids follow the painting in physical row-major order. The final id is
// the missing bottom-right tile, revealed once the permutation is the identity.
export function neighbors(size: number, at: number) {
  const spots: number[] = [];
  if (at >= size) spots.push(at - size);
  if (at % size > 0) spots.push(at - 1);
  if (at % size < size - 1) spots.push(at + 1);
  if (at + size < size * size) spots.push(at + size);
  return spots;
}

export function slide(tiles: number[], size: number, at: number) {
  const blank = tiles.indexOf(tiles.length - 1);
  if (!neighbors(size, blank).includes(at)) return tiles;
  const moved = tiles.slice();
  [moved[at], moved[blank]] = [moved[blank], moved[at]];
  return moved;
}

export function restored(tiles: number[]) {
  return tiles.every((tile, i) => tile === i);
}

export function scramble(level: Level, random = Math.random) {
  const { size, steps } = slidingRules(level);
  let tiles = Array.from({ length: size * size }, (_, i) => i);
  let blank = tiles.length - 1;
  const undo: number[] = [];
  for (let n = 0; n < steps; n++) {
    const options = neighbors(size, blank).filter((at) => {
      if (at === undo.at(-1)) return false;
      if (n + 1 < steps) return true;
      const next = slide(tiles, size, at);
      return (
        !restored(next) &&
        neighbors(size, at).every(
          (other) => !restored(slide(next, size, other)),
        )
      );
    });
    const at = options[Math.floor(random() * options.length)];
    tiles = slide(tiles, size, at);
    undo.push(blank);
    blank = at;
  }
  return { tiles, size, undo };
}

export function tileCrop(
  { width, height }: Pick<SceneData, "width" | "height">,
  size: number,
  id: number,
) {
  const edge = Math.min(width, height);
  const unit = edge / size;
  return [
    (width - edge) / 2 + (id % size) * unit,
    (height - edge) / 2 + Math.floor(id / size) * unit,
    unit,
    unit,
  ];
}

// The only movable direction is the axis from this tile into the blank.
// Ignore diagonal, reverse, and off-axis gestures instead of treating them as taps.
export function dragDistance(
  size: number,
  from: number,
  blank: number,
  dx: number,
  dy: number,
) {
  if (!neighbors(size, blank).includes(from)) return 0;
  const x = (blank % size) - (from % size);
  const y = Math.floor(blank / size) - Math.floor(from / size);
  const along = x * dx + y * dy;
  const across = Math.abs(y * dx - x * dy);
  return across < along ? along : 0;
}
