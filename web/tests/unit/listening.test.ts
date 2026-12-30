import { describe, expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import type { Level } from "../../src/core/types";
import {
  CallRun,
  type ListeningData,
  type Place,
  Rattle,
  dealHaman,
  dealSea,
  dealSides,
} from "../../src/games/engines/listening";

const data: ListeningData = JSON.parse(
  readFileSync("../android/app/src/main/assets/listening.json", "utf8"),
);
const levels: Level[] = [0, 1, 2, 3];
const sea = (targets: Place[], window = 1000) =>
  new CallRun({
    start: 1,
    pace: { window, noise: 0, hush: 0 },
    calls: targets.map((target) => ({
      spoken: ["ים", "jˈam"],
      target,
      hold: 1000,
      key: 0,
      rest: 400,
    })),
  });
const haman = (targets: Place[], window = 1000, hush = 1000) =>
  new CallRun({
    start: 0,
    pace: { window, noise: 1500, hush },
    calls: targets.map((target) => ({
      spoken: ["ה|מן", "ha|mˈan"],
      target,
      hold: 300,
      key: 0,
    })),
  });
const hear = (run: CallRun) => {
  run.open();
  run.spoken();
};
const wait = (run: CallRun, ms: number) => {
  for (let i = 0; i < ms / 40; i++) run.tick(40);
};

describe("Calls to listen to", () => {
  test("Runs at sea mix staying with jumping, and pictures belong to their side", () => {
    expect(dealSides(4, 0, Math.random)).toEqual([0, 1, 0, 1]);
    for (let n = 0; n < 60; n++)
      for (const level of levels)
        for (const stage of [0, 1, 2]) {
          const { calls } = dealSea(data.sea, level, stage);
          expect(calls.length).toBe([4, 6, 8, 10][level]);
          // No thing is called twice, so a long run on one side may use its plain word.
          const named = calls.flatMap((call) => call.art ?? []);
          expect(named.length).toBeLessThanOrEqual(
            data.sea.paces[level].things[stage],
          );
          expect(new Set(named).size).toBe(named.length);
          for (const call of calls)
            if (call.art)
              expect(
                data.sea.things.find((thing) => thing.art === call.art)?.side,
              ).toBe(call.target);
          if (!level) continue;
          const stays = calls.map(
            (call, i) => call.target === (i ? calls[i - 1].target : 1),
          );
          expect(stays.filter(Boolean).length).toBeGreaterThanOrEqual(2);
          expect(stays.join().includes("true,true,true")).toBe(false);
        }
  });

  test("The caller confuses only with fair calls, and more of them as players grow", () => {
    const { decoys, starts, nots, sides, paces } = data.sea;
    for (let n = 0; n < 60; n++)
      for (const level of levels)
        for (const stage of [0, 1, 2]) {
          const { calls } = dealSea(data.sea, level, stage);
          const pace = paces[level];
          let before: Place = 1;
          const seen = { decoys: 0, starts: 0, nots: 0 };
          for (const { spoken, target, decoy, key, rest } of calls) {
            expect(pace.rests[stage]).toContain(rest as number);
            const words = spoken[0].split(" ");
            const last = words[words.length - 1];
            if (decoy) {
              // It sounds like the place where the player is not.
              seen.decoys++;
              expect(target).toBe(before);
              expect(decoys[1 - before].map((w) => w[0])).toContain(spoken[0]);
            } else if (words.length > 1) {
              const not = words[0] === "לא";
              seen[not ? "nots" : "starts"]++;
              expect(
                (not ? [nots[target]] : starts[target]).map((w) => w[0]),
              ).toContain(spoken[0]);
              expect(last).toBe(sides[not ? 1 - target : target][0]);
              expect(spoken[0].split(/[| ]/).slice(key).join("|")).toBe(last);
            } else expect(key).toBe(0);
            before = target;
          }
          expect(seen).toEqual({
            decoys: pace.decoys[stage],
            starts: pace.starts[stage],
            nots: pace.nots[stage],
          });
        }
    // The sounds of a decoy are close to its side, but never name a place.
    for (const [text, ipa] of [...decoys, ...starts].flat()) {
      expect(text.split(/[| ]/).length).toBe(ipa.split(/[| ]/).length);
    }
  });

  test("Noise is expected wherever המן is named, and one verse for teens never names him", () => {
    const seen = new Set<string | undefined>();
    for (let n = 0; n < 60; n++)
      for (const level of levels) {
        const rounds = dealHaman(data.haman, level);
        expect(rounds.length).toBe(3);
        for (const { calls, source } of rounds) {
          if (level) seen.add(source);
          for (const { spoken, target } of calls)
            expect(target === 1).toBe(
              spoken[0]
                .replaceAll("|", "")
                .split(" ")
                .some((word) => /^[ולמשכב]?המן$/.test(word)),
            );
        }
        expect(
          rounds.filter(({ calls }) => !calls.some((call) => call.target))
            .length,
        ).toBe(level === 3 ? 1 : 0);
      }
    expect(seen.size).toBe(data.haman.verses.length);
  });

  test("Jump, stay and jump early, and a late or needless jump starts over", () => {
    const run = sea([0, 0, 1]);
    run.start();
    hear(run);
    run.move(0);
    expect(run.phase).toBe("rest");
    wait(run, 400);
    hear(run);
    wait(run, 1000);
    expect(run.index).toBe(2);
    run.open();
    run.move(1);
    expect(run.phase).toBe("open");
    run.spoken();
    wait(run, 400);
    expect(run.phase).toBe("done");

    const late = sea([1, 0]);
    late.start();
    hear(late);
    wait(late, 1000);
    hear(late);
    wait(late, 960);
    expect(late.phase).toBe("react");
    wait(late, 40);
    expect(late.phase).toBe("missed");
    late.retry();
    expect([late.index, late.place]).toEqual([0, 1]);
    hear(late);
    late.move(0);
    expect(late.phase).toBe("missed");
  });

  test("Noise at המן has to end, and noise at another word starts over", () => {
    const run = haman([0, 1, 0]);
    run.start();
    hear(run);
    wait(run, 320);
    hear(run);
    run.move(1);
    expect(run.phase).toBe("noise");
    wait(run, 1520);
    expect(run.phase).toBe("hush");
    run.move(0);
    wait(run, 400);
    expect(run.index).toBe(2);
    run.move(1);
    expect(run.phase).toBe("missed");

    const loud = haman([1]);
    loud.start();
    hear(loud);
    loud.move(1);
    wait(loud, 2520);
    expect(loud.phase).toBe("missed");
  });

  test("Toddlers are waited for and never start over", () => {
    const run = haman([0, 1], 0, 0);
    run.start();
    hear(run);
    wait(run, 320);
    hear(run);
    wait(run, 20000);
    expect(run.phase).toBe("react");
    run.move(1);
    wait(run, 20000);
    expect(run.phase).toBe("hush");
    run.move(0);
    wait(run, 400);
    expect(run.phase).toBe("done");

    const wrong = sea([0, 1], 0);
    wrong.start();
    hear(wrong);
    wrong.move(0);
    wait(wrong, 400);
    wrong.move(1);
    expect(wrong.phase).toBe("missed");
    wrong.retry();
    expect([wrong.index, wrong.place]).toEqual([1, 0]);
  });

  test("Only repeated turns make noise", () => {
    const rattle = new Rattle();
    rattle.pulse(1000);
    expect(rattle.on(1001)).toBe(false);
    rattle.pulse(1600);
    expect(rattle.on(1601)).toBe(false);
    rattle.pulse(1900);
    expect(rattle.on(1901)).toBe(true);
    expect(rattle.on(2320)).toBe(false);
    for (let i = 0; i <= 20; i++) rattle.follow("x", i * 30, 22, 5000 + i * 10);
    expect(rattle.on(5201)).toBe(false);
    for (let i = 0; i <= 6; i++)
      rattle.follow("x", (i % 2) * 60, 22, 6000 + i * 100);
    expect(rattle.on(6601)).toBe(true);
  });
});
