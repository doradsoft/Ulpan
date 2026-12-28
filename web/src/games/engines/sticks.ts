import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";

type Point = [number, number];
export type Segment = [Point, Point];
type Face = { outline: Point[]; mask: bigint };
type Rng = () => number;
type Field = {
  kind: "exercise" | "product" | "squares" | "triangles" | "fish";
  places: Segment[];
  fixed: Segment[];
  tall?: { places: Segment[]; fixed: Segment[] };
  faces?: Face[];
  target?: number;
  right: (mask: bigint) => boolean;
};
export type StickRound = Field & {
  start: bigint;
  goal: bigint;
  moves: number;
  remove?: boolean;
};

// A six-digit equation has 44 places including its sign. JS number shifts
// would alias every place after the 32nd to an earlier digit.
const bit = (i: number) => 1n << BigInt(i);
export const hasStick = (mask: bigint, place: number) =>
  (mask & bit(place)) !== 0n;
export const stickMask = (places: number[]) =>
  places.reduce((m, i) => (i < 0 ? m : m | bit(i)), 0n);
export function countSticks(mask: bigint) {
  let m = mask;
  let n = 0;
  while (m) {
    m &= m - 1n;
    n++;
  }
  return n;
}

const digits = [63, 6, 91, 79, 102, 109, 125, 7, 127, 111];
const readDigit = (d: number) =>
  d === 124 ? 6 : d === 103 ? 9 : digits.indexOf(d);
const digitShape: Segment[] = [
  [
    [0, 0],
    [1, 0],
  ],
  [
    [1, 0],
    [1, 1],
  ],
  [
    [1, 1],
    [1, 2],
  ],
  [
    [0, 2],
    [1, 2],
  ],
  [
    [0, 1],
    [0, 2],
  ],
  [
    [0, 0],
    [0, 1],
  ],
  [
    [0, 1],
    [1, 1],
  ],
];
type Sign = "+" | "-" | "×";

export function equationMask(a: number, b: number, c: number, sign: Sign) {
  const text = `${a}${b}${c}`;
  const op = sign === "+" ? 3n : sign === "-" ? 1n : 0n;
  return [...text].reduceRight(
    (mask, d) => (mask << 7n) | BigInt(digits[Number(d)]),
    op,
  );
}

function layout(lengths: number[], product: boolean, tall: boolean) {
  const places: Segment[] = [];
  let x = 0;
  const number = (length: number, y: number) => {
    for (let i = 0; i < length; i++) {
      for (const [[ax, ay], [bx, by]] of digitShape)
        places.push([
          [x + ax, y + ay],
          [x + bx, y + by],
        ]);
      x += 1.5;
    }
  };
  number(lengths[0], 0);
  const op = x;
  x += 1.5;
  number(lengths[1], 0);
  if (tall) x = (x - (lengths[2] + 1) * 1.5) / 2;
  const y = tall ? 2.9 : 0;
  const fixed: Segment[] = [
    [
      [x, y + 0.8],
      [x + 1, y + 0.8],
    ],
    [
      [x, y + 1.25],
      [x + 1, y + 1.25],
    ],
  ];
  x += 1.5;
  number(lengths[2], y);
  if (product)
    fixed.push(
      [
        [op + 0.12, 0.62],
        [op + 0.88, 1.38],
      ],
      [
        [op + 0.88, 0.62],
        [op + 0.12, 1.38],
      ],
    );
  else
    places.push(
      [
        [op, 1],
        [op + 1, 1],
      ],
      [
        [op + 0.5, 0.5],
        [op + 0.5, 1.5],
      ],
    );
  return { places, fixed };
}

export function exerciseField(lengths: number[], product: boolean) {
  const size = lengths[0] + lengths[1] + lengths[2];
  const numbers = (mask: bigint) => {
    let m = mask;
    const out: number[] = [];
    for (const length of lengths) {
      let value = 0;
      for (let i = 0; i < length; i++) {
        const d = readDigit(Number(m & 127n));
        if (d < 0 || (i === 0 && length > 1 && d === 0)) return null;
        value = value * 10 + d;
        m >>= 7n;
      }
      out.push(value);
    }
    return product || m === 1n || m === 3n ? out : null;
  };
  const right = (m: bigint) => {
    const values = numbers(m);
    if (!values) return false;
    const [a, b, c] = values;
    return c === (product ? a * b : hasStick(m, size * 7 + 1) ? a + b : a - b);
  };
  return {
    kind: product ? ("product" as const) : ("exercise" as const),
    ...layout(lengths, product, false),
    tall: layout(lengths, product, true),
    numbers,
    right,
  };
}

