"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import {
  type MathCurriculumJson,
  type SacredCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import { ChoiceButton } from "@/games/engines/ChoiceButton";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { drag } from "./drag";

/* ============================================================================
 * 1. MOVING SHELVES (7 games: SHELF_NUMBERS, SHELF_COLORS, SHELF_SHAPES,
 *    SHELF_ADD, SHELF_SUBTRACT, SHELF_MULTIPLY, SHELF_POWER)
 * ========================================================================== */

const SHELF_COLOR_INDICES = [0, 2, 3, 4, 5, 7];
const SHELF_FRUIT_ART = [
  "fruit_strawberry",
  "fruit_banana",
  "fruit_pear",
  "fruit_plum",
  "fruit_apricot",
  "fruit_guava",
];
const SHELF_OTHER_FRUIT_NAMES = [
  "תות",
  "בננה",
  "אגס",
  "שזיף",
  "משמש",
  "גויאבה",
];
const SHELF_SHAPES_LABELS = [
  "עיגול",
  "משולש",
  "ריבוע",
  "כוכב",
  "לב",
  "אליפסה מאורכת",
  "מלבן",
  "מעוין",
  "מחומש",
  "משושה",
];
const MASCULINE_COUNTS = [
  "",
  "",
  "שני",
  "שלושה",
  "ארבעה",
  "חמישה",
  "שישה",
  "שבעה",
  "שמונה",
  "תשעה",
  "עשרה",
  "אחד עשר",
  "שנים עשר",
];
const FEMININE_COUNTS = [
  "אפס",
  "אחת",
  "שתיים",
  "שלוש",
  "ארבע",
  "חמש",
  "שש",
  "שבע",
  "שמונה",
  "תשע",
  "עשר",
  "אחת עשרה",
  "שתים עשרה",
];

type ShelfObject =
  | { kind: "food"; pack: string; count: number; variant: number }
  | { kind: "fruit"; colorSlot: number; second: boolean }
  | { kind: "biscuit"; shapeIdx: number; rotation: number; variant: number };

interface ShelfCalc {
  prompt: string;
  speech: string;
  answer: number;
  mistakes: number[];
  missing: boolean;
}

interface ShelfRound {
  question: string;
  prompt: string;
  speech: string;
  objects: ShelfObject[];
  targets: number[];
  flipLanes: boolean;
}

function shelfObjEquals(a: ShelfObject, b: ShelfObject): boolean {
  if (a.kind !== b.kind) return false;
  if (a.kind === "food" && b.kind === "food") {
    return a.pack === b.pack && a.count === b.count && a.variant === b.variant;
  }
  if (a.kind === "fruit" && b.kind === "fruit") {
    return a.colorSlot === b.colorSlot && a.second === b.second;
  }
  if (a.kind === "biscuit" && b.kind === "biscuit") {
    return (
      a.shapeIdx === b.shapeIdx &&
      a.rotation === b.rotation &&
      a.variant === b.variant
    );
  }
  return false;
}

function shelfSpoken(obj: ShelfObject, math: MathCurriculumJson): string {
  if (obj.kind === "food") {
    if (obj.pack === "shelf_yogurt") {
      return obj.count === 1
        ? "גביע יוגורט אחד"
        : `${MASCULINE_COUNTS[obj.count] ?? obj.count} גביעי יוגורט`;
    }
    if (obj.count === 1) {
      return obj.pack === "shelf_egg" ? "ביצה אחת" : "בננה אחת";
    }
    const num =
      obj.count === 2
        ? "שתי"
        : (FEMININE_COUNTS[obj.count] ?? String(obj.count));
    return `${num} ${obj.pack === "shelf_egg" ? "ביצים" : "בננות"}`;
  }
  if (obj.kind === "fruit") {
    if (obj.second) return SHELF_OTHER_FRUIT_NAMES[obj.colorSlot];
    return obj.colorSlot === 5
      ? "אשכולית"
      : (math.colors[SHELF_COLOR_INDICES[obj.colorSlot]]?.item ?? "פרי");
  }
  return SHELF_SHAPES_LABELS[obj.shapeIdx] ?? "עוגייה";
}

function randInt(min: number, max: number): number {
  return min + Math.floor(Math.random() * (max - min + 1));
}

function buildShelfCalc(
  gameId: string,
  level: Level,
  value: number,
  cube: boolean,
): ShelfCalc {
  const teen = level === 3;
  const known = randInt(2, 7) * 10 + randInt(Math.min(9, 10 - (value % 10)), 9);
  switch (gameId) {
    case "SHELF_ADD": {
      if (teen) {
        const sum = known + value;
        if (Math.random() < 0.5) {
          return {
            prompt: `? + ${known} = ${sum}`,
            speech: `${sum}`,
            answer: value,
            mistakes: [value + 10, value - 10],
            missing: true,
          };
        }
        return {
          prompt: `${known} + ? = ${sum}`,
          speech: `${sum}`,
          answer: value,
          mistakes: [value + 10, value - 10],
          missing: true,
        };
      }
      const minTerm = level === 1 ? 1 : 2;
      const a = randInt(minTerm, Math.max(minTerm, value - minTerm));
      const b = value - a;
      return {
        prompt: `${a} + ${b}`,
        speech: `${a} ועוד ${b}`,
        answer: value,
        mistakes: [Math.abs(a - b)],
        missing: false,
      };
    }
    case "SHELF_SUBTRACT": {
      if (teen && Math.random() < 0.5) {
        const a = known + value;
        return {
          prompt: `${a} − ? = ${known}`,
          speech: `${a} פחות כמה שווה ${known}`,
          answer: value,
          mistakes: [value + 10, Math.abs((a % 10) - (known % 10))],
          missing: true,
        };
      }
      const b = teen ? known : randInt(2, Math.max(2, 14 - value));
      const a = b + value;
      return {
        prompt: `${a} − ${b}`,
        speech: `${a} פחות ${b}`,
        answer: value,
        mistakes: [a + b, Math.abs((a % 10) - (b % 10))],
        missing: false,
      };
    }
    case "SHELF_MULTIPLY": {
      if (teen) {
        const cands = [4, 5, 6, 7, 8, 9, 10, 11, 12].filter((x) => x !== value);
        const a = cands[randInt(0, cands.length - 1)];
        const product = a * value;
        const leftMissing = Math.random() < 0.5;
        return {
          prompt: leftMissing
            ? `? × ${a} = ${product}`
            : `${a} × ? = ${product}`,
          speech: `${product}`,
          answer: value,
          mistakes: [a],
          missing: true,
        };
      }
      const factors: number[] = [];
      for (let f = 2; f < value; f += 1) {
        if (value % f === 0) factors.push(f);
      }
      const factor = factors[randInt(0, Math.max(0, factors.length - 1))] ?? 2;
      const b = Math.floor(value / factor);
      return {
        prompt: `${factor} × ${b}`,
        speech: `${factor} כפול ${b}`,
        answer: value,
        mistakes: [factor + b, value - factor, value - b],
        missing: false,
      };
    }
    default: {
      const res = value * value * (cube ? value : 1);
      return {
        prompt: `${cube ? "?³" : "?²"} = ${res}`,
        speech: `${res}`,
        answer: value,
        mistakes: [Math.floor(res / (cube ? 3 : 2)), cube ? 3 : 2],
        missing: true,
      };
    }
  }
}

function dealShelfCalcPhase(
  gameId: string,
  level: Level,
  seen: Set<string>,
): ShelfCalc[] {
  let values: number[] = [];
  if ((gameId === "SHELF_ADD" || gameId === "SHELF_SUBTRACT") && level === 3) {
    values = [3, 4, 5, 6, 7, 8, 9, 11, 12];
  } else if (gameId === "SHELF_ADD" && level === 1) {
    values = [3, 4, 5, 6, 7, 8];
  } else if (gameId === "SHELF_ADD") {
    values = [6, 7, 8, 9, 10, 11, 12];
  } else if (gameId === "SHELF_SUBTRACT") {
    values = [2, 3, 4, 5, 6, 7, 8, 9, 10];
  } else if (gameId === "SHELF_MULTIPLY" && level === 3) {
    values = [5, 6, 7, 8, 9, 10, 11, 12];
  } else if (gameId === "SHELF_MULTIPLY") {
    values = [4, 6, 8, 9, 10, 12];
  } else if (gameId === "SHELF_POWER") {
    values = [2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12];
  } else {
    return [];
  }
  const draws = shuffleArray(values).slice(0, 4);
  const cubes = new Set(draws.filter((v) => v <= 9).slice(0, 2));
  return draws.map((v) => {
    for (let attempt = 0; attempt < 12; attempt += 1) {
      const cand = buildShelfCalc(gameId, level, v, cubes.has(v));
      if (attempt === 11 || !seen.has(cand.prompt)) {
        seen.add(cand.prompt);
        return cand;
      }
    }
    return buildShelfCalc(gameId, level, v, cubes.has(v));
  });
}

