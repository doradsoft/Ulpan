import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

export type Point = [number, number];

export interface RegionPiece {
  name: string;
  label: Point;
  /** x, y, x, y… in board units, from the physical top left. */
  outline: number[];
  /** More outlines: islands, and holes for a country within this one. */
  islands?: number[][];
  /** Too small for a loose piece, so it is on the map from the start. */
  fixed?: boolean;
  /** A country has a shape for its card, in a square of 100 units. */
  stations: { name: string; at: Point; shape?: number[][] }[];
}

export interface Lens {
  x: number;
  y: number;
  w: number;
  h: number;
  zoom: number;
  dx: number;
  dy: number;
}

export interface RegionBoard {
  /** What to do on the puzzle, and with the stations after it, if there are any. */
  puzzle: string;
  stations: string;
  pieces: RegionPiece[];
  /** An enlarged window over the sea, for the small regions of the center. */
  lens?: Lens;
  /** The width and height of a board of the world. Other boards share one size. */
  size?: Point;
  /** Land without a name, behind the pieces. */
  land?: number[][];
  /** The sea beside a board that is a part of the country, behind the pieces. */
  sea?: number[][];
}

export interface ServiceMap {
  country: RegionBoard;
  /** The divisions of a large region, for the services that have them. */
  districts: RegionBoard[];
  /** The same country with more stations, for the older levels. */
  more?: RegionBoard[];
}

export interface MapCard {
  name: string;
  region: number;
  /** Only a station has a place of its own. */
  at?: Point;
  shape?: number[][];
}

export interface MapRound {
  board: RegionBoard;
  kind: "puzzle" | "stations";
  question: string;
  cards: MapCard[];
  /** Regions that are on the map from the start. */
  ready: number[];
  /** Whether the empty places are outlined, and whether the stations wait on the map. */
  outlined: boolean;
  dots: boolean;
}

export const sizeOf = ({ size = [360, 490] }: RegionBoard) => ({
  width: size[0],
  height: size[1],
});
/** The cards beside the map. A new card takes the slot of the placed one, and the others stay where they are. */
export function handSlots(count: number, placed: number[]) {
  const card = (i: number) => (i < count ? i : undefined);
  const slots = Array.from({ length: handSize }, (_, i) => card(i));
  for (const [i, done] of placed.entries())
    slots[slots.indexOf(done)] = card(handSize + i);
  return slots;
}
/** How many pieces wait beside the map at once. */
export const handSize = 4;
/** A piece snaps when its middle is this close to its place, in board units. */
const snap = 20;

const cardCount: Record<number, number> = { 1: 4, 2: 6, 3: 8 };

function puzzle(board: RegionBoard, level: Level, rng: () => number): MapRound {
  const order = shuffleArray(
    board.pieces.map((_, i) => i).filter((i) => !board.pieces[i].fixed),
    rng,
  );
  // A continent has more countries than fit in one round. The others help to find the place.
  const most = board.stations ? order.length : level === 2 ? 8 : 12;
  const count = Math.min(level === 1 ? 6 : most, order.length);
  return {
    board,
    kind: "puzzle",
    question: board.puzzle,
    cards: order
      .slice(0, count)
      .map((region) => ({ name: board.pieces[region].name, region })),
    ready: board.pieces
      .map((_, i) => i)
      .filter((i) => !order.slice(0, count).includes(i)),
    outlined: level < 3,
    dots: false,
  };
}

function stations(
  board: RegionBoard,
  level: Level,
  rng: () => number,
): MapRound {
  // Take one station of every region before a second one of any.
  const rows = shuffleArray(
    board.pieces.map((piece, region) =>
      shuffleArray(piece.stations, rng).map((s) => ({ ...s, region })),
    ),
    rng,
  );
  const cards: MapCard[] = [];
  for (let i = 0; rows.some((row) => i < row.length); i++)
    for (const row of rows) if (row[i]) cards.push(row[i]);
  return {
    board,
    kind: "stations",
    question: board.stations,
    cards: shuffleArray(cards.slice(0, cardCount[level] ?? 6), rng),
    ready: board.pieces.map((_, i) => i),
    outlined: true,
    dots: level === 1,
  };
}

/** How many large regions a deal goes on to. */
export const partCount = (level: Level) => Math.max(0, level - 1);

