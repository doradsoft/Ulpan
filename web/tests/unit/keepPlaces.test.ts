import { expect, test } from "bun:test";
import { keepPlaces } from "../../src/components/KeepPlaces";

const pieces = (names: string) => [...names].map((key) => ({ key }));
const shown = (slots: ReturnType<typeof keepPlaces>) =>
  slots.map((s) => (s.used ? "_" : s.piece.key)).join("");

test("a used piece leaves its place empty and may come back to it", () => {
  let tray = keepPlaces([], pieces("abcd"));
  tray = keepPlaces(tray, pieces("acd"));
  expect(shown(tray)).toBe("a_cd");
  tray = keepPlaces(tray, pieces("cd"));
  expect(shown(tray)).toBe("__cd");
  tray = keepPlaces(tray, pieces("bcd"));
  expect(shown(tray)).toBe("_bcd");
});

test("the parts of a piece fill the empty places before new ones", () => {
  const tray = keepPlaces(keepPlaces([], pieces("abc")), pieces("axyc"));
  expect(shown(tray)).toBe("axcy");
});

test("another deal starts a full tray, also with the same names", () => {
  const last = keepPlaces(keepPlaces([], pieces("abc")), pieces("b"));
  expect(shown(keepPlaces(last, pieces("xy")))).toBe("xy");
  const empty = keepPlaces(last, []);
  expect(shown(empty)).toBe("");
  expect(shown(keepPlaces(empty, pieces("ca")))).toBe("ca");
});
