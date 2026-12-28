import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

// Each letter is one connected block. The sample, preview and check all
// use cell indices in physical row-major order, independent of Hebrew RTL.
export const tilings: Record<number, string[]> = {
  3: [
    "AAB/ACB/CCB",
    "AAA/ABB/CCB",
    "AAB/AAB/CCC",
    "AAA/BBB/CCC",
    "ABB/AAB/ACC",
  ],
  4: [
    "AABB/ACBB/DCCE/DDDE",
    "AAAB/CABB/CDDD/CCEE",
    "AABC/DABC/DDBC/DEEE",
    "ABBB/ACCB/ACCD/AEED",
    "AAAB/CAAB/CDDB/CDEE",
    "AABB/ACBB/ACCE/DDDE",
  ],
  5: [
    "AAABB/ACDBB/CCDEE/FDDGE/FFFGG",
    "AABBB/AAACB/DDECC/DFEGG/DFFFG",
    "AAABB/CDDEB/CDFEB/CFFEG/CCGGG",
    "AABBC/DAABC/DDEEC/FFGEC/FFGGG",
    "AABBB/ACDEB/ACDEE/FCDEG/FFDGG",
    "AABCC/ADBBC/DDEEF/DGEEF/GGGFF",
  ],
};

export const blockColors = [
  ["תכלת", "#52b7ec"],
  ["צהוב", "#ffc33a"],
  ["ירוק", "#87c44c"],
  ["אדום", "#f0636a"],
  ["סגול", "#ae8cef"],
  ["טורקיז", "#34bca6"],
  ["כתום", "#ff914c"],
];

export interface Block {
  color: number;
  cells: number[];
}
export interface Model {
  size: number;
  colors: number[];
  pieces: Block[];
}

function transform(index: number, size: number, turns: number, flip: boolean) {
  let x = index % size;
  let y = Math.floor(index / size);
  if (flip) x = size - 1 - x;
  for (let r = 0; r < turns; r++) [x, y] = [size - 1 - y, x];
  return y * size + x;
}

export function normalize(cells: number[], size: number) {
  const left = Math.min(...cells.map((c) => c % size));
  const top = Math.floor(Math.min(...cells) / size);
  return cells.map((c) => c - top * size - left).sort((a, b) => a - b);
}

export function turn(cells: number[], size: number, turns = 1) {
  return normalize(
    cells.map((c) => transform(c, size, turns, false)),
    size,
  );
}

export function target(model: Model, piece: Block) {
  return model.colors.flatMap((color, i) => (color === piece.color ? [i] : []));
}

export function oriented(model: Model, piece: Block) {
  const expected = normalize(target(model, piece), model.size);
  return (
    expected.length === piece.cells.length &&
    expected.every((c, i) => c === piece.cells[i])
  );
}

// Every occupied square of a correctly turned block is a valid handle.
// Otherwise follow the actual square grabbed and clip at the physical edges.
export function footprint(
  model: Model,
  piece: Block,
  index: number,
  handle = piece.cells[0],
) {
  const { size, colors } = model;
  if (colors[index] === piece.color && oriented(model, piece))
    return target(model, piece);
  const dx = (index % size) - (handle % size);
  const dy = Math.floor(index / size) - Math.floor(handle / size);
  return piece.cells.flatMap((c) => {
    const x = (c % size) + dx;
    const y = Math.floor(c / size) + dy;
    return x >= 0 && y >= 0 && x < size && y < size ? [y * size + x] : [];
  });
}

export function fits(
  model: Model,
  piece: Block,
  index: number,
  placed: ReadonlySet<number>,
) {
  return (
    model.colors[index] === piece.color &&
    !placed.has(piece.color) &&
    oriented(model, piece)
  );
}

export function buildModel(pattern: string, random = Math.random): Model {
  const size = pattern.indexOf("/");
  const palette = shuffleArray(
    blockColors.map((_, i) => i),
    random,
  );
  const colors = new Array<number>(size * size);
  const turns = Math.floor(random() * 4);
  const flip = random() < 0.5;
  [...pattern.replaceAll("/", "")].forEach((letter, i) => {
    colors[transform(i, size, turns, flip)] =
      palette[letter.charCodeAt(0) - 65];
  });
  const model: Model = { size, colors, pieces: [] };
  let needsTurn = size > 3;
  for (const color of shuffleArray([...new Set(colors)], random)) {
    const piece: Block = { color, cells: [] };
    const cells = normalize(target(model, piece), size);
    // A quarter turn must matter, even after reflection. Avoid bars and squares
    // for the required corner so that a half-turn does not solve it either.
    if (needsTurn && turn(cells, size, 2).join() !== cells.join()) {
      piece.cells = turn(cells, size, 3);
      needsTurn = false;
    } else {
      piece.cells =
        size === 5 ? turn(cells, size, Math.floor(random() * 4)) : cells;
    }
    model.pieces.push(piece);
  }
  return model;
}

export function dealModels(level: Level, random = Math.random) {
  return shuffleArray(tilings[level + 2], random)
    .slice(0, 4)
    .map((pattern) => buildModel(pattern, random));
}