// Visit only readable substitutions. Negative and positive changes are
// budgeted separately so exactly the same matches are taken and laid.
function* substitutions(
  mask: bigint,
  size: number,
  moves: number,
  signs: boolean,
  rng?: Rng,
) {
  function* find(
    i: number,
    m: bigint,
    take: number,
    put: number,
  ): Generator<bigint> {
    if (!take && !put) {
      yield m;
      return;
    }
    if (i === size) {
      const up = bit(size * 7 + 1);
      if (signs && (m & up ? take === 1 && !put : put === 1 && !take))
        yield m ^ up;
      return;
    }
    const shift = BigInt(i * 7);
    const old = (m >> shift) & 127n;
    const symbols = [...digits, 124, 103];
    for (const d of rng ? shuffleArray(symbols, rng) : symbols) {
      const next = BigInt(d);
      const removed = countSticks(old & ~next);
      const added = countSticks(next & ~old);
      if (removed <= take && added <= put)
        yield* find(
          i + 1,
          m ^ ((old ^ next) << shift),
          take - removed,
          put - added,
        );
    }
  }
  yield* find(0, mask, moves, moves);
}

function exercise(
  top: number,
  moves: number,
  sign: Sign | "either",
  rng: Rng,
): StickRound {
  const product = sign === "×";
  const choices: [number, number, number, Sign][] = [];
  if (product) {
    for (let a = 2; a <= 9; a++)
      for (let b = 2; b <= 9; b++) choices.push([a, b, a * b, "×"]);
  } else {
    for (let total = top > 9 ? 10 : 1; total <= top; total++) {
      for (let b = 1; b <= total; b++) {
        if (sign !== "-") choices.push([total - b, b, total, "+"]);
        if (sign !== "+") choices.push([total, b, total - b, "-"]);
      }
    }
  }
  for (const [a, b, c, op] of shuffleArray(choices, rng)) {
    const lengths = [a, b, c].map((n) => String(n).length);
    const size = lengths[0] + lengths[1] + lengths[2];
    const field = exerciseField(lengths, product);
    const goal = equationMask(a, b, c, op);
    for (const start of substitutions(
      goal,
      size,
      moves,
      sign === "either",
      rng,
    )) {
      if (!field.numbers(start) || field.right(start)) continue;
      // The first BIG exercise explicitly demonstrates a change of sign.
      if (
        top === 9 &&
        sign === "either" &&
        !hasStick(start ^ goal, size * 7 + 1)
      )
        continue;
      if (
        moves === 2 &&
        Array.from(substitutions(start, size, 1, !product)).some(field.right)
      )
        continue;
      return { ...field, start, goal, moves };
    }
  }
  throw new Error("No legible matchstick challenge");
}

function lattice() {
  const places: Segment[] = [];
  const index = new Map<string, number>();
  function edge(a: Point, b: Point) {
    const key = [String(a), String(b)].sort().join("/");
    if (!index.has(key)) {
      index.set(key, places.length);
      places.push([a, b]);
    }
    return index.get(key)!;
  }
  const face = (outline: Point[]) => ({
    outline,
    mask: stickMask(
      outline.map((p, i) => edge(p, outline[(i + 1) % outline.length])),
    ),
  });
  return { places, edge, face };
}

export function grid(
  kind: "squares" | "triangles",
  width: number,
  height = width,
) {
  const net = lattice();
  const faces: Face[] = [];
  const path = (n: number, at: (i: number) => Point) =>
    Array.from({ length: n }, (_, i) => at(i));
  for (let n = 1; n <= Math.min(width, height); n++) {
    for (let row = 0; row <= height - n; row++) {
      if (kind === "squares") {
        for (let x = 0; x <= width - n; x++) {
          faces.push(
            net.face([
              ...path(n, (i) => [x + i, row]),
              ...path(n, (i) => [x + n, row + i]),
              ...path(n, (i) => [x + n - i, row + n]),
              ...path(n, (i) => [x, row + n - i]),
            ]),
          );
        }
      } else {
        const at = (r: number, x: number): Point => [
          (height - r) / 2 + x,
          (r * Math.sqrt(3)) / 2,
        ];
        for (let x = 0; x <= row; x++) {
          faces.push(
            net.face([
              ...path(n, (i) => at(row + i, x + i)),
              ...path(n, (i) => at(row + n, x + n - i)),
              ...path(n, (i) => at(row + n - i, x)),
            ]),
          );
          if (x + n <= row)
            faces.push(
              net.face([
                ...path(n, (i) => at(row, x + i)),
                ...path(n, (i) => at(row + i, x + n)),
                ...path(n, (i) => at(row + n - i, x + n - i)),
              ]),
            );
        }
      }
    }
  }
  function clean(mask: bigint) {
    const whole = faces.filter((f) => (mask & f.mask) === f.mask);
    return whole.reduce((all, f) => all | f.mask, 0n) === mask
      ? whole.length
      : 0;
  }
  return { kind, places: net.places, faces, clean };
}

