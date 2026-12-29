export type Hand = "right" | "left";

/** Three pours on each hand. */
export const POURS = 6;

/** The right hand comes first, and then the hands take turns. */
export const nextHand = (poured: number): Hand =>
  poured % 2 === 0 ? "right" : "left";

/** The same hand twice in a row, or the left hand first, empties the count. */
export const pourOn = (poured: number, hand: Hand) =>
  hand === nextHand(poured) ? poured + 1 : 0;

/** How many times each hand was washed. */
export const washed = (poured: number, hand: Hand) =>
  hand === "right" ? Math.ceil(poured / 2) : Math.floor(poured / 2);

/**
 * The hand under a dragged cup. A cup that already poured there has to pass
 * near the middle of the board before it can pour on the same hand again.
 */
export function handUnder(x: number, used: Hand | null): Hand | null {
  if (x >= (used === "right" ? 215 : 245)) return "right";
  if (x <= (used === "left" ? 185 : 155)) return "left";
  return null;
}

/** The help fades: the next hand glows at once, then only after a wait. */
export const glowDelay = (round: number, poured: number) =>
  poured === 0 ? 0 : [0, 2500, 5000][round];

export type Look = { skin: string; edge: string; sleeve: string; wall: string };

const skins = [
  ["#fbd7b8", "#c28458"],
  ["#f0bf95", "#ad7044"],
  ["#d9a077", "#8f5a35"],
];
const sleeves = ["#e4573d", "#3d9a8b", "#7a63c7", "#e5a02b", "#4c86d6"];
const walls = ["#dff1ec", "#fdeccb", "#e9e4fb", "#dcebfb"];

/** Three children wash in turn. No color repeats within a game. */
export function dealLooks(random = Math.random): Look[] {
  const mix = <T>(items: T[]) =>
    items
      .map((item) => [random(), item] as const)
      .sort((a, b) => a[0] - b[0])
      .map(([, item]) => item);
  const [skin, sleeve, wall] = [mix(skins), mix(sleeves), mix(walls)];
  return skin.map(([fill, edge], i) => ({
    skin: fill,
    edge,
    sleeve: sleeve[i],
    wall: wall[i],
  }));
}
