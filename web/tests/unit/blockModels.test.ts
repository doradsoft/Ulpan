import { describe, expect, test } from "bun:test";
import {
  buildModel,
  dealModels,
  fits,
  footprint,
  oriented,
  target,
  tilings,
  turn,
} from "../../src/games/engines/blockModels";

// Grid distance, rather than consecutive indices, excludes row wrapping.
function connected(cells: number[], size: number) {
  const rest = new Set(cells);
  const queue = [cells[0]];
  rest.delete(cells[0]);
  for (const a of queue) {
    for (const b of rest) {
      const distance =
        Math.abs((a % size) - (b % size)) +
        Math.abs(Math.floor(a / size) - Math.floor(b / size));
      if (distance === 1) {
        queue.push(b);
        rest.delete(b);
      }
    }
  }
  return rest.size === 0;
}

function signature(pattern: string) {
  const ids = new Map<string, number>();
  return [...pattern.replaceAll("/", "")]
    .map((c) => {
      if (!ids.has(c)) ids.set(c, ids.size);
      return ids.get(c);
    })
    .join("");
}

describe("Block models", () => {
  test("The templates differ even after reflection, rotation and recoloring", () => {
    for (const patterns of Object.values(tilings)) {
      const seen = new Set<string>();
      for (const pattern of patterns) {
        const forms: string[] = [];
        let rows = pattern.split("/");
        for (let j = 0; j < 4; j++) {
          forms.push(
            signature(rows.join("")),
            signature([...rows].reverse().join("")),
          );
          rows = rows.map((_, x) =>
            rows
              .map((row) => row[x])
              .reverse()
              .join(""),
          );
        }
        const key = forms.sort()[0];
        expect(seen.has(key)).toBe(false);
        seen.add(key);
      }
    }
  });
  test("Every transformed model is a connected, hole-free and solvable exact cover", () => {
    for (const pattern of Object.values(tilings).flat()) {
      for (let variation = 0; variation < 8; variation++) {
        const random = [
          Array(6).fill(0.25),
          (variation % 4) / 4,
          variation < 4 ? 0 : 0.9,
        ].flat();
        const model = buildModel(pattern, () => random.shift() ?? 0.4);
        const { size, colors, pieces } = model;
        expect(colors.length).toBe(size * size);
        expect(pieces.length).toBe(size * 2 - 3);
        expect(new Set(colors).size).toBe(pieces.length);
        const placed = new Set<number>();
        let required = false;
        for (const piece of [...pieces].reverse()) {
          const cells = target(model, piece);
          expect(connected(cells, size)).toBe(true);
          // Surround the piece with an empty border. An enclosed hole would
          // be disconnected from that outer ring.
          const exterior = Array.from(
            { length: (size + 2) ** 2 },
            (_, i) => i,
          ).filter((i) => {
            const x = (i % (size + 2)) - 1;
            const y = Math.floor(i / (size + 2)) - 1;
            return (
              x < 0 ||
              x >= size ||
              y < 0 ||
              y >= size ||
              !cells.includes(y * size + x)
            );
          });
          expect(connected(exterior, size + 2)).toBe(true);
          expect(turn(piece.cells, size, 4)).toEqual(piece.cells);
          if (!oriented(model, piece)) {
            expect(fits(model, piece, cells[0], placed)).toBe(false);
            if (
              oriented(model, { ...piece, cells: turn(piece.cells, size) }) &&
              turn(piece.cells, size, 2).join() !== piece.cells.join()
            )
              required = true;
          } else if (size === 3)
            expect(fits(model, piece, cells[0], placed)).toBe(true);
          let rotated = piece;
          for (let t = 0; t < 3 && !oriented(model, rotated); t++)
            rotated = { ...rotated, cells: turn(rotated.cells, size) };
          for (const index of colors.keys()) {
            expect(fits(model, rotated, index, placed)).toBe(
              cells.includes(index),
            );
            if (cells.includes(index))
              expect(footprint(model, rotated, index)).toEqual(cells);
          }
          placed.add(piece.color);
          expect(fits(model, rotated, cells[0], placed)).toBe(false);
        }
        expect(required).toBe(size > 3);
        if (size === 3)
          expect(pieces.every((piece) => oriented(model, piece))).toBe(true);
      }
    }
  });
  test("Replays vary the palette and each session has four different models", () => {
    for (const level of [1, 2, 3] as const) {
      const deals = [dealModels(level, () => 0), dealModels(level, () => 0.8)];
      for (const models of deals) {
        expect(models.length).toBe(4);
        expect(
          new Set(models.map((m) => signature(m.colors.join("")))).size,
        ).toBe(4);
      }
      expect(deals[0][0].colors.join() === deals[1][0].colors.join()).toBe(
        false,
      );
    }
  });
  test("An incorrect preview follows the grabbed square and clips at the edge", () => {
    const model = { size: 3, colors: [1, 1, 1, 0, 0, 0, 2, 2, 2], pieces: [] };
    const piece = { color: 0, cells: [0, 1, 2] };
    expect(footprint(model, piece, 2, 1)).toEqual([1, 2]);
    expect(footprint(model, piece, 2, 2)).toEqual([0, 1, 2]);
    expect(fits(model, piece, 2, new Set())).toBe(false);
  });
});
