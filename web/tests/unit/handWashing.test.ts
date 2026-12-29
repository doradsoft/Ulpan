import { expect, test } from "bun:test";
import {
  POURS,
  dealLooks,
  glowDelay,
  handUnder,
  nextHand,
  pourOn,
  washed,
} from "../../src/games/engines/handWashing";

test("the hands take turns from the right, three times each", () => {
  let poured = 0;
  const order = [];
  while (poured < POURS) {
    order.push(nextHand(poured));
    poured = pourOn(poured, nextHand(poured));
  }
  expect(order).toEqual(["right", "left", "right", "left", "right", "left"]);
  expect([washed(poured, "right"), washed(poured, "left")]).toEqual([3, 3]);
  expect([washed(3, "right"), washed(3, "left")]).toEqual([2, 1]);
});

test("the wrong hand empties the count at every step", () => {
  for (let poured = 0; poured < POURS; poured++) {
    const wrong = nextHand(poured) === "right" ? "left" : "right";
    expect(pourOn(poured, wrong)).toBe(0);
  }
});

test("a dragged cup that trembles over a hand pours once", () => {
  expect(handUnder(200, null)).toBe(null);
  expect(handUnder(250, null)).toBe("right");
  expect(handUnder(230, null)).toBe(null);
  expect(handUnder(230, "right")).toBe("right");
  expect(handUnder(200, "right")).toBe(null);
  expect(handUnder(170, null)).toBe(null);
  expect(handUnder(170, "left")).toBe("left");
  expect(handUnder(150, "right")).toBe("left");
});

test("the first hand glows at once and later help fades", () => {
  expect([0, 1, 2].map((round) => glowDelay(round, 0))).toEqual([0, 0, 0]);
  expect([0, 1, 2].map((round) => glowDelay(round, 1))).toEqual([
    0, 2500, 5000,
  ]);
});

test("three children look different in every deal", () => {
  for (let i = 0; i < 50; i++) {
    const looks = dealLooks();
    expect(looks.length).toBe(3);
    for (const part of ["skin", "sleeve", "wall"] as const)
      expect(new Set(looks.map((look) => look[part])).size).toBe(3);
  }
});