function makeShelfRound(
  gameId: string,
  level: Level,
  amount: number,
  win: number,
  answer: number,
  exercise: ShelfCalc | null,
  math: MathCurriculumJson,
): ShelfRound {
  let question = "";
  let prompt = "";
  let matches: ShelfObject[] = [];
  let others: ShelfObject[] = [];

  if (gameId === "SHELF_COLORS") {
    question = "מצאו את כל הפירות בצבע הזה";
    prompt = math.colors[SHELF_COLOR_INDICES[answer]]?.label ?? "צבע";
    const fruits = (i: number): ShelfObject[] =>
      shuffleArray([
        { kind: "fruit", colorSlot: i, second: true },
        { kind: "fruit", colorSlot: i, second: false },
      ]);
    matches = fruits(answer);
    const close = [0, 1, 4].includes(answer)
      ? [0, 4, 1]
      : answer === 2
        ? [2, 1, 4]
        : [5, 3, 0];
    const seen = new Set<number>([answer]);
    const order = [...close, ...shuffleArray([0, 1, 2, 3, 4, 5])].filter(
      (x) => {
        if (seen.has(x)) return false;
        seen.add(x);
        return true;
      },
    );
    const groups = order.map(fruits);
    others = shuffleArray([
      ...groups.map((g) => g[0]),
      ...groups.map((g) => g[1]),
    ]).slice(0, amount - 2);
  } else if (gameId === "SHELF_SHAPES") {
    question = "מצאו את כל העוגיות בצורה הזאת";
    prompt = SHELF_SHAPES_LABELS[answer];
    const closeMap = [
      [5, 4],
      [7, 8],
      [6, 7],
      [8, 9],
      [5, 0],
      [0, 6],
      [7, 5],
      [6, 9],
      [9, 3],
      [8, 7],
    ];
    const pool =
      level === 0
        ? shuffleArray([0, 1, 2, 3, 4])
        : [
            ...closeMap[answer],
            ...shuffleArray([0, 1, 2, 3, 4, 5, 6, 7, 8, 9]),
          ];
    const seen = new Set<number>([answer]);
    if (answer === 6 || answer === 7) seen.add(2);
    const count = amount - win - 2;
    const wrong = pool
      .filter((x) => {
        if (seen.has(x)) return false;
        seen.add(x);
        return true;
      })
      .slice(0, Math.max(1, Math.floor((count + 1) / 2)));
    const limit = [7, 20, 55, 179][level];
    matches = Array.from({ length: win }, () => ({
      kind: "biscuit" as const,
      shapeIdx: answer,
      rotation: randInt(-limit, limit),
      variant: randInt(0, 2),
    }));
    const cookies: ShelfObject[] = Array.from({ length: count }, (_, idx) => ({
      kind: "biscuit" as const,
      shapeIdx: wrong[idx % wrong.length],
      rotation: randInt(-limit, limit),
      variant: randInt(0, 2),
    }));
    const fruits: ShelfObject[] = shuffleArray([0, 1, 2, 3, 4, 5])
      .slice(0, 2)
      .map((c) => ({
        kind: "fruit" as const,
        colorSlot: c,
        second: Math.random() < 0.5,
      }));
    others = shuffleArray([...cookies, ...fruits]);
  } else {
    question = !exercise
      ? "מצאו את כל הקבוצות המתאימות"
      : exercise.missing
        ? "מהו המספר החסר? מצאו את כל ההתאמות"
        : "פתרו ומצאו את כל ההתאמות";
    prompt = exercise ? exercise.prompt : String(answer);
    const limit = [5, 9, 12, 12][level];
    const packs = (n: number) =>
      shuffleArray(
        n === 12
          ? ["shelf_banana", "shelf_yogurt"]
          : ["shelf_egg", "shelf_banana", "shelf_yogurt"],
      );
    const containers = packs(answer);
    matches = Array.from({ length: win }, (_, idx) => ({
      kind: "food" as const,
      pack: containers[idx % containers.length],
      count: answer,
      variant: randInt(0, 5),
    }));
    const pool = shuffleArray(
      Array.from({ length: limit }, (_, k) => k + 1).filter(
        (x) => x !== answer,
      ),
    ).sort((a, b) => Math.abs(a - answer) - Math.abs(b - answer));
    const mistakes = (exercise?.mistakes ?? []).filter(
      (m) => pool.includes(m) && Math.abs(m - answer) > 1,
    );
    const count = amount - win;
    const seen = new Set<number>();
    const wrong = [answer - 1, answer + 1, ...mistakes.slice(0, 1), ...pool]
      .filter((x) => {
        if (!pool.includes(x) || seen.has(x)) return false;
        seen.add(x);
        return true;
      })
      .slice(0, Math.max(3, Math.floor((count + 1) / 2)));
    const usedPairs = new Set<string>();
    const distractors: ShelfObject[] = [];
    for (let i = 0; i < count; i += 1) {
      const val = wrong[i % wrong.length];
      const valPacks = packs(val);
      const chosenPack =
        valPacks.find((pk) => {
          const key = `${pk}:${val}`;
          if (usedPairs.has(key)) return false;
          usedPairs.add(key);
          return true;
        }) ?? valPacks[0];
      distractors.push({
        kind: "food",
        pack: chosenPack,
        count: val,
        variant: randInt(0, 5),
      });
    }
    others = shuffleArray(distractors);
  }

  const upper = Math.floor((matches.length + randInt(0, 1)) / 2);
  const fillers = Math.floor(amount / 2) - upper;
  const laneA = shuffleArray([
    ...matches.slice(0, upper),
    ...others.slice(0, fillers),
  ]);
  const laneB = shuffleArray([
    ...matches.slice(upper),
    ...others.slice(fillers),
  ]);
  const objects = [...laneA, ...laneB];
  const targets: number[] = [];
  objects.forEach((obj, idx) => {
    if (matches.some((m) => shelfObjEquals(m, obj))) {
      targets.push(idx);
    }
  });
  const speech =
    exercise?.speech ??
    (gameId === "SHELF_NUMBERS"
      ? (FEMININE_COUNTS[answer] ?? String(answer))
      : prompt);

  return {
    question,
    prompt,
    speech,
    objects,
    targets,
    flipLanes: Math.random() < 0.5,
  };
}

function dealShelfLessons(
  gameId: string,
  level: Level,
  math: MathCurriculumJson,
): ShelfRound[] {
  const sizes = [
    [8, 8, 10],
    [8, 10, 12],
    [10, 10, 12],
    [10, 12, 12],
  ][level];
  let baseOptions: number[];
  if (gameId === "SHELF_SHAPES") {
    const maxIdx = [4, 6, 9, 9][level];
    const minIdx = level === 3 ? 5 : 0;
    baseOptions = Array.from(
      { length: maxIdx - minIdx + 1 },
      (_, k) => minIdx + k,
    );
  } else if (gameId === "SHELF_COLORS") {
    baseOptions = [0, 1, 2, 3, 4, 5];
  } else {
    const ranges: Array<[number, number]> = [
      [1, 5],
      [3, 8],
      [4, 12],
      [7, 12],
    ];
    const [lo, hi] = ranges[level];
    baseOptions = Array.from({ length: hi - lo + 1 }, (_, k) => lo + k);
  }

  let bag = shuffleArray(baseOptions);
  const drawPhase = (): number[] => {
    const out: number[] = [];
    while (out.length < 4) {
      if (bag.length === 0) bag = shuffleArray(baseOptions);
      const idx = bag.findIndex((x) => !out.includes(x));
      if (idx >= 0) {
        out.push(bag.splice(idx, 1)[0]);
      } else {
        bag = shuffleArray(baseOptions.filter((x) => !out.includes(x)));
      }
    }
    return out;
  };

  const seenPrompts = new Set<string>();
  const rounds: ShelfRound[] = [];
  for (let phase = 0; phase < 3; phase += 1) {
    const exercises = dealShelfCalcPhase(gameId, level, seenPrompts);
    const phaseAnswers = drawPhase();
    const four = shuffleArray([0, 1, 2, 3]).map((n) => {
      const task = exercises.length > 0 ? exercises[n] : null;
      return makeShelfRound(
        gameId,
        level,
        sizes[phase],
        phase + 2,
        task ? task.answer : phaseAnswers[n],
        task,
        math,
      );
    });
    if (
      rounds.length > 0 &&
      rounds[rounds.length - 1].prompt === four[0].prompt
    ) {
      const first = four.shift()!;
      four.push(first);
    }
    rounds.push(...four);
  }
  return rounds;
}

