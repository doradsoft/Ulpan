import { describe, expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import path from "node:path";
import { lookupReading } from "../../src/core/reading";
import { emotions, parts, wrong } from "../../src/games/engines/world/Faces";
import {
  feeding,
  homes,
  recycling,
} from "../../src/games/engines/world/Nature";
import {
  blocker,
  crossingClear,
  doorFits,
  emergency,
  nextLook,
  road,
} from "../../src/games/engines/world/Safety";
import {
  distance,
  fits,
  moon,
  week,
  weekdays,
} from "../../src/games/engines/world/Time";
import { degrees, weather } from "../../src/games/engines/world/Weather";
import type { Sorting, World } from "../../src/games/engines/world/shared";

const assets = path.resolve(__dirname, "../../public/generated");
const data: World = JSON.parse(
  readFileSync(path.join(assets, "data/world.json"), "utf8"),
);

function checkTargets(r: Sorting) {
  const places = new Set(r.places.map((t) => t.id));
  expect(places.size).toBe(r.places.length);
  expect(r.tiles.length).toBeGreaterThan(0);
  const all = r.tiles.flatMap((t) => [t, ...(t.parts ?? [])]);
  expect(new Set(all.map((t) => t.id)).size).toBe(all.length);
  for (const tile of all) {
    expect(places.has(tile.to)).toBe(true);
    const pic = tile.pic ?? tile.id;
    const key = /^(object|organism)_/.test(pic) ? pic : `object_${pic}`;
    expect(existsSync(path.join(assets, "art", `${key}.webp`))).toBe(true);
  }
}
describe("Native visual lessons", () => {
  test("Animal and recycling boards always have a legal destination for every piece, even after disassembly", () => {
    for (let i = 0; i < 12; i++) {
      for (const level of [0, 1, 2, 3]) {
        const yards = recycling(data, level);
        expect(yards.length).toBe(4);
        for (const [index, yard] of yards.entries()) {
          checkTargets(yard);
          expect(yard.tiles.length).toBe([3, index < 2 ? 4 : 5, 5, 6][level]);
          expect(yard.tiles.some((t) => t.parts)).toBe(level >= 2);
          expect(yard.places.some((p) => p.id === "geniza" && !p.aside)).toBe(
            false,
          );
        }
        if (level < 3)
          for (const land of homes(data, level)) checkTargets(land);
      }
      for (const level of [1, 2]) {
        const tables = feeding(data, level);
        expect(tables.map((t) => t.tiles.length)).toEqual(
          level === 1 ? [4, 4, 5, 5] : [6, 6, 4, 4],
        );
        for (const [i, round] of tables.entries()) {
          checkTargets(round);
          expect(new Set(round.tiles.map((t) => t.to)).size).toBe(3);
          expect(round.tiles.every((t) => t.name === "")).toBe(
            level === 2 && i > 1,
          );
        }
      }
    }
  });
  test("The toy dialer accepts equivalent services and never treats everyday needs as emergencies", () => {
    expect(data.calls.hurt.numbers).toEqual(["101", "1221"]);
    expect(data.calls.wire.numbers).toEqual(["103", "102", "100"]);
    expect(data.calls.homework.numbers).toEqual([]);
    expect(emergency(data, 1).length).toBe(5);
    expect(emergency(data, 2).length).toBe(6);
    const scenes = emergency(data, 3).map((s) => s.id);
    expect(scenes).toContain("highQuake");
    expect(scenes).toContain("homeSiren");
    expect(doorFits(true, false)).toBe(true);
    expect(doorFits(false, true)).toBe(true);
    expect(doorFits(true, true)).toBe(false);
    expect(doorFits(false, false)).toBe(false);
  });
  test("Crosswalk timing and every junction permit only drivers with clear priority", () => {
    expect([4699, 4700, 8000, 8001, 13700].map(crossingClear)).toEqual([
      false,
      true,
      true,
      false,
      true,
    ]);
    expect([true, false, true].reduce(nextLook, 0)).toBe(3);
    expect([true, true, false].reduce(nextLook, 0)).toBe(2);
    expect(data.junctions.length).toBe(6);
    const stop = data.junctions[0];
    expect(blocker(stop, ["red"], "yellow")).toBe("מחכים מול תמרור עצור");
    expect(blocker(stop, ["blue", "red"], "yellow")).toBe(undefined);
    for (const j of data.junctions) {
      const gone: string[] = [];
      for (let i = 0; i < j.users.length; i++) {
        const ready = j.users.find(
          ({ user }) => !gone.includes(user) && !blocker(j, gone, user),
        );
        expect(Boolean(ready)).toBe(true);
        gone.push(ready!.user);
      }
    }
    for (const level of [0, 1, 2, 3]) {
      const rounds = road(data, level);
      expect(rounds.length).toBe(level ? 5 : 4);
      for (const r of rounds) if ("tiles" in r) checkTargets(r);
    }
  });
  test("Faces accept each native variation, avoid misleading objects and start from a core feature", () => {
    expect(Object.keys(data.moods).length).toBe(17);
    expect(wrong(data.moods.happy, ["flat", "wide", "gentle"])).toEqual([]);
    expect(wrong(data.moods.happy, ["angry", "open", "frown"])).toEqual([0, 2]);
    const dealt = parts();
    expect(new Set(dealt).size).toBe(5);
    expect(["עיניים", "אוזניים", "פה", "אף"]).toContain(dealt[0]);
    for (const level of [1, 2]) {
      const aids = emotions(data, level).filter((r) => r.trouble);
      expect(aids.length).toBe(2);
      for (const task of aids) {
        expect(task.options?.length).toBe(level === 1 ? 3 : 5);
        expect(task.options).toContain(task.trouble?.help);
        expect(task.options?.includes(task.trouble!.also)).toBe(false);
      }
    }
  });
  test("Monday is sheni on a cabin and in questions, while two signs still uses shnei", () => {
    const { readings } = JSON.parse(
      readFileSync(path.join(assets, "data/hebrew.json"), "utf8"),
    );
    const monday = weekdays[1];
    expect(monday.label.text).toBe("שני");
    expect(monday.label.ipa).toBe("ʃenˈi");
    expect(monday.asked.text).toBe("יום שני?");
    expect(monday.asked.pronunciation).toBe("jˈom ʃe|nˈi");
    for (const day of weekdays) {
      expect(day.asked.ipa).toBe(lookupReading(day.asked.text, readings)?.ipa);
    }
    const count = lookupReading("שני", readings)!;
    expect(count.key === monday.label.key).toBe(false);
    expect([count.ipa, lookupReading("סימנים", readings)?.ipa].join(" ")).toBe(
      "ʃnˈej simanˈim",
    );
    expect(lookupReading("שני הסימנים", readings)?.ipa).toBe(
      "ʃnˈej hasimanˈim",
    );
    expect(lookupReading("יום שני בבוקר", readings)?.ipa).toBe(
      "jˈom ʃenˈi babˈokeʁ",
    );
  });
  test("Week boundaries, both half moons and the full range of waxing nights", () => {
    const baby = week(0);
    expect(baby.filter((r) => r.today === 6 && r.jump === 1).length).toBe(1);
    const little = week(1);
    expect(little.filter((r) => r.masked).length).toBe(2);
    expect(
      little.filter((r) => r.today + r.jump < 0 || r.today + r.jump > 6).length,
    ).toBe(2);
    expect(distance(29.53, 0)).toBeCloseTo(0, 6);
    const basic = moon(1)[0];
    const older = moon(2)[2];
    if (!Array.isArray(basic) || !Array.isArray(older))
      throw Error("missing sky");
    const half = basic.find((t) => t.name === "חצי ירח")!;
    expect(fits(half, 7.4) && fits(half, 22.1)).toBe(true);
    expect(fits(older[0], 1) && fits(older[0], 14.6)).toBe(true);
    expect(fits(older[0], 22)).toBe(false);
  });
  test("Dressing always includes a coat in snow. Teen questions cross zero in both directions", () => {
    expect(degrees(-1).text).toBe("מינוס מעלה אחת");
    for (const level of [0, 1, 2, 3]) {
      const rounds = weather(data, level);
      expect(rounds.length).toBe([4, 5, 5, 4][level]);
      for (const r of rounds) {
        if ("tiles" in r) checkTargets(r);
        if ("sky" in r && r.sky === "snow") expect(r.tray).toContain("coat");
        if ("kind" in r) {
          expect(r.start < r.target || r.start > (r.upper ?? r.target)).toBe(
            true,
          );
          if (level === 3 && r.kind === "change")
            expect(Math.sign(r.start)).toBe(-Math.sign(r.target));
        }
      }
    }
  });
});