/**
 * The whole country first. Where a service divides its large regions, the older levels go on
 * to one or two of them and put the stations there. Otherwise the stations go on the country,
 * and the older levels get its other stations too. The countries always go on the world,
 * and the older levels go on to build one or two of the continents.
 */
export function dealMap(
  service: ServiceMap,
  level: Level,
  rng: () => number = Math.random,
  parts = shuffleArray(service.districts, rng).slice(0, partCount(level)),
): MapRound[] {
  const rounds = [puzzle(service.country, level, rng)];
  if (parts.every((part) => !part.stations))
    rounds.push(stations(service.country, level, rng));
  for (const part of parts) {
    rounds.push(puzzle(part, level, rng));
    if (part.stations) rounds.push(stations(part, level, rng));
  }
  if (level > 1)
    for (const board of service.more ?? [])
      rounds.push(stations(board, level, rng));
  return rounds;
}

export function inside(outline: number[], [x, y]: Point): boolean {
  let hit = false;
  for (let i = 0, j = outline.length - 2; i < outline.length; j = i, i += 2) {
    const [ax, ay, bx, by] = [
      outline[i],
      outline[i + 1],
      outline[j],
      outline[j + 1],
    ];
    if (ay > y !== by > y && x < ((bx - ax) * (y - ay)) / (by - ay) + ax)
      hit = !hit;
  }
  return hit;
}

export const ringsOf = ({ outline, islands = [] }: RegionPiece) => [
  outline,
  ...islands,
];

/** An odd number of rings around the point leaves out the holes. */
export const holds = (piece: RegionPiece, at: Point) =>
  ringsOf(piece).filter((ring) => inside(ring, at)).length % 2 === 1;

/** The place on the map under a point of the board, which may be seen through the lens. */
export function mapPoint(board: RegionBoard, [x, y]: Point) {
  const { lens } = board;
  if (
    lens &&
    x >= lens.x &&
    x <= lens.x + lens.w &&
    y >= lens.y &&
    y <= lens.y + lens.h
  )
    return {
      at: [(x - lens.dx) / lens.zoom, (y - lens.dy) / lens.zoom] as Point,
      zoom: lens.zoom,
    };
  return { at: [x, y] as Point, zoom: 1 };
}

/** Whether a name fits in the lens. It is then written there, and not on the small map. */
export function inLens(board: RegionBoard, name: string, [x, y]: Point) {
  const { lens } = board;
  if (!lens) return false;
  const left = (lens.x - lens.dx) / lens.zoom;
  const top = (lens.y - lens.dy) / lens.zoom;
  return (
    x - name.length > left &&
    x + name.length < left + lens.w / lens.zoom &&
    y > top + 2 &&
    y < top + lens.h / lens.zoom - 2
  );
}

/** The region under a point. Towns that lie inside another region come last, and win. */
export function regionAt(board: RegionBoard, point: Point): number | undefined {
  const { at } = mapPoint(board, point);
  const found = board.pieces.findLastIndex((p) => holds(p, at));
  return found < 0 ? undefined : found;
}

/**
 * Where a card lands. A puzzle piece snaps from nearby. Nothing happens in the sea
 * or on a region that is already in place, so neither counts as a mistake.
 */
export function landing(
  round: MapRound,
  placed: number[],
  card: number,
  point: Point,
): number | undefined {
  const { region } = round.cards[card];
  const under = regionAt(round.board, point);
  if (round.kind === "stations") return under;
  if (under === region) return region;
  const { at, zoom } = mapPoint(round.board, point);
  const [x, y] = round.board.pieces[region].label;
  if (Math.hypot(at[0] - x, at[1] - y) * zoom <= snap) return region;
  const taken =
    under === undefined ||
    round.ready.includes(under) ||
    placed.some((i) => round.cards[i].region === under);
  return taken ? undefined : under;
}

export function bounds(piece: RegionPiece) {
  const outline = ringsOf(piece).flat();
  const xs = outline.filter((_, i) => i % 2 === 0);
  const ys = outline.filter((_, i) => i % 2 === 1);
  const x = Math.min(...xs);
  const y = Math.min(...ys);
  return { x, y, w: Math.max(...xs) - x, h: Math.max(...ys) - y };
}
