import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  type ColorBoard,
  type ColorPathsData,
  blankDrawing,
  dealColorPaths,
  endpoint,
  hintPair,
  progress,
  tap,
  trace,
} from "../../src/games/engines/colorPaths";

const data: ColorPathsData = JSON.parse(
  readFileSync("public/generated/data/color_paths.json", "utf8"),
);
function find(first: number[]) {
  return data.boards.find((b) => b.paths[0].join(",") === first.join(","))!;
}

function replay(board: ColorBoard, routes: number[][]) {
  let drawing = blankDrawing(board);
  for (const route of routes) {
    drawing = tap(board, drawing, route[0]);
    for (const at of route.slice(1)) drawing = trace(board, drawing, at);
  }
  return drawing;
}

describe("Color paths", () => {
  test("All 36 partitions can be drawn in either direction by tap and by pointer", () => {
    expect(data.boards.length).toBe(36);
    for (const board of data.boards) {
      expect(board.paths.length).toBe(board.size - 1);
      expect(new Set(board.paths.flat()).size).toBe(board.size ** 2);
      for (const [i, path] of board.paths.entries()) {
        expect(endpoint(board, path[0])).toBe(i);
        expect(endpoint(board, path[path.length - 1])).toBe(i);
        for (const at of path.slice(1, -1))
          expect(endpoint(board, at)).toBe(-1);
      }
      for (const reverse of [true, false]) {
        const routes = board.paths.map((route) =>
          reverse ? route.slice().reverse() : route,
        );
        const traced = replay(board, routes);
        expect(traced.routes).toEqual(routes);
        expect(progress(board, traced).solved).toBe(true);
        let tapped = blankDrawing(board);
        for (const at of routes.flat()) tapped = tap(board, tapped, at);
        expect(tapped).toEqual(traced);
      }
    }
  });
  test("Each level deals four different boards and one unique color and symbol per pair", () => {
    for (const level of [1, 2, 3] as const) {
      const rounds = dealColorPaths(data, level);
      expect(data.boards.filter((b) => b.size === level + 3).length).toBe(12);
      expect(
        new Set(rounds.map((r) => JSON.stringify(r.board.paths))).size,
      ).toBe(4);
      for (const { board, colors } of rounds) {
        expect(board.size).toBe(level + 3);
        expect(new Set(colors).size).toBe(level + 2);
        expect(colors.every((id) => id >= 0 && id < 5)).toBe(true);
      }
    }
  });
  test("Fast straight runs interpolate, reverse backtracks, and a complete route can reopen or redraw", () => {
    const board = find([0, 1, 2, 3, 7, 11]);
    const start = tap(board, blankDrawing(board), 0);
    const row = trace(board, start, 3);
    expect(row.routes[0]).toEqual([0, 1, 2, 3]);
    expect(trace(board, row, 1).routes[0]).toEqual([0, 1]);
    expect(trace(board, row, 4)).toBe(row);
    const complete = trace(board, row, 11);
    expect(complete.active).toBe(-1);
    expect(complete.routes[0]).toEqual(board.paths[0]);
    expect(tap(board, complete, 7).routes[0]).toEqual([0, 1, 2, 3, 7]);
    expect(tap(board, complete, 11).routes[0]).toEqual([11]);
    expect(complete.routes[0]).toEqual(board.paths[0]);
  });
  test("No diagonal, foreign endpoint, self crossing, jump over an occupied cell or wrap is legal", () => {
    const board = find([0, 1, 2, 3, 7, 11]);
    const start = tap(board, blankDrawing(board), 0);
    expect(trace(board, start, 5)).toBe(start);
    expect(trace(board, start, 12).routes[0]).toEqual([0, 4]);
    const turn = trace(board, trace(board, start, 2), 6);
    const loop = trace(board, turn, 5);
    expect(trace(board, loop, 1)).toBe(loop);
    const other = tap(board, turn, 15);
    expect(trace(board, other, 3)).toBe(other);
    expect(trace(board, trace(board, other, 14), 2).routes[1]).toEqual([
      15, 14, 10,
    ]);
    for (const invalid of [
      [0, 1, 2, 3, 4, 11],
      [0, 1, 2, 3, 11],
      [0, 1, 2, 1, 2, 3, 7, 11],
      [0, 1, 2, 6, 7, 11],
    ]) {
      expect(
        progress(board, {
          active: -1,
          routes: [invalid, ...board.paths.slice(1)],
        }).solved,
      ).toBe(false);
    }
  });
  test("A different complete solution for a shared 5×5 board receives full credit", () => {
    const board = find([22, 21, 20, 15, 10]);
    const routes = [
      [22, 17, 16, 21, 20, 15, 10],
      [5, 0, 1, 6, 11, 12],
      [7, 2, 3, 8, 13, 18, 23],
      [24, 19, 14, 9, 4],
    ];
    const alternate = replay(board, routes);
    expect(alternate.routes).toEqual(routes);
    expect(progress(board, alternate)).toEqual({
      connected: 4,
      gaps: [],
      solved: true,
    });
  });
  test("Connecting all pairs without covering the board exposes the holes and suggests a route to change", () => {
    const board = find([18, 13, 12, 11, 10, 15, 20, 21]);
    const shortcuts = replay(board, [
      [18, 17, 22, 21],
      [16, 11, 12, 13, 14],
      [9, 4, 3, 2, 1],
      [0, 5, 6, 7, 8],
    ]);
    expect(progress(board, shortcuts)).toEqual({
      connected: 4,
      gaps: [10, 15, 19, 20, 23, 24],
      solved: false,
    });
    expect(hintPair(board, shortcuts)).toBe(0);
    const reopened = tap(board, shortcuts, 13);
    expect(hintPair(board, reopened)).toBe(1);
    expect(progress(board, reopened).connected).toBe(3);
  });
});
