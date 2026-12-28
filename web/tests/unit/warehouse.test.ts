import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import {
  type Board,
  type Position,
  type Step,
  type WarehouseData,
  adjacent,
  dealWarehouse,
  delivered,
  steps,
  swipe,
  walk,
  warehouseHint,
  wordSlots,
} from "../../src/games/engines/warehouse";

const data: WarehouseData = JSON.parse(
  readFileSync("public/generated/data/warehouse.json", "utf8"),
);

describe("Moving boxes", () => {
  test("Each witness takes single legal steps and puts each original box on its assigned target", () => {
    expect(data.boards.length).toBe(24);
    for (const board of data.boards) {
      let state: Position = board;
      const width = board.rows[0].length;
      for (const d of board.path.split("") as Step[]) {
        const next = walk(board, state, d);
        const delta = steps[d].dx + steps[d].dy * width;
        expect(next.player).toBe(state.player + delta);
        expect(adjacent(state.player, next.player, width)).toBe(d);
        expect(next.boxes).toEqual(
          state.boxes.map((at) => (at === next.player ? at + delta : at)),
        );
        expect(new Set([next.player, ...next.boxes]).size).toBe(
          state.boxes.length + 1,
        );
        for (const at of [next.player, ...next.boxes])
          expect(board.rows.join("")[at]).toBe(".");
        state = next;
      }
      expect(state.boxes).toEqual(board.targets);
      expect(delivered(board, state)).toBe(true);
      for (const verse of data.verses)
        expect(
          delivered(board, state, wordSlots(verse, board.boxes.length).words),
        ).toBe(true);
    }
  });

  test("Repeated live hints solve all boards while honoring each box's word", () => {
    for (const board of data.boards) {
      const words = board.boxes.map((_, i) => String(i));
      let state: Position = board;
      for (
        let n = 0;
        n < board.path.length && !delivered(board, state, words);
        n++
      ) {
        const d = warehouseHint(board, state, words);
        if (!d || d === "undo")
          throw new Error(`Lost a solvable path at move ${n}`);
        state = walk(board, state, d);
      }
      expect(state.boxes).toEqual(board.targets);
      expect(warehouseHint(board, state, words)).toBe(undefined);
    }
  });

  test("Walls, pulling and chain pushes are forbidden, and a dead end calls for undo", () => {
    const board: Board = {
      rows: ["#####", "#...#", "#...#", "#...#", "#####"],
      player: 11,
      boxes: [12],
      targets: [7],
      path: "DRU",
    };
    const trapped = walk(board, board, "R");
    expect(trapped.boxes).toEqual([13]);
    expect(walk(board, trapped, "R")).toBe(trapped);
    expect(walk(board, trapped, "L").boxes).toEqual([13]);
    expect(walk(board, board, "L")).toBe(board);
    expect(warehouseHint(board, trapped)).toBe("undo");
    expect(warehouseHint(board, board)).toBe("D");
    const chain = { player: 11, boxes: [12, 13] };
    expect(walk(board, chain, "R")).toBe(chain);
    expect(adjacent(4, 5, 5)).toBe(undefined);
    expect(adjacent(6, 12, 5)).toBe(undefined);
  });

  test("Swipes use physical axes and ignore taps and diagonals", () => {
    expect(swipe(35, -4, 12)).toBe("R");
    expect(swipe(-29, 2, 12)).toBe("L");
    expect(swipe(-7, 62, 12)).toBe("D");
    expect(swipe(0, -30, 12)).toBe("U");
    expect(swipe(7, 7, 12)).toBe(undefined);
    expect(swipe(27, 27, 12)).toBe(undefined);
  });

  test("Each deal has four different layouts and passages with the requested box count", () => {
    for (const level of [1, 2, 3] as const) {
      expect(data.boards.filter((b) => b.boxes.length === level).length).toBe(
        8,
      );
      const rounds = dealWarehouse(data, level);
      expect(new Set(rounds.map((r) => r.verse)).size).toBe(4);
      expect(new Set(rounds.map((r) => JSON.stringify(r.board))).size).toBe(4);
      for (const round of rounds) {
        expect(round.board.boxes.length).toBe(level);
        expect(round.holes.length).toBe(level);
      }
    }
  });
});

describe("Completing excerpts", () => {
  test("Every source, unpointed excerpt and priority list survives the shared export", () => {
    const expected = [
      ["בראשית א׳, ג׳", "יהי אור ויהי אור", [1, 3, 0]],
      ["בראשית א׳, ה׳", "ויהי ערב ויהי בקר יום אחד", [1, 3, 5]],
      ["בראשית א׳, ח׳", "ויהי ערב ויהי בקר יום שני", [5, 1, 3]],
      ["אבות א׳, ט״ו", "אמור מעט ועשה הרבה", [1, 3, 2]],
      ["אבות א׳, ו׳", "עשה לך רב וקנה לך חבר", [2, 5, 3]],
      ["אבות א׳, ו׳", "והוי דן את כל האדם לכף זכות", [6, 1, 4]],
      ["אבות א׳, י״ד", "אם אין אני לי מי לי", [2, 4, 1]],
      ["אבות א׳, י״ד", "ואם לא עכשיו אימתי", [3, 2, 1]],
    ] as const;
    expect(data.verses.length).toBe(expected.length);
    for (const [source, text, priority] of expected) {
      const verse = data.verses.find((v) => v.words.join(" ") === text)!;
      expect(verse.source).toBe(source);
      for (const count of [1, 2, 3]) {
        const holes = priority.slice(0, count).sort((a, b) => a - b);
        expect(wordSlots(verse, count)).toEqual({
          holes,
          words: holes.map((i) => text.split(" ")[i]),
        });
      }
    }
  });
  test("The two occurrences of אור may switch places, unlike ערב and בקר", () => {
    const board = data.boards.find((b) => b.boxes.length === 2)!;
    const swapped = {
      player: board.player,
      boxes: [...board.targets].reverse(),
    };
    const labels = (n: number) => wordSlots(data.verses[n], 2).words;
    expect(delivered(board, swapped)).toBe(true);
    expect(delivered(board, swapped, labels(0))).toBe(true);
    expect(delivered(board, swapped, labels(1))).toBe(false);
  });
});
