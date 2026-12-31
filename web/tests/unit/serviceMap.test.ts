import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import { DealHistory } from "../../src/core/dealHistory";
import type { CatalogData } from "../../src/core/types";
import {
  type Point,
  type RegionBoard,
  type ServiceMap,
  dealMap,
  handSlots,
  inLens,
  inside,
  landing,
  regionAt,
  sizeOf,
} from "../../src/games/engines/serviceMap";

const read = (name: string) =>
  JSON.parse(readFileSync(`public/generated/data/${name}.json`, "utf8"));
const maps: Record<string, ServiceMap> = read("service_regions");
const world: ServiceMap = JSON.parse(
  readFileSync("public/generated/data/world_regions.json", "utf8"),
).CONTINENTS;
const catalog: CatalogData = read("catalog");
const boards = Object.values(maps).flatMap((m) => [
  m.country,
  ...m.districts,
  ...(m.more ?? []),
]);

/** A point of the small map, as it is seen through the lens. */
function throughLens({ lens }: RegionBoard, [x, y]: Point): Point {
  return [x * lens!.zoom + lens!.dx, y * lens!.zoom + lens!.dy];
}

test("The regions beside Gaza cover it", () => {
  // The city of Gaza, Khan Yunis and Rafah, on the map of the country and on the board of the southern district.
  const country: Point[] = [
    [200.4, 234.4],
    [184.3, 254],
    [178.5, 260.2],
  ];
  const on = (board: RegionBoard, points: Point[]) =>
    points.map((p) => board.pieces[regionAt(board, p)!]?.name);
  const south = (id: string) =>
    maps[id].districts.find((d) => d.puzzle.endsWith("דרום"))!;
  expect(on(maps.POLICE.country, country)).toEqual(["דרום", "דרום", "דרום"]);
  expect(on(maps.MDA.country, country)).toEqual(["לכיש", "נגב", "נגב"]);
  expect(on(maps.FIRE_RESCUE.country, country)).toEqual([
    "דרום",
    "דרום",
    "דרום",
  ]);
  expect(
    on(south("POLICE"), [
      [112.5, 82.7],
      [86.7, 114.4],
      [77.2, 124.3],
    ]),
  ).toEqual(["נגב מערבי", "נגב מערבי", "נגב מערבי"]);
  expect(
    on(south("FIRE_RESCUE"), [
      [111.5, 80.2],
      [85.5, 112.1],
      [76, 122],
    ]),
  ).toEqual(["אשקלון", "באר שבע", "באר שבע"]);
  // The coast is seen on the board of the district as well: west of Gaza is the sea, and Gaza itself is not.
  for (const id of ["POLICE", "FIRE_RESCUE"]) {
    const { sea } = south(id);
    expect(sea!.some((ring) => inside(ring, [60, 60]))).toBe(true);
    expect(sea!.some((ring) => inside(ring, [111.5, 82]))).toBe(false);
  }
});

test("Every map has a card, whole regions and stations inside of them", () => {
  expect(Object.keys(maps)).toEqual([
    "POLICE",
    "MDA",
    "FIRE_RESCUE",
    "JUDEA_SAMARIA",
  ]);
  for (const id of Object.keys(maps))
    expect(catalog.cards.find((c) => c.id === `${id}_MAP`)?.topics).toEqual([
      id === "JUDEA_SAMARIA" ? "GEOGRAPHY" : id,
    ]);
  expect(maps.JUDEA_SAMARIA.country.pieces.length).toBe(6);
  expect(maps.POLICE.country.pieces.length).toBe(7);
  expect(maps.MDA.country.pieces.length).toBe(11);
  expect(maps.FIRE_RESCUE.country.pieces.length).toBe(7);
  expect(maps.MDA.districts).toEqual([]);
  for (const board of boards) {
    expect(new Set(board.pieces.map((p) => p.name)).size).toBe(
      board.pieces.length,
    );
    for (const [i, piece] of board.pieces.entries()) {
      expect(inside(piece.outline, piece.label)).toBe(true);
      for (const [j, v] of piece.outline.entries())
        expect(
          v >= 0 && v <= (j % 2 ? sizeOf(board).height : sizeOf(board).width),
        ).toBe(true);
      for (const { name, at } of piece.stations) {
        expect(name === piece.name).toBe(false);
        // Outlines are simplified, so a town on a shore or a border may sit a hair outside.
        const near = [0, 4, -4].flatMap((dx) =>
          [0, 4, -4].map((dy): Point => [at[0] + dx, at[1] + dy]),
        );
        const hit = near.some((p) => inside(piece.outline, p));
        expect(hit ? "" : `${name} ${board.pieces[i].name}`).toBe("");
      }
    }
  }
});

