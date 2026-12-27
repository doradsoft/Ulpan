import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { MathCurriculumJson } from "@/games/clientData";

export interface FractionTarget {
  n: number;
  d: number;
  label: string;
  totalFruits?: number;
  rightN?: number;
  rightD?: number;
}

export function fractionId(f: FractionTarget) {
  return [f.n, f.d, f.totalFruits, f.rightN, f.rightD].join("/");
}

function pair(left: FractionTarget, right: FractionTarget) {
  return { ...left, rightN: right.n, rightD: right.d };
}

// Match the native ScalesRound generator. "weights" contains only extra
// representations. It has just one card at LITTLE (2/4).
export function dealScales(math: MathCurriculumJson, level: Level) {
  const max = level === 1 ? 4 : level === 2 ? 6 : 10;
  const deck = [...math.fractions, ...math.weights].filter((f) => f.d <= max);
  const byValue = new Map<number, FractionTarget[]>();
  const value = (f: FractionTarget) => f.n * (2520 / f.d);
  for (const f of deck) {
    const group = byValue.get(value(f)) ?? [];
    group.push(f);
    byValue.set(value(f), group);
  }
  const repeats = shuffleArray(
    [...byValue.values()].filter((group) => group.length > 1),
  );
  const equalCount =
    level > 1 && repeats.length > 1 && Math.random() < 1 / 3 ? 2 : 1;
  const used = new Set<FractionTarget>();
  const rounds = repeats.slice(0, equalCount).map((group) => {
    const [simple, ...rest] = group.sort((a, b) => a.d - b.d);
    const expanded = shuffleArray(rest)[0];
    used.add(simple);
    used.add(expanded);
    return Math.random() < 0.5
      ? pair(simple, expanded)
      : pair(expanded, simple);
  });
  const candidates = new Map<string, [FractionTarget, FractionTarget]>();
  for (const a of shuffleArray(deck))
    for (const b of shuffleArray(deck)) {
      const delta = value(a) - value(b);
      if (delta <= 0 || (level === 3 && (a.d === b.d || delta > 2520 / 6)))
        continue;
      candidates.set(`${value(a)}:${value(b)}`, [a, b]);
    }
  const sides = shuffleArray(
    rounds.length === 1
      ? [true, true, false, false]
      : [true, false, Math.random() < 0.5],
  );
  const pairs = shuffleArray([...candidates.values()]);
  const cost = (item: FractionTarget[]) =>
    item.filter((f) => used.has(f)).length;
  for (const leftWins of sides) {
    const [a, b] = pairs.sort((x, y) => cost(x) - cost(y)).shift()!;
    used.add(a);
    used.add(b);
    rounds.push(leftWins ? pair(a, b) : pair(b, a));
  }
  return shuffleArray(rounds);
}