const CARTON_ORDERS: number[][] = [
  [0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11],
  [5, 4, 3, 2, 1, 0, 11, 10, 9, 8, 7, 6],
  [6, 7, 8, 9, 10, 11, 0, 1, 2, 3, 4, 5],
  [0, 6, 1, 7, 2, 8, 3, 9, 4, 10, 5, 11],
  [5, 11, 4, 10, 3, 9, 2, 8, 1, 7, 0, 6],
  [2, 3, 8, 9, 1, 4, 7, 10, 0, 5, 6, 11],
];

const BISCUIT_PALETTES = [
  { edge: "#795548", light: "#FFE082", dark: "#EF9A3E", chip: "#5D4037" },
  { edge: "#5E3824", light: "#B37A4C", dark: "#7D4C2D", chip: "#3D2214" },
  { edge: "#9D6B3B", light: "#FBE3A1", dark: "#DEAE62", chip: "#7A4E27" },
];

function BiscuitSvg({
  shapeIdx,
  rotation,
  variant,
}: { shapeIdx: number; rotation: number; variant: number }) {
  const pal = BISCUIT_PALETTES[Math.abs(variant) % BISCUIT_PALETTES.length];
  const polyPoints = (n: number, star = false) =>
    Array.from({ length: n }, (_, i) => {
      const r = star && i % 2 === 1 ? 24 : 46;
      const a = ((i * 360) / n - 90) * (Math.PI / 180);
      return `${(Math.cos(a) * r).toFixed(1)},${(Math.sin(a) * r).toFixed(1)}`;
    }).join(" ");

  let shapeEl: React.ReactNode;
  switch (shapeIdx) {
    case 0:
      shapeEl = (
        <circle
          cx={0}
          cy={0}
          r={45}
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    case 2:
      shapeEl = (
        <rect
          x={-39}
          y={-39}
          width={78}
          height={78}
          rx={6}
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    case 4:
      shapeEl = (
        <path
          d="M 0 43 C -88 -15 -26 -63 0 -26 C 26 -63 88 -15 0 43 Z"
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    case 5:
      shapeEl = (
        <ellipse
          cx={0}
          cy={0}
          rx={56}
          ry={32}
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    case 6:
      shapeEl = (
        <rect
          x={-58}
          y={-29}
          width={116}
          height={58}
          rx={5}
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    case 7:
      shapeEl = (
        <polygon
          points="0,-45 30,0 0,45 -30,0"
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
        />
      );
      break;
    default: {
      const n =
        shapeIdx === 1 ? 3 : shapeIdx === 3 ? 10 : shapeIdx === 8 ? 5 : 6;
      shapeEl = (
        <polygon
          points={polyPoints(n, shapeIdx === 3)}
          fill={pal.light}
          stroke={pal.edge}
          strokeWidth={5}
          strokeLinejoin="round"
        />
      );
    }
  }

  return (
    <svg
      viewBox="-68 -68 136 136"
      style={{ width: "100%", height: "100%", maxHeight: 84 }}
      aria-hidden="true"
    >
      <g transform={`rotate(${rotation})`}>
        {shapeEl}
        {[0, 1, 2, 3, 4, 5].map((i) => {
          const a = (i * 60 * Math.PI) / 180;
          const r = i % 2 === 0 ? 18 : 10;
          return (
            <circle
              key={i}
              cx={Math.cos(a) * r}
              cy={Math.sin(a) * r}
              r={3.2}
              fill={pal.chip}
            />
          );
        })}
      </g>
    </svg>
  );
}

function ShelfObjectDrawing({
  obj,
  math,
}: { obj: ShelfObject; math: MathCurriculumJson }) {
  if (obj.kind === "fruit") {
    const first =
      obj.colorSlot === 5
        ? "food_pink"
        : (math.colors[SHELF_COLOR_INDICES[obj.colorSlot]]?.image ??
          "food_red");
    const stem = obj.second ? SHELF_FRUIT_ART[obj.colorSlot] : first;
    return (
      <ArtImage
        stem={stem}
        style={{
          width: "100%",
          height: "100%",
          maxHeight: 80,
          objectFit: "contain",
        }}
      />
    );
  }
  if (obj.kind === "biscuit") {
    return (
      <BiscuitSvg
        shapeIdx={obj.shapeIdx}
        rotation={obj.rotation}
        variant={obj.variant}
      />
    );
  }
  if (obj.pack === "shelf_egg") {
    const filled = new Set(
      CARTON_ORDERS[Math.abs(obj.variant) % CARTON_ORDERS.length].slice(
        0,
        obj.count,
      ),
    );
    return (
      <div
        className="physical-ltr"
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(6, 1fr)",
          gap: 3,
          background: "#E8C79E",
          padding: 5,
          borderRadius: 8,
          width: "100%",
          maxWidth: 140,
        }}
      >
        {Array.from({ length: 12 }, (_, idx) => (
          <div
            key={idx}
            style={{
              aspectRatio: "1",
              borderRadius: "50%",
              background: "#795548",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
            }}
          >
            {filled.has(idx) && (
              <ArtImage
                stem="shelf_egg"
                style={{ width: "92%", height: "92%", objectFit: "contain" }}
              />
            )}
          </div>
        ))}
      </div>
    );
  }
  const rows = obj.count > (obj.pack === "shelf_banana" ? 6 : 4) ? 2 : 1;
  const cols = Math.ceil(obj.count / rows);
  return (
    <div
      className="physical-ltr"
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        justifyContent: "center",
        gap: 2,
        width: "100%",
      }}
    >
      {Array.from({ length: rows }, (_, r) => {
        const cnt = Math.min(cols, obj.count - r * cols);
        return (
          <div
            key={r}
            style={{ display: "flex", justifyContent: "center", gap: 2 }}
          >
            {Array.from({ length: cnt }, (__, c) => (
              <ArtImage
                key={c}
                stem={obj.pack}
                style={{
                  width: rows === 2 ? 22 : 28,
                  height: rows === 2 ? 22 : 28,
                  objectFit: "contain",
                }}
              />
            ))}
          </div>
        );
      })}
    </div>
  );
}

function MovingShelvesBoard({
  card,
  level,
  stage,
  dealNonce,
  solved,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [math, setMath] = useState<MathCurriculumJson | null>(null);
  const [rounds, setRounds] = useState<ShelfRound[]>([]);
  const [found, setFound] = useState<number[]>([]);
  const [wrongIdx, setWrongIdx] = useState<number | null>(null);
  const [paused, setPaused] = useState(false);
  const [laneShifts, setLaneShifts] = useState<[number, number]>([0, 0]);
  const [columns, setColumns] = useState(3);
  const laneRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    configureStage({
      total: 12,
      question:
        card.id === "SHELF_COLORS"
          ? "מצאו את כל הפירות בצבע הזה"
          : card.id === "SHELF_SHAPES"
            ? "מצאו את כל העוגיות בצורה הזאת"
            : "מצאו את כל הקבוצות המתאימות",
      source: "לחצו על החצים כדי להזיז את המדפים",
    });
  }, [card.id, configureStage]);

  useEffect(() => {
    if (
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches
    ) {
      setPaused(true);
    }
  }, []);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<MathCurriculumJson>("math.json")
      .then((m) => {
        if (!active) return;
        setMath(m);
        const dealt = DealHistory.dealFresh(
          `SHELF:${card.id}:${level}`,
          (rs) => `${rs[0]?.prompt ?? ""}|${rs[1]?.prompt ?? ""}`,
          () => dealShelfLessons(card.id, level, m),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setFound([]);
    setWrongIdx(null);
    setLaneShifts([0, 0]);
  }, [stage, dealNonce]);

  useEffect(() => {
    if (!current) return;
    configureStage({
      total: rounds.length || 12,
      question: current.question,
      source: "לחצו על החצים כדי להזיז את המדפים",
    });
  }, [configureStage, current, rounds.length]);

  // Smooth periodic shelf shift (every 2.6s when unpaused & unsolved)
  useEffect(() => {
    if (paused || solved || !current) return;
    const id = window.setInterval(() => {
      setLaneShifts(([a, b]) => [
        a + (current.flipLanes ? 1 : -1),
        b + (current.flipLanes ? -1 : 1),
      ]);
    }, 2600);
    return () => window.clearInterval(id);
  }, [current, paused, solved]);

  useEffect(() => {
    const updateCols = () => {
      const w = laneRef.current?.clientWidth ?? window.innerWidth;
      setColumns(w >= 510 ? 3 : 2);
    };
    updateCols();
    window.addEventListener("resize", updateCols);
    return () => window.removeEventListener("resize", updateCols);
  }, []);

  const choose = useCallback(
    (idx: number) => {
      if (!current || !math) return;
      const spoken = shelfSpoken(current.objects[idx], math);
      if (solved || found.includes(idx)) {
        reader.speakText(spoken);
        return;
      }
      if (!current.targets.includes(idx)) {
        setWrongIdx(idx);
        submitAnswer(false);
        return;
      }
      setWrongIdx(null);
      const nextFound = [...found, idx];
      setFound(nextFound);
      if (nextFound.length >= current.targets.length) {
        submitAnswer(true, { completionSpeech: spoken });
      } else {
        reader.speakText(spoken);
      }
    },
    [current, found, math, reader, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!current || solved) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= 9 && n - 1 < current.objects.length) {
        e.preventDefault();
        choose(n - 1);
      } else {
        const lower = e.key.toLowerCase();
        const extra = ["a", "b", "c"].indexOf(lower);
        if (extra >= 0 && 9 + extra < current.objects.length) {
          e.preventDefault();
          choose(9 + extra);
        }
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choose, current, solved]);

  if (!current || !math) return null;

  const half = Math.floor(current.objects.length / 2);
  const visibleCols = Math.min(columns, half);
  const isTextPrompt = card.id === "SHELF_COLORS" || card.id === "SHELF_SHAPES";

  const visibleIndicesForLane = (row: 0 | 1): number[] => {
    const shift = ((laneShifts[row] % half) + half) % half;
    return Array.from(
      { length: visibleCols },
      (_, k) => row * half + ((shift + k) % half),
    );
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
      }}
    >
      {/* Top Guide Banner */}
      <div
        style={{
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 10,
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 20,
          padding: "10px 14px",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
          <ArtImage
            stem="shelf_guide"
            style={{ width: 58, height: 58, objectFit: "contain" }}
          />
          <button
            type="button"
            className="chip-btn"
            dir={isTextPrompt ? "rtl" : "ltr"}
            style={{
              fontSize: "1.45rem",
              fontWeight: 900,
              padding: "8px 18px",
            }}
            onClick={() => reader.speakText(current.speech)}
          >
            {current.prompt}
          </button>
        </div>

        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 10,
            flexWrap: "wrap",
          }}
        >
          <span style={{ fontWeight: 800, color: "var(--teal)" }}>
            נמצאו {found.length} מתוך {current.targets.length}
          </span>
          <button
            type="button"
            className="chip-btn"
            aria-label={paused ? "המשך תנועה" : "עצירה"}
            onClick={() => setPaused((p) => !p)}
          >
            {paused ? "▶ המשך" : "⏸ עצירה"}
          </button>
        </div>
      </div>

      {/* Two Moving Conveyor Lanes */}
      <div
        ref={laneRef}
        style={{
          background: "#D1E8F2",
          border: "3px solid rgba(19,63,57,0.45)",
          borderRadius: 22,
          padding: 10,
          display: "flex",
          flexDirection: "column",
          gap: 10,
        }}
      >
        {([0, 1] as const).map((row) => {
          const indices = visibleIndicesForLane(row);
          return (
            <div
              key={row}
              className="physical-ltr"
              style={{
                display: "flex",
                alignItems: "center",
                gap: 6,
                background: "rgba(255,255,255,0.82)",
                borderRadius: 16,
                padding: 6,
                borderBottom: "4px solid rgba(18,101,88,0.4)",
              }}
            >
              <button
                type="button"
                className="chip-btn"
                aria-label="הזיזו שמאלה"
                style={{ minWidth: 38, padding: "8px 6px" }}
                onClick={() =>
                  setLaneShifts(([a, b]) =>
                    row === 0 ? [a - 1, b] : [a, b - 1],
                  )
                }
              >
                ◀
              </button>
              <div
                style={{
                  flex: 1,
                  display: "grid",
                  gridTemplateColumns: `repeat(${visibleCols}, minmax(0, 1fr))`,
                  gap: 8,
                }}
              >
                {indices.map((idx) => {
                  const obj = current.objects[idx];
                  const isDone = found.includes(idx);
                  const isWrong = wrongIdx === idx;
                  const badge =
                    idx < 9
                      ? String(idx + 1)
                      : (["A", "B", "C"][idx - 9] ?? "");
                  return (
                    <button
                      key={idx}
                      type="button"
                      aria-label={shelfSpoken(obj, math)}
                      onClick={() => choose(idx)}
                      style={{
                        position: "relative",
                        minHeight: 104,
                        background: isDone
                          ? "#D8F6EA"
                          : isWrong
                            ? "#FFE1DC"
                            : "#FFFFFF",
                        border: `2px solid ${
                          isDone
                            ? "var(--teal)"
                            : isWrong
                              ? "#C62828"
                              : "var(--border-warm)"
                        }`,
                        borderRadius: 14,
                        padding: "18px 8px 8px",
                        cursor: "pointer",
                        display: "flex",
                        alignItems: "center",
                        justifyContent: "center",
                      }}
                    >
                      <span
                        style={{
                          position: "absolute",
                          top: 4,
                          left: 6,
                          fontSize: "0.78rem",
                          fontWeight: 800,
                          background: "var(--paper)",
                          borderRadius: 999,
                          padding: "1px 7px",
                          color: "var(--ink)",
                        }}
                      >
                        {isDone ? "✓" : badge}
                      </span>
                      <ShelfObjectDrawing obj={obj} math={math} />
                    </button>
                  );
                })}
              </div>
              <button
                type="button"
                className="chip-btn"
                aria-label="הזיזו ימינה"
                style={{ minWidth: 38, padding: "8px 6px" }}
                onClick={() =>
                  setLaneShifts(([a, b]) =>
                    row === 0 ? [a + 1, b] : [a, b + 1],
                  )
                }
              >
                ▶
              </button>
            </div>
          );
        })}
      </div>
    </div>
  );
}