function geometric(
  kind: "squares" | "triangles",
  moves: number,
  remove: boolean,
  rng: Rng,
): StickRound {
  const net = grid(kind, 3, moves === 1 ? 2 : 3);
  const small = net.faces.filter(
    (f) => f.outline.length === (kind === "squares" ? 4 : 3),
  );
  // There are at most nine unit faces. Enumerating their unions gives a
  // finite set of clean shapes and guarantees a solution without retries.
  const masks = new Set([0n]);
  for (const face of small)
    for (const mask of [...masks]) masks.add(mask | face.mask);
  const pool = shuffleArray([...masks], rng).map((mask) => ({
    mask,
    n: net.clean(mask),
  }));
  // Count large faces too. Taking one shared edge can erase several
  // squares at once, so a two-stick example may really need only one.
  const bits = net.places.map((_, i) => bit(i));
  function shortcut(start: bigint, right: Field["right"]) {
    const full = bits.filter((b) => b & start);
    const empty = remove ? [0n] : bits.filter((b) => !(b & start));
    for (let i = 0; i < full.length; i++) {
      for (let j = 0; j < empty.length; j++) {
        const once = start ^ full[i] ^ empty[j];
        if (right(once)) return true;
        if (moves !== 3) continue;
        for (let k = i + 1; k < full.length; k++)
          for (let l = j + 1; l < empty.length; l++)
            if (right(once ^ full[k] ^ empty[l])) return true;
      }
    }
    return false;
  }
  for (const { mask: goal, n: target } of pool) {
    if (
      moves === 1
        ? target !== 2
        : target < (remove ? 2 : 3) || target > (remove ? 5 : 6)
    )
      continue;
    const right = (mask: bigint) => net.clean(mask) === target;
    const field = { ...net, goal, target, moves, remove, right, fixed: [] };
    if (moves === 1) {
      const order = shuffleArray(
        net.places.map((_, i) => i),
        rng,
      );
      for (const from of order)
        for (const to of order) {
          if (!hasStick(goal, from) || hasStick(goal, to)) continue;
          const start = goal ^ bit(from) ^ bit(to);
          if (!right(start)) return { ...field, start };
        }
    } else {
      for (const { mask: start, n } of pool) {
        if (n < (remove ? 4 : 3) || n > 6 || n === target) continue;
        if (
          countSticks(start & ~goal) === moves &&
          countSticks(goal & ~start) === (remove ? 0 : moves) &&
          !shortcut(start, right)
        )
          return { ...field, start };
      }
    }
  }
  throw new Error("No valid matchstick net");
}

export function fishRound(): StickRound {
  const net = lattice();
  const edge = (a: number, b: number) =>
    net.edge([a % 4, Math.floor(a / 4)], [b % 4, Math.floor(b / 4)]);
  for (let i = 0; i < 16; i++) {
    if (i % 4 < 3) edge(i, i + 1);
    if (i < 12) edge(i, i + 4);
  }
  // A diamond body with two fins and a forked tail on a 45-degree lattice.
  const fish = (nose: number, d: number) =>
    stickMask([
      edge(nose, nose + d),
      edge(nose, nose + 4 * d),
      edge(nose + d, nose + 5 * d),
      edge(nose + 4 * d, nose + 5 * d),
      edge(nose + 5 * d, nose + 6 * d),
      edge(nose + 5 * d, nose + 9 * d),
      edge(nose + d, nose + 2 * d),
      edge(nose + 4 * d, nose + 8 * d),
    ]);
  const start = fish(5, 1);
  const turned = [10, 11, 14, 15].map((n) => fish(n, -1));
  const tilt = ([x, y]: Point): Point => [
    (x + y) / Math.SQRT2,
    (x - y) / Math.SQRT2,
  ];
  const places = net.places.map(([a, b]): Segment => [tilt(a), tilt(b)]);
  return {
    kind: "fish",
    places,
    fixed: [],
    start,
    goal: turned.find((m) => countSticks(start & ~m) === 3)!,
    moves: 3,
    right: (mask) => turned.includes(mask),
  };
}

export function dealMatchsticks(
  level: Level,
  rng: Rng = Math.random,
): StickRound[] {
  if (level === 3)
    return [
      exercise(49, 2, "either", rng),
      geometric("squares", 3, false, rng),
      exercise(9, 2, "×", rng),
      fishRound(),
    ];
  if (level === 2)
    return [
      exercise(9, 1, "either", rng),
      geometric("squares", 2, true, rng),
      exercise(29, 1, "either", rng),
      geometric("triangles", 2, false, rng),
    ];
  return [
    exercise(9, 1, "+", rng),
    geometric("squares", 1, false, rng),
    exercise(9, 1, "-", rng),
  ];
}

export const startingPlaces = (round: StickRound) =>
  round.places.flatMap((_, i) => (hasStick(round.start, i) ? [i] : []));
export const movedCount = (first: number[], at: number[]) =>
  at.filter((p, i) => p !== first[i]).length;

// Keep each stick's identity. Repositioning the same stick is legal even
// when the move budget is spent. Picking up another one is not.
export function moveStick(
  round: StickRound,
  at: number[],
  from: number,
  to: number,
) {
  const first = startingPlaces(round);
  const i = at.indexOf(from);
  if (
    from < 0 ||
    i < 0 ||
    (round.remove
      ? to !== -1
      : to < 0 || to >= round.places.length || at.includes(to))
  )
    return null;
  if (first[i] === from && movedCount(first, at) >= round.moves) return null;
  return at.map((p, index) => (i === index ? to : p));
}
