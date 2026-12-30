import { expect, test } from "bun:test";
import { existsSync, readFileSync } from "node:fs";
import { DealHistory } from "../../src/core/dealHistory";
import type { CatalogData } from "../../src/core/types";
import {
  type Service,
  dealService,
  serviceGroups,
  serviceNames,
} from "../../src/games/engines/services";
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
      expect(existsSync(`public/generated/art/${set.wear.figure}.webp`)).toBe(
        true,
      );
    }
  }
});

test("Shuffling never changes the rank answers and every insignia is worn by its own unit", () => {
  for (const service of Object.values(services)) {
    for (const level of [2, 3] as const) {
      const arrangements = new Set<string>();
      const shown = new Set<string>();
      const worn = new Set<string>();
      for (let seed = 1; seed <= 400; seed++) {
        // Spread the seeds, since close ones open with close numbers.
        let state = (seed * 5_000_011) % 2147483647;
        const rng = () => {
          state = (state * 48271) % 2147483647;
          return state / 2147483647;
        };
        const ranks = dealService(service, true, level, rng);
        const track = service.tracks.find((t) => t.name === ranks.title)!;
        expect(ranks.slots.length).toBe(3);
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
          shown.add(rank.art!);
        }
        if (!service.insignia.length) {
          arrangements.add(JSON.stringify([ranks.slots, ranks.tray]));
          continue;
        }
        const units = dealService(service, false, level, rng);
        const set = service.insignia.find((s) => s.name === units.title)!;
        expect(set.levels).toContain(level);
        expect(units.wear).toEqual(set.wear);
        expect(units.slots.length).toBe(3);
        // Two insignia of the older players have no place.
        expect(new Set(units.tray).size).toBe(level === 3 ? 5 : 3);
        for (const slot of units.slots) {
          expect(units.tray).toContain(slot);
          worn.add(slot.art);
        }
        for (const piece of units.tray)
          expect(set.units as unknown[]).toContain(piece);
        arrangements.add(JSON.stringify(units.slots));
      }
      expect(worn).toEqual(
        new Set(
          service.insignia
            .filter((set) => set.levels.includes(level))
            .flatMap((set) => set.units.map((unit) => unit.art)),
        ),
      );
      expect(arrangements.size).toBeGreaterThan(1);
      expect(shown.size).toBe(
        service.tracks.flatMap((track) => track.ranks).length,
      );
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
  const groups = serviceGroups(services.IDF, false, 3);
  expect(groups.length).toBeGreaterThan(3);
  const played = groups.map(
    () => DealHistory.pickSubjects("sets", groups, (name) => name, 1)[0],
  );
  expect(new Set(played)).toEqual(new Set(groups));
  for (const group of groups)
    expect(dealService(services.IDF, false, 3, Math.random, group).title).toBe(
      group,
    );
});
