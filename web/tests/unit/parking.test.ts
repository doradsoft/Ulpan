import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  type Car,
  type Move,
  type ParkingData,
  dealParking,
  escaped,
  shortestPath,
  side,
  slideCar,
  travel,
} from "../../src/games/engines/parking";

const data: ParkingData = JSON.parse(
  readFileSync("public/generated/data/parking.json", "utf8"),
);

function checkLot(cars: Car[]) {
  const cells = new Set<number>();
  for (const [x, y, length, vertical] of cars) {
    for (let n = 0; n < length; n++) {
      const col = x + (vertical ? 0 : n);
      const row = y + (vertical ? n : 0);
      expect(col >= 0 && col < side && row >= 0 && row < side).toBe(true);
      expect(cells.has(row * side + col)).toBe(false);
      cells.add(row * side + col);
    }
  }
}

function replay(start: Car[], moves: Move[]) {
  let cars = start;
  checkLot(cars);
  for (const [index, d] of moves) {
    expect(escaped(cars)).toBe(false);
    expect(Math.abs(d)).toBeGreaterThan(0);
    // Independently check every intermediate position, not only its destination.
    for (let n = 1; n <= Math.abs(d); n++) {
      const step = cars.slice();
      const [x, y, length, vertical] = cars[index];
      const amount = n * Math.sign(d);
      step[index] = [
        x + (vertical ? 0 : amount),
        y + (vertical ? amount : 0),
        length,
        vertical,
      ];
      checkLot(step);
      expect(slideCar(cars, index, amount)).toEqual(step);
    }
    cars = slideCar(cars, index, d);
  }
  expect(escaped(cars)).toBe(true);
  expect(shortestPath(cars)).toEqual([]);
}

describe("Parking lot", () => {
  test("All 30 authored paths and BFS solutions finish legally in the same minimum slide count", () => {
    expect(
      new Set(data.boards.map(({ cars }) => JSON.stringify(cars))).size,
    ).toBe(30);
    for (const { cars, moves } of data.boards) {
      const solution = shortestPath(cars);
      expect(solution?.length).toBe(moves.length);
      replay(cars, moves);
      replay(cars, solution!);
    }
  });
  test("Each level deals four unique lots in increasing difficulty from its own ten", () => {
    for (const [level, min, max] of [
      [1, 2, 3],
      [2, 4, 6],
      [3, 7, 11],
    ] as const) {
      const eligible = data.boards.filter(
        ({ moves }) => moves.length >= min && moves.length <= max,
      );
      expect(eligible.length).toBe(10);
      for (let run = 0; run < 20; run++) {
        const round = dealParking(data, level);
        expect(new Set(round).size).toBe(4);
        const lengths = round.map(({ moves }) => moves.length);
        expect(lengths).toEqual([...lengths].sort((a, b) => a - b));
        expect(round.every((lot) => eligible.includes(lot))).toBe(true);
      }
    }
  });
  test("Swipes stop at the nearest blocker, snap on the same axis and never mutate the old lot", () => {
    const cars: Car[] = [
      [0, 2, 2, 0],
      [3, 1, 2, 1],
      [3, 5, 2, 0],
    ];
    expect(travel(cars, 0)).toEqual({ min: 0, max: 1 });
    expect(travel(cars, 1)).toEqual({ min: -1, max: 2 });
    expect(slideCar(cars, 0, -1)).toBe(cars);
    expect(slideCar(cars, 0, 0.45)).toBe(cars);
    expect(slideCar(cars, 0, 10)[0]).toEqual([1, 2, 2, 0]);
    expect(slideCar(cars, 1, 5)[1]).toEqual([3, 3, 2, 1]);
    expect(slideCar(cars, 1, -0.5)[1]).toEqual([3, 0, 2, 1]);
    expect(cars[0]).toEqual([0, 2, 2, 0]);
  });
  test("Hint follows a different route after the player moves the obstruction downward", () => {
    const cars: Car[] = [
      [0, 2, 2, 0],
      [3, 1, 2, 1],
    ];
    expect(shortestPath(cars)?.length).toBe(2);
    const clear = slideCar(cars, 1, 2);
    expect(escaped(clear)).toBe(false);
    expect(shortestPath(clear)).toEqual([[0, 4]]);
    const near = slideCar(clear, 0, 3);
    expect(escaped(near)).toBe(false);
    expect(shortestPath(near)).toEqual([[0, 1]]);
    expect(escaped(slideCar(near, 0, 1))).toBe(true);
    expect(
      shortestPath([
        [0, 2, 2, 0],
        [3, 2, 2, 0],
      ]),
    ).toBe(null);
  });
});