/* ============================================================================
 * 2. MARK_ANGLES (זוויות בין ישרים)
 * ========================================================================== */

const CROSSING_QUESTIONS = [
  "סמנו זווית מתחלפת עם הכתומה",
  "סמנו זווית מתאימה לכתומה",
  "סמנו זווית קודקודית לכתומה",
  "סמנו זווית חד צדדית עם הכתומה",
];
const CROSSING_CLUES = [
  "בין הישרים, מצדדים שונים",
  "באותו מקום בכל חיתוך",
  "זו מול זו באותו חיתוך",
  "בין הישרים, באותו צד",
];

interface CrossingRound {
  relation: number;
  reference: number;
  answer: number;
  turn: number;
  slant: number;
  badges: number[];
}

function polarPt(
  ox: number,
  oy: number,
  deg: number,
  r: number,
): { x: number; y: number } {
  const rad = (deg * Math.PI) / 180;
  return { x: ox + r * Math.cos(rad), y: oy + r * Math.sin(rad) };
}

function sectorCenter(c: CrossingRound, i: number): { x: number; y: number } {
  const dist = (i < 4 ? -64 : 64) / Math.sin((c.slant * Math.PI) / 180);
  return polarPt(0, 0, c.turn + c.slant, dist);
}

function sectorStart(c: CrossingRound, i: number): number {
  return c.turn + Math.floor((i % 4) / 2) * 180 + (i % 2 === 0 ? 0 : c.slant);
}

function sectorSweep(c: CrossingRound, i: number): number {
  return i % 2 === 0 ? c.slant : 180 - c.slant;
}

function wedgeSvgPath(
  cx: number,
  cy: number,
  fromDeg: number,
  sweepDeg: number,
  r: number,
): string {
  const p1 = polarPt(cx, cy, fromDeg, r);
  const p2 = polarPt(cx, cy, fromDeg + sweepDeg, r);
  const largeArc = sweepDeg > 180 ? 1 : 0;
  return `M ${cx.toFixed(2)} ${cy.toFixed(2)} L ${p1.x.toFixed(2)} ${p1.y.toFixed(2)} A ${r} ${r} 0 ${largeArc} 1 ${p2.x.toFixed(2)} ${p2.y.toFixed(2)} Z`;
}

function makeCrossingRound(level: Level, relation: number): CrossingRound {
  const refs =
    relation === 1 || relation === 2 ? [0, 1, 2, 3, 4, 5, 6, 7] : [0, 1, 6, 7];
  const reference = refs[randInt(0, refs.length - 1)];
  const turns =
    level === 3
      ? [-90, -74, -16, 16, 74, 90]
      : level === 2
        ? [-22, -14, 0, 14, 22]
        : [0];
  const slants = [62, 72, 108, 118];
  return {
    relation,
    reference,
    answer: reference ^ [6, 4, 2, 7][relation],
    turn: turns[randInt(0, turns.length - 1)],
    slant: slants[randInt(0, slants.length - 1)],
    badges: shuffleArray([1, 2, 3, 4, 5, 6, 7, 8]),
  };
}

function MarkAnglesBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [rounds, setRounds] = useState<CrossingRound[]>(() =>
    DealHistory.dealFresh(
      `MARK_ANGLES:${level}`,
      (rs) => `${rs[0].relation}:${rs[0].reference}`,
      () =>
        shuffleArray([0, 1, 2, 3]).map((rel) => makeCrossingRound(level, rel)),
    ),
  );
  const [missSector, setMissSector] = useState<number | null>(null);

  useEffect(() => {
    setRounds(
      DealHistory.dealFresh(
        `MARK_ANGLES:${level}`,
        (rs) => `${rs[0].relation}:${rs[0].reference}`,
        () =>
          shuffleArray([0, 1, 2, 3]).map((rel) =>
            makeCrossingRound(level, rel),
          ),
      ),
    );
  }, [dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setMissSector(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: CROSSING_QUESTIONS[current.relation],
      source: CROSSING_CLUES[current.relation],
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  const choose = useCallback(
    (sectorIdx: number) => {
      if (!current || solved || sectorIdx === current.reference) return;
      dismissHint();
      if (sectorIdx === current.answer) {
        setMissSector(null);
        submitAnswer(true);
      } else {
        setMissSector(sectorIdx);
        submitAnswer(false);
      }
    },
    [current, dismissHint, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!current || solved) return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= 8) {
        const idx = current.badges.indexOf(n);
        if (idx >= 0) {
          e.preventDefault();
          choose(idx);
        }
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choose, current, solved]);

  if (!current) return null;

  const line0A = polarPt(
    sectorCenter(current, 0).x,
    sectorCenter(current, 0).y,
    current.turn,
    -110,
  );
  const line0B = polarPt(
    sectorCenter(current, 0).x,
    sectorCenter(current, 0).y,
    current.turn,
    110,
  );
  const line1A = polarPt(
    sectorCenter(current, 4).x,
    sectorCenter(current, 4).y,
    current.turn,
    -110,
  );
  const line1B = polarPt(
    sectorCenter(current, 4).x,
    sectorCenter(current, 4).y,
    current.turn,
    110,
  );
  const transA = polarPt(0, 0, current.turn + current.slant, -148);
  const transB = polarPt(0, 0, current.turn + current.slant, 148);

  const orderedButtons = [1, 2, 3, 4, 5, 6, 7, 8].map((b) => ({
    badge: b,
    sectorIdx: current.badges.indexOf(b),
  }));

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 14,
        width: "100%",
      }}
    >
      <div
        className="physical-ltr"
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 12,
          width: "100%",
          maxWidth: 460,
        }}
      >
        <svg
          viewBox="-165 -165 330 330"
          style={{ width: "100%", height: "auto", maxHeight: 330 }}
        >
          {Array.from({ length: 8 }, (_, i) => {
            const c = sectorCenter(current, i);
            const st = sectorStart(current, i);
            const sw = sectorSweep(current, i);
            const badgePos = polarPt(c.x, c.y, st + sw / 2, 44);
            const fill =
              i === current.reference
                ? "#FF9800"
                : i === current.answer && solved
                  ? "#66BB6A"
                  : i === current.answer && hintActive
                    ? "#FFE082"
                    : i === missSector
                      ? "#EF5350"
                      : "rgba(18,101,88,0.06)";
            return (
              <g
                key={i}
                style={{
                  cursor:
                    i === current.reference || solved ? "default" : "pointer",
                }}
                onClick={() => choose(i)}
              >
                <path
                  d={wedgeSvgPath(c.x, c.y, st, sw, 60)}
                  fill={fill}
                  stroke="rgba(19,63,57,0.18)"
                  strokeWidth={1}
                />
                <text
                  x={badgePos.x}
                  y={badgePos.y}
                  textAnchor="middle"
                  dominantBaseline="central"
                  fontSize={18}
                  fontWeight={800}
                  fill="#133F39"
                >
                  {current.badges[i]}
                </text>
              </g>
            );
          })}
          <line
            x1={line0A.x}
            y1={line0A.y}
            x2={line0B.x}
            y2={line0B.y}
            stroke="#133F39"
            strokeWidth={3.5}
            strokeLinecap="round"
          />
          <line
            x1={line1A.x}
            y1={line1A.y}
            x2={line1B.x}
            y2={line1B.y}
            stroke="#133F39"
            strokeWidth={3.5}
            strokeLinecap="round"
          />
          <line
            x1={transA.x}
            y1={transA.y}
            x2={transB.x}
            y2={transB.y}
            stroke="#133F39"
            strokeWidth={3.5}
            strokeLinecap="round"
          />
        </svg>
      </div>

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(4, minmax(0, 1fr))",
          gap: 8,
          width: "100%",
          maxWidth: 460,
        }}
      >
        {orderedButtons.map(({ badge, sectorIdx }) => {
          const isRef = sectorIdx === current.reference;
          return (
            <ChoiceButton
              key={badge}
              label={`זווית ${badge}`}
              badge={badge}
              disabled={solved || isRef}
              correct={solved && sectorIdx === current.answer}
              selected={hintActive && sectorIdx === current.answer}
              wrong={missSector === sectorIdx}
              onSelect={() => choose(sectorIdx)}
            />
          );
        })}
      </div>
    </div>
  );
}

/* ============================================================================
 * 3. CIRCUIT (מעגל חשמלי)
 * ========================================================================== */

type CircuitPart = "סוללה" | "נורה" | "מתג";

interface CircuitLead {
  a: number;
  b: number;
}

interface WiringState {
  leads: CircuitLead[];
  closed: boolean;
}

interface CircuitBoardModel {
  parts: CircuitPart[];
  positiveLeft: boolean;
  start: WiringState;
  wireColors: number[];
}

const WIRE_PALETTE = [
  "#FF706B",
  "#72D8FF",
  "#CC9CFF",
  "#FFD171",
  "#7CE69B",
  "#FFA45B",
];

function leadOther(lead: CircuitLead, pin: number): number | null {
  return lead.a === pin ? lead.b : lead.b === pin ? lead.a : null;
}

function wiringAt(state: WiringState, pin: number): CircuitLead | undefined {
  return state.leads.find((l) => leadOther(l, pin) !== null);
}

function connectCircuitPins(
  board: CircuitBoardModel,
  state: WiringState,
  a: number,
  b: number,
): WiringState | null {
  const maxPins = board.parts.length * 2;
  if (a < 0 || b < 0 || a >= maxPins || b >= maxPins) return null;
  if (Math.floor(a / 2) === Math.floor(b / 2)) return null;
  if (wiringAt(state, a) || wiringAt(state, b)) return null;

  let end = a ^ 1;
  while (true) {
    const link = wiringAt(state, end);
    if (!link) break;
    const nxt = leadOther(link, end);
    if (nxt === null) break;
    end = nxt ^ 1;
  }
  if (end === b && state.leads.length + 1 !== board.parts.length) {
    return null;
  }
  return {
    ...state,
    leads: [...state.leads, { a, b }],
  };
}

function isCircuitLit(board: CircuitBoardModel, state: WiringState): boolean {
  const hasSwitch = board.parts.includes("מתג");
  return (
    state.leads.length === board.parts.length && (!hasSwitch || state.closed)
  );
}

function suggestCircuitLead(
  board: CircuitBoardModel,
  state: WiringState,
  selected: number | null,
): CircuitLead | null {
  const totalPins = board.parts.length * 2;
  let a = selected;
  if (a === null || wiringAt(state, a)) {
    a = null;
    for (let p = 0; p < totalPins; p += 1) {
      if (!wiringAt(state, p)) {
        a = p;
        break;
      }
    }
  }
  if (a === null) return null;
  for (let b = 0; b < totalPins; b += 1) {
    if (connectCircuitPins(board, state, a, b)) {
      return { a, b };
    }
  }
  return null;
}

function dealCircuits(level: Level): CircuitBoardModel[] {
  const count = Math.min(4, Math.max(2, level + 1));
  const layouts: CircuitPart[][] = [];
  for (let cell = 0; cell < count; cell += 1) {
    const switches =
      count === 2
        ? [-1]
        : Array.from({ length: count }, (_, k) => k).filter((k) => k !== cell);
    for (const lever of switches) {
      const parts = Array.from({ length: count }, () => "נורה" as CircuitPart);
      parts[cell] = "סוללה";
      if (lever >= 0) parts[lever] = "מתג";
      layouts.push(parts);
    }
  }
  const polarities = shuffleArray([true, true, false, false]);
  const picked: Array<[CircuitPart[], boolean]> =
    count === 2
      ? shuffleArray([
          [layouts[0], true],
          [layouts[0], false],
          [layouts[1], true],
          [layouts[1], false],
        ])
      : shuffleArray(layouts)
          .slice(0, 4)
          .map((l, idx) => [l, polarities[idx]]);

  const initLeads: CircuitLead[] = shuffleArray([
    { a: 0, b: 2 },
    { a: 1, b: 3 },
    { a: 0, b: 3 },
    { a: 1, b: 2 },
  ]);

  return [0, 1, 2, 3].map((i) => ({
    parts: picked[i][0],
    positiveLeft: picked[i][1],
    start: {
      leads: count === 2 && i < 2 ? [initLeads[i]] : [],
      closed: false,
    },
    wireColors: shuffleArray([0, 1, 2, 3, 4, 5]).slice(0, 4),
  }));
}

function CircuitBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [boards, setBoards] = useState<CircuitBoardModel[]>(() =>
    DealHistory.dealFresh(
      `CIRCUIT:${level}`,
      (bs) => `${bs[0].parts.join(",")}:${bs[0].positiveLeft}`,
      () => dealCircuits(level),
    ),
  );
  const [wiring, setWiring] = useState<WiringState>(() => boards[0].start);
  const [chosenPin, setChosenPin] = useState<number | null>(null);

  useEffect(() => {
    const fresh = DealHistory.dealFresh(
      `CIRCUIT:${level}`,
      (bs) => `${bs[0].parts.join(",")}:${bs[0].positiveLeft}`,
      () => dealCircuits(level),
    );
    setBoards(fresh);
  }, [dealNonce, level]);

  const current = boards[stage];

  useEffect(() => {
    if (!current) return;
    setWiring(current.start);
    setChosenPin(null);
    const q =
      current.parts.length === 2
        ? "חברו את הסוללה לנורה"
        : current.parts.length === 3
          ? "חברו את המעגל וסגרו את המתג"
          : "חברו שתי נורות בטור וסגרו את המתג";
    configureStage({
      total: boards.length,
      question: q,
      source: "הדמיה במתח נמוך · הנורה מאירה כשיש מסלול סגור",
      hasHint: true,
    });
  }, [boards.length, configureStage, current]);

  if (!current) return null;

  const count = current.parts.length;
  const centers: Array<{ x: number; y: number }> =
    count === 2
      ? [
          { x: 300, y: 110 },
          { x: 300, y: 290 },
        ]
      : count === 3
        ? [
            { x: 300, y: 105 },
            { x: 155, y: 295 },
            { x: 445, y: 295 },
          ]
        : [
            { x: 165, y: 110 },
            { x: 435, y: 110 },
            { x: 165, y: 290 },
            { x: 435, y: 290 },
          ];
  const halfSpan = count === 2 ? 120 : 88;
  const pins = centers.flatMap((c) => [
    { x: c.x - halfSpan, y: c.y },
    { x: c.x + halfSpan, y: c.y },
  ]);

  const applyUpdate = (next: WiringState | null) => {
    if (solved) return;
    setChosenPin(null);
    dismissHint();
    if (!next) {
      submitAnswer(false);
      return;
    }
    setWiring(next);
    if (isCircuitLit(current, next)) {
      submitAnswer(true);
    }
  };

  const tapPin = (pinIdx: number, from = chosenPin) => {
    if (solved) return;
    if (from === pinIdx) {
      setChosenPin(null);
    } else if (from !== null) {
      applyUpdate(connectCircuitPins(current, wiring, from, pinIdx));
    } else if (wiringAt(wiring, pinIdx)) {
      applyUpdate({
        ...wiring,
        leads: wiring.leads.filter((l) => leadOther(l, pinIdx) === null),
      });
    } else {
      setChosenPin(pinIdx);
    }
  };

  const toggleSwitch = () => {
    if (solved) return;
    applyUpdate({ ...wiring, closed: !wiring.closed });
  };

  const completeLeads = wiring.leads.length === count;
  const lit = isCircuitLit(current, wiring);
  const hintLead = hintActive
    ? suggestCircuitLead(current, wiring, chosenPin)
    : null;
  const switchHint = hintActive && completeLeads && !wiring.closed;

  const statusText = solved
    ? "המעגל סגור!"
    : completeLeads
      ? "לחצו על המתג כדי לסגור את המעגל"
      : chosenPin !== null
        ? "בחרו את הקצה השני של החוט"
        : "לחצו על שתי נקודות חיבור כדי לחבר חוט";

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 10,
        width: "100%",
      }}
    >
      <div
        className="physical-ltr"
        data-drop-board
        style={{
          width: "100%",
          maxWidth: 680,
          background: "linear-gradient(180deg, #22626D 0%, #113345 100%)",
          borderRadius: 24,
          border: "2px solid #113345",
          padding: 8,
        }}
      >
        <svg
          viewBox="0 0 600 400"
          style={{ width: "100%", height: "auto", maxHeight: 370 }}
        >
          {/* Wires */}
          {wiring.leads.map((lead, idx) => {
            const p1 = pins[lead.a];
            const p2 = pins[lead.b];
            const color =
              WIRE_PALETTE[current.wireColors[idx % current.wireColors.length]];
            const d = `M ${p1.x} ${p1.y} C ${p1.x} 200, ${p2.x} 200, ${p2.x} ${p2.y}`;
            return (
              <g key={`${lead.a}-${lead.b}`}>
                <path
                  d={d}
                  fill="none"
                  stroke="#113345"
                  strokeWidth={12}
                  strokeLinecap="round"
                />
                <path
                  d={d}
                  fill="none"
                  stroke={color}
                  strokeWidth={7}
                  strokeLinecap="round"
                />
              </g>
            );
          })}

          {hintLead && (
            <path
              d={`M ${pins[hintLead.a].x} ${pins[hintLead.a].y} C ${pins[hintLead.a].x} 200, ${pins[hintLead.b].x} 200, ${pins[hintLead.b].x} ${pins[hintLead.b].y}`}
              fill="none"
              stroke="#96FBB4"
              strokeWidth={7}
              strokeDasharray="12 14"
              strokeLinecap="round"
            />
          )}

          {/* Components */}
          {current.parts.map((part, i) => {
            const c = centers[i];
            const pLeft = pins[i * 2];
            const pRight = pins[i * 2 + 1];
            const asset =
              part === "סוללה"
                ? "circuit_cell"
                : part === "נורה"
                  ? lit || solved
                    ? "circuit_lit"
                    : "circuit_lamp"
                  : wiring.closed
                    ? "circuit_closed"
                    : "circuit_open";
            const label =
              part === "מתג"
                ? wiring.closed
                  ? "מתג סגור (לחצו לפתיחה)"
                  : "מתג פתוח (לחצו לסגירה)"
                : part;
            return (
              <g key={i}>
                {(lit && part === "נורה") || (switchHint && part === "מתג") ? (
                  <circle
                    cx={c.x}
                    cy={c.y}
                    r={76}
                    fill="rgba(255,209,113,0.34)"
                  />
                ) : null}
                <line
                  x1={pLeft.x}
                  y1={pLeft.y}
                  x2={c.x - 42}
                  y2={c.y}
                  stroke="#FFD171"
                  strokeWidth={4}
                />
                <line
                  x1={pRight.x}
                  y1={pRight.y}
                  x2={c.x + 42}
                  y2={c.y}
                  stroke="#FFD171"
                  strokeWidth={4}
                />
                <g
                  style={{
                    cursor: part === "מתג" && !solved ? "pointer" : "default",
                  }}
                  onClick={() => {
                    if (part === "מתג") toggleSwitch();
                  }}
                >
                  <image
                    href={`/generated/art/${asset}.webp`}
                    x={c.x - 58}
                    y={c.y - 46}
                    width={116}
                    height={92}
                  />
                </g>
                <text
                  x={c.x}
                  y={c.y < 200 ? c.y - 56 : c.y + 68}
                  textAnchor="middle"
                  fill={part === "מתג" ? "#FFD171" : "#FFFFFF"}
                  fontSize={16}
                  fontWeight={800}
                >
                  {label}
                </text>
              </g>
            );
          })}

          {/* Terminal Pins */}
          {pins.map((pt, idx) => {
            const active = chosenPin === idx;
            const hinted =
              hintLead && (hintLead.a === idx || hintLead.b === idx);
            const usedIdx = wiring.leads.findIndex(
              (l) => leadOther(l, idx) !== null,
            );
            const free = !solved && usedIdx < 0;
            return (
              <g
                key={idx}
                data-testid={`circuit-pin-${idx}`}
                data-destination={free ? String(idx) : undefined}
                {...(free ? drag((to) => tapPin(Number(to), idx), "svg") : {})}
                style={{
                  cursor: solved ? "default" : free ? "grab" : "pointer",
                }}
                onClick={() => tapPin(idx)}
              >
                {(active || hinted) && (
                  <circle
                    cx={pt.x}
                    cy={pt.y}
                    r={24}
                    fill={active ? "#FFFFFF" : "#96FBB4"}
                    opacity={0.85}
                  />
                )}
                <svg
                  x={pt.x - 20}
                  y={pt.y - 20}
                  width={40}
                  height={40}
                  viewBox="-20 -20 40 40"
                >
                  <circle
                    r={17}
                    fill="#FFD171"
                    stroke="#113345"
                    strokeWidth={3}
                  />
                  <circle
                    r={9}
                    fill={
                      usedIdx >= 0
                        ? WIRE_PALETTE[
                            current.wireColors[
                              usedIdx % current.wireColors.length
                            ]
                          ]
                        : "#113345"
                    }
                  />
                </svg>
              </g>
            );
          })}
        </svg>
      </div>

      <div
        style={{
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "center",
          gap: 10,
        }}
      >
        <span
          data-testid="circuit-count"
          style={{
            background: "#D9F1E8",
            color: "var(--teal)",
            fontWeight: 800,
            padding: "4px 12px",
            borderRadius: 999,
          }}
        >
          {wiring.leads.length} מתוך {count} חוטים
        </span>
        <span style={{ fontWeight: 700 }}>{statusText}</span>
        {current.parts.includes("מתג") && !solved && (
          <button
            type="button"
            data-testid="circuit-switch"
            className={`chip-btn ${switchHint ? "chip-btn--active" : ""}`}
            onClick={toggleSwitch}
          >
            {wiring.closed ? "פתיחת מתג" : "סגירת מתג"}
          </button>
        )}
      </div>
    </div>
  );
}

