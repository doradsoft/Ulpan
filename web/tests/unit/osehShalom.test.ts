import { expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import {
  type OsehRun,
  type Side,
  bow,
  bows,
  nextMove,
  osehRounds,
  start,
  step,
  waited,
} from "../../src/games/engines/osehShalom";

const walk = (run: OsehRun, ...sides: Side[]) => sides.reduce(step, run);
const bowed = () =>
  waited(bows.reduce(bow, walk(start, "right", "left", "right", "left")));

test("A tiny step with the right foot, or the left foot at once, ends with the feet side by side", () => {
  const tiny = step(start, "right");
  expect([tiny.left, tiny.right]).toEqual([0, 0.25]);
  for (const opening of [["right", "left"], ["left"]] as Side[][]) {
    const run = walk(start, ...opening, "right", "left");
    expect(run).toEqual({
      ...start,
      phase: "bow",
      left: 2,
      right: 2,
    });
  }
});

test("Mistakes in the order return to the start, and a wait ignores touches", () => {
  const wrong = [
    walk(start, "right", "right"),
    walk(start, "left", "left"),
    walk(start, "right", "left", "right", "left", "right"),
    bow(walk(start, "right", "left", "right", "left"), "right"),
    walk(bowed(), "right", "right"),
  ];
  for (const run of wrong) expect(run).toEqual({ ...start, mistakes: 1 });
  expect(bow(start, "left")).toBe(start);
  const wait = bows.reduce(bow, walk(start, "left", "right", "left"));
  expect(wait.phase).toBe("wait");
  expect(step(wait, "right")).toBe(wait);
  expect(nextMove(wait)).toBe(null);
});

test("Either foot may start the way forward, and following the glow finishes every round", () => {
  for (const [a, b] of [
    ["left", "right"],
    ["right", "left"],
  ] as [Side, Side][])
    expect(walk(bowed(), a, b, a)).toEqual({
      ...start,
      phase: "done",
      count: 3,
      last: a,
    });
  let run = start;
  for (let i = 0; run.phase !== "done" && i < 20; i++) {
    const next = nextMove(run);
    run = !next
      ? waited(run)
      : next.kind === "step"
        ? step(run, next.side)
        : bow(run, next.to);
  }
  expect([run.phase, run.mistakes]).toEqual(["done", 0]);
});

test("Levels change the view and the help, and every line can be spoken", () => {
  expect(osehRounds(1).map((r) => r.front)).toEqual([false, false, false]);
  expect(osehRounds(2).map((r) => r.front)).toEqual([false, false, true]);
  const { readings } = JSON.parse(
    readFileSync("public/generated/data/hebrew.json", "utf8"),
  );
  for (const line of [
    "איך נפרדים בסוף התפילה?",
    "עושה שלום במרומיו",
    "הוא יעשה שלום עלינו",
    "ועל כל ישראל ואמרו אמן",
    "ימין",
    "שמאל",
  ])
    expect(line in readings).toBe(true);
  for (const name of [
    "hall",
    "rear",
    "front",
    "back",
    "front_bow",
    "back_bow",
    "shoe_front",
    "shoe_back",
    "print",
    "print_next",
  ])
    expect(existsSync(`public/generated/art/object_oseh_${name}.webp`)).toBe(
      true,
    );
});
