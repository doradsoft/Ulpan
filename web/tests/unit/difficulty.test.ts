import { expect, test } from "bun:test";
import {
  DEFAULT_FILTER,
  buildHomeSections,
  filterEligibleCards,
  pickSupportedLevel,
} from "../../src/core/catalog";
import { HebrewDay } from "../../src/core/hebrewCalendar";
import { getServerCatalog } from "../../src/core/serverData";
import {
  dealBoardRounds,
  makeCheckersFeast,
} from "../../src/games/engines/PuzzlesMazesBoardsEngine";
import { IMPLEMENTED_GAME_IDS } from "../../src/games/registry";

// The age decisions in #124 are independent of the current catalog. Reading
// only the levels the game advertises would miss a removed or added age.
const bands = {
  "0": "FACE_PARTS HAND_WASHING",
  "1": "CURSIVE_MATCH",
  "01": "WEEKDAYS DIRECTION_ODD",
  "12": "ANIMAL_DIET",
  "23": "TEFILLIN WORD_ROOTS SMART_SHOPPING CURRENCY CIPHER",
  "012": "PLURALS CREATION ANIMAL_HOMES PHONEMES EMOTIONS RHYMES",
  "123":
    "SYNONYMS MEZUZAH TZITZIT AFTER_BLESSING KOSHER_SIGNS EMERGENCY SHABBAT_MELACHOT TERUMOT GENDER_NUMBERS DIGITAL_CLOCK DIGITAL_DURATION ANALOG_DURATION RIVER_CROSSING MAGIC_SQUARES MATCHSTICKS CHESS CHECKERS SUDOKU",
  "0123":
    "OPPOSITES KOSHER_KITCHEN RECYCLING ROAD_SAFETY PRAYER_ORDER SHABBAT_HAVDALAH HANUKKIAH BEIN_ADAM WEATHER MOON_PHASES SHEKELS LENGTH_MEASURE KITCHEN_MEASURE TOWER_OF_HANOI SYMMETRY",
};

test("the shared catalog, age filter, series and launch level agree for all 50 calibrated lessons", () => {
  const catalog = getServerCatalog();
  const expected = new Map(
    Object.entries(bands).flatMap(([levels, ids]) =>
      ids.split(" ").map((id) => [id, levels] as const),
    ),
  );
  expect(expected.size).toBe(50);
  for (const age of [0, 1, 2, 3] as const) {
    const filter = { ...DEFAULT_FILTER, age };
    const eligible = filterEligibleCards(
      catalog,
      filter,
      HebrewDay.today(),
      { dates: [], portions: [] },
      IMPLEMENTED_GAME_IDS,
    );
    const displayed = new Set(
      buildHomeSections(catalog, eligible, filter)
        .flatMap((section) =>
          section.rows.flatMap((row) =>
            row.items.flatMap((item) =>
              item.kind === "game" ? [item.card] : item.matchingGames,
            ),
          ),
        )
        .map((card) => card.id),
    );
    for (const [id, levels] of expected) {
      const card = catalog.cards.find((card) => card.id === id)!;
      expect([id, card.levels.join("")]).toEqual([id, levels]);
      expect(displayed.has(id)).toBe(levels.includes(String(age)));
      const launched = pickSupportedLevel(card, age === 0 ? 3 : 0, age);
      if (displayed.has(id)) expect(launched).toBe(age);
      else expect(card.levels).toContain(launched);
    }
  }
});

test("older chess players need a deeper mate and face a stronger opponent", () => {
  const boards = ([1, 2, 3] as const).map((level) =>
    dealBoardRounds(true, level),
  );
  expect(boards.map((rounds) => rounds.map((round) => round.aim))).toEqual([
    ["stars", "stars", "race"],
    ["mate1", "mate1", "game"],
    ["mate2", "mate2", "game"],
  ]);
  expect(boards[2]![2]!.depth).toBeGreaterThan(boards[1]![2]!.depth);
});

type Position = ReturnType<typeof makeCheckersFeast>;
function captures(pos: Position, depth = 0): number[] {
  const jumps = pos.moves().filter((move) => move.taken >= 0);
  if (!pos.player || !jumps.length) return [depth];
  return jumps.flatMap((jump) => captures(pos.step(jump), depth + 1));
}

test("checkers offers a solvable chain and a genuine choice, even when the deal has to fall back", () => {
  for (const level of [1, 2, 3] as const) {
    const rounds = dealBoardRounds(false, level);
    expect(rounds[2]!.start.side).toBe(level === 1 ? 6 : 8);
    expect(
      rounds.slice(0, 2).map((r) => r.start.cells.filter((c) => c < 0).length),
    ).toEqual(
      [
        [1, 2],
        [2, 3],
        [4, 5],
      ][level - 1],
    );
  }
  for (const count of [1, 2, 3, 4, 5]) {
    for (let seed = 0; seed < 25; seed++) {
      let state = seed;
      const board = makeCheckersFeast(count, () => {
        state = (state * 16807) % 2147483647;
        return state / 2147483647;
      });
      const paths = captures(board);
      expect(Math.max(...paths)).toBe(count);
      if (count >= 3) expect(Math.min(...paths)).toBeLessThanOrEqual(count - 1);
    }
  }
});