/* ============================================================================
 * 4. SANCTITY (עשר קדושות — Unified 3-Stage Game: Rings, Map, Tour)
 * ========================================================================== */

const SANCTITY_COLORS = [
  "#FFEDC1",
  "#FFD997",
  "#FFBC86",
  "#F8D9B4",
  "#E5EDB6",
  "#C2E7B2",
  "#9ADCC8",
  "#76C4B0",
  "#16786B",
  "#0D514B",
];

interface SanctityMapDeal {
  stations: number[];
  optionsByStation: number[][];
}

interface SanctityTourStep {
  from: number;
  inward: boolean;
  answer: number;
}

interface SanctityTourDeal {
  steps: SanctityTourStep[];
  optionsByStep: number[][];
}

function dealSanctityMap(level: Level): SanctityMapDeal {
  const count = level === 1 ? 4 : level === 2 ? 5 : 6;
  const outer = randInt(0, 2);
  const middle = randInt(3, 6);
  const inner = randInt(7, 9);
  const rest = shuffleArray(
    [0, 1, 2, 3, 4, 5, 6, 7, 8, 9].filter(
      (i) => i !== outer && i !== middle && i !== inner,
    ),
  ).slice(0, count - 3);
  const stations = shuffleArray([outer, middle, inner, ...rest]);
  const optionsByStation = stations.map((correct) => {
    const nearby = shuffleArray(
      [0, 1, 2, 3, 4, 5, 6, 7, 8, 9].filter(
        (x) => x !== correct && Math.abs(x - correct) <= 3,
      ),
    );
    const others = shuffleArray(
      [0, 1, 2, 3, 4, 5, 6, 7, 8, 9].filter(
        (x) => x !== correct && !nearby.includes(x),
      ),
    );
    return shuffleArray([correct, ...[...nearby, ...others].slice(0, 3)]);
  });
  return { stations, optionsByStation };
}

function dealSanctityTour(level: Level): SanctityTourDeal {
  const count = level === 1 ? 4 : level === 2 ? 5 : 6;
  const inwardStarts = shuffleArray([0, 1, 2, 3, 4, 5, 6, 7, 8]);
  const outwardStarts = shuffleArray([1, 2, 3, 4, 5, 6, 7, 8, 9]);
  let outIdx = 0;
  const steps: SanctityTourStep[] = [];
  for (let i = 0; i < count; i += 1) {
    const inward = level === 1 || i % 2 === 0;
    const from = inward ? inwardStarts[i] : outwardStarts[outIdx];
    if (!inward) outIdx += 1;
    steps.push({ from, inward, answer: inward ? from + 1 : from - 1 });
  }
  const optionsByStep = steps.map((step) => {
    const nearby = shuffleArray(
      [
        step.answer - 1,
        step.answer + 1,
        step.answer - 2,
        step.answer + 2,
      ].filter((x) => x >= 0 && x < 10 && x !== step.answer && x !== step.from),
    );
    const others = shuffleArray(
      [0, 1, 2, 3, 4, 5, 6, 7, 8, 9].filter(
        (x) => x !== step.answer && x !== step.from && !nearby.includes(x),
      ),
    );
    return shuffleArray([step.answer, ...[...nearby, ...others].slice(0, 3)]);
  });
  return { steps, optionsByStep };
}

function SanctityBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [sacred, setSacred] = useState<SacredCurriculumJson | null>(null);
  const [trayOrder, setTrayOrder] = useState<number[]>([]);
  const [placed, setPlaced] = useState<number[]>([]);
  const [selectedPiece, setSelectedPiece] = useState<number | null>(null);
  const [missSlot, setMissSlot] = useState<number | null>(null);

  const [mapModel, setMapModel] = useState<SanctityMapDeal>(() =>
    dealSanctityMap(level),
  );
  const [mapStep, setMapStep] = useState(0);
  const [tourModel, setTourModel] = useState<SanctityTourDeal>(() =>
    dealSanctityTour(level),
  );
  const [tourStep, setTourStep] = useState(0);

  useEffect(() => {
    configureStage({
      total: 3,
      question:
        stage === 0
          ? "מה סדר הקדושות?"
          : stage === 1
            ? "איזו דרגת קדושה מסומנת במפה?"
            : "סיור בדרך אל הקודש",
      source: "כלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב",
      hasHint: true,
    });
  }, [configureStage, stage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<SacredCurriculumJson>("sacred.json")
      .then((data) => {
        if (!active) return;
        setSacred(data);
        setTrayOrder(
          DealHistory.dealFresh(
            `SANCTITY:${level}`,
            (ord) => ord.join(","),
            () => shuffleArray([0, 1, 2, 3, 4, 5, 6, 7, 8, 9]),
          ),
        );
        setMapModel(dealSanctityMap(level));
        setTourModel(dealSanctityTour(level));
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level]);

  useEffect(() => {
    setPlaced([]);
    setSelectedPiece(null);
    setMissSlot(null);
    setMapStep(0);
    setTourStep(0);
  }, [stage, dealNonce]);

  const degrees = useMemo(() => sacred?.degrees ?? [], [sacred]);
  if (degrees.length < 10) return null;

  // Stage 0: 10-Ring Ordering Board
  if (stage === 0) {
    const placeInto = (pieceIdx: number, slotIdx: number) => {
      if (solved || placed.includes(pieceIdx) || placed.includes(slotIdx))
        return;
      dismissHint();
      if (pieceIdx !== slotIdx) {
        setMissSlot(slotIdx);
        submitAnswer(false);
        return;
      }
      setMissSlot(null);
      const next = [...placed, slotIdx];
      setPlaced(next);
      setSelectedPiece(null);
      if (next.length === 10) {
        submitAnswer(true, { completionSpeech: degrees[slotIdx] });
      } else {
        reader.speakText(degrees[slotIdx]);
      }
    };

    return (
      <div
        data-drop-board
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 12,
          width: "100%",
        }}
      >
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: 12,
            alignItems: "center",
            justifyContent: "center",
            background: "#FAEBD0",
            borderRadius: 22,
            padding: 12,
          }}
        >
          {/* 10 Concentric Rings SVG */}
          <svg
            viewBox="0 0 220 220"
            style={{ width: 170, height: 170, flexShrink: 0 }}
            aria-hidden="true"
          >
            {Array.from({ length: 10 }, (_, i) => {
              const r = 104 * (1 - i * 0.088);
              return (
                <circle
                  key={i}
                  cx={110}
                  cy={110}
                  r={r}
                  fill={SANCTITY_COLORS[i]}
                  stroke="#FFFAF1"
                  strokeWidth={1.4}
                />
              );
            })}
          </svg>

          {/* 10 Target Slots (Outer 1 -> Inner 10) */}
          <div
            style={{
              flex: "1 1 300px",
              display: "grid",
              gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
              gap: 8,
            }}
          >
            {Array.from({ length: 10 }, (_, i) => {
              const isFilled = placed.includes(i) || solved;
              const isWrong = missSlot === i;
              return (
                <button
                  key={i}
                  type="button"
                  data-destination={isFilled ? undefined : String(i)}
                  onClick={() => {
                    if (isFilled) reader.speakText(degrees[i]);
                    else if (selectedPiece !== null)
                      placeInto(selectedPiece, i);
                  }}
                  style={{
                    minHeight: 46,
                    borderRadius: 12,
                    padding: "6px 8px",
                    fontWeight: 800,
                    fontSize: "0.92rem",
                    cursor: isFilled ? "default" : "pointer",
                    background: isFilled
                      ? "var(--teal)"
                      : isWrong
                        ? "#FFE1DC"
                        : hintActive
                          ? "#FFF3CD"
                          : "#FFFFFF",
                    color: isFilled ? "#FFFFFF" : "var(--ink)",
                    border: `2px solid ${
                      isWrong
                        ? "#C62828"
                        : isFilled
                          ? "var(--teal)"
                          : "var(--border-warm)"
                    }`,
                  }}
                >
                  {isFilled || hintActive
                    ? `${i + 1}. ${degrees[i]}`
                    : `דרגה ${i + 1}`}
                </button>
              );
            })}
          </div>
        </div>

        {/* Tray of unplaced degrees */}
        {!solved && (
          <div
            style={{
              display: "grid",
              gridTemplateColumns:
                "repeat(auto-fill, minmax(min(100%, 145px), 1fr))",
              gap: 8,
            }}
          >
            {trayOrder
              .filter((idx) => !placed.includes(idx))
              .map((idx) => (
                <ChoiceButton
                  key={idx}
                  label={degrees[idx]}
                  dragPiece={drag((slot) => placeInto(idx, Number(slot)))}
                  selected={selectedPiece === idx}
                  submitsOnTap={false}
                  onPreview={() => reader.speakText(degrees[idx])}
                  onSelect={() => {
                    setSelectedPiece((prev) => (prev === idx ? null : idx));
                    reader.speakText(degrees[idx]);
                  }}
                />
              ))}
          </div>
        )}
      </div>
    );
  }

  // Stage 1: Schematic Sanctity Map
  if (stage === 1) {
    const curIdx = Math.min(mapStep, mapModel.stations.length - 1);
    const target = mapModel.stations[curIdx];
    const opts = mapModel.optionsByStation[curIdx];
    const completed = new Set(
      mapModel.stations.slice(0, solved ? mapModel.stations.length : curIdx),
    );
    const tFrac = target / 10;
    const pinX = 480 * (0.045 + tFrac * 0.44 + (target === 9 ? 0.08 : 0.02));

    return (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 10,
          width: "100%",
        }}
      >
        <div
          style={{ textAlign: "center", fontWeight: 800, color: "var(--teal)" }}
        >
          תחנה {curIdx + 1} מתוך {mapModel.stations.length} · מן החוץ (1) אל
          הקודש פנימה (10)
        </div>
        <div
          className="physical-ltr"
          style={{
            position: "relative",
            background: "#FAEBD0",
            borderRadius: 22,
            padding: 10,
          }}
        >
          <svg
            viewBox="0 0 480 230"
            style={{ width: "100%", height: "auto", maxHeight: 230 }}
          >
            {Array.from({ length: 10 }, (_, i) => {
              const frac = i / 10;
              const left = 480 * (0.02 + frac * 0.44);
              const top = 230 * (0.04 + frac * 0.36);
              const right = 480 * (0.98 - frac * 0.28);
              const bottom = 230 * (0.96 - frac * 0.36);
              return (
                <rect
                  key={i}
                  x={left}
                  y={top}
                  width={Math.max(18, right - left)}
                  height={Math.max(18, bottom - top)}
                  rx={12 * (1 - frac * 0.5)}
                  fill={SANCTITY_COLORS[i]}
                  stroke={
                    i === target
                      ? "#D63B1F"
                      : completed.has(i)
                        ? "#126558"
                        : "#FFFAF1"
                  }
                  strokeWidth={i === target ? 4 : 1.5}
                />
              );
            })}
            <circle cx={pinX} cy={115} r={14} fill="#FFFFFF" />
            <circle cx={pinX} cy={115} r={10} fill="#D63B1F" />
            <circle cx={pinX} cy={115} r={4} fill="#FFD77C" />
          </svg>
          {(level === 1 || hintActive || solved) && (
            <span
              style={{
                position: "absolute",
                top: 14,
                right: 14,
                background: "var(--teal)",
                color: "#FFFFFF",
                borderRadius: 999,
                padding: "3px 12px",
                fontWeight: 800,
                fontSize: "0.85rem",
              }}
            >
              דרגה {target + 1} מתוך 10
            </span>
          )}
        </div>

        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
            gap: 8,
          }}
        >
          {opts.map((degIdx, slot) => (
            <ChoiceButton
              key={degIdx}
              label={degrees[degIdx]}
              badge={slot + 1}
              disabled={solved}
              correct={solved && degIdx === target}
              selected={hintActive && degIdx === target}
              wrong={missSlot === slot}
              onPreview={() => reader.speakText(degrees[degIdx])}
              onSelect={() => {
                if (solved) return;
                dismissHint();
                if (degIdx !== target) {
                  setMissSlot(slot);
                  submitAnswer(false);
                } else if (curIdx + 1 < mapModel.stations.length) {
                  setMissSlot(null);
                  setMapStep((s) => s + 1);
                  reader.speakText(degrees[degIdx]);
                } else {
                  setMissSlot(null);
                  submitAnswer(true, { completionSpeech: degrees[degIdx] });
                }
              }}
            />
          ))}
        </div>
      </div>
    );
  }

  // Stage 2: Step-by-Step Sanctity Tour
  const curTourIdx = Math.min(tourStep, tourModel.steps.length - 1);
  const stepObj = tourModel.steps[curTourIdx];
  const tourOpts = tourModel.optionsByStep[curTourIdx];
  const walked = new Set(
    tourModel.steps
      .slice(0, solved ? tourModel.steps.length : curTourIdx)
      .map((s) => s.answer),
  );

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
      }}
    >
      <div
        style={{
          background: "#FAEBD0",
          borderRadius: 20,
          padding: 14,
          display: "flex",
          flexDirection: "column",
          gap: 10,
        }}
      >
        <div
          style={{ textAlign: "center", fontWeight: 800, color: "var(--teal)" }}
        >
          צעד {curTourIdx + 1} מתוך {tourModel.steps.length}
        </div>
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(10, minmax(0, 1fr))",
            gap: 4,
          }}
        >
          {Array.from({ length: 10 }, (_, i) => {
            const isHere = i === stepObj.from;
            const isTarget = (solved || hintActive) && i === stepObj.answer;
            const bg = isHere
              ? "#FFD77C"
              : isTarget
                ? "#126558"
                : walked.has(i)
                  ? "#76C4B0"
                  : SANCTITY_COLORS[i];
            return (
              <div
                key={i}
                style={{
                  height: 32,
                  borderRadius: 999,
                  background: bg,
                  color:
                    isTarget || (!isHere && i >= 8) ? "#FFFFFF" : "var(--ink)",
                  border: isHere
                    ? "2.5px solid var(--ink)"
                    : "1px solid var(--paper)",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  fontWeight: 800,
                  fontSize: "0.82rem",
                }}
              >
                {i + 1}
              </div>
            );
          })}
        </div>
        <div
          style={{
            background: "#FFFFFF",
            borderRadius: 14,
            padding: "12px 14px",
            textAlign: "center",
            fontWeight: 800,
            fontSize: "1.15rem",
          }}
        >
          {stepObj.inward
            ? `עומדים ב: ${degrees[stepObj.from]} ← מהי הדרגה הבאה פנימה?`
            : `עומדים ב: ${degrees[stepObj.from]} → מהי הדרגה שלפניה מבחוץ?`}
        </div>
      </div>

      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
          gap: 8,
        }}
      >
        {tourOpts.map((degIdx, slot) => (
          <ChoiceButton
            key={degIdx}
            label={degrees[degIdx]}
            badge={slot + 1}
            disabled={solved}
            correct={solved && degIdx === stepObj.answer}
            selected={hintActive && degIdx === stepObj.answer}
            wrong={missSlot === slot}
            onPreview={() => reader.speakText(degrees[degIdx])}
            onSelect={() => {
              if (solved) return;
              dismissHint();
              if (degIdx !== stepObj.answer) {
                setMissSlot(slot);
                submitAnswer(false);
              } else if (curTourIdx + 1 < tourModel.steps.length) {
                setMissSlot(null);
                setTourStep((s) => s + 1);
                reader.speakText(degrees[degIdx]);
              } else {
                setMissSlot(null);
                submitAnswer(true, { completionSpeech: degrees[degIdx] });
              }
            }}
          />
        ))}
      </div>
    </div>
  );
}

/* ============================================================================
 * DISPATCHER
 * ========================================================================== */

export default function ShelvesCircuitSanctityEngine(props: GameEngineProps) {
  switch (props.card.id) {
    case "MARK_ANGLES":
      return <MarkAnglesBoard {...props} />;
    case "CIRCUIT":
      return <CircuitBoard {...props} />;
    case "SANCTITY":
      return <SanctityBoard {...props} />;
    default:
      return <MovingShelvesBoard {...props} />;
  }
}
