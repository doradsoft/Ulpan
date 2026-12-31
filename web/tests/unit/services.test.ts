import { expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import { DealHistory } from "../../src/core/dealHistory";
import type { CatalogData } from "../../src/core/types";
import {
  type Service,
  dealService,
  serviceNames,
} from "../../src/games/engines/services";
import {
  type UniformRound,
  completes,
  dealUniform,
  paradeOf,
  targetCount,
  uniformSets,
} from "../../src/games/engines/uniforms";
import {
  type Position,
  type WarehouseData,
  dealWarehouse,
  delivered,
  walk,
  warehouseHint,
} from "../../src/games/engines/warehouse";

function exported<T>(filename: string): T {
  return JSON.parse(
    readFileSync(`public/generated/data/${filename}.json`, "utf8"),
  );
}

const services = exported<Record<string, Service>>("services");
const warehouse = exported<WarehouseData>("warehouse");
const catalog = exported<CatalogData>("catalog");

const rankCounts: Record<string, number> = {
  IDF: 18,
  POLICE: 17,
  MDA: 19,
  FIRE_RESCUE: 15,
};

test("Each service owns age-appropriate cards and a complete ordered set of badge images", () => {
  expect(Object.keys(services).sort()).toEqual([
    "FIRE_RESCUE",
    "IDF",
    "MDA",
    "POLICE",
  ]);
  for (const [id, service] of Object.entries(services)) {
    expect(serviceNames[id]).toBe(
      catalog.topics.find((t) => t.id === id)?.name,
    );
    const owned = catalog.cards
      .filter((c) => c.topics.length === 1 && c.topics[0] === id)
      .map((c) => c.id.slice(id.length + 1));
    expect(owned).toEqual([
      "RANKS",
      ...(["MDA", "FIRE_RESCUE"].includes(id) ? [] : ["UNITS"]),
      ...(id === "IDF" ? [] : ["MAP"]),
      "DEPOT",
    ]);
    for (const suffix of owned) {
      const card = catalog.cards.find((c) => c.id === `${id}_${suffix}`)!;
      expect(card.topics).toEqual([id]);
      expect(card.levels).toEqual(
        suffix === "DEPOT" || suffix === "MAP" ? [1, 2, 3] : [2, 3],
      );
    }
    const ranks = service.tracks.flatMap((track) => track.ranks);
    expect(ranks.length).toBe(rankCounts[id]);
    expect(new Set(ranks.map((rank) => rank.art)).size).toBe(ranks.length);
    for (const track of service.tracks) {
      expect(track.ranks.length).toBeGreaterThanOrEqual(3);
      expect(new Set(track.ranks.map((rank) => rank.name)).size).toBe(
        track.ranks.length,
      );
    }
    for (const { art } of ranks)
      expect(existsSync(`public/generated/art/${art}.webp`)).toBe(true);
    expect(new Set(service.equipment.map((item) => item.shelf)).size).toBe(
      service.equipment.length,
    );
  }
});

test("Every insignia has its own picture and a description that does not name its unit", () => {
  for (const [id, { insignia }] of Object.entries(services)) {
    expect(insignia.length > 0).toBe(["IDF", "POLICE"].includes(id));
    if (insignia.length)
      for (const level of [2, 3])
        expect(insignia.some((set) => set.levels.includes(level))).toBe(true);
    for (const set of insignia) {
      expect(set.units.length).toBeGreaterThanOrEqual(6);
      for (const key of ["name", "look", "art"] as const)
        expect(new Set(set.units.map((unit) => unit[key])).size).toBe(
          set.units.length,
        );
      for (const { art } of set.units)
        expect(existsSync(`public/generated/art/${art}.webp`)).toBe(true);
    }
  }
});

const seeded = (seed: number) => {
  // Spread the seeds, since close ones open with close numbers.
  let state = (seed * 5_000_011) % 2147483647;
  return () => {
    state = (state * 48271) % 2147483647;
    return state / 2147483647;
  };
};

test("Shuffling never changes the rank answers", () => {
  for (const service of Object.values(services)) {
    for (const level of [2, 3] as const) {
      const arrangements = new Set<string>();
      const shown = new Set<string>();
      for (let seed = 1; seed <= 400; seed++) {
        const ranks = dealService(service, level, seeded(seed));
        const track = service.tracks.find((t) => t.name === ranks.title)!;
        expect(new Set(ranks.slots).size).toBe(3);
        if (level === 3) {
          const places = ranks.slots.map((slot) =>
            track.ranks.findIndex((rank) => rank === slot),
          );
          expect(places).toEqual(places.toSorted((a, b) => a - b));
          expect(ranks.tray.every((item, i) => item === ranks.slots[i])).toBe(
            false,
          );
        }
        expect(new Set(ranks.tray)).toEqual(new Set(ranks.slots));
        for (const rank of ranks.slots) {
          expect(track.ranks.find((r) => r.art === rank.art)?.name).toBe(
            rank.name,
          );
          shown.add(rank.art);
        }
        arrangements.add(JSON.stringify([ranks.slots, ranks.tray]));
      }
      expect(arrangements.size).toBeGreaterThan(1);
      expect(shown.size).toBe(
        service.tracks.flatMap((track) => track.ranks).length,
      );
    }
  }
});

test("Every unit is on parade once before one comes back, and never the dressed one", () => {
  const { kits } = services.IDF.uniform!;
  expect(new Set(kits.map((kit) => paradeOf(kits, kit))).size).toBe(
    kits.length,
  );
  for (const kit of kits) {
    const parade = paradeOf(kits, kit);
    expect(parade === kit).toBe(false);
    const [first] = dealUniform(services.IDF, 2, Math.random, undefined, kit);
    const shown = first.items.map((item) => item.art);
    for (const { art } of parade.items) expect(shown).toContain(art);
  }
});

test("Every stage of the unit games has one answer for each place, and every unit takes part", () => {
  const stages: Record<string, UniformRound["kind"][]> = {
    IDF2: ["places", "dress", "line"],
    IDF3: ["places", "dress", "line", "mixed"],
    POLICE2: ["places", "line", "line"],
    POLICE3: ["places", "line", "line"],
  };
  for (const id of ["IDF", "POLICE"]) {
    const service = services[id];
    const uniform = service.uniform!;
    for (const level of [2, 3] as const) {
      const worn = new Set<string>();
      const dressed = new Set<string>();
      for (let seed = 1; seed <= 600; seed++) {
        const rounds = dealUniform(service, level, seeded(seed));
        expect(rounds.map((round) => round.kind)).toEqual(stages[id + level]);
        for (const round of rounds) {
          expect(Object.keys(uniform.views)).toContain(round.view);
          expect(new Set(round.items.map((item) => item.art)).size).toBe(
            round.items.length,
          );
          expect(new Set(round.items.map((item) => item.label)).size).toBe(
            round.items.length,
          );
          const homes = round.items.map((item) => item.home);
          for (let i = 0; i < targetCount(round); i++)
            expect(homes).toContain(i);
          for (const { spot } of round.items)
            expect(Object.keys(uniform.spots)).toContain(spot);
          const owned = homes.flatMap((home, i) =>
            home === undefined ? [] : [i],
          );
          expect(completes(round, owned.slice(1))).toBe(false);
          expect(completes(round, owned)).toBe(true);
          const spare = homes.length - owned.length;
          if (round.kind === "places") {
            const beret = round.items.find((i) => i.spot === "beret")?.art;
            const rank = round.items.find((i) => i.spot === "rank")!.art;
            const branch =
              {
                insignia_beret_air_force: "idf_air",
                insignia_beret_navy: "idf_navy",
              }[beret ?? ""] ?? (beret ? "idf_officers" : "police_officers");
            expect(rank.startsWith(`rank_${branch}_`)).toBe(true);
            expect(existsSync(`public/generated/art/${rank}.webp`)).toBe(true);
          }
          if (round.kind === "line") {
            expect(spare).toBe(level === 3 ? 2 : 0);
            const set = service.insignia.find((s) =>
              s.units.some((unit) => unit.art === round.items[0].art),
            )!;
            for (const item of round.items)
              if (item.home !== undefined) {
                const { name } = round.figures[item.home];
                expect(set.question).toBe(round.question);
                expect(
                  service.insignia.some((s) =>
                    s.units.some((u) => u.name === name && u.art === item.art),
                  ),
                ).toBe(true);
                worn.add(item.art);
              }
          } else if (round.kind === "dress") {
            const kit = uniform.kits.find(
              (k) => k.question === round.question,
            )!;
            dressed.add(kit.name);
            expect(new Set(owned.map((i) => round.items[i].art))).toEqual(
              new Set(kit.items.map((item) => item.art)),
            );
            expect(homes.length).toBe(level === 3 ? 6 : kit.items.length + 2);
            // A distractor of the unit itself would be a second right answer.
            for (const { spot } of kit.items)
              expect(
                round.items.filter((item) => item.spot === spot).length,
              ).toBeGreaterThan(level === 3 ? 1 : 0);
          } else if (round.kind === "mixed") {
            expect(homes.length).toBe(6);
            for (const item of round.items) {
              const kit = uniform.kits.find(
                (k) => k.name === round.figures[item.home!].name,
              )!;
              expect(kit.items.map((one) => one.art)).toContain(item.art);
            }
          }
          for (const { art } of [...round.figures, ...round.items])
            expect(existsSync(`public/generated/art/${art}.webp`)).toBe(true);
        }
        if (id === "POLICE") {
          const [first, second] = rounds
            .slice(1)
            .map((round) => round.figures.map((figure) => figure.name));
          expect(new Set([...first, ...second]).size).toBe(6);
        }
      }
      expect(worn).toEqual(
        new Set(
          uniformSets(service, level).flatMap((set) =>
            set.units.map((unit) => unit.art),
          ),
        ),
      );
      expect(dressed.size).toBe(uniform.kits.length);
    }
  }
});

test("Every depot deals four solvable boards and only gives credit for the assigned supplies", () => {
  for (const { equipment } of Object.values(services)) {
    for (const level of [1, 2, 3] as const) {
      const rounds = dealWarehouse(warehouse, level, equipment);
      expect(new Set(rounds.map((r) => r.board)).size).toBe(4);
      expect(
        new Set(rounds.flatMap((r) => r.cargo!)).size,
      ).toBeGreaterThanOrEqual(4);
      for (const { board, cargo } of rounds) {
        const labels = cargo!.map((item) => item.shelf);
        expect(new Set(labels).size).toBe(level);
        for (const item of cargo!) expect(equipment).toContain(item);
        if (level > 1) {
          const swapped = { ...board, boxes: [...board.targets].reverse() };
          expect(delivered(board, swapped, labels)).toBe(false);
        }
        let state: Position = board;
        for (
          let i = 0;
          i < board.path.length && !delivered(board, state, labels);
          i++
        ) {
          const step = warehouseHint(board, state, labels);
          if (!step || step === "undo")
            throw new Error("Depot hint lost the solution");
          state = walk(board, state, step);
        }
        expect(state.boxes).toEqual(board.targets);
        expect(delivered(board, state, labels)).toBe(true);
      }
    }
  }
});

test("Every set of insignia is played before one comes back", () => {
  DealHistory.resetForTests();
  const sets = uniformSets(services.IDF, 3);
  expect(sets.length).toBeGreaterThan(3);
  const played = sets.map(
    () => DealHistory.pickSubjects("sets", sets, (set) => set.name, 1)[0],
  );
  expect(new Set(played)).toEqual(new Set(sets));
  for (const set of sets) {
    const line = dealUniform(services.IDF, 3, Math.random, set)[2];
    expect(line.question).toBe(set.question);
  }
});
