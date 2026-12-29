import { expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import {
  type Custom,
  type LulavRound,
  type LulavRun,
  type Swing,
  type Way,
  directions,
  finished,
  lulavRounds,
  nearest,
  orders,
  start,
  still,
  swing,
  wanted,
  wave,
  ways,
} from "../../src/games/engines/lulav";

const round = (custom: Custom, hallel = false): LulavRound => ({
  custom,
  guide: "none",
  hallel,
});
const thrice = (run: LulavRun, by: LulavRound, way: Way) =>
  [way, way, way].reduce((now, to) => wave(now, by, to), run);

test("Each custom finishes with its own order, three waves to every way", () => {
  expect(orders.ashkenaz.join(" ")).toBe("east south west north up down");
  expect(orders.sepharad.join(" ")).toBe("south north east up down west");
  for (const custom of ["ashkenaz", "sepharad"] as const) {
    const by = round(custom);
    const run = orders[custom].reduce(
      (now, way) => thrice(now, by, way),
      start,
    );
    expect(finished(run)).toBe(true);
    expect(run.mistakes).toBe(0);
    expect(wave(run, by, "up")).toBe(run);
    const other = orders[custom === "ashkenaz" ? "sepharad" : "ashkenaz"][0];
    expect(wave(start, by, other).mistakes).toBe(1);
  }
});

test("A mistake keeps what was done, and moving on after one wave is a mistake", () => {
  const by = round("ashkenaz");
  const one = wave(start, by, "east");
  const wrong = wave(wave(one, by, "south"), by, "south");
  expect(wrong).toEqual({ ...one, mistakes: 2, misses: 2 });
  expect(wave(wrong, by, "east")).toEqual({ ...wrong, waved: 2, misses: 0 });
});

test("Nobody waves at the Name", () => {
  const by = round("sepharad", true);
  const name = thrice(start, by, "south");
  expect(name.resting).toBe(true);
  expect(wanted(name, by)).toBe(null);
  expect(wave(name, by, "north")).toBe(name);
  expect(wave({ ...name, resting: false }, by, "north").waved).toBe(1);
});

test("The ways are 60 degrees apart, and a touch near one of them counts for it", () => {
  for (const way of ways) {
    const [x, y] = directions[way];
    expect(nearest(x * 100 + y * 40, y * 100 - x * 40)).toBe(way);
  }
});

function follow(points: [number, number][], next: Way | null, from = still) {
  const told: Way[] = [];
  let now: Swing = from;
  for (const [x, y] of points) {
    const [after, way] = swing(now, x, y, next);
    now = after;
    if (way) told.push(way);
  }
  return { now, told };
}

test("One touch holds many waves, and a short pull or a swing past the chest is none", () => {
  const out: [number, number] = [100, -58];
  const past: [number, number] = [-100, 58];
  expect(follow([out, [10, 0], out, [0, 0], out], "east").told).toEqual([
    "east",
    "east",
  ]);
  expect(
    follow(
      [
        [50, -30],
        [0, 0],
      ],
      "east",
    ).told,
  ).toEqual([]);
  expect(follow([out, [0, 0], past, [0, 0]], "east").told).toEqual(["east"]);
  // Without a wave before it, the other side is told at once and only once.
  expect(follow([past, past, [0, 0]], "east").told).toEqual(["west"]);
  expect(follow([out, [0, 0]], null).told).toEqual([]);
});

test("The customs come in pairs at every level, and their pictures and words exist", () => {
  expect(lulavRounds(1).map((r) => r.guide)).toEqual(["glow", "glow"]);
  expect(lulavRounds(2).map((r) => r.guide)).toEqual([
    "order",
    "order",
    "none",
    "none",
  ]);
  expect(lulavRounds(3).every((r) => r.hallel && r.guide === "none")).toBe(
    true,
  );
  expect(lulavRounds(2, () => 0.9).map((r) => r.custom)).toEqual([
    "sepharad",
    "ashkenaz",
    "sepharad",
    "ashkenaz",
  ]);
  const root = "public/generated";
  for (const name of ["sukkah", "shul", "boy", "bundle"])
    expect(existsSync(`${root}/art/object_lulav_${name}.webp`)).toBe(true);
  const { cards } = JSON.parse(
    readFileSync(`${root}/data/catalog.json`, "utf8"),
  );
  const card = cards.find((c: { id: string }) => c.id === "LULAV");
  expect(card.levels).toEqual([1, 2, 3]);
});
