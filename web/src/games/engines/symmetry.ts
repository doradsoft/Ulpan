import { shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";

// Match the native mirrors lesson, including Noa's syllable cues.
export const words = {
  findHalf: new Reading(
    "מו|צ|אים את ה|ח|צי ה|ח|סר!",
    "mo|tse|ʔˈim ʔˈet ha|χˈe|tsi ha|χa|sˈeʁ",
  ),
  completeSide: new Reading(
    "מש|לי|מים את ה|תמו|נה ב|מר|אה!",
    "maʃ|li|mˈim ʔˈet ha|tmu|nˈa ba|maʁ|ʔˈa",
  ),
  paintWater: new Reading(
    "מ|ציי|רים את ה|הש|תק|פות ב|מ|ים!",
    "me|tsaj|ʁˈim ʔˈet ha|hiʃ|tak|fˈut ba|mˈa|jim",
  ),
  completeSlant: new Reading(
    "מש|לי|מים מ|ע|בר ל|א|לכ|סון!",
    "maʃ|li|mˈim me|ʔˈe|veʁ la|ʔa|laχ|sˈon",
  ),
  completeRug: new Reading(
    "מש|לי|מים את ה|ש|טי|ח!",
    "maʃ|li|mˈim ʔˈet ha|ʃa|tˈi|aχ",
  ),
  completeWheel: new Reading(
    "מש|לי|מים את ה|גל|גל ה|מס|תו|בב!",
    "maʃ|li|mˈim ʔˈet ha|ɡal|ɡˈal ha|mis|to|vˈev",
  ),
  findMirror: new Reading(
    "מו|צ|אים את קו ה|מר|אה!",
    "mo|tse|ʔˈim ʔˈet kˈav ha|maʁ|ʔˈa",
  ),
  findMirrors: new Reading(
    "מו|צ|אים את כל ק|ווי ה|מר|אה!",
    "mo|tse|ʔˈim ʔˈet kˈol ka|vˈej ha|maʁ|ʔˈa",
  ),
  foldIt: new Reading("מ|קפ|לים!", "me|kap|lˈim"),
  noMore: new Reading("אין עוד!", "ʔˈejn ʔˈod"),
  notThatHalf: new Reading(
    "זה לא ה|ח|צי ה|מת|אים!",
    "zˈe lˈo ha|χˈe|tsi ha|mat|ʔˈim",
  ),
  noMatch: new Reading("לא מת|ל|כד!", "lˈo mit|la|kˈed"),
  notDone: new Reading("עוד לא!", "ʔˈod lˈo"),
  likeMirror: new Reading("ב|דיוק כמו ב|מר|אה!", "be|djˈuk kmˈo ba|maʁ|ʔˈa"),
  matches: new Reading("מת|ל|כד ב|דיוק!", "mit|la|kˈed be|djˈuk"),
  foundAll: new Reading("מ|צ|אנו את כו|לם!", "ma|tsˈa|nu ʔˈet ku|lˈam"),
  wheelTurns: new Reading("ה|גל|גל מס|תו|בב!", "ha|ɡal|ɡˈal mis|to|vˈev"),
  restart: new Reading("מ|הת|ח|לה", "me|hat|χa|lˈa"),
};

const twins = [
  { picture: "object_butterfly", reading: new Reading("פר|פר", "paʁ|pˈaʁ") },
  { picture: "object_face_bear", reading: new Reading("דוב", "dˈov") },
  { picture: "object_face_lion", reading: new Reading("אר|יה", "ʔaʁ|jˈe") },
  { picture: "object_face_rabbit", reading: new Reading("אר|נב", "ʔaʁ|nˈav") },
  { picture: "object_face_mouse", reading: new Reading("עכ|בר", "ʔaχ|bˈaʁ") },
  { picture: "object_face_fox", reading: new Reading("שו|על", "ʃu|ʔˈal") },
  { picture: "object_frog", reading: new Reading("צפר|ד|ע", "tsfaʁ|dˈe|a") },
  { picture: "object_owl", reading: new Reading("ינ|שוף", "jan|ʃˈuf") },
  { picture: "object_crown", reading: new Reading("כ|תר", "kˈe|teʁ") },
  { picture: "object_flower", reading: new Reading("פ|רח", "pˈe|ʁaχ") },
];
export const colors: Record<string, { fill: string; reading: Reading }> = {
  r: { fill: "#E5533D", reading: new Reading("א|דום", "ʔa|dˈom") },
  o: { fill: "#FF9A3D", reading: new Reading("כ|תום", "ka|tˈom") },
  y: { fill: "#FFD24A", reading: new Reading("צ|הוב", "tsa|hˈov") },
  g: { fill: "#56B85F", reading: new Reading("י|רוק", "ja|ʁˈok") },
  b: { fill: "#3F97E0", reading: new Reading("כ|חול", "ka|χˈol") },
  p: { fill: "#A06BD6", reading: new Reading("ס|גול", "se|ɡˈol") },
  n: { fill: "#9A6A45", reading: new Reading("חום", "χˈum") },
};

const halves = [
  [".r.", "rrr", "rrr", ".rr", "..r"],
  ["..g", ".gg", "ggg", "..n", "..n"],
  ["bb.", "byb", "..b", "byb", "bb."],
  ["..r", ".rr", "rrr", "yyy", "yyb"],
  ["y.y", "yyy", "yry", "yyy"],
  [".rr", "rry", "rrr", "..y", "..y"],
  [".yy", "yby", "yyy", "yrr", ".yy"],
];

const shores = [
  ["....r...", "...rry..", "..rrryy.", ".nnnnnn."],
  ["..r...g.", ".rrr.ggg", ".yyy.ggg", ".yby..n."],
  ["r......r", "p..rr..p", "pppppppp", "ppynnypp"],
  [".yy.....", "oyb....y", ".yyyyyyy", "..yyyyy."],
  ["..r..r..", "..o..o..", ".yyyyyy.", "bbybbybb"],
];

const slants = [
  ["rryyb..", "rryyb..", "yyrrb..", "yyrrb..", "bbbb...", ".....n.", "......n"],
  ["rr.....", "rbbb...", ".bybb..", ".bbbbr.", "..bbbrr", "...rro.", "....r.y"],
  ["ooo....", "oobo...", "obooo..", ".oooop.", "..ooo.p", "...p...", "....p.."],
  ["oo.....", "oooo...", ".oooo..", ".oooog.", "..oogg.", "...ggg.", "......g"],
  ["ggg....", "gyggg..", "ggyggg.", ".ggygg.", ".gggyg.", "..gggy.", "......n"],
];

export type Piece = { twin: (typeof twins)[number]; reversed: boolean };
export type Half = { kind: "half"; twin: Piece["twin"]; pieces: Piece[] };
type Point = [number, number];
type Line = [Point, Point];
type Way = "side" | "water" | "slant" | "quarters" | "halfTurn" | "thirdTurn";
export type Mosaic = {
  kind: "paint";
  way: Way;
  // The source index is fixed. Each other cell repeats exactly one source.
  source: number[];
  want: string;
  cells: string[];
  mirrors: Line[];
};
export type Paper = { name: string; outline: Point[]; axes: number[] };
export type Fold = { kind: "fold"; all: boolean; start: number; paper: Paper };
export type MirrorRound = Half | Mosaic | Fold;
type Random = () => number;

export function polar(angle: number, radius = 1): Point {
  const a = (angle * Math.PI) / 180;
  return [Math.cos(a) * radius, Math.sin(a) * radius];
}
function pick<T>(items: T[], random: Random): T {
  return items[Math.floor(random() * items.length)];
}
function doubled(rows: string[]) {
  return rows.map((row) => row + [...row].reverse().join(""));
}

// The SVG works in a square with its centre at 0 and its edges at ±1.
function squares(
  way: Way,
  rows: string[],
  sourceAt: (x: number, y: number) => number,
  mirrors: Line[],
): Mosaic {
  const want = rows.join("");
  const width = rows[0].length;
  const height = rows.length;
  const unit = 2 / width;
  const cells: string[] = [];
  const source: number[] = [];
  for (let i = 0; i < want.length; i++) {
    const x = i % width;
    const y = Math.floor(i / width);
    cells.push(
      `M${x * unit - 1} ${(y - height / 2) * unit}h${unit}v${unit}h-${unit}Z`,
    );
    source.push(sourceAt(x, y));
  }
  return { kind: "paint", way, want, cells, source, mirrors };
}

const upright: Line = [
  [0, -1],
  [0, 1],
];
const flat: Line = [
  [-1, 0],
  [1, 0],
];
function side(rows: string[], random: Random) {
  const left = random() < 0.5;
  return squares(
    "side",
    doubled(rows),
    (x, y) => y * 6 + (x < 3 === left ? x : 5 - x),
    [upright],
  );
}
function water(rows: string[]) {
  return squares(
    "water",
    [...rows, ...[...rows].reverse()],
    (x, y) => Math.min(y, 7 - y) * 8 + x,
    [flat],
  );
}
function slant(rows: string[], random: Random) {
  const flip = random() < 0.5;
  const above = random() < 0.5;
  return squares(
    "slant",
    flip ? rows.map((row) => [...row].reverse().join("")) : rows,
    (x, y) => {
      const column = flip ? 6 - x : x;
      return y > column === above ? column * 7 + (flip ? 6 - y : y) : y * 7 + x;
    },
    [
      flip
        ? [
            [-1, 1],
            [1, -1],
          ]
        : [
            [-1, -1],
            [1, 1],
          ],
    ],
  );
}

function rug(random: Random) {
  const inks = shuffleArray([..."roygbp"], random).slice(0, 4);
  // Use all four colours, with distinct centres on the two seams.
  const center = shuffleArray(inks, random);
  const a = () => pick(inks, random);
  const top = doubled([
    a() + center[0] + a(),
    center[1] + a() + center[2],
    a() + center[3] + center[0],
  ]);
  return squares(
    "quarters",
    [...top, ...[...top].reverse()],
    (x, y) => Math.min(y, 5 - y) * 6 + Math.min(x, 5 - x),
    [upright, flat],
  );
}

/** Keep the rotation visible. The first two rings cannot share a reflection axis. */
export function wheel(turns: 2 | 3, random: Random = Math.random): Mosaic {
  const inks = shuffleArray([..."roygbp"], random).slice(
    0,
    turns === 2 ? 3 : 4,
  );
  const ring = () => {
    const [a, b, c] = shuffleArray(inks, random);
    return turns === 2 ? [a, b, c, b] : [a, b, c];
  };
  const first = ring();
  const second = ring();
  const last = ring();
  // For 8 sectors the equal pair in the second ring is offset by one sector.
  // For 9 sectors the three distinct colours already preclude a mirror.
  if (turns === 2) second.push(second.shift()!);
  else if (
    ![...first, ...second, ...last].includes(
      inks.find((c) => !first.includes(c))!,
    )
  )
    last[0] = inks.find((c) => !first.includes(c))!;
  const part = first.length;
  const sectors = part * turns;
  const at = (sector: number, r: number) =>
    polar((360 * sector) / sectors - 90, r);
  const cells: string[] = [];
  const source: number[] = [];
  let want = "";
  for (const [i, band] of [first, second, last].entries()) {
    const r = 0.16 + i * 0.28;
    const outer = r + 0.28;
    for (let j = 0; j < sectors; j++) {
      cells.push(
        `M${at(j, r)} L${at(j, outer)} A${outer},${outer} 0 0 1 ${at(j + 1, outer)} L${at(j + 1, r)} A${r},${r} 0 0 0 ${at(j, r)}Z`,
      );
      source.push(i * sectors + (j % part));
      want += band[j % part];
    }
  }
  return {
    kind: "paint",
    way: turns === 2 ? "halfTurn" : "thirdTurn",
    want,
    cells,
    source,
    mirrors: [
      [[0, 0], at(0, 1.06)],
      [[0, 0], at(part, 1.06)],
    ],
  };
}

export type Painting = Record<number, string>;
export function stroke(
  board: Mosaic,
  put: Painting,
  path: number[],
  brush: string,
  erase = put[path[0]] === brush,
) {
  const next = { ...put };
  for (const cell of path) {
    if (board.source[cell] === cell) continue;
    if (erase) delete next[cell];
    else next[cell] = brush;
  }
  return next;
}
export function assess(board: Mosaic, put: Painting) {
  const wrong: number[] = [];
  let missing: number | undefined;
  for (const [cell, twin] of board.source.entries()) {
    if (twin === cell || board.want[cell] === (put[cell] ?? ".")) continue;
    if (put[cell]) wrong.push(cell);
    else missing ??= cell;
  }
  return {
    done: missing === undefined && !wrong.length,
    full: missing === undefined,
    wrong,
    next: wrong[0] ?? missing,
  };
}

function paper(name: string, axes: number[], ...outline: Point[]): Paper {
  return { name, axes, outline };
}
function star(n: number, inner = 0) {
  const axes = Array.from({ length: n }, (_, i) => (90 + (180 * i) / n) % 180);
  const points = inner ? n * 2 : n;
  return paper(
    `star-${n}-${inner}`,
    axes,
    ...Array.from({ length: points }, (_, i) =>
      polar((360 * i) / points - 90, inner && i % 2 ? inner : 1),
    ),
  );
}
const up = [90];
const both = [0, 90];
export const single = [
  paper(
    "heart",
    up,
    ...Array.from({ length: 48 }, (_, i): Point => {
      const t = (2 * Math.PI * i) / 48;
      return [
        (16 * Math.sin(t) ** 3) / 17.5,
        -(
          13 * Math.cos(t) -
          5 * Math.cos(2 * t) -
          2 * Math.cos(3 * t) -
          Math.cos(4 * t)
        ) / 17.5,
      ];
    }),
  ),
  paper(
    "arrow",
    up,
    [0, -1],
    [0.75, -0.2],
    [0.3, -0.2],
    [0.3, 0.95],
    [-0.3, 0.95],
    [-0.3, -0.2],
    [-0.75, -0.2],
  ),
  paper("triangle", up, [0, -1], [0.55, 0.8], [-0.55, 0.8]),
  paper("trapezoid", up, [-0.4, -0.6], [0.4, -0.6], [0.85, 0.5], [-0.85, 0.5]),
  paper("kite", up, [0, -0.95], [0.6, -0.35], [0, 0.95], [-0.6, -0.35]),
  paper(
    "half",
    up,
    ...Array.from({ length: 25 }, (_, i): Point => {
      const [x, y] = polar(-180 + i * 7.5, 0.95);
      return [x, y + 0.4];
    }),
  ),
  paper(
    "house",
    up,
    [0, -0.95],
    [0.75, -0.2],
    [0.6, -0.2],
    [0.6, 0.75],
    [-0.6, 0.75],
    [-0.6, -0.2],
    [-0.75, -0.2],
  ),
];
export const many = [
  star(3),
  star(4),
  star(5),
  star(6),
  star(5, 0.45),
  star(6, 0.577),
  star(3, 0.32),
  paper("rectangle", both, [-0.9, -0.5], [0.9, -0.5], [0.9, 0.5], [-0.9, 0.5]),
  paper("rhombus", both, [0, -0.95], [0.55, 0], [0, 0.95], [-0.55, 0]),
  paper(
    "ellipse",
    both,
    ...Array.from({ length: 36 }, (_, i): Point => {
      const [x, y] = polar(i * 10);
      return [x * 0.95, y * 0.55];
    }),
  ),
];
export const none = [
  paper(
    "parallelogram",
    [],
    [-0.95, 0.45],
    [-0.35, -0.45],
    [0.95, -0.45],
    [0.35, 0.45],
  ),
  paper(
    "letter",
    [],
    [-0.75, -0.75],
    [0.35, -0.75],
    [0.35, 0.4],
    [0.75, 0.4],
    [0.75, 0.75],
    [-0.35, 0.75],
    [-0.35, -0.4],
    [-0.75, -0.4],
  ),
  paper(
    "lightning",
    [],
    [0.25, -0.95],
    [-0.55, 0.15],
    [-0.05, 0.15],
    [-0.25, 0.95],
    [0.55, -0.2],
    [0.05, -0.2],
  ),
  paper(
    "flag",
    [],
    [-0.6, -0.9],
    [0.8, -0.5],
    [-0.35, -0.1],
    [-0.35, 0.95],
    [-0.6, 0.95],
  ),
];

export function rotatePaper(paper: Paper, by: number): Paper {
  const [a, b] = polar(by);
  return {
    name: paper.name + by,
    axes: paper.axes.map((x) => (x + by) % 180),
    outline: paper.outline.map(([x, y]) => [a * x - b * y, b * x + a * y]),
  };
}
export function between(a: number, b: number) {
  const diff = Math.abs(a - b) % 180;
  return Math.min(diff, 180 - diff);
}
export function tryFold(round: Fold, angle: number, found: number[]) {
  const axis = round.paper.axes.find((a) => between(a, angle) < 7);
  return {
    axis,
    found:
      axis === undefined || found.includes(axis) ? found : [...found, axis],
    solved: !round.all && axis !== undefined,
  };
}
export function nextAxis(round: Fold, found: number[]) {
  return round.paper.axes.find((axis) => !found.includes(axis));
}
export function dealSymmetry(
  level: Level,
  random: Random = Math.random,
): MirrorRound[] {
  const fold = (pool: Paper[], all: boolean): Fold => ({
    kind: "fold",
    all,
    paper: rotatePaper(pick(pool, random), Math.floor(random() * 24) * 15),
    start: Math.floor(random() * 12) * 15 + 7,
  });
  switch (level) {
    case 0: {
      const order = shuffleArray(twins, random);
      return [0, 3, 6].map((i) => {
        const twin = order[i];
        const pieces = [
          { twin, reversed: true },
          { twin: order[i + 1], reversed: true },
        ];
        if (i === 3) pieces.push({ twin: order[i + 2], reversed: true });
        if (i === 6) pieces.push({ twin, reversed: false });
        return { kind: "half", twin, pieces: shuffleArray(pieces, random) };
      });
    }
    case 1:
      return shuffleArray(halves, random)
        .slice(0, 3)
        .map((rows) => side(rows, random));
    case 2:
      return [
        water(pick(shores, random)),
        fold(single.slice(0, 4), false),
        slant(pick(slants, random), random),
        fold(single.slice(4), false),
      ];
    case 3:
      return [
        fold(many, true),
        rug(random),
        fold([...none, ...none, ...single], true),
        wheel(random() < 0.5 ? 2 : 3, random),
      ];
  }
}
