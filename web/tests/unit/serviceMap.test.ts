import { expect, test } from "bun:test";
import { readFileSync } from "node:fs";
import type { CatalogData } from "../../src/core/types";
import {
  type Point,
  type RegionBoard,
  type ServiceMap,
  boardSize,
  dealMap,
  inLens,
  inside,
  landing,
  regionAt,
} from "../../src/games/engines/serviceMap";

const read = (name: string) =>
  JSON.parse(readFileSync(`public/generated/data/${name}.json`, "utf8"));
const maps: Record<string, ServiceMap> = read("service_regions");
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
          v >= 0 && v <= (j % 2 ? boardSize.height : boardSize.width),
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