test("Countries go on the world, and then build their continent", () => {
  expect(catalog.cards.find((c) => c.id === "CONTINENTS")?.topics).toEqual([
    "WORLD",
  ]);
  expect(world.country.pieces.map((p) => p.name).sort()).toEqual(
    [
      "אסיה",
      "אירופה",
      "אפריקה",
      "אמריקה הצפונית",
      "אמריקה הדרומית",
      "אוקיאניה",
    ].sort(),
  );
  const cards = world.country.pieces.flatMap((p) => p.stations);
  expect(cards.length >= 50).toBe(true);
  expect(new Set(cards.map((c) => c.name)).size).toBe(cards.length);
  expect(cards.every((c) => c.shape?.length)).toBe(true);
  // A country on two continents has no single answer.
  expect(
    cards.filter((c) => ["רוסיה", "טורקיה", "קזחסטן"].includes(c.name)),
  ).toEqual([]);
  const home = (name: string) =>
    world.country.pieces.find((p) => p.stations.some((s) => s.name === name))
      ?.name;
  expect(home("ישראל")).toBe("אסיה");
  expect(home("מצרים")).toBe("אפריקה");
  for (const board of [world.country, ...world.districts])
    for (const [i, piece] of board.pieces.entries()) {
      // The name of a fixed piece stands beside it.
      if (!piece.fixed) expect(regionAt(board, piece.label)).toBe(i);
      for (const { name, at } of piece.stations)
        expect(`${name} ${regionAt(board, at)}`).toBe(`${name} ${i}`);
    }
  const asia = dealMap(world, 3, Math.random, [world.districts[0]])[2];
  const israel = asia.board.pieces.findIndex((p) => p.name === "ישראל");
  expect(asia.ready).toContain(israel);
  expect(asia.cards.filter((c) => c.region === israel)).toEqual([]);
  // A country that is on both boards belongs to the same continent.
  for (const board of world.districts)
    for (const { name } of board.pieces)
      if (home(name)) expect(board.puzzle).toBe(`הרכיבו את מפת ${home(name)}`);
  const sizes = (level: 1 | 2 | 3) =>
    dealMap(world, level).map((r) => r.cards.length);
  expect(sizes(1)).toEqual([6, 4]);
  expect(sizes(2)).toEqual([6, 6, 8]);
  expect(sizes(3)).toEqual([6, 8, 12, 12]);
});

test("A new card takes the slot of the placed one, and the others stay", () => {
  expect(handSlots(8, [])).toEqual([0, 1, 2, 3]);
  expect(handSlots(8, [1])).toEqual([0, 4, 2, 3]);
  expect(handSlots(8, [1, 4, 0])).toEqual([6, 5, 2, 3]);
  expect(handSlots(8, [1, 4, 0, 5, 6, 7, 3])).toEqual([
    undefined,
    undefined,
    2,
    undefined,
  ]);
});

test("A district comes back only after the others were played, on every level", () => {
  DealHistory.resetForTests();
  const pick = (service: ServiceMap, count: number) =>
    DealHistory.pickSubjects(
      service.country.puzzle,
      service.districts,
      (b) => b.puzzle,
      count,
    ).map((b) => b.puzzle);
  for (const service of [maps.POLICE, maps.FIRE_RESCUE, world]) {
    const size = service.districts.length;
    let last: string[] = [];
    for (let cycle = 0; cycle < 5; cycle++) {
      const seen: string[] = [];
      while (seen.length < size) {
        const next = pick(
          service,
          seen.length + 2 <= size && cycle % 2 ? 2 : 1,
        );
        for (const name of next) expect(last.includes(name)).toBe(false);
        seen.push(...next);
        last = next;
      }
      expect(new Set(seen).size).toBe(size);
    }
  }
  expect(pick(maps.MDA, 2)).toEqual([]);
  DealHistory.resetForTests();
});

