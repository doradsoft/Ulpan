import { expect, test } from "bun:test";
import {
  clockInstruction,
  clockReading,
} from "../../src/games/engines/clockReading";

test("clock speech composes every generated time with matching Hebrew syllables", () => {
  for (let m = 0; m < 1440; m += 5) {
    for (const target of [
      clockReading(m),
      clockReading(m, true),
      clockReading(m, true, true),
    ]) {
      for (const value of [
        target,
        clockInstruction("setting", target),
        clockInstruction("fixing", target),
        clockInstruction("station", target),
      ]) {
        expect(value.syllables.length).toBe(value.sounds.length);
        expect(/[0-9\u05d0-\u05ea]/.test(value.ipa)).toBe(false);
        expect(value.text.includes("undefined")).toBe(false);
      }
    }
  }
});
test("the requested time is pronounced in context, including quarter to and 24-hour signs", () => {
  const eight = clockReading(8 * 60 + 15);
  expect(eight.text).toBe("שמונה ורבע");
  expect(clockInstruction("setting", eight).text).toBe(
    "כוונו את השעון ל־שמונה ורבע",
  );
  expect(clockReading(23 * 60 + 45, true).text).toBe("רבע לשתים עשרה בלילה");
  expect(clockReading(16 * 60 + 30, true, true).text).toBe(
    "שש עשרה ושלושים דקות",
  );
  expect(clockReading(0, true).text).toBe("שתים עשרה בדיוק בלילה");
});