test("Outposts follow the settlements on the same map", () => {
  for (const [id, service] of Object.entries(maps))
    expect(service.more?.length ?? 0).toBe(id === "JUDEA_SAMARIA" ? 1 : 0);
  const { country, more } = maps.JUDEA_SAMARIA;
  const [outposts] = more!;
  const shape = (b: RegionBoard) => b.pieces.map((p) => [p.name, p.outline]);
  expect(shape(outposts)).toEqual(shape(country));
  const towns = country.pieces.flatMap((p) => p.stations.map((s) => s.name));
  for (const { stations } of outposts.pieces) {
    expect(stations.length >= 2).toBe(true);
    expect(stations.filter((s) => towns.includes(s.name))).toEqual([]);
  }
  expect(dealMap(maps.JUDEA_SAMARIA, 2).at(-1)!.board).toBe(outposts);
});

test("Every district of a board is a piece of the country", () => {
  for (const { country, districts } of Object.values(maps))
    for (const part of districts)
      expect(country.pieces.map((p) => `הרכיבו את מחוז ${p.name}`)).toContain(
        part.puzzle,
      );
});

test("Levels go from the country to its divisions, and stations follow their own region", () => {
  for (const service of Object.values(maps)) {
    for (const level of [1, 2, 3] as const) {
      for (let i = 0; i < 20; i++) {
        const rounds = dealMap(service, level);
        const parts = service.districts.length ? level - 1 : 0;
        const more = level > 1 ? (service.more?.length ?? 0) : 0;
        expect(rounds.length).toBe((parts ? 1 + 2 * parts : 2) + more);
        expect(rounds[0].board).toBe(service.country);
        expect(rounds[0].cards.length + rounds[0].ready.length).toBe(
          service.country.pieces.length,
        );
        for (const round of rounds) {
          expect(round.outlined).toBe(round.kind === "stations" || level < 3);
          expect(new Set(round.cards.map((c) => c.name)).size).toBe(
            round.cards.length,
          );
          for (const card of round.cards) {
            const home = round.board.pieces[card.region];
            if (round.kind === "puzzle") expect(card.name).toBe(home.name);
            else expect(home.stations.map((s) => s.name)).toContain(card.name);
          }
        }
      }
    }
  }
});

test("A piece snaps to its place, on the small map and through the lens", () => {
  for (const service of Object.values(maps)) {
    for (const round of dealMap(service, 3).filter(
      (r) => r.kind === "puzzle",
    )) {
      const { board, cards } = round;
      for (const [i, card] of cards.entries()) {
        const home = board.pieces[card.region].label;
        expect(regionAt(board, home)).toBe(card.region);
        expect(landing(round, [], i, home)).toBe(card.region);
        expect(landing(round, [], i, [home[0] + 12, home[1] + 12])).toBe(
          card.region,
        );
        if (board.lens && inLens(board, "", home))
          expect(landing(round, [], i, throughLens(board, home))).toBe(
            card.region,
          );
      }
    }
  }
});

test("Only an empty place counts as a mistake", () => {
  const { country } = maps.POLICE;
  const round = dealMap(maps.POLICE, 3)[0];
  const index = (name: string) => round.cards.findIndex((c) => c.name === name);
  const south = country.pieces.findIndex((p) => p.name === "דרום");
  const at = country.pieces[south].label;
  expect(landing(round, [], index("צפון"), at)).toBe(south);
  expect(landing(round, [index("דרום")], index("צפון"), at)).toBe(undefined);
  expect(landing(round, [], index("צפון"), [20, 470])).toBe(undefined);
});
