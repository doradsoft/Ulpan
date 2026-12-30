"use client";

import { ArtImage } from "@/components/ArtImage";
import { KeepPlaces } from "@/components/KeepPlaces";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { GameEngineProps } from "@/games/types";
import type React from "react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { MatchsticksGame } from "./MatchsticksGame";
import { SymmetryGame } from "./SymmetryGame";
import { drag } from "./drag";

function randInt(min: number, max: number): number {
  return min + Math.floor(Math.random() * (max - min + 1));
}

function pickOne<T>(arr: readonly T[]): T {
  return arr[Math.floor(Math.random() * arr.length)] as T;
}

function popcount(x: number): number {
  let n = x >>> 0;
  let c = 0;
  while (n !== 0) {
    n &= n - 1;
    c++;
  }
  return c;
}

/* ============================================================================
 * 1. DIRECTION_ODD (FLOCK HEADING & STEERING)
 * ========================================================================== */

interface FlyerDef {
  id: string;
  label: string;
  picture: string;
  bg: string;
}

const FLYERS: readonly FlyerDef[] = [
  {
    id: "dove",
    label: "יונה",
    picture: "organism_dove",
    bg: "linear-gradient(180deg, #6CB9E8, #D3EEFA)",
  },
  {
    id: "bee",
    label: "דבורה",
    picture: "organism_bee",
    bg: "linear-gradient(180deg, #BFE6F5, #A9D68B)",
  },
  {
    id: "dolphin",
    label: "דולפין",
    picture: "organism_dolphin",
    bg: "linear-gradient(180deg, #5CC0D0, #1B7391)",
  },
  {
    id: "shark",
    label: "כריש",
    picture: "organism_shark",
    bg: "linear-gradient(180deg, #5CC0D0, #1B7391)",
  },
  {
    id: "whale",
    label: "לווייתן",
    picture: "organism_whale",
    bg: "linear-gradient(180deg, #5CC0D0, #1B7391)",
  },
];

interface FlockWave {
  heading: number;
  stray: number;
  turn: number;
}

interface FlockMission {
  flyer: FlyerDef;
  columns: number[];
  steering: boolean;
  waves: FlockWave[];
}

function dealFlockMissions(level: Level): FlockMission[] {
  const plans =
    level === 0
      ? [
          {
            columns: [2, 1],
            waves: 1,
            step: 180,
            turns: [180],
            steering: false,
          },
          {
            columns: [2, 1],
            waves: 1,
            step: 180,
            turns: [180],
            steering: false,
          },
          {
            columns: [2, 1],
            waves: 1,
            step: 180,
            turns: [180],
            steering: false,
          },
          {
            columns: [2, 1],
            waves: 1,
            step: 180,
            turns: [180],
            steering: false,
          },
        ]
      : [
          {
            columns: [3, 2],
            waves: 2,
            step: 45,
            turns: [-90, 90, 180],
            steering: false,
          },
          {
            columns: [3, 2],
            waves: 2,
            step: 45,
            turns: [-90, 90, 180],
            steering: false,
          },
          {
            columns: [3, 2, 3],
            waves: 2,
            step: 45,
            turns: [-45, 45],
            steering: true,
          },
          {
            columns: [3, 2, 3],
            waves: 2,
            step: 45,
            turns: [-45, 45],
            steering: true,
          },
        ];
  const flyers = shuffleArray([...FLYERS]);
  return plans.map((plan, idx) => {
    const size = plan.columns.reduce((a, b) => a + b, 0);
    const waves: FlockWave[] = [];
    let guard = 0;
    while (waves.length < plan.waves && guard < 200) {
      guard++;
      const heading = randInt(0, Math.floor(360 / plan.step) - 1) * plan.step;
      if (plan.steering && heading % 180 === 90) continue;
      const stray = randInt(0, size - 1);
      const turn = pickOne(plan.turns);
      const last = waves[waves.length - 1];
      if (last && (last.stray === stray || last.heading === heading)) continue;
      waves.push({ heading, stray, turn });
    }
    return {
      flyer: flyers[idx % flyers.length]!,
      columns: plan.columns,
      steering: plan.steering,
      waves,
    };
  });
}

function DirectionOddGame(props: GameEngineProps) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const missions = useMemo(
    () =>
      DealHistory.dealFresh(
        `DIRECTION_ODD:${level}:${dealNonce}`,
        (d) => `${d[0]?.flyer.id}:${d[0]?.waves[0]?.stray}`,
        () => dealFlockMissions(level),
      ),
    [level, dealNonce],
  );

  const mission = missions[stage] ?? missions[0];
  const [waveIdx, setWaveIdx] = useState<number>(0);
  const [offset, setOffset] = useState<number>(0);
  const [steeringNow, setSteeringNow] = useState<boolean>(false);

  useEffect(() => {
    if (!mission) return;
    setWaveIdx(0);
    setOffset(mission.waves[0]?.turn ?? 180);
    setSteeringNow(false);
  }, [mission]);

  useEffect(() => {
    if (!mission) return;
    configureStage({
      total: missions.length,
      question: "מי פונה לכיוון שונה?",
      source: steeringNow
        ? "סובבו את החיה חזרה לכיוון של שאר הלהקה"
        : "מישהו טעה בדרך! מצאו אותו והחזירו אותו לכיוון",
      hasHint: true,
    });
  }, [mission, missions.length, steeringNow, configureStage]);

  if (!mission) return null;
  const wave = mission.waves[waveIdx] ?? mission.waves[0]!;

  const advanceWaveOrSolve = () => {
    setSteeringNow(false);
    if (waveIdx >= mission.waves.length - 1) {
      setOffset(0);
      submitAnswer(true, { completionSpeech: mission.flyer.label });
    } else {
      const nextIdx = waveIdx + 1;
      setWaveIdx(nextIdx);
      setOffset(mission.waves[nextIdx]!.turn);
    }
  };

  const pickAnimal = (idx: number) => {
    if (solved || steeringNow) return;
    dismissHint();
    if (idx !== wave.stray) {
      submitAnswer(false);
      return;
    }
    if (mission.steering) {
      setSteeringNow(true);
    } else {
      advanceWaveOrSolve();
    }
  };

  const steerBy = (deltaDeg: number) => {
    if (solved || !steeringNow) return;
    dismissHint();
    const next = offset + deltaDeg;
    setOffset(next);
    if (((next % 360) + 360) % 360 === 0) {
      advanceWaveOrSolve();
    }
  };

  let runningIndex = 0;

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
        maxWidth: 720,
        margin: "0 auto",
      }}
    >
      <div
        style={{
          background: mission.flyer.bg,
          borderRadius: 24,
          padding: 20,
          display: "flex",
          flexDirection: "column",
          gap: 16,
          alignItems: "center",
        }}
      >
        {mission.columns.map((count, rowIdx) => {
          const indices = Array.from({ length: count }, () => runningIndex++);
          return (
            <div
              key={rowIdx}
              style={{
                display: "flex",
                gap: 16,
                justifyContent: "center",
                flexWrap: "wrap",
              }}
            >
              {indices.map((idx) => {
                const isStray = idx === wave.stray;
                const deg =
                  wave.heading + (isStray && !solved ? offset : 0) + 180;
                const lit =
                  !solved &&
                  ((steeringNow && isStray) || (hintActive && isStray));
                return (
                  <button
                    key={idx}
                    type="button"
                    disabled={solved}
                    onClick={() => pickAnimal(idx)}
                    style={{
                      width: 92,
                      height: 92,
                      borderRadius: "50%",
                      background: lit
                        ? "rgba(255,244,209,0.9)"
                        : "rgba(255,255,255,0.42)",
                      border: lit
                        ? "3px solid #E79D13"
                        : "2px solid rgba(255,255,255,0.65)",
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      cursor: solved ? "default" : "pointer",
                    }}
                  >
                    <ArtImage
                      stem={mission.flyer.picture}
                      style={{
                        width: 66,
                        height: 66,
                        objectFit: "contain",
                        transform: `rotate(${deg}deg)`,
                        transition: "transform 180ms ease",
                      }}
                    />
                  </button>
                );
              })}
            </div>
          );
        })}
      </div>

      {steeringNow && !solved && (
        <div
          style={{
            display: "flex",
            gap: 12,
            justifyContent: "center",
          }}
        >
          <button
            type="button"
            className="choice-btn"
            onClick={() => steerBy(-15)}
          >
            ↺ סיבוב שמאלה
          </button>
          <button
            type="button"
            className="choice-btn"
            onClick={() => steerBy(15)}
          >
            ↻ סיבוב ימינה
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 2. RIVER_CROSSING (EATEN, WEIGHT, WOLVES & LANTERN WITH OPTIMAL BFS HINT)
 * ========================================================================== */

type RiverRule = "eaten" | "weight" | "wolves" | "lantern";

const RIVER_INFO: Record<string, { name: string; pic: string }> = {
  farmer: { name: "איכר", pic: "object_farmer" },
  shepherd: { name: "רועה", pic: "object_farmer" },
  wolf: { name: "זאב", pic: "object_wolf" },
  sheep: { name: "כבשה", pic: "object_sheep" },
  goat: { name: "עז", pic: "object_goat" },
  cabbage: { name: "כרוב", pic: "object_cabbage" },
  fox: { name: "שועל", pic: "object_face_fox" },
  hen: { name: "תרנגולת", pic: "object_hen" },
  corn: { name: "תירס", pic: "object_corn" },
  rabbit: { name: "ארנבון", pic: "object_rabbit" },
  carrot: { name: "גזר", pic: "object_carrot" },
  dog: { name: "כלב", pic: "object_dog" },
  cat: { name: "חתול", pic: "object_cat" },
  mouse: { name: "עכבר", pic: "object_mouse" },
  cheese: { name: "גבינה", pic: "object_cheese" },
  man: { name: "איש", pic: "object_dad" },
  boy: { name: "ילד", pic: "object_kid_boy" },
  girl: { name: "ילדה", pic: "object_kid_girl" },
  grandpa: { name: "סבא", pic: "object_grandpa" },
  carton: { name: "ארגז", pic: "object_carton" },
};

interface RiverPassenger {
  kind: string;
  value: number;
}

interface RiverPuzzle {
  rule: RiverRule;
  who: RiverPassenger[];
  seats: number;
  limit: number;
  places: number[]; // [0, 2] or [0, 1, 2]
  eats: [number, number][];
}

function riverTrouble(
  puzzle: RiverPuzzle,
  at: number[],
  boat: number,
): boolean {
  if (puzzle.rule === "eaten") {
    return puzzle.eats.some(([a, b]) => at[a] === at[b] && at[a] !== boat);
  }
  if (puzzle.rule === "wolves") {
    for (const pl of puzzle.places) {
      const grp = puzzle.who
        .map((_, idx) => idx)
        .filter((idx) => at[idx] === pl);
      const shepherds = grp.filter(
        (idx) => puzzle.who[idx]!.kind === "shepherd",
      ).length;
      if (shepherds > 0 && grp.length > shepherds * 2) return true;
    }
  }
  return false;
}

function riverCrewFits(puzzle: RiverPuzzle, crew: number[]): boolean {
  if (crew.length === 0 || crew.length > puzzle.seats) return false;
  if (puzzle.rule === "eaten") return crew.includes(0);
  if (puzzle.rule === "weight") {
    const hasRower = crew.some((i) => puzzle.who[i]!.kind !== "carton");
    const w = crew.reduce((s, i) => s + puzzle.who[i]!.value, 0);
    return hasRower && w <= puzzle.limit;
  }
  if (puzzle.rule === "wolves") {
    const sh = crew.filter((i) => puzzle.who[i]!.kind === "shepherd").length;
    return !(sh > 0 && crew.length > sh * 2);
  }
  return true;
}

function riverCrewCost(puzzle: RiverPuzzle, crew: number[]): number {
  if (puzzle.rule === "lantern") {
    return crew.reduce((m, i) => Math.max(m, puzzle.who[i]!.value), 0);
  }
  return 1;
}

function solveRiverBest(
  puzzle: RiverPuzzle,
  startAt?: number[],
  startBoat = 0,
): { bestCost: number; firstMove: { crew: number[]; to: number } | null } {
  const n = puzzle.who.length;
  const initAt = startAt ?? new Array<number>(n).fill(0);
  const keyOf = (at: number[], boat: number) => `${boat}:${at.join(",")}`;
  const dist = new Map<string, number>();
  const firstStep = new Map<string, { crew: number[]; to: number }>();

  const crews: number[][] = [];
  for (let bits = 1; bits < 1 << n; bits++) {
    if (popcount(bits) > puzzle.seats) continue;
    const crew: number[] = [];
    for (let i = 0; i < n; i++) if ((bits >> i) & 1) crew.push(i);
    if (riverCrewFits(puzzle, crew)) crews.push(crew);
  }

  const pq: { at: number[]; boat: number; cost: number }[] = [
    { at: initAt, boat: startBoat, cost: 0 },
  ];
  dist.set(keyOf(initAt, startBoat), 0);

  while (pq.length > 0) {
    pq.sort((a, b) => a.cost - b.cost);
    const cur = pq.shift()!;
    const curK = keyOf(cur.at, cur.boat);
    if ((dist.get(curK) ?? 999999) < cur.cost) continue;
    if (cur.at.every((p) => p === 2) && cur.boat === 2) {
      return {
        bestCost: cur.cost,
        firstMove: firstStep.get(curK) ?? null,
      };
    }

    for (const crew of crews) {
      if (!crew.every((i) => cur.at[i] === cur.boat)) continue;
      const cCost = riverCrewCost(puzzle, crew);
      for (const to of puzzle.places) {
        if (to === cur.boat) continue;
        const after = cur.at.map((p, idx) => (crew.includes(idx) ? to : p));
        if (riverTrouble(puzzle, after, to)) continue;
        const nk = keyOf(after, to);
        const nCost = cur.cost + cCost;
        if (nCost < (dist.get(nk) ?? 999999)) {
          dist.set(nk, nCost);
          firstStep.set(
            nk,
            cur.cost === 0 ? { crew, to } : firstStep.get(curK)!,
          );
          pq.push({ at: after, boat: to, cost: nCost });
        }
      }
    }
  }

  return { bestCost: 999999, firstMove: null };
}

function buildMealPuzzle(
  pairs: [string, string][],
  seats: number,
  island = false,
): RiverPuzzle {
  const uniq = Array.from(new Set(pairs.flat()));
  const who: RiverPassenger[] = [
    { kind: "farmer", value: 0 },
    ...shuffleArray(uniq).map((k) => ({ kind: k, value: 0 })),
  ];
  const eats: [number, number][] = pairs.map(([a, b]) => [
    who.findIndex((p) => p.kind === a),
    who.findIndex((p) => p.kind === b),
  ]);
  return {
    rule: "eaten",
    who,
    seats,
    limit: 0,
    places: island ? [0, 1, 2] : [0, 2],
    eats,
  };
}

function dealRiverPuzzles(level: Level): RiverPuzzle[] {
  const threes: [string, string][][] = [
    [
      ["wolf", "sheep"],
      ["sheep", "cabbage"],
    ],
    [
      ["fox", "hen"],
      ["hen", "corn"],
    ],
    [
      ["cat", "mouse"],
      ["mouse", "cheese"],
    ],
    [
      ["fox", "rabbit"],
      ["rabbit", "carrot"],
    ],
  ];
  const fours: [string, string][][] = [
    [
      ["dog", "cat"],
      ["cat", "mouse"],
      ["mouse", "cheese"],
    ],
    [
      ["wolf", "sheep"],
      ["wolf", "goat"],
      ["sheep", "cabbage"],
      ["goat", "cabbage"],
    ],
    [
      ["fox", "hen"],
      ["fox", "rabbit"],
      ["hen", "corn"],
      ["rabbit", "carrot"],
    ],
  ];
  const islands: [string, string][][] = [
    [
      ["goat", "cabbage"],
      ["goat", "carrot"],
      ["goat", "corn"],
    ],
    [
      ["mouse", "cheese"],
      ["mouse", "corn"],
      ["mouse", "carrot"],
    ],
  ];

  if (level === 3) {
    const makeWolves = (
      each: number,
      seats: number,
      island = false,
    ): RiverPuzzle => ({
      rule: "wolves",
      who: [
        ...Array.from({ length: each }, () => ({ kind: "shepherd", value: 0 })),
        ...Array.from({ length: each }, () => ({ kind: "wolf", value: 0 })),
      ],
      seats,
      limit: 0,
      places: island ? [0, 1, 2] : [0, 2],
      eats: [],
    });
    const makeNight = (): RiverPuzzle => {
      const slow = randInt(5, 7);
      const mins = [1, randInt(2, 3), slow, slow + randInt(2, 5)];
      const kinds = ["boy", "girl", "man", "grandpa"];
      const base: RiverPuzzle = {
        rule: "lantern",
        who: kinds.map((k, i) => ({ kind: k, value: mins[i]! })),
        seats: 2,
        limit: 99,
        places: [0, 2],
        eats: [],
      };
      base.limit = solveRiverBest(base).bestCost;
      return base;
    };
    return [
      makeWolves(3, 2),
      makeNight(),
      Math.random() < 0.5 ? makeWolves(4, 3) : makeWolves(3, 2, true),
      makeNight(),
    ];
  }

  if (level === 2) {
    let weightPuz: RiverPuzzle | null = null;
    for (let t = 0; t < 60 && !weightPuz; t++) {
      const boxes = Array.from({ length: randInt(1, 2) }, () => ({
        kind: "carton",
        value: randInt(2, 6) * 10,
      })).sort((a, b) => a.value - b.value);
      const cand: RiverPuzzle = {
        rule: "weight",
        who: [
          { kind: "man", value: randInt(6, 9) * 10 },
          { kind: "boy", value: randInt(3, 5) * 10 },
          { kind: "girl", value: randInt(3, 5) * 10 },
          ...boxes,
        ],
        seats: 3,
        limit: pickOne([90, 100, 110]),
        places: [0, 2],
        eats: [],
      };
      const best = solveRiverBest(cand).bestCost;
      if (best >= 7 && best <= 11) weightPuz = cand;
    }
    return [
      buildMealPuzzle(pickOne(fours), 3),
      weightPuz ?? {
        rule: "weight",
        who: [
          { kind: "man", value: 80 },
          { kind: "boy", value: 40 },
          { kind: "girl", value: 40 },
          { kind: "carton", value: 30 },
        ],
        seats: 3,
        limit: 100,
        places: [0, 2],
        eats: [],
      },
      buildMealPuzzle(pickOne(islands), 2, true),
    ];
  }

  const meals = shuffleArray(threes);
  const fam: RiverPuzzle = {
    rule: "weight",
    who: [
      { kind: "man", value: 80 },
      { kind: "boy", value: 50 },
      { kind: "girl", value: 50 },
    ],
    seats: 2,
    limit: 100,
    places: [0, 2],
    eats: [],
  };
  return [buildMealPuzzle(meals[0]!, 3), fam, buildMealPuzzle(meals[1]!, 2)];
}

function RiverCrossingGame(props: GameEngineProps) {
  const { level, stage, dealNonce } = props;

  const puzzles = useMemo(
    () =>
      DealHistory.dealFresh(
        `RIVER_CROSSING:${level}:${dealNonce}`,
        (d) => d.map((p) => `${p.rule}:${p.who.length}`).join(";"),
        () => dealRiverPuzzles(level),
      ),
    [level, dealNonce],
  );

  return (
    <RiverCrossingBoard
      key={[level, dealNonce, stage].join("-")}
      props={props}
      puzzle={puzzles[stage] ?? puzzles[0]}
      total={puzzles.length}
    />
  );
}

function RiverCrossingBoard({
  props,
  puzzle,
  total,
}: { props: GameEngineProps; puzzle: RiverPuzzle; total: number }) {
  const { solved, hintActive, configureStage, submitAnswer, dismissHint } =
    props;

  const [steps, setSteps] = useState<
    { at: number[]; boat: number; used: number }[]
  >(() => [
    { at: new Array<number>(puzzle.who.length).fill(0), boat: 0, used: 0 },
  ]);
  const [aboard, setAboard] = useState<number[]>(
    puzzle.rule === "eaten" ? [0] : [],
  );
  useEffect(() => {
    const qMap: Record<RiverRule, string> = {
      eaten: "מעבירים את כולם ואף אחד לא נאכל!",
      weight: "מעבירים את כולם והסירה לא שוקעת!",
      wolves: "מעבירים את כולם בלי רוב לזאבים!",
      lantern: `מעבירים את כולם לפני שיגמר הזמן (${puzzle.limit} דק׳)!`,
    };
    const sMap: Record<RiverRule, string> = {
      eaten: "רק האיכר משיט. מי שנשאר לבד עם הטרף שלו, אוכל אותו",
      weight: `הסירה נושאת עד ${puzzle.limit} ק״ג (${puzzle.seats} מקומות), ומישהו צריך להשיט אותה`,
      wolves: "בכל מקום שיש בו רועים, אסור שיהיו יותר זאבים מרועים",
      lantern: "חוצים עד שניים יחד עם הפנס, בקצב של האיטי מביניהם",
    };
    configureStage({
      total,
      question: qMap[puzzle.rule],
      source: sMap[puzzle.rule],
      hasHint: true,
    });
  }, [puzzle, total, configureStage]);

  const cur = steps[steps.length - 1]!;
  const fixedCrew = puzzle.rule === "eaten" ? [0] : [];

  const hintStep = useMemo(() => {
    if (!hintActive || solved) return null;
    return solveRiverBest(puzzle, cur.at, cur.boat).firstMove;
  }, [hintActive, solved, puzzle, cur.at, cur.boat]);

  const togglePassenger = (idx: number) => {
    if (solved || cur.at[idx] !== cur.boat || fixedCrew.includes(idx)) return;
    dismissHint();
    if (aboard.includes(idx)) {
      setAboard(aboard.filter((x) => x !== idx));
    } else {
      const next = [...aboard];
      if (next.length >= puzzle.seats) {
        const dropIdx = next.findIndex((x) => !fixedCrew.includes(x));
        if (dropIdx >= 0) next.splice(dropIdx, 1);
      }
      next.push(idx);
      setAboard(next);
    }
  };

  const sailTo = (to: number) => {
    if (solved || to === cur.boat) return;
    const hasRower = aboard.some((i) => puzzle.who[i]!.kind !== "carton");
    if (!hasRower) return;
    dismissHint();
    const after = cur.at.map((p, idx) => (aboard.includes(idx) ? to : p));
    const used = cur.used + riverCrewCost(puzzle, aboard);
    if (
      riverTrouble(puzzle, after, to) ||
      !riverCrewFits(puzzle, aboard) ||
      (puzzle.rule === "lantern" && used > puzzle.limit)
    ) {
      if (puzzle.rule === "lantern") {
        setSteps([steps[0]!]);
        setAboard(fixedCrew);
      }
      submitAnswer(false);
      return;
    }
    const nextSteps = [...steps, { at: after, boat: to, used }];
    setSteps(nextSteps);
    setAboard(fixedCrew);
    if (after.every((p) => p === 2)) {
      submitAnswer(true, { completionSpeech: "כולם עברו!" });
    }
  };

  const placeNames: Record<number, string> = {
    0: "הגדה הקרובה",
    1: "האי באמצע",
    2: "הגדה הרחוקה (היעד)",
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
        maxWidth: 740,
        margin: "0 auto",
      }}
    >
      {puzzle.rule === "lantern" && (
        <div
          style={{
            textAlign: "center",
            fontWeight: 800,
            background: "#1E293B",
            color: "#FFE36B",
            padding: "6px 14px",
            borderRadius: 12,
          }}
        >
          🏮 זמן שעבר: {cur.used} / {puzzle.limit} דקות
        </div>
      )}

      {[...puzzle.places].reverse().map((pl) => {
        const here = puzzle.who
          .map((p, idx) => ({ p, idx }))
          .filter(
            ({ idx }) =>
              cur.at[idx] === pl && !(cur.boat === pl && aboard.includes(idx)),
          );
        const isBoatHere = cur.boat === pl;
        return (
          <div
            key={pl}
            data-destination={isBoatHere && !solved ? "bank" : undefined}
            style={{
              background:
                pl === 2 ? "#DCFCE7" : pl === 1 ? "#FEF3C7" : "#F3EFE2",
              border: `2px solid ${pl === 2 ? "#2E8B45" : "#C6B89B"}`,
              borderRadius: 18,
              padding: 12,
              display: "flex",
              flexDirection: "column",
              gap: 8,
            }}
          >
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
              }}
            >
              <span style={{ fontWeight: 800 }}>{placeNames[pl]}</span>
              {!isBoatHere && !solved && (
                <button
                  type="button"
                  className="choice-btn"
                  style={{
                    padding: "6px 14px",
                    background: hintStep?.to === pl ? "#FFF4D1" : "var(--teal)",
                    color: hintStep?.to === pl ? "#173836" : "#FFFFFF",
                    borderColor: hintStep?.to === pl ? "#E79D13" : undefined,
                    fontWeight: 800,
                  }}
                  onClick={() => sailTo(pl)}
                >
                  ⛵ הפליגו לכאן
                </button>
              )}
            </div>
            <div
              style={{
                display: "flex",
                flexWrap: "wrap",
                gap: 8,
                minHeight: 58,
              }}
            >
              {here.map(({ p, idx }) => {
                const info = RIVER_INFO[p.kind]!;
                const lit = hintStep?.crew.includes(idx) ?? false;
                return (
                  <button
                    key={idx}
                    type="button"
                    disabled={solved || !isBoatHere}
                    {...(!solved && isBoatHere
                      ? drag((target) => {
                          if (target === "boat") togglePassenger(idx);
                        }, "img")
                      : {})}
                    onClick={() => togglePassenger(idx)}
                    style={{
                      display: "flex",
                      alignItems: "center",
                      gap: 6,
                      padding: "6px 10px",
                      borderRadius: 12,
                      background: "#FFFFFF",
                      border: lit ? "3px solid #E79D13" : "1.5px solid #D5C8AE",
                      cursor: !solved && isBoatHere ? "pointer" : "default",
                      fontWeight: 700,
                    }}
                  >
                    <ArtImage
                      stem={info.pic}
                      style={{ width: 34, height: 34, objectFit: "contain" }}
                    />
                    <span>
                      {info.name}
                      {p.value > 0
                        ? puzzle.rule === "weight"
                          ? ` (${p.value} ק״ג)`
                          : ` (${p.value} דק׳)`
                        : ""}
                    </span>
                  </button>
                );
              })}
            </div>
          </div>
        );
      })}

      {/* Boat Bar */}
      <div
        data-destination={solved ? undefined : "boat"}
        style={{
          background: "#5CC0D0",
          borderRadius: 18,
          padding: 12,
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 10,
        }}
      >
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: 8,
            alignItems: "center",
          }}
        >
          <span style={{ fontWeight: 800, color: "#0F2F4C" }}>
            🚣 בסירה ({aboard.length}/{puzzle.seats} מקומות
            {puzzle.rule === "weight"
              ? ` · ${aboard.reduce((s, i) => s + puzzle.who[i]!.value, 0)}/${puzzle.limit} ק״ג`
              : ""}
            ):
          </span>
          {aboard.map((idx) => {
            const p = puzzle.who[idx]!;
            const info = RIVER_INFO[p.kind]!;
            const locked = fixedCrew.includes(idx);
            return (
              <button
                key={idx}
                type="button"
                disabled={solved || locked}
                {...(!solved && !locked
                  ? drag((target) => {
                      if (target === "bank") togglePassenger(idx);
                    }, "img")
                  : {})}
                onClick={() => togglePassenger(idx)}
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 6,
                  padding: "5px 10px",
                  borderRadius: 10,
                  background: "#FFFDF6",
                  border: "2px solid #8A5A36",
                  fontWeight: 800,
                  cursor: solved || locked ? "default" : "pointer",
                }}
              >
                <ArtImage
                  stem={info.pic}
                  style={{ width: 28, height: 28, objectFit: "contain" }}
                />
                <span>
                  {info.name} {!locked ? "✕" : ""}
                </span>
              </button>
            );
          })}
        </div>

        {!solved && steps.length > 1 && (
          <div style={{ display: "flex", gap: 8 }}>
            <button
              type="button"
              className="choice-btn"
              onClick={() => {
                setSteps(steps.slice(0, -1));
                setAboard(fixedCrew);
              }}
            >
              ביטול צעד
            </button>
            <button
              type="button"
              className="choice-btn"
              onClick={() => {
                setSteps([steps[0]!]);
                setAboard(fixedCrew);
              }}
            >
              מההתחלה
            </button>
          </div>
        )}
      </div>
    </div>
  );
}

/* ============================================================================
 * 3. TOWER_OF_HANOI (3 PEGS + NEIGHBOR VARIANT + OPTIMAL BFS HINT)
 * ========================================================================== */

const HANOI_COLORS = [
  "#E5533D",
  "#F5B833",
  "#55B56A",
  "#3F8FD6",
  "#9566C9",
] as const;

interface HanoiRound {
  start: number[];
  goal: number;
  neighbors: boolean;
}

function hanoiTop(at: number[], peg: number): number | null {
  const idx = at.indexOf(peg);
  return idx >= 0 ? idx : null;
}

function hanoiMayMove(
  at: number[],
  ring: number,
  peg: number,
  neighbors: boolean,
): boolean {
  if (at[ring] === peg) return false;
  if (neighbors && Math.abs(at[ring]! - peg) > 1) return false;
  const top = hanoiTop(at, peg);
  return top === null || top > ring;
}

function hanoiBfsHint(
  at: number[],
  goal: number,
  neighbors: boolean,
): { dist: number; move: { ring: number; to: number } | null } {
  if (at.every((p) => p === goal)) return { dist: 0, move: null };
  const key = (s: number[]) => s.join(",");
  const seen = new Set<string>([key(at)]);
  const q: {
    state: number[];
    dist: number;
    first: { ring: number; to: number } | null;
  }[] = [{ state: at, dist: 0, first: null }];
  while (q.length > 0) {
    const cur = q.shift()!;
    for (let from = 0; from < 3; from++) {
      const ring = hanoiTop(cur.state, from);
      if (ring === null) continue;
      for (let to = 0; to < 3; to++) {
        if (!hanoiMayMove(cur.state, ring, to, neighbors)) continue;
        const next = [...cur.state];
        next[ring] = to;
        const first = cur.first ?? { ring, to };
        if (next.every((p) => p === goal)) {
          return { dist: cur.dist + 1, move: first };
        }
        const k = key(next);
        if (!seen.has(k)) {
          seen.add(k);
          q.push({ state: next, dist: cur.dist + 1, first });
        }
      }
    }
  }
  return { dist: 999, move: null };
}

function dealHanoiRounds(level: Level): HanoiRound[] {
  const scattered = (
    rings: number,
    minD: number,
    maxD: number,
    neighbors = false,
  ): HanoiRound => {
    for (let t = 0; t < 300; t++) {
      const start = Array.from({ length: rings }, () => randInt(0, 2));
      const goal = randInt(0, 2);
      const d = hanoiBfsHint(start, goal, neighbors).dist;
      if (d >= minD && d <= maxD) return { start, goal, neighbors };
    }
    return { start: new Array<number>(rings).fill(0), goal: 2, neighbors };
  };
  const tower = (rings: number): HanoiRound => {
    const pegs = shuffleArray([0, 1, 2]);
    return {
      start: new Array<number>(rings).fill(pegs[0]!),
      goal: pegs[1]!,
      neighbors: false,
    };
  };

  if (level === 0)
    return [scattered(2, 2, 3), scattered(3, 2, 4), scattered(3, 4, 6)];
  if (level === 1) return [scattered(3, 4, 6), tower(3), scattered(4, 6, 8)];
  if (level === 2) return [scattered(4, 8, 12), tower(4), scattered(5, 9, 14)];
  return [scattered(3, 12, 20, true), tower(5), scattered(5, 18, 28)];
}

function TowerOfHanoiGame(props: GameEngineProps) {
  const { level, stage, dealNonce } = props;

  const rounds = useMemo(
    () =>
      DealHistory.dealFresh(
        `TOWER_OF_HANOI:${level}:${dealNonce}`,
        (d) => d.map((r) => `${r.start.join("")}:${r.goal}`).join(";"),
        () => dealHanoiRounds(level),
      ),
    [level, dealNonce],
  );

  return (
    <TowerOfHanoiBoard
      key={[level, dealNonce, stage].join("-")}
      props={props}
      round={rounds[stage] ?? rounds[0]}
      total={rounds.length}
    />
  );
}

function TowerOfHanoiBoard({
  props,
  round,
  total,
}: { props: GameEngineProps; round: HanoiRound; total: number }) {
  const { solved, hintActive, configureStage, submitAnswer, dismissHint } =
    props;

  const [history, setHistory] = useState<number[][]>([round.start]);
  const [selectedPeg, setSelectedPeg] = useState<number | null>(null);

  useEffect(() => {
    configureStage({
      total,
      question: round.neighbors
        ? "בונים מגדל בעמוד הדגל — רק מעמוד לשכן!"
        : "בונים מגדל בעמוד עם הדגל!",
      source: round.neighbors
        ? "מעבירים טבעת רק לעמוד הסמוך, ולא מניחים גדולה על קטנה"
        : "מעבירים טבעת אחת בכל פעם, ולא מניחים גדולה על קטנה",
      hasHint: true,
    });
  }, [round, total, configureStage]);

  const cur = history[history.length - 1]!;
  const ringCount = cur.length;

  const hintMove = useMemo(() => {
    if (!hintActive || solved) return null;
    return hanoiBfsHint(cur, round.goal, round.neighbors).move;
  }, [hintActive, solved, cur, round.goal, round.neighbors]);

  const tapPeg = (peg: number, from = selectedPeg) => {
    if (solved) return;
    dismissHint();
    if (from === null) {
      if (hanoiTop(cur, peg) !== null) setSelectedPeg(peg);
      return;
    }
    if (from === peg) {
      setSelectedPeg(null);
      return;
    }
    const ring = hanoiTop(cur, from);
    setSelectedPeg(null);
    if (ring === null) return;
    if (!hanoiMayMove(cur, ring, peg, round.neighbors)) {
      submitAnswer(false);
      return;
    }
    const next = [...cur];
    next[ring] = peg;
    const nextHist = [...history, next];
    setHistory(nextHist);
    if (next.every((p) => p === round.goal)) {
      submitAnswer(true, { completionSpeech: "איזה מגדל!" });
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
        maxWidth: 720,
        margin: "0 auto",
      }}
    >
      <div
        dir="ltr"
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(3, minmax(0, 1fr))",
          gap: 12,
          background: "linear-gradient(180deg, #FFF3D6, #FFE3B0)",
          border: "2px solid #D9A066",
          borderRadius: 22,
          padding: "20px 12px 14px",
        }}
      >
        {[0, 1, 2].map((peg) => {
          const ringsHere: number[] = [];
          for (let r = ringCount - 1; r >= 0; r--) {
            if (cur[r] === peg) ringsHere.push(r);
          }
          const isSel = selectedPeg === peg;
          const isHintFrom = hintMove !== null && cur[hintMove.ring] === peg;
          const isHintTo = hintMove !== null && hintMove.to === peg;

          return (
            <button
              key={peg}
              type="button"
              disabled={solved}
              data-destination={solved ? undefined : String(peg)}
              {...(!solved && ringsHere.length
                ? drag((to) => {
                    if (Number(to) !== peg) tapPeg(Number(to), peg);
                  }, "[data-top-ring]")
                : {})}
              onClick={() => tapPeg(peg)}
              style={{
                position: "relative",
                height: 220,
                background:
                  isSel || isHintFrom || isHintTo
                    ? "rgba(231,157,19,0.16)"
                    : "transparent",
                border:
                  isSel || isHintFrom || isHintTo
                    ? "2.5px dashed #E79D13"
                    : "2px solid transparent",
                borderRadius: 16,
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "flex-end",
                paddingBottom: 14,
                cursor: solved ? "default" : "pointer",
              }}
            >
              {round.goal === peg && (
                <div
                  style={{
                    position: "absolute",
                    top: 4,
                    fontSize: "1.35rem",
                  }}
                  title="עמוד היעד"
                >
                  🚩
                </div>
              )}
              {/* Wooden Pole */}
              <div
                style={{
                  position: "absolute",
                  top: 34,
                  bottom: 14,
                  width: 12,
                  borderRadius: 6,
                  background: "#B97B45",
                }}
              />
              {/* Stacked Rings */}
              <div
                style={{
                  position: "relative",
                  zIndex: 1,
                  width: "100%",
                  display: "flex",
                  flexDirection: "column-reverse",
                  alignItems: "center",
                  gap: 3,
                }}
              >
                {ringsHere.map((r, idx) => {
                  const isTop = idx === ringsHere.length - 1;
                  const wPct = Math.round(38 + (56 * (r + 1)) / ringCount);
                  return (
                    <div
                      key={r}
                      data-top-ring={isTop ? true : undefined}
                      style={{
                        width: `${wPct}%`,
                        height: 26,
                        borderRadius: 999,
                        background: HANOI_COLORS[r] ?? "#3F8FD6",
                        border: "2px solid rgba(0,0,0,0.22)",
                        transform:
                          isSel && isTop ? "translateY(-12px)" : undefined,
                        transition: "transform 140ms ease",
                      }}
                    />
                  );
                })}
              </div>
              {/* Base */}
              <div
                style={{
                  position: "absolute",
                  bottom: 2,
                  left: 8,
                  right: 8,
                  height: 12,
                  borderRadius: 6,
                  background: "#9A6236",
                }}
              />
            </button>
          );
        })}
      </div>

      {!solved && history.length > 1 && (
        <div style={{ display: "flex", gap: 10, justifyContent: "center" }}>
          <button
            type="button"
            className="choice-btn"
            onClick={() => {
              setHistory(history.slice(0, -1));
              setSelectedPeg(null);
            }}
          >
            ביטול צעד ({history.length - 1})
          </button>
          <button
            type="button"
            className="choice-btn"
            onClick={() => {
              setHistory([history[0]!]);
              setSelectedPeg(null);
            }}
          >
            מההתחלה
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 4. MAGIC_SQUARES (3x3 & 4x4 WITH LINE MEDALS, TRAY & TYPED MODES)
 * ========================================================================== */

interface MagicSquareRound {
  size: number;
  solution: number[];
  blanks: number[];
  tray: number[];
  told: boolean;
  magic: number;
}

function squareLines(size: number): number[][] {
  const idx = Array.from({ length: size }, (_, i) => i);
  const rows = idx.map((r) => idx.map((c) => r * size + c));
  const cols = idx.map((c) => idx.map((r) => r * size + c));
  const d1 = idx.map((i) => i * size + i);
  const d2 = idx.map((i) => i * size + (size - 1 - i));
  return [...rows, ...cols, d1, d2];
}

function squareFindable(
  size: number,
  blanks: number[],
  told: boolean,
): boolean {
  const lines = squareLines(size);
  const left = new Set(blanks);
  if (!told && !lines.some((ln) => ln.every((c) => !left.has(c)))) return false;
  while (left.size > 0) {
    let found: number | null = null;
    for (const ln of lines) {
      const miss = ln.filter((c) => left.has(c));
      if (miss.length === 1) {
        found = miss[0]!;
        break;
      }
    }
    if (found === null) return false;
    left.delete(found);
  }
  return true;
}

function transformSquare(
  base: readonly number[],
  size: number,
  times: number,
  plus: number,
): number[] {
  let cells = [...base];
  const rots = randInt(0, 3);
  for (let r = 0; r < rots; r++) {
    const old = cells;
    cells = old.map(
      (_, idx) =>
        old[(size - 1 - (idx % size)) * size + Math.floor(idx / size)]!,
    );
  }
  if (Math.random() < 0.5) {
    const old = cells;
    cells = old.map(
      (_, idx) =>
        old[Math.floor(idx / size) * size + (size - 1 - (idx % size))]!,
    );
  }
  return cells.map((v) => v * times + plus);
}

function makeMagicSquare(
  solution: number[],
  missing: number,
  opts: { told?: boolean; extra?: number; useTray?: boolean } = {},
): MagicSquareRound {
  const { told = false, extra = 0, useTray = true } = opts;
  const size = solution.length === 9 ? 3 : 4;
  const indices = solution.map((_, i) => i);
  let blanks: number[] = [];
  for (let t = 0; t < 200; t++) {
    const cand = shuffleArray(indices)
      .slice(0, missing)
      .sort((a, b) => a - b);
    if (squareFindable(size, cand, told)) {
      blanks = cand;
      break;
    }
  }
  if (blanks.length === 0) blanks = indices.slice(0, missing);
  const low = Math.min(...solution);
  const high = Math.max(...solution);
  const pool: number[] = [];
  for (let v = low - 2; v <= high + 2; v++) {
    if (!solution.includes(v) && (v > 0 || low < 0)) pool.push(v);
  }
  const extras = shuffleArray(pool).slice(0, extra);
  const tray = useTray
    ? shuffleArray([...blanks.map((c) => solution[c]!), ...extras])
    : [];
  const magic = solution.slice(0, size).reduce((a, b) => a + b, 0);
  return { size, solution, blanks, tray, told, magic };
}

function dealMagicSquares(level: Level): MagicSquareRound[] {
  const base3 = [2, 7, 6, 9, 5, 1, 4, 3, 8];
  const base4s = [
    [16, 3, 2, 13, 5, 10, 11, 8, 9, 6, 7, 12, 4, 15, 14, 1],
    [7, 12, 1, 14, 2, 13, 8, 11, 16, 3, 10, 5, 9, 6, 15, 4],
  ];
  if (level === 2) {
    return [
      makeMagicSquare(transformSquare(base3, 3, 1, randInt(1, 9)), 4),
      makeMagicSquare(transformSquare(base3, 3, 2, randInt(-1, 3)), 5),
      makeMagicSquare(
        transformSquare(base3, 3, randInt(1, 3), randInt(0, 5)),
        5,
        { extra: 2 },
      ),
    ];
  }
  if (level === 3) {
    const signed = transformSquare(base3, 3, randInt(1, 2), 0);
    const mid = signed[4]!;
    return [
      makeMagicSquare(transformSquare(pickOne(base4s), 4, 1, randInt(0, 5)), 5),
      makeMagicSquare(
        signed.map((v) => v - mid),
        5,
        { extra: 1 },
      ),
      makeMagicSquare(
        transformSquare(base3, 3, randInt(1, 3), randInt(0, 9)),
        5,
        { useTray: false },
      ),
      makeMagicSquare(
        transformSquare(pickOne(base4s), 4, 1, randInt(0, 5)),
        8,
        { told: true },
      ),
    ];
  }
  return [
    makeMagicSquare(transformSquare(base3, 3, 1, 0), 2, {
      told: true,
      extra: 1,
    }),
    makeMagicSquare(transformSquare(base3, 3, 1, randInt(0, 2)), 3, {
      told: true,
    }),
    makeMagicSquare(transformSquare(base3, 3, 1, randInt(1, 5)), 3, {
      told: true,
      extra: 1,
    }),
  ];
}

function MagicSquaresGame(props: GameEngineProps) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const rounds = useMemo(
    () =>
      DealHistory.dealFresh(
        `MAGIC_SQUARES:${level}:${dealNonce}`,
        (d) => d.map((r) => `${r.magic}:${r.blanks.join(",")}`).join(";"),
        () => dealMagicSquares(level),
      ),
    [level, dealNonce],
  );

  const round = rounds[stage] ?? rounds[0];
  // For tray mode: cell -> trayIndex; for typed mode: cell -> typedNumber
  const [put, setPut] = useState<Record<number, number>>({});
  const [chosenCell, setChosenCell] = useState<number | null>(null);
  const [pickedStone, setPickedStone] = useState<number | null>(null);

  useEffect(() => {
    if (!round) return;
    setPut({});
    setPickedStone(null);
    setChosenCell(round.blanks[0] ?? null);
  }, [round]);

  useEffect(() => {
    if (!round) return;
    configureStage({
      total: rounds.length,
      question: round.told
        ? `כל שורה, טור ואלכסון שווים ל־${round.magic}!`
        : "כל שורה, טור ואלכסון שווים!",
      source: round.told
        ? `סכום הקסם הוא ${round.magic}, בכל שורה, בכל טור ובשני האלכסונים`
        : "מצאו את סכום הקסם משורה או מטור מלאים והשלימו את המשבצות החסרות",
      hasHint: true,
    });
  }, [round, rounds.length, configureStage]);

  if (!round) return null;
  const isTyped = round.tray.length === 0;
  const lines = squareLines(round.size);

  const valAt = (cell: number, map = put): number | null => {
    if (solved) return round.solution[cell]!;
    if (!round.blanks.includes(cell)) return round.solution[cell]!;
    const v = map[cell];
    if (v === undefined) return null;
    return isTyped ? v : (round.tray[v] ?? null);
  };

  const checkSolved = (nextPut: Record<number, number>) => {
    if (Object.keys(nextPut).length < round.blanks.length) return;
    const allRight = lines.every((ln) => {
      const vals = ln.map((c) => valAt(c, nextPut));
      return (
        vals.every((x) => x !== null) &&
        vals.reduce((a, b) => (a ?? 0) + (b ?? 0), 0) === round.magic
      );
    });
    if (allRight) {
      submitAnswer(true, { completionSpeech: "ריבוע קסם!" });
    } else if (!isTyped) {
      submitAnswer(false);
    }
  };

  const placeStone = (stone: number, cell: number) => {
    if (solved || isTyped || !round.blanks.includes(cell)) return;
    dismissHint();
    const next = { ...put, [cell]: stone };
    setPut(next);
    setPickedStone(null);
    setChosenCell(round.blanks.find((c) => next[c] === undefined) ?? null);
    checkSolved(next);
  };

  const hintCell = useMemo(() => {
    if (!hintActive || solved) return null;
    const wrong = round.blanks.find((c) => {
      const v = valAt(c);
      return v !== null && v !== round.solution[c];
    });
    if (wrong !== undefined) return wrong;
    for (const ln of lines) {
      const miss = ln.filter((c) => valAt(c) === null);
      if (miss.length === 1) return miss[0]!;
    }
    return round.blanks.find((c) => valAt(c) === null) ?? null;
  }, [hintActive, solved, round, put]);

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 14,
        width: "100%",
      }}
    >
      {/* Magic Square Grid + Row Sum Medals */}
      <div
        dir="ltr"
        style={{
          background: "#133A59",
          padding: 16,
          borderRadius: 22,
          display: "grid",
          gridTemplateColumns: `repeat(${round.size + 1}, minmax(56px, 72px))`,
          gap: 8,
        }}
      >
        {Array.from({ length: round.size }, (_, r) => {
          const rowCells = Array.from(
            { length: round.size },
            (_, c) => r * round.size + c,
          );
          const rowSum = rowCells.reduce((s, c) => s + (valAt(c) ?? 0), 0);
          const rowFull = rowCells.every((c) => valAt(c) !== null);
          const rowRight = rowFull && rowSum === round.magic;

          return [
            ...rowCells.map((cell) => {
              const isBlank = round.blanks.includes(cell);
              const v = valAt(cell);
              const active =
                !solved &&
                isBlank &&
                (chosenCell === cell || hintCell === cell);
              return (
                <button
                  key={cell}
                  type="button"
                  disabled={solved || !isBlank}
                  data-destination={
                    !solved && !isTyped && isBlank && v === null
                      ? String(cell)
                      : undefined
                  }
                  onClick={() => {
                    dismissHint();
                    if (isTyped) {
                      setChosenCell(cell);
                    } else if (pickedStone !== null) {
                      placeStone(pickedStone, cell);
                    } else if (put[cell] !== undefined) {
                      const copy = { ...put };
                      delete copy[cell];
                      setPut(copy);
                    } else {
                      setChosenCell(cell);
                    }
                  }}
                  style={{
                    height: 64,
                    borderRadius: 14,
                    background:
                      v !== null
                        ? isBlank
                          ? "#C1EEE6"
                          : "#F7EFE0"
                        : "rgba(6,26,43,0.45)",
                    border: active
                      ? "3.5px solid #FFC23C"
                      : v === null
                        ? "2px dashed rgba(191,227,245,0.65)"
                        : "2px solid #968E7E",
                    color: "#173836",
                    fontWeight: 800,
                    fontSize: "1.3rem",
                    cursor: !solved && isBlank ? "pointer" : "default",
                  }}
                >
                  {v !== null ? (v < 0 ? `−${-v}` : String(v)) : ""}
                </button>
              );
            }),
            <div
              key={`rsum-${r}`}
              style={{
                height: 64,
                borderRadius: "50%",
                background: rowRight
                  ? "#F2B632"
                  : rowFull
                    ? "#E77B66"
                    : "#3E7196",
                color: rowRight ? "#173836" : "#FFFFFF",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontWeight: 800,
              }}
              title="סכום השורה"
            >
              {rowSum}
            </div>,
          ];
        })}

        {/* Column Sum Medals + Diagonal Medal */}
        {Array.from({ length: round.size }, (_, c) => {
          const colCells = Array.from(
            { length: round.size },
            (_, r) => r * round.size + c,
          );
          const colSum = colCells.reduce(
            (s, cell) => s + (valAt(cell) ?? 0),
            0,
          );
          const colFull = colCells.every((cell) => valAt(cell) !== null);
          const colRight = colFull && colSum === round.magic;
          return (
            <div
              key={`csum-${c}`}
              style={{
                height: 52,
                borderRadius: "50%",
                background: colRight
                  ? "#F2B632"
                  : colFull
                    ? "#E77B66"
                    : "#3E7196",
                color: colRight ? "#173836" : "#FFFFFF",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontWeight: 800,
              }}
              title="סכום הטור"
            >
              {colSum}
            </div>
          );
        })}
        {(() => {
          const diag = Array.from(
            { length: round.size },
            (_, i) => i * round.size + i,
          );
          const dSum = diag.reduce((s, c) => s + (valAt(c) ?? 0), 0);
          const dFull = diag.every((c) => valAt(c) !== null);
          const dRight = dFull && dSum === round.magic;
          return (
            <div
              style={{
                height: 52,
                borderRadius: "50%",
                background: dRight ? "#F2B632" : dFull ? "#E77B66" : "#3E7196",
                color: dRight ? "#173836" : "#FFFFFF",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontWeight: 800,
                fontSize: "0.9rem",
              }}
              title="סכום אלכסון"
            >
              ↘ {dSum}
            </div>
          );
        })()}
      </div>

      {/* Tray or Number Pad */}
      {!solved &&
        (!isTyped ? (
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 10,
              justifyContent: "center",
            }}
          >
            <KeepPlaces>
              {round.tray.map((num, idx) => {
                const used = Object.values(put).includes(idx);
                if (used) return null;
                const active = pickedStone === idx;
                return (
                  <button
                    key={idx}
                    type="button"
                    dir="ltr"
                    {...drag((cell) => placeStone(idx, Number(cell)))}
                    onClick={() => {
                      if (
                        chosenCell !== null &&
                        put[chosenCell] === undefined
                      ) {
                        placeStone(idx, chosenCell);
                      } else {
                        dismissHint();
                        setPickedStone(active ? null : idx);
                      }
                    }}
                    style={{
                      minWidth: 56,
                      height: 52,
                      borderRadius: 14,
                      background: active ? "#FFF4D1" : "#FFFFFF",
                      border: active
                        ? "3px solid #E79D13"
                        : "2px solid #C8D6D3",
                      fontWeight: 800,
                      fontSize: "1.2rem",
                      cursor: "pointer",
                    }}
                  >
                    {num < 0 ? `−${-num}` : num}
                  </button>
                );
              })}
            </KeepPlaces>
          </div>
        ) : (
          <div
            dir="ltr"
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 8,
              justifyContent: "center",
              maxWidth: 420,
            }}
          >
            {[1, 2, 3, 4, 5, 6, 7, 8, 9, 0].map((d) => (
              <button
                key={d}
                type="button"
                className="choice-btn"
                style={{ minWidth: 52 }}
                onClick={() => {
                  if (chosenCell === null) return;
                  dismissHint();
                  const now = put[chosenCell] ?? 0;
                  const nextVal = now * 10 + d > 99 ? d : now * 10 + d;
                  const next = { ...put };
                  if (nextVal === 0) delete next[chosenCell];
                  else next[chosenCell] = nextVal;
                  setPut(next);
                  checkSolved(next);
                }}
              >
                {d}
              </button>
            ))}
            <button
              type="button"
              className="choice-btn"
              onClick={() => {
                if (chosenCell === null) return;
                const copy = { ...put };
                delete copy[chosenCell];
                setPut(copy);
              }}
            >
              ⌫ מוחקים
            </button>
          </div>
        ))}
    </div>
  );
}

/* ============================================================================
 * 5. MATCHSTICKS (EQUATIONS, SQUARE/TRIANGLE NETS & FISH)
 * ========================================================================== */

// The layouts, generators and move budget live in sticks.ts and MatchsticksGame.tsx.

/* ============================================================================
 * 6. SYMMETRY (MIRROR HALF, MOSAIC PAINTING & SYMMETRY AXIS FOLDING)
 * ========================================================================== */

// See SymmetryGame.tsx and symmetry.ts.

/* ============================================================================
 * 7 & 8. MAZE & GYRO_MAZE (DFS MAZE, BFS SHORTEST PATH & TILT/PHYSICS BALL)
 * ========================================================================== */

interface MazeCell {
  col: number;
  row: number;
}

interface MazeData {
  cols: number;
  rows: number;
  passages: number[]; // bits: 1=N, 2=E, 4=S, 8=W
  start: MazeCell;
  goal: MazeCell;
}

const MAZE_DIRS = [
  { bit: 1, opp: 4, dc: 0, dr: -1 }, // N
  { bit: 2, opp: 8, dc: 1, dr: 0 }, // E
  { bit: 4, opp: 1, dc: 0, dr: 1 }, // S
  { bit: 8, opp: 2, dc: -1, dr: 0 }, // W
] as const;

function generateMaze(cols: number, rows: number): MazeData {
  const passages = new Array<number>(cols * rows).fill(0);
  const visited = new Array<boolean>(cols * rows).fill(false);
  const corners: [MazeCell, MazeCell][] = [
    [
      { col: 0, row: 0 },
      { col: cols - 1, row: rows - 1 },
    ],
    [
      { col: cols - 1, row: 0 },
      { col: 0, row: rows - 1 },
    ],
    [
      { col: 0, row: rows - 1 },
      { col: cols - 1, row: 0 },
    ],
    [
      { col: cols - 1, row: rows - 1 },
      { col: 0, row: 0 },
    ],
  ];
  const [start, goal] = pickOne(corners);
  const stack: MazeCell[] = [start];
  visited[start.row * cols + start.col] = true;

  while (stack.length > 0) {
    const cur = stack[stack.length - 1]!;
    const neighbors = MAZE_DIRS.filter((d) => {
      const nc = cur.col + d.dc;
      const nr = cur.row + d.dr;
      return (
        nc >= 0 && nc < cols && nr >= 0 && nr < rows && !visited[nr * cols + nc]
      );
    });
    if (neighbors.length === 0) {
      stack.pop();
    } else {
      const d = pickOne(neighbors);
      const next = { col: cur.col + d.dc, row: cur.row + d.dr };
      passages[cur.row * cols + cur.col]! |= d.bit;
      passages[next.row * cols + next.col]! |= d.opp;
      visited[next.row * cols + next.col] = true;
      stack.push(next);
    }
  }
  return { cols, rows, passages, start, goal };
}

function mazeShortestPath(maze: MazeData, from: MazeCell): MazeCell[] {
  const key = (c: MazeCell) => `${c.col},${c.row}`;
  const seen = new Set<string>([key(from)]);
  const parent = new Map<string, MazeCell>();
  const q: MazeCell[] = [from];
  while (q.length > 0) {
    const cur = q.shift()!;
    if (cur.col === maze.goal.col && cur.row === maze.goal.row) break;
    const mask = maze.passages[cur.row * maze.cols + cur.col] ?? 0;
    for (const d of MAZE_DIRS) {
      if ((mask & d.bit) === 0) continue;
      const nxt = { col: cur.col + d.dc, row: cur.row + d.dr };
      const k = key(nxt);
      if (!seen.has(k)) {
        seen.add(k);
        parent.set(k, cur);
        q.push(nxt);
      }
    }
  }
  const path: MazeCell[] = [];
  let node: MazeCell | undefined = maze.goal;
  while (node) {
    path.push(node);
    if (node.col === from.col && node.row === from.row) break;
    node = parent.get(key(node));
  }
  return path.reverse();
}

function MazeBoardGame({
  props,
  gyro,
}: {
  props: GameEngineProps;
  gyro: boolean;
}) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const size = gyro
    ? ([4, 5, 7, 9] as const)[level]
    : ([4, 6, 8, 11] as const)[level];

  const grids = useMemo(
    () =>
      DealHistory.dealFresh(
        `${gyro ? "GYRO_" : ""}MAZE:${level}:${dealNonce}`,
        (d) => `${d[0]?.start.col},${d[0]?.start.row}:${d[0]?.passages[0]}`,
        () => [
          generateMaze(size, size),
          generateMaze(size, size),
          generateMaze(size, size),
        ],
      ),
    [gyro, level, size, dealNonce],
  );

  const grid = grids[stage] ?? grids[0]!;
  const [pos, setPos] = useState<MazeCell>(grid.start);
  const [trail, setTrail] = useState<MazeCell[]>([grid.start]);
  const [tilt, setTilt] = useState<{ ax: number; ay: number }>({
    ax: 0,
    ay: 0,
  });
  const ballRef = useRef({
    bx: grid.start.col + 0.5,
    by: grid.start.row + 0.5,
    vx: 0,
    vy: 0,
  });
  const [ballPos, setBallPos] = useState({
    bx: grid.start.col + 0.5,
    by: grid.start.row + 0.5,
  });

  useEffect(() => {
    setPos(grid.start);
    setTrail([grid.start]);
    ballRef.current = {
      bx: grid.start.col + 0.5,
      by: grid.start.row + 0.5,
      vx: 0,
      vy: 0,
    };
    setBallPos({ bx: grid.start.col + 0.5, by: grid.start.row + 0.5 });
    setTilt({ ax: 0, ay: 0 });
  }, [grid]);

  useEffect(() => {
    configureStage({
      total: grids.length,
      question: gyro
        ? "הטו או נווטו את הכדור אל נקודת הסיום!"
        : "מצאו את הדרך במבוך אל נקודת הסיום!",
      source: gyro
        ? "הטו את המכשיר, השתמשו במקשי החיצים או במשטח ההטיה"
        : "הקישו על המשבצות או נווטו בעזרת החיצים",
      hasHint: true,
    });
  }, [grids.length, gyro, configureStage]);

  const stepClassic = useCallback(
    (dc: number, dr: number) => {
      if (solved) return;
      const d = MAZE_DIRS.find((x) => x.dc === dc && x.dr === dr);
      if (!d) return;
      const mask = grid.passages[pos.row * grid.cols + pos.col] ?? 0;
      if ((mask & d.bit) === 0) return;
      dismissHint();
      const next = { col: pos.col + dc, row: pos.row + dr };
      setPos(next);
      setTrail((prev) => [...prev, next]);
      if (next.col === grid.goal.col && next.row === grid.goal.row) {
        submitAnswer(true, { completionSpeech: "הגעתם לסיום!" });
      }
    },
    [solved, grid, pos, dismissHint, submitAnswer],
  );

  // Keyboard navigation
  useEffect(() => {
    if (solved) return;
    const onKeyDown = (e: KeyboardEvent) => {
      if (
        e.key === "ArrowUp" ||
        e.key === "ArrowDown" ||
        e.key === "ArrowLeft" ||
        e.key === "ArrowRight"
      ) {
        e.preventDefault();
        const dc = e.key === "ArrowRight" ? 1 : e.key === "ArrowLeft" ? -1 : 0;
        const dr = e.key === "ArrowDown" ? 1 : e.key === "ArrowUp" ? -1 : 0;
        if (gyro) {
          setTilt({ ax: dc * 9, ay: dr * 9 });
        } else {
          stepClassic(dc, dr);
        }
      }
    };
    const onKeyUp = (e: KeyboardEvent) => {
      if (gyro && e.key.startsWith("Arrow")) {
        setTilt({ ax: 0, ay: 0 });
      }
    };
    window.addEventListener("keydown", onKeyDown);
    window.addEventListener("keyup", onKeyUp);
    return () => {
      window.removeEventListener("keydown", onKeyDown);
      window.removeEventListener("keyup", onKeyUp);
    };
  }, [solved, gyro, stepClassic]);

  // DeviceOrientation for GYRO_MAZE on mobile/tablet
  useEffect(() => {
    if (!gyro || solved) return;
    const onOrient = (e: DeviceOrientationEvent) => {
      if (e.gamma === null || e.beta === null) return;
      const ax = Math.max(-12, Math.min(12, e.gamma * 0.35));
      const ay = Math.max(-12, Math.min(12, e.beta * 0.35));
      setTilt({ ax, ay });
    };
    window.addEventListener("deviceorientation", onOrient);
    return () => window.removeEventListener("deviceorientation", onOrient);
  }, [gyro, solved]);

  // Physics loop for GYRO_MAZE
  useEffect(() => {
    if (!gyro || solved) return;
    let raf = 0;
    const tick = () => {
      const b = ballRef.current;
      if (
        Math.abs(tilt.ax) > 0.05 ||
        Math.abs(tilt.ay) > 0.05 ||
        Math.hypot(b.vx, b.vy) > 0.01
      ) {
        const dt = 0.032;
        const radius = 0.28;
        let nvx = Math.max(-4.2, Math.min(4.2, (b.vx + tilt.ax * dt) * 0.92));
        let nvy = Math.max(-4.2, Math.min(4.2, (b.vy + tilt.ay * dt) * 0.92));
        let nx = b.bx + nvx * dt;
        let ny = b.by + nvy * dt;

        const col = Math.max(0, Math.min(grid.cols - 1, Math.floor(b.bx)));
        const row = Math.max(0, Math.min(grid.rows - 1, Math.floor(b.by)));
        const mask = grid.passages[row * grid.cols + col] ?? 0;

        if ((mask & 8) === 0 && nx < col + radius) {
          nx = col + radius;
          nvx = Math.max(0, nvx);
        }
        if ((mask & 2) === 0 && nx > col + 1 - radius) {
          nx = col + 1 - radius;
          nvx = Math.min(0, nvx);
        }
        if ((mask & 1) === 0 && ny < row + radius) {
          ny = row + radius;
          nvy = Math.max(0, nvy);
        }
        if ((mask & 4) === 0 && ny > row + 1 - radius) {
          ny = row + 1 - radius;
          nvy = Math.min(0, nvy);
        }

        nx = Math.max(radius, Math.min(grid.cols - radius, nx));
        ny = Math.max(radius, Math.min(grid.rows - radius, ny));
        ballRef.current = { bx: nx, by: ny, vx: nvx, vy: nvy };
        setBallPos({ bx: nx, by: ny });

        const gx = grid.goal.col + 0.5;
        const gy = grid.goal.row + 0.5;
        if (Math.hypot(nx - gx, ny - gy) < 0.36) {
          submitAnswer(true, { completionSpeech: "הכדור הגיע לסיום!" });
          return;
        }
      }
      raf = requestAnimationFrame(tick);
    };
    raf = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(raf);
  }, [gyro, solved, tilt, grid, submitAnswer]);

  const curCell = gyro
    ? {
        col: Math.max(0, Math.min(grid.cols - 1, Math.floor(ballPos.bx))),
        row: Math.max(0, Math.min(grid.rows - 1, Math.floor(ballPos.by))),
      }
    : pos;

  const hintPath = useMemo(() => {
    if (!hintActive || solved) return [];
    return mazeShortestPath(grid, curCell).slice(0, 7);
  }, [hintActive, solved, grid, curCell.col, curCell.row]);

  const tapMazeSvg = (e: React.PointerEvent<SVGSVGElement>) => {
    if (solved || gyro) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const targetCol = Math.max(
      0,
      Math.min(
        grid.cols - 1,
        Math.floor(((e.clientX - rect.left) / rect.width) * grid.cols),
      ),
    );
    const targetRow = Math.max(
      0,
      Math.min(
        grid.rows - 1,
        Math.floor(((e.clientY - rect.top) / rect.height) * grid.rows),
      ),
    );
    if (targetCol === pos.col && targetRow === pos.row) return;
    // Allow straight-line corridor glide or adjacent step
    if (targetCol === pos.col || targetRow === pos.row) {
      const dc = Math.sign(targetCol - pos.col);
      const dr = Math.sign(targetRow - pos.row);
      const d = MAZE_DIRS.find((x) => x.dc === dc && x.dr === dr)!;
      let cur = pos;
      const steps: MazeCell[] = [];
      while (cur.col !== targetCol || cur.row !== targetRow) {
        const m = grid.passages[cur.row * grid.cols + cur.col] ?? 0;
        if ((m & d.bit) === 0) break;
        cur = { col: cur.col + dc, row: cur.row + dr };
        steps.push(cur);
      }
      if (steps.length > 0) {
        dismissHint();
        const last = steps[steps.length - 1]!;
        setPos(last);
        setTrail((prev) => [...prev, ...steps]);
        if (last.col === grid.goal.col && last.row === grid.goal.row) {
          submitAnswer(true, { completionSpeech: "הגעתם לסיום!" });
        }
      }
    }
  };

  return (
    <div
      style={{
        display: "flex",
        flexWrap: "wrap",
        gap: 16,
        alignItems: "center",
        justifyContent: "center",
        width: "100%",
      }}
    >
      <div
        dir="ltr"
        style={{
          background: "#FFFFFF",
          border: "2px solid #B5D3CF",
          borderRadius: 20,
          padding: 12,
        }}
      >
        <svg
          viewBox={`0 0 ${grid.cols} ${grid.rows}`}
          style={{
            width: "min(76vw, 330px)",
            height: "min(76vw, 330px)",
            touchAction: "none",
            cursor: !solved && !gyro ? "pointer" : "default",
          }}
          onPointerDown={tapMazeSvg}
        >
          {/* Goal Flag Cell */}
          <rect
            x={grid.goal.col + 0.12}
            y={grid.goal.row + 0.12}
            width={0.76}
            height={0.76}
            rx={0.18}
            fill="#CCF1DF"
            stroke="#1F9D55"
            strokeWidth={0.06}
          />

          {/* Trail (Classic Maze) */}
          {!gyro && trail.length > 1 && (
            <polyline
              fill="none"
              stroke="rgba(29,107,99,0.28)"
              strokeWidth={0.22}
              strokeLinecap="round"
              strokeLinejoin="round"
              points={trail
                .map((c) => `${c.col + 0.5},${c.row + 0.5}`)
                .join(" ")}
            />
          )}

          {/* Hint Path */}
          {hintPath.length > 1 && (
            <polyline
              fill="none"
              stroke="#E79D13"
              strokeWidth={0.16}
              strokeDasharray="0.18 0.14"
              strokeLinecap="round"
              points={hintPath
                .map((c) => `${c.col + 0.5},${c.row + 0.5}`)
                .join(" ")}
            />
          )}

          {/* Maze Walls */}
          {Array.from({ length: grid.rows }, (_, r) =>
            Array.from({ length: grid.cols }, (_, c) => {
              const m = grid.passages[r * grid.cols + c] ?? 0;
              return (
                <g
                  key={`${c}-${r}`}
                  stroke="#173836"
                  strokeWidth={0.09}
                  strokeLinecap="round"
                >
                  {(m & 1) === 0 && <line x1={c} y1={r} x2={c + 1} y2={r} />}
                  {(m & 2) === 0 && (
                    <line x1={c + 1} y1={r} x2={c + 1} y2={r + 1} />
                  )}
                  {(m & 4) === 0 && (
                    <line x1={c} y1={r + 1} x2={c + 1} y2={r + 1} />
                  )}
                  {(m & 8) === 0 && <line x1={c} y1={r} x2={c} y2={r + 1} />}
                </g>
              );
            }),
          )}

          {/* Player Disc / Rolling Marble */}
          <circle
            cx={gyro ? ballPos.bx : pos.col + 0.5}
            cy={gyro ? ballPos.by : pos.row + 0.5}
            r={0.3}
            fill={solved ? "#1F9D55" : gyro ? "#D95338" : "#1D6B63"}
          />
        </svg>
      </div>

      {/* Directional / Tilt Pad */}
      {!solved && (
        <div
          dir="ltr"
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(3, 54px)",
            gridTemplateRows: "repeat(3, 50px)",
            gap: 6,
          }}
        >
          <span />
          <button
            type="button"
            className="choice-btn"
            onPointerDown={() =>
              gyro ? setTilt({ ax: 0, ay: -9 }) : stepClassic(0, -1)
            }
            onPointerUp={() => gyro && setTilt({ ax: 0, ay: 0 })}
          >
            ▲
          </button>
          <span />
          <button
            type="button"
            className="choice-btn"
            onPointerDown={() =>
              gyro ? setTilt({ ax: -9, ay: 0 }) : stepClassic(-1, 0)
            }
            onPointerUp={() => gyro && setTilt({ ax: 0, ay: 0 })}
          >
            ◀
          </button>
          <button
            type="button"
            className="choice-btn"
            onClick={() => setTilt({ ax: 0, ay: 0 })}
          >
            ●
          </button>
          <button
            type="button"
            className="choice-btn"
            onPointerDown={() =>
              gyro ? setTilt({ ax: 9, ay: 0 }) : stepClassic(1, 0)
            }
            onPointerUp={() => gyro && setTilt({ ax: 0, ay: 0 })}
          >
            ▶
          </button>
          <span />
          <button
            type="button"
            className="choice-btn"
            onPointerDown={() =>
              gyro ? setTilt({ ax: 0, ay: 9 }) : stepClassic(0, 1)
            }
            onPointerUp={() => gyro && setTilt({ ax: 0, ay: 0 })}
          >
            ▼
          </button>
          <span />
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 9 & 10. CHESS & CHECKERS (FULL LEGAL BOARD ENGINE + ALPHA-BETA AI)
 * ========================================================================== */

interface BMove {
  from: number;
  to: number;
  taken: number;
  becomes: number;
}

interface BPos {
  side: number;
  cells: number[];
  player: boolean;
  mustTake: boolean;
  moves(): BMove[];
  verdict(): number | null;
  after(m: BMove): BPos;
  worth(): number;
  checkSquare?(): number | null;
}

const CHESS_MATES_1 = [
  "8/8/8/1p6/4Q3/8/k1K5/8",
  "8/8/8/1R6/1p6/4K2k/8/6R1",
  "8/5p2/8/8/1Q6/1K4B1/p7/3k4",
  "8/5p1K/2p5/8/8/8/2Q5/3N1k2",
  "5k2/5p2/8/4KN2/R7/8/5p2/8",
  "5K2/7R/8/1p6/8/5Q2/1r6/6k1",
  "5k2/R4p2/5P2/8/K7/4p3/8/8",
  "8/5K1k/3Q2p1/8/8/8/8/8",
  "7k/K4R2/8/5p2/8/2R5/8/8",
  "Q7/8/7p/8/6B1/2K1k3/3p4/8",
  "8/8/8/k1Kp4/2p5/8/2Q2N2/8",
  "8/1p6/8/7K/2R5/7k/6p1/4B3",
  "5k2/8/1p2K3/8/8/7Q/R2r4/8",
] as const;

const CHESS_MATES_2 = [
  "8/8/8/k7/3KQ3/8/8/8",
  "8/8/6k1/1K6/8/8/5R2/4R3",
  "8/7K/3B4/7k/2Q5/8/p7/8",
  "8/7K/4Q3/7k/8/2p5/8/5N2",
  "r7/3K4/5k2/1R1Q3p/8/8/8/8",
  "5k2/8/8/R2p4/2R5/8/K5Pp/8",
  "k7/8/7Q/K7/8/8/8/8",
  "3RR3/8/1K6/8/2k5/8/8/8",
  "8/8/4Q3/k2K4/2B5/8/p7/8",
  "4Q3/8/k7/8/1K6/2N3p1/8/8",
  "8/2K3p1/8/5rk1/8/5R2/2Q5/8",
] as const;

const CHESS_WAYS: readonly [number, number][] = [
  [0, 1],
  [1, 0],
  [0, -1],
  [-1, 0],
  [1, 1],
  [1, -1],
  [-1, 1],
  [-1, -1],
];
const CHESS_JUMPS: readonly [number, number][] = [
  [1, 2],
  [2, 1],
  [-1, 2],
  [-2, 1],
  [1, -2],
  [2, -1],
  [-1, -2],
  [-2, -1],
];
const CHESS_PRICE = [0, 100, 320, 330, 500, 900, 0] as const;
const CHESS_STEM = [
  "",
  "pawn",
  "knight",
  "bishop",
  "rook",
  "queen",
  "king",
] as const;

class ChessPos implements BPos {
  side = 8;
  mustTake = false;
  private cachedMoves: BMove[] | null = null;

  constructor(
    public cells: number[],
    public player = true,
    public rights = 0,
    public passing = -1,
    public quiet = 0,
    public race = false,
  ) {}

  static fromFen(
    fen: string,
    player = true,
    rights = 0,
    race = false,
  ): ChessPos {
    const cells: number[] = [];
    const map = "pnbrqk";
    for (const ch of fen) {
      if (ch === "/") continue;
      if (ch >= "1" && ch <= "8") {
        for (let i = 0; i < Number(ch); i++) cells.push(0);
      } else {
        const man = map.indexOf(ch.toLowerCase()) + 1;
        cells.push(ch === ch.toUpperCase() ? man : -man);
      }
    }
    return new ChessPos(cells, player, rights, -1, 0, race);
  }

  private own(): number {
    return this.player ? 1 : -1;
  }

  private kingSq(sign: number): number {
    return this.cells.indexOf(6 * sign);
  }

  private reached(sq: number, by: number): boolean {
    const x = sq % 8;
    const y = Math.floor(sq / 8);
    const at = (a: number, b: number) =>
      a >= 0 && a < 8 && b >= 0 && b < 8 ? this.cells[b * 8 + a]! * by : 0;
    if (at(x - 1, y + by) === 1 || at(x + 1, y + by) === 1) return true;
    for (const [dx, dy] of CHESS_JUMPS) {
      if (at(x + dx, y + dy) === 2) return true;
    }
    for (let i = 0; i < CHESS_WAYS.length; i++) {
      const [wx, wy] = CHESS_WAYS[i]!;
      let a = x + wx;
      let b = y + wy;
      let step = 1;
      while (a >= 0 && a < 8 && b >= 0 && b < 8) {
        const pc = this.cells[b * 8 + a]! * by;
        if (pc !== 0) {
          if (pc === 5 || pc === (i < 4 ? 4 : 3) || (step === 1 && pc === 6)) {
            return true;
          }
          break;
        }
        a += wx;
        b += wy;
        step++;
      }
    }
    return false;
  }

  checkSquare(): number | null {
    const k = this.kingSq(this.own());
    if (k < 0) return null;
    return this.reached(k, -this.own()) ? k : null;
  }

  private rawSteps(): BMove[] {
    const found: BMove[] = [];
    const own = this.own();
    for (let from = 0; from < 64; from++) {
      const pc = this.cells[from]! * own;
      if (pc <= 0) continue;
      const x = from % 8;
      const y = Math.floor(from / 8);
      const go = (a: number, b: number): boolean => {
        if (a < 0 || a >= 8 || b < 0 || b >= 8) return false;
        const to = b * 8 + a;
        const there = this.cells[to]! * own;
        if (there <= 0) {
          found.push({ from, to, taken: there < 0 ? to : -1, becomes: 0 });
        }
        return there === 0;
      };

      if (pc === 1) {
        const lastRow = this.player ? 0 : 7;
        const ahead = from - 8 * own;
        if (ahead < 0 || ahead >= 64) continue;
        const walk = (to: number, taken: number) => {
          if (Math.floor(to / 8) !== lastRow) {
            found.push({ from, to, taken, becomes: 0 });
          } else {
            for (const m of this.race ? [5] : [5, 4, 3, 2]) {
              found.push({ from, to, taken, becomes: m * own });
            }
          }
        };
        if (this.cells[ahead] === 0) {
          walk(ahead, -1);
          if (
            y === (this.player ? 6 : 1) &&
            this.cells[ahead - 8 * own] === 0
          ) {
            found.push({ from, to: ahead - 8 * own, taken: -1, becomes: 0 });
          }
        }
        for (const a of [x - 1, x + 1]) {
          if (a < 0 || a >= 8) continue;
          const to = ahead - x + a;
          if (this.cells[to]! * own < 0) walk(to, to);
          else if (to === this.passing) {
            found.push({ from, to, taken: to + 8 * own, becomes: 0 });
          }
        }
      } else if (pc === 2) {
        for (const [dx, dy] of CHESS_JUMPS) go(x + dx, y + dy);
      } else if (pc === 6) {
        for (const [wx, wy] of CHESS_WAYS) go(x + wx, y + wy);
        const allowed = this.player ? this.rights & 3 : this.rights >> 2;
        const home = this.player ? 60 : 4;
        if (allowed !== 0 && from === home && !this.reached(home, -own)) {
          if (
            (allowed & 1) !== 0 &&
            this.cells[home + 1] === 0 &&
            this.cells[home + 2] === 0 &&
            !this.reached(home + 1, -own)
          ) {
            found.push({ from: home, to: home + 2, taken: -1, becomes: 0 });
          }
          if (
            (allowed & 2) !== 0 &&
            this.cells[home - 1] === 0 &&
            this.cells[home - 2] === 0 &&
            this.cells[home - 3] === 0 &&
            !this.reached(home - 1, -own)
          ) {
            found.push({ from: home, to: home - 2, taken: -1, becomes: 0 });
          }
        }
      } else {
        const slice =
          pc === 4
            ? CHESS_WAYS.slice(0, 4)
            : pc === 3
              ? CHESS_WAYS.slice(4, 8)
              : CHESS_WAYS;
        for (const [wx, wy] of slice) {
          let step = 1;
          while (go(x + wx * step, y + wy * step)) step++;
        }
      }
    }
    return found;
  }

  private apply(m: BMove): ChessPos {
    const next = [...this.cells];
    const pc = next[m.from]!;
    if (m.taken >= 0) next[m.taken] = 0;
    next[m.from] = 0;
    next[m.to] = m.becomes !== 0 ? m.becomes : pc;
    if (Math.abs(pc) === 6 && Math.abs(m.to - m.from) === 2) {
      const rookFrom = m.to > m.from ? m.from + 3 : m.from - 4;
      const rookTo = (m.from + m.to) >> 1;
      next[rookTo] = next[rookFrom]!;
      next[rookFrom] = 0;
    }
    let still = this.rights;
    if (m.from === 60 || m.to === 60) still &= ~3;
    if (m.from === 4 || m.to === 4) still &= ~12;
    if (m.from === 63 || m.to === 63) still &= ~1;
    if (m.from === 56 || m.to === 56) still &= ~2;
    if (m.from === 7 || m.to === 7) still &= ~4;
    if (m.from === 0 || m.to === 0) still &= ~8;
    const ep =
      Math.abs(pc) === 1 && Math.abs(m.to - m.from) === 16
        ? (m.from + m.to) >> 1
        : -1;
    const calm = Math.abs(pc) === 1 || m.taken >= 0 ? 0 : this.quiet + 1;
    return new ChessPos(next, !this.player, still, ep, calm, this.race);
  }

  moves(): BMove[] {
    if (this.cachedMoves) return this.cachedMoves;
    const own = this.own();
    this.cachedMoves = this.rawSteps().filter((m) => {
      const nxt = this.apply(m);
      const k = nxt.kingSq(own);
      return k < 0 || !nxt.reached(k, -own);
    });
    return this.cachedMoves;
  }

  after(m: BMove): BPos {
    return this.apply(m);
  }

  verdict(): number | null {
    if (this.race) {
      if (this.cells.slice(0, 8).some((p) => p > 0)) return 1;
      if (this.cells.slice(56, 64).some((p) => p < 0)) return -1;
    }
    if (this.moves().length === 0) {
      if (this.race) return -this.own();
      return this.checkSquare() !== null ? -this.own() : 0;
    }
    if (this.quiet >= 100) return 0;
    return null;
  }

  worth(): number {
    let sum = 0;
    for (let sq = 0; sq < 64; sq++) {
      const pc = this.cells[sq]!;
      if (pc === 0) continue;
      const sign = pc > 0 ? 1 : -1;
      const x = sq % 8;
      const y = pc > 0 ? 7 - Math.floor(sq / 8) : Math.floor(sq / 8);
      const across = 7 - Math.abs(2 * x - 7);
      const middle = across + (7 - Math.abs(2 * y - 7));
      const ap = Math.abs(pc);
      let v = 0;
      if (ap === 1) v = 100 + (this.race ? y * y * 8 : y * 5 + across * 2);
      else if (ap === 2 || ap === 3) v = (CHESS_PRICE[ap] ?? 320) + middle * 4;
      else if (ap === 6) v = -y * 12;
      else v = (CHESS_PRICE[ap] ?? 500) + middle;
      sum += sign * v;
    }
    return sum;
  }
}

class CheckersPos implements BPos {
  mustTake = true;
  private cachedMoves: BMove[] | null = null;

  constructor(
    public side: number,
    public cells: number[],
    public player = true,
    public chain = -1,
    public quiet = 0,
  ) {}

  static start(side: number): CheckersPos {
    const rows = Math.floor(side / 2) - 1;
    const cells = Array.from({ length: side * side }, (_, sq) => {
      const y = Math.floor(sq / side);
      if (((sq % side) + y) % 2 === 0) return 0;
      return y < rows ? -1 : y >= side - rows ? 1 : 0;
    });
    return new CheckersPos(side, cells, true);
  }

  private own(): number {
    return this.player ? 1 : -1;
  }

  private inside(x: number, y: number): boolean {
    return x >= 0 && x < this.side && y >= 0 && y < this.side;
  }

  private crown(from: number, to: number): number {
    const own = this.own();
    return Math.abs(this.cells[from]!) === 1 &&
      Math.floor(to / this.side) === (this.player ? 0 : this.side - 1)
      ? 2 * own
      : 0;
  }

  private takes(from: number): BMove[] {
    const found: BMove[] = [];
    const own = this.own();
    const x = from % this.side;
    const y = Math.floor(from / this.side);
    const queen = Math.abs(this.cells[from]!) === 2;
    for (const [wx, wy] of [
      [1, 1],
      [1, -1],
      [-1, 1],
      [-1, -1],
    ] as const) {
      if (!queen && this.chain !== from && wy !== -own) continue;
      let over = -1;
      for (let st = 1; st <= this.side; st++) {
        const a = x + wx * st;
        const b = y + wy * st;
        if (!this.inside(a, b)) break;
        const here = b * this.side + a;
        const pc = this.cells[here]! * own;
        if (pc > 0 || (pc < 0 && over >= 0)) break;
        if (pc < 0) over = here;
        else if (over >= 0) {
          found.push({
            from,
            to: here,
            taken: over,
            becomes: this.crown(from, here),
          });
        }
        if (!queen && (over < 0 || st === 2)) break;
      }
    }
    return found;
  }

  private walks(from: number): BMove[] {
    const found: BMove[] = [];
    const own = this.own();
    const queen = Math.abs(this.cells[from]!) === 2;
    for (const [wx, wy] of [
      [1, 1],
      [1, -1],
      [-1, 1],
      [-1, -1],
    ] as const) {
      if (!queen && wy !== -own) continue;
      const maxSt = queen ? this.side : 1;
      for (let st = 1; st <= maxSt; st++) {
        const a = (from % this.side) + wx * st;
        const b = Math.floor(from / this.side) + wy * st;
        if (!this.inside(a, b) || this.cells[b * this.side + a] !== 0) break;
        const to = b * this.side + a;
        found.push({ from, to, taken: -1, becomes: this.crown(from, to) });
      }
    }
    return found;
  }

  moves(): BMove[] {
    if (this.cachedMoves) return this.cachedMoves;
    if (this.chain >= 0) {
      this.cachedMoves = this.takes(this.chain);
      return this.cachedMoves;
    }
    const own = this.own();
    const mine = this.cells
      .map((c, idx) => (c * own > 0 ? idx : -1))
      .filter((i) => i >= 0);
    const taking = mine.flatMap((sq) => this.takes(sq));
    this.cachedMoves =
      taking.length > 0 ? taking : mine.flatMap((sq) => this.walks(sq));
    return this.cachedMoves;
  }

  step(m: BMove): CheckersPos {
    const next = [...this.cells];
    const isMan = Math.abs(next[m.from]!) === 1;
    if (m.taken >= 0) next[m.taken] = 0;
    next[m.to] = m.becomes !== 0 ? m.becomes : next[m.from]!;
    next[m.from] = 0;
    const calm = isMan || m.taken >= 0 ? 0 : this.quiet + 1;
    if (m.taken >= 0 && m.becomes === 0) {
      const more = new CheckersPos(this.side, next, this.player, m.to, calm);
      if (more.moves().length > 0) return more;
    }
    return new CheckersPos(this.side, next, !this.player, -1, calm);
  }

  after(m: BMove): BPos {
    return this.step(m);
  }

  verdict(): number | null {
    if (this.moves().length === 0) return -this.own();
    if (this.quiet >= 30) return 0;
    return null;
  }

  worth(): number {
    let sum = 0;
    for (let sq = 0; sq < this.cells.length; sq++) {
      const pc = this.cells[sq]!;
      if (pc === 0) continue;
      const far =
        pc > 0
          ? this.side - 1 - Math.floor(sq / this.side)
          : Math.floor(sq / this.side);
      sum += pc === 1 ? 100 + far * 4 : pc === -1 ? -100 - far * 4 : pc * 160;
    }
    return sum;
  }
}

function checkersFeastingMove(pos: CheckersPos): BMove | null {
  for (const m of pos.moves()) {
    if (m.taken < 0) continue;
    const after = pos.step(m);
    if (
      !after.cells.some((c) => c < 0) ||
      (after.player && checkersFeastingMove(after) !== null)
    ) {
      return m;
    }
  }
  return null;
}

function hasEarlyExit(pos: CheckersPos): boolean {
  return pos.moves().some((jump) => {
    const next = pos.step(jump);
    return (
      next.cells.some((piece) => piece < 0) &&
      (!next.player || hasEarlyExit(next))
    );
  });
}

// A legal one-turn capture for every size if rejection sampling runs out.
// The king puzzles also have at least one tempting but incomplete chain.
const reserveCaptures = [
  [35],
  [35, 21],
  [28, 10, 12],
  [28, 17, 12, 49],
  [12, 33, 37, 49, 10],
];

export function makeCheckersFeast(
  count: number,
  rng = Math.random,
): CheckersPos {
  const dark = Array.from({ length: 64 }, (_, i) => i).filter(
    (i) => ((i % 8) + Math.floor(i / 8)) % 2 === 1,
  );
  for (let tries = 0; tries < 300; tries++) {
    const cells = new Array<number>(64).fill(0);
    const queen = count > 2 && rng() < 0.5;
    const starts = dark.filter((sq) => queen || Math.floor(sq / 8) >= 4);
    const from = starts[Math.floor(rng() * starts.length)]!;
    cells[from] = queen ? 2 : 1;
    const inner = dark.filter((sq) => {
      const x = sq % 8;
      const y = Math.floor(sq / 8);
      return sq !== from && x >= 1 && x <= 6 && y >= 1 && y <= 6;
    });
    for (const sq of shuffleArray(inner, rng).slice(0, count)) cells[sq] = -1;
    const pos = new CheckersPos(8, cells, true);
    if (checkersFeastingMove(pos) && (count < 3 || hasEarlyExit(pos)))
      return pos;
  }
  const fallback = new Array<number>(64).fill(0);
  fallback[42] = count > 2 ? 2 : 1;
  for (const square of reserveCaptures[count - 1]!) fallback[square] = -1;
  return new CheckersPos(8, fallback, true);
}

function alphaBetaBest(pos: BPos, depth: number, maxMs = 280): BMove | null {
  const deadline = performance.now() + maxMs;
  const WIN = 100000;
  const moves = shuffleArray(pos.moves());
  if (moves.length === 0) return null;

  const search = (p: BPos, d: number, low: number, high: number): number => {
    const v = p.verdict();
    if (v !== null) return v * (WIN + d);
    const all = p.moves();
    const takes = all.filter((m) => m.taken >= 0);
    const quiet = d <= 0 && (!p.mustTake || takes.length === 0);
    let a = low;
    let b = high;
    let best = p.player ? -WIN * 2 : WIN * 2;
    if (quiet) {
      best = p.worth();
      if (d <= -3 || takes.length === 0 || performance.now() > deadline) {
        return best;
      }
      if (p.player) a = Math.max(a, best);
      else b = Math.min(b, best);
    }
    const order = quiet ? takes : [...takes, ...all.filter((m) => m.taken < 0)];
    for (const m of order) {
      if (a >= b || performance.now() > deadline) break;
      const sc = search(p.after(m), d - 1, a, b);
      if (p.player) {
        best = Math.max(best, sc);
        a = Math.max(a, sc);
      } else {
        best = Math.min(best, sc);
        b = Math.min(b, sc);
      }
    }
    return best;
  };

  let bestMove = moves[0]!;
  for (let deep = 1; deep <= Math.max(1, depth); deep++) {
    let bestScore = pos.player ? -WIN * 3 : WIN * 3;
    let curBest = bestMove;
    for (const m of moves) {
      const sc = search(pos.after(m), deep - 1, -WIN * 2, WIN * 2);
      if (deep > 1 && performance.now() > deadline) return bestMove;
      if (pos.player ? sc > bestScore : sc < bestScore) {
        bestScore = sc;
        curBest = m;
      }
    }
    bestMove = curBest;
    if (Math.abs(bestScore) > WIN / 2) break;
  }
  return bestMove;
}

function findForcedMate(pos: BPos, turns: number): BMove | null {
  for (const m of pos.moves()) {
    const after = pos.after(m);
    if (after.verdict() === 1) return m;
    if (turns > 1 && after.verdict() === null) {
      const replies = after.moves();
      if (
        replies.length > 0 &&
        replies.every((rep) => {
          const nxt = after.after(rep);
          return (
            nxt.verdict() === null && findForcedMate(nxt, turns - 1) !== null
          );
        })
      ) {
        return m;
      }
    }
  }
  return null;
}

type BoardAim = "stars" | "feast" | "mate1" | "mate2" | "race" | "game";

interface BoardRoundSpec {
  aim: BoardAim;
  chess: boolean;
  start: BPos;
  stars: number[];
  depth: number;
  careless: number;
}

export function dealBoardRounds(
  chess: boolean,
  level: Level,
): BoardRoundSpec[] {
  if (chess) {
    const fullStart = ChessPos.fromFen(
      "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR",
      true,
      15,
    );
    if (level === 2) {
      return [
        ...shuffleArray([...CHESS_MATES_1])
          .slice(0, 2)
          .map((fen) => ({
            aim: "mate1" as BoardAim,
            chess: true,
            start: ChessPos.fromFen(fen),
            stars: [],
            depth: 2,
            careless: 0,
          })),
        {
          aim: "game",
          chess: true,
          start: fullStart,
          stars: [],
          depth: 1,
          careless: 25,
        },
      ];
    }
    if (level === 3) {
      return [
        ...shuffleArray([...CHESS_MATES_2])
          .slice(0, 2)
          .map((fen) => ({
            aim: "mate2" as BoardAim,
            chess: true,
            start: ChessPos.fromFen(fen),
            stars: [],
            depth: 3,
            careless: 0,
          })),
        {
          aim: "game",
          chess: true,
          start: fullStart,
          stars: [],
          depth: 2,
          careless: 0,
        },
      ];
    }
    const makeStars = (men: number[]): BoardRoundSpec => {
      const man = pickOne(men);
      const from = randInt(0, 63);
      const cells = new Array<number>(64).fill(0);
      cells[from] = man;
      const free = Array.from({ length: 64 }, (_, i) => i).filter(
        (sq) =>
          sq !== from &&
          (man !== 3 ||
            ((sq % 8) +
              Math.floor(sq / 8) +
              (from % 8) +
              Math.floor(from / 8)) %
              2 ===
              0),
      );
      return {
        aim: "stars",
        chess: true,
        start: new ChessPos(cells, true),
        stars: shuffleArray(free).slice(0, 4),
        depth: 1,
        careless: 0,
      };
    };
    return [
      makeStars([4, 3]),
      makeStars([2, 5]),
      {
        aim: "race",
        chess: true,
        start: ChessPos.fromFen("8/pppppppp/8/8/8/8/PPPPPPPP/8", true, 0, true),
        stars: [],
        depth: 1,
        careless: 35,
      },
    ];
  }

  // Checkers
  if (level === 2) {
    return [
      {
        aim: "feast",
        chess: false,
        start: makeCheckersFeast(2),
        stars: [],
        depth: 2,
        careless: 0,
      },
      {
        aim: "feast",
        chess: false,
        start: makeCheckersFeast(3),
        stars: [],
        depth: 2,
        careless: 0,
      },
      {
        aim: "game",
        chess: false,
        start: CheckersPos.start(8),
        stars: [],
        depth: 2,
        careless: 15,
      },
    ];
  }
  if (level === 3) {
    return [
      {
        aim: "feast",
        chess: false,
        start: makeCheckersFeast(4),
        stars: [],
        depth: 3,
        careless: 0,
      },
      {
        aim: "feast",
        chess: false,
        start: makeCheckersFeast(5),
        stars: [],
        depth: 3,
        careless: 0,
      },
      {
        aim: "game",
        chess: false,
        start: CheckersPos.start(8),
        stars: [],
        depth: 4,
        careless: 0,
      },
    ];
  }
  return [
    {
      aim: "feast",
      chess: false,
      start: makeCheckersFeast(1),
      stars: [],
      depth: 1,
      careless: 0,
    },
    {
      aim: "feast",
      chess: false,
      start: makeCheckersFeast(2),
      stars: [],
      depth: 1,
      careless: 0,
    },
    {
      aim: "game",
      chess: false,
      start: CheckersPos.start(6),
      stars: [],
      depth: 1,
      careless: 50,
    },
  ];
}

function StrategyBoardGame({
  props,
  chess,
}: {
  props: GameEngineProps;
  chess: boolean;
}) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const rounds = useMemo(
    () =>
      DealHistory.dealFresh(
        `${chess ? "CHESS" : "CHECKERS"}:${level}:${dealNonce}`,
        (d) =>
          d
            .map((r) => `${r.aim}:${r.start.cells.slice(0, 12).join(",")}`)
            .join(";"),
        () => dealBoardRounds(chess, level),
      ),
    [chess, level, dealNonce],
  );

  const spec = rounds[stage] ?? rounds[0]!;
  const [moments, setMoments] = useState<
    { pos: BPos; stars: number[]; turns: number }[]
  >([{ pos: spec.start, stars: spec.stars, turns: 0 }]);
  const [chosen, setChosen] = useState<number | null>(null);
  const [crowning, setCrowning] = useState<BMove[]>([]);

  useEffect(() => {
    setMoments([{ pos: spec.start, stars: spec.stars, turns: 0 }]);
    setCrowning([]);
    if (spec.aim === "stars") {
      const idx = spec.start.cells.findIndex((c) => c > 0);
      setChosen(idx >= 0 ? idx : null);
    } else {
      setChosen(null);
    }
  }, [spec]);

  useEffect(() => {
    const qMap: Record<BoardAim, string> = {
      stars: "אוספים את כל הכוכבים!",
      feast: "אוכלים את כולם בתור אחד!",
      mate1: "מט במהלך אחד!",
      mate2: "מט בשני מהלכים!",
      race: "מביאים רגלי לשורה האחרונה!",
      game: chess ? "משחקים שחמט נגד המחשב!" : "משחקים דמקה נגד המחשב!",
    };
    const sMap: Record<BoardAim, string> = {
      stars: "בחרו לאן להזיז את הכלי כדי לאסוף את כל הכוכבים",
      feast: "דלגו מעל כלי היריב והמשיכו באותו התור עד שכולם ייאכלו",
      mate1: "המלך השחור מותקף ואין לו לאן לברוח",
      mate2: "מהלך שלכם, תשובה של המחשב, ומט במהלך השני",
      race: "הרגלי צועד קדימה ואוכל באלכסון — הגיעו ראשונים לשורה העליונה",
      game: chess
        ? "לחצו על כלי שלכם כדי לראות את המהלכים החוקיים שלו"
        : "כשאפשר לאכול חייבים לאכול, והמלכה נעה לאורך כל האלכסון",
    };
    configureStage({
      total: rounds.length,
      question: qMap[spec.aim],
      source: sMap[spec.aim],
      hasHint: true,
    });
  }, [spec.aim, chess, rounds.length, configureStage]);

  const cur = moments[moments.length - 1]!;
  const maxTurns = spec.aim === "mate1" ? 1 : spec.aim === "mate2" ? 2 : 0;
  const against = spec.aim === "race" || spec.aim === "game";

  const evaluateMoment = useCallback(
    (m: { pos: BPos; stars: number[]; turns: number }): boolean | null => {
      if (spec.aim === "stars") return m.stars.length === 0 ? true : null;
      if (spec.aim === "feast") {
        if (!m.pos.cells.some((c) => c < 0)) return true;
        if (!m.pos.player) return false;
        return null;
      }
      const v = m.pos.verdict();
      if (v === 1) return true;
      if (v === -1) return false;
      if (against && v === 0) return true;
      if (!against && maxTurns > 0 && (m.turns >= maxTurns || v === 0)) {
        return false;
      }
      return null;
    },
    [spec.aim, against, maxTurns],
  );

  const applyMove = useCallback(
    (mv: BMove) => {
      setChosen(null);
      setCrowning([]);
      dismissHint();
      setMoments((prev) => {
        const before = prev[prev.length - 1]!;
        let after = before.pos.after(mv);
        if (spec.aim === "stars") {
          after = new ChessPos(after.cells, true);
        }
        const nextStars = before.stars.filter((s) => s !== mv.to);
        const nextTurns =
          before.turns + (before.pos.player && !after.player ? 1 : 0);
        const nextM = { pos: after, stars: nextStars, turns: nextTurns };
        const res = evaluateMoment(nextM);
        if (res === true) {
          setTimeout(() => submitAnswer(true), 40);
        } else if (res === false) {
          setTimeout(() => submitAnswer(false), 40);
        } else if (after.player && spec.aim === "stars") {
          setChosen(mv.to);
        } else if (after.player && !against) {
          setChosen(mv.to);
        }
        return [...prev, nextM];
      });
    },
    [dismissHint, spec.aim, against, evaluateMoment, submitAnswer],
  );

  // Computer reply turn
  useEffect(() => {
    if (solved || cur.pos.player) return;
    const res = evaluateMoment(cur);
    if (res !== null) return;
    const t = setTimeout(() => {
      const legal = cur.pos.moves();
      if (legal.length === 0) return;
      const mv =
        randInt(0, 99) < spec.careless
          ? pickOne(legal)
          : (alphaBetaBest(cur.pos, against ? spec.depth : 2) ?? legal[0]!);
      applyMove(mv);
    }, 360);
    return () => clearTimeout(t);
  }, [
    solved,
    cur,
    spec.careless,
    spec.depth,
    against,
    evaluateMoment,
    applyMove,
  ]);

  const legalMoves = useMemo(
    () => (solved || !cur.pos.player ? [] : cur.pos.moves()),
    [solved, cur.pos],
  );
  const legalFromChosen = legalMoves.filter((m) => m.from === chosen);

  const capture = useMemo(
    () =>
      spec.aim === "feast" && cur.pos.player && cur.pos instanceof CheckersPos
        ? checkersFeastingMove(cur.pos)
        : null,
    [cur.pos, spec.aim],
  );
  const deadEnd =
    spec.aim === "feast" && !capture && cur.pos.cells.some((c) => c < 0);
  const hintMove = useMemo((): BMove | null => {
    if (!hintActive || solved || !cur.pos.player) return null;
    if (spec.aim === "stars") {
      // Direct move to star or first legal move closer to a star
      const direct = cur.pos.moves().find((m) => cur.stars.includes(m.to));
      return direct ?? cur.pos.moves()[0] ?? null;
    }
    if (spec.aim === "feast") return capture;
    if (spec.aim === "mate1" || spec.aim === "mate2") {
      return findForcedMate(cur.pos, maxTurns - cur.turns);
    }
    return alphaBetaBest(cur.pos, 2);
  }, [hintActive, solved, cur, spec.aim, maxTurns, capture]);

  const tapSquare = (sq: number, from = chosen) => {
    if (solved || !cur.pos.player || crowning.length > 0) return;
    const matching = legalMoves.filter((m) => m.from === from && m.to === sq);
    if (matching.length === 1) {
      applyMove(matching[0]!);
    } else if (matching.length > 1) {
      setCrowning(matching);
    } else if (cur.pos.cells[sq]! > 0) {
      dismissHint();
      setChosen(chosen === sq ? null : sq);
    } else {
      setChosen(null);
    }
  };

  const side = cur.pos.side;
  const checkSq = cur.pos.checkSquare?.() ?? null;

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 10,
        width: "100%",
      }}
    >
      <div
        style={{
          fontWeight: 800,
          background: checkSq !== null ? "#FFD0C4" : "#E3F1FB",
          padding: "4px 14px",
          borderRadius: 12,
        }}
      >
        {solved
          ? "ניצחתם!"
          : deadEnd
            ? "נסו מסלול אחר בעזרת ביטול צעד"
            : !cur.pos.player
              ? "המחשב חושב..."
              : checkSq !== null
                ? "שח! הצילו את המלך"
                : !chess && cur.pos.moves().some((m) => m.taken >= 0)
                  ? "חייבים לאכול!"
                  : spec.aim === "stars"
                    ? `נותרו ${cur.stars.length} כוכבים`
                    : "התור שלכם"}
      </div>

      {/* Promotion Picker */}
      {crowning.length > 0 && (
        <div
          style={{
            display: "flex",
            gap: 8,
            background: "#FFFDF6",
            border: "2px solid #E79D13",
            borderRadius: 14,
            padding: 8,
          }}
        >
          {crowning.map((m, i) => {
            const stem = CHESS_STEM[Math.abs(m.becomes)] ?? "queen";
            return (
              <button
                key={i}
                type="button"
                onClick={() => applyMove(m)}
                style={{
                  width: 54,
                  height: 54,
                  borderRadius: 12,
                  background: "#E3F1FB",
                  border: "1.5px solid #95B8D1",
                  cursor: "pointer",
                }}
              >
                <ArtImage
                  stem={`object_chess_white_${stem}`}
                  style={{ width: 42, height: 42, objectFit: "contain" }}
                />
              </button>
            );
          })}
        </div>
      )}

      {/* Wooden Board (physical LTR square indices) */}
      <div
        dir="ltr"
        style={{
          background: "#6E4425",
          padding: 10,
          borderRadius: 16,
          width: "min(88vw, 380px)",
          aspectRatio: "1 / 1",
          display: "grid",
          gridTemplateColumns: `repeat(${side}, minmax(0, 1fr))`,
          gridTemplateRows: `repeat(${side}, minmax(0, 1fr))`,
        }}
      >
        {Array.from({ length: side * side }, (_, sq) => {
          const x = sq % side;
          const y = Math.floor(sq / side);
          const dark = (x + y) % 2 === 1;
          const pc = cur.pos.cells[sq]!;
          const isChosen = chosen === sq;
          const isTarget = legalFromChosen.some((m) => m.to === sq);
          const isStar = cur.stars.includes(sq);
          const isHint =
            hintMove !== null && (hintMove.from === sq || hintMove.to === sq);
          const isCheck = checkSq === sq;

          let bg = dark ? "#B88758" : "#F3DFC1";
          if (isCheck) bg = "#F78374";
          else if (isHint) bg = "#FFE082";
          else if (isChosen) bg = "#95D5B2";

          return (
            <button
              key={sq}
              type="button"
              disabled={solved}
              data-hint={
                isHint ? (hintMove.from === sq ? "from" : "to") : undefined
              }
              aria-label={
                chess
                  ? undefined
                  : [
                      `משבצת ${sq + 1}`,
                      pc ? (Math.abs(pc) === 2 ? "מלכה" : "כלי") : "",
                      pc ? (pc > 0 ? "שלכם" : "של היריב") : "",
                    ]
                      .filter(Boolean)
                      .join(" ")
              }
              data-destination={
                pc <= 0 && legalMoves.length && !crowning.length
                  ? String(sq)
                  : undefined
              }
              {...(!crowning.length &&
              legalMoves.some((move) => move.from === sq)
                ? drag((to) => tapSquare(Number(to), sq), chess ? "img" : "div")
                : {})}
              onClick={() => tapSquare(sq)}
              style={{
                position: "relative",
                background: bg,
                border: "none",
                padding: 2,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                cursor: solved ? "default" : "pointer",
              }}
            >
              {isStar && (
                <span style={{ fontSize: "1.25rem", lineHeight: 1 }}>⭐</span>
              )}
              {pc !== 0 &&
                (chess ? (
                  <ArtImage
                    stem={`object_chess_${pc > 0 ? "white" : "black"}_${CHESS_STEM[Math.abs(pc)]}`}
                    style={{
                      width: "86%",
                      height: "86%",
                      objectFit: "contain",
                    }}
                  />
                ) : (
                  <div
                    style={{
                      width: "76%",
                      height: "76%",
                      borderRadius: "50%",
                      background: pc > 0 ? "#FFF4DC" : "#7A2E3A",
                      border: `3px solid ${pc > 0 ? "#A69F8F" : "#4F1E26"}`,
                      display: "flex",
                      alignItems: "center",
                      justifyContent: "center",
                      fontSize: "0.9rem",
                    }}
                  >
                    {Math.abs(pc) === 2 ? "👑" : ""}
                  </div>
                ))}
              {isTarget && (
                <span
                  style={{
                    position: "absolute",
                    width: pc !== 0 ? "82%" : "32%",
                    height: pc !== 0 ? "82%" : "32%",
                    borderRadius: "50%",
                    background:
                      pc !== 0 ? "transparent" : "rgba(29,107,99,0.58)",
                    border:
                      pc !== 0 ? "3px solid rgba(217,72,59,0.8)" : undefined,
                  }}
                />
              )}
            </button>
          );
        })}
      </div>

      {!solved && moments.length > 1 && (
        <div style={{ display: "flex", gap: 10 }}>
          <button
            type="button"
            className="choice-btn"
            data-hint={hintActive && deadEnd ? "undo" : undefined}
            style={
              hintActive && deadEnd
                ? { outline: "4px solid #E79D13" }
                : undefined
            }
            onClick={() => {
              let idx = moments.length - 2;
              while (idx > 0 && !moments[idx]!.pos.player) idx--;
              setMoments(moments.slice(0, idx + 1));
              setChosen(null);
              setCrowning([]);
            }}
          >
            ביטול צעד
          </button>
          <button
            type="button"
            className="choice-btn"
            onClick={() => {
              setMoments([moments[0]!]);
              setChosen(
                spec.aim === "stars"
                  ? moments[0]!.pos.cells.findIndex((c) => c > 0)
                  : null,
              );
              setCrowning([]);
            }}
          >
            מההתחלה
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 11. PEG_SOLITAIRE (33-HOLE REVERSE-GENERATED SOLVABLE BOARD)
 * ========================================================================== */

interface PegJump {
  from: string;
  over: string;
  to: string;
}

function pegValidHole(c: number, r: number): boolean {
  if (c < 0 || c > 6 || r < 0 || r > 6) return false;
  return !((c < 2 || c > 4) && (r < 2 || r > 4));
}

function pegKey(c: number, r: number): string {
  return `${c},${r}`;
}

function parsePegKey(k: string): [number, number] {
  const [c, r] = k.split(",").map(Number);
  return [c ?? 0, r ?? 0];
}

function getValidPegJumps(pegs: ReadonlySet<string>): PegJump[] {
  const res: PegJump[] = [];
  for (const fk of pegs) {
    const [c, r] = parsePegKey(fk);
    for (const [dc, dr] of [
      [0, -1],
      [1, 0],
      [0, 1],
      [-1, 0],
    ] as const) {
      const ok = pegKey(c + dc, r + dr);
      const tk = pegKey(c + dc * 2, r + dr * 2);
      if (
        pegValidHole(c + dc * 2, r + dr * 2) &&
        pegs.has(ok) &&
        !pegs.has(tk)
      ) {
        res.push({ from: fk, over: ok, to: tk });
      }
    }
  }
  return res;
}

function generatePegBoard(targetPegs: number): {
  initial: string[];
  solution: PegJump[];
} {
  const pegs = new Set<string>([pegKey(3, 3)]);
  const rev: PegJump[] = [];
  let guard = 0;
  while (pegs.size < targetPegs && guard < 200) {
    guard++;
    const cands: PegJump[] = [];
    for (const lk of pegs) {
      const [c, r] = parsePegKey(lk);
      for (const [dc, dr] of [
        [0, -1],
        [1, 0],
        [0, 1],
        [-1, 0],
      ] as const) {
        const oc = c + dc;
        const or = r + dr;
        const fc = c + dc * 2;
        const fr = r + dr * 2;
        const ok = pegKey(oc, or);
        const fk = pegKey(fc, fr);
        if (
          pegValidHole(oc, or) &&
          pegValidHole(fc, fr) &&
          !pegs.has(ok) &&
          !pegs.has(fk)
        ) {
          cands.push({ from: fk, over: ok, to: lk });
        }
      }
    }
    if (cands.length === 0) break;
    const ch = pickOne(cands);
    pegs.delete(ch.to);
    pegs.add(ch.from);
    pegs.add(ch.over);
    rev.push(ch);
  }
  return { initial: Array.from(pegs), solution: rev.reverse() };
}

function PegSolitaireGame(props: GameEngineProps) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const targetCount = level === 3 ? 10 : level === 2 ? 7 : 4;
  const boards = useMemo(
    () =>
      DealHistory.dealFresh(
        `PEG_SOLITAIRE:${level}:${dealNonce}`,
        (d) => d[0]?.initial.sort().join(";") ?? "",
        () => [
          generatePegBoard(targetCount),
          generatePegBoard(targetCount),
          generatePegBoard(targetCount),
        ],
      ),
    [level, targetCount, dealNonce],
  );

  const board = boards[stage] ?? boards[0]!;
  const [pegs, setPegs] = useState<string[]>(board.initial);
  const [history, setHistory] = useState<string[][]>([]);
  const [selected, setSelected] = useState<string | null>(null);

  useEffect(() => {
    setPegs(board.initial);
    setHistory([]);
    setSelected(null);
  }, [board]);

  useEffect(() => {
    configureStage({
      total: boards.length,
      question: "קפצו מעל גולות עד שתישאר גולה אחת בלבד",
      source: "בחרו גולה וקפצו מעל גולה שכנה אל גומה ריקה",
      hasHint: true,
    });
  }, [boards.length, configureStage]);

  const pegSet = useMemo(() => new Set(pegs), [pegs]);
  const validJumps = useMemo(() => getValidPegJumps(pegSet), [pegSet]);
  const hintJump =
    hintActive && !solved
      ? (board.solution.find((s) =>
          validJumps.some(
            (v) => v.from === s.from && v.over === s.over && v.to === s.to,
          ),
        ) ??
        validJumps[0] ??
        null)
      : null;

  const stuck = !solved && pegs.length > 1 && validJumps.length === 0;

  const jumpPeg = (from: string, to: string) => {
    const jump = validJumps.find((j) => j.from === from && j.to === to);
    if (!jump) {
      submitAnswer(false);
      return;
    }
    dismissHint();
    setHistory((prev) => [...prev, pegs]);
    const next = pegs.filter((p) => p !== jump.from && p !== jump.over);
    next.push(jump.to);
    setPegs(next);
    setSelected(null);
    if (next.length === 1) {
      submitAnswer(true, { completionSpeech: "נשארה גולה אחת!" });
    }
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 12,
        width: "100%",
      }}
    >
      <div
        style={{
          fontWeight: 800,
          color: stuck ? "#B52F1E" : "var(--teal)",
        }}
      >
        {solved
          ? "נשארה גולה אחת! כל הכבוד!"
          : stuck
            ? "אין עוד מהלכים — לחצו ביטול צעד או מההתחלה"
            : `נותרו ${pegs.length} גולות`}
      </div>

      <div
        dir="ltr"
        style={{
          width: "min(84vw, 340px)",
          height: "min(84vw, 340px)",
          borderRadius: "50%",
          background: "#F7EEDB",
          border: "3px solid #8ABB7E",
          padding: 18,
          display: "grid",
          gridTemplateColumns: "repeat(7, minmax(0, 1fr))",
          gridTemplateRows: "repeat(7, minmax(0, 1fr))",
          gap: 4,
        }}
      >
        {Array.from({ length: 49 }, (_, idx) => {
          const c = idx % 7;
          const r = Math.floor(idx / 7);
          if (!pegValidHole(c, r)) return <div key={idx} />;
          const k = pegKey(c, r);
          const hasPeg = pegSet.has(k);
          const isSel = !solved && selected === k;
          const isTarget =
            !solved &&
            selected !== null &&
            validJumps.some((j) => j.from === selected && j.to === k);
          const isHint =
            hintJump !== null && (hintJump.from === k || hintJump.to === k);

          return (
            <button
              key={idx}
              type="button"
              disabled={solved}
              data-destination={!solved && !hasPeg ? k : undefined}
              {...(!solved && hasPeg
                ? drag((to) => jumpPeg(k, to), "span")
                : {})}
              onClick={() => {
                if (hasPeg) {
                  setSelected(selected === k ? null : k);
                } else if (selected) {
                  jumpPeg(selected, k);
                }
              }}
              style={{
                borderRadius: "50%",
                background: isHint
                  ? "#FFE599"
                  : isTarget
                    ? "#CCF1DF"
                    : "#D7C8AE",
                border: isHint ? "2.5px solid #E79D13" : "none",
                padding: 4,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                cursor: solved ? "default" : "pointer",
              }}
            >
              {hasPeg && (
                <span
                  style={{
                    width: "84%",
                    height: "84%",
                    borderRadius: "50%",
                    background: isSel ? "#D95D39" : "var(--teal)",
                    boxShadow: "inset 0 -2px 4px rgba(0,0,0,0.25)",
                  }}
                />
              )}
            </button>
          );
        })}
      </div>

      {!solved && history.length > 0 && (
        <div style={{ display: "flex", gap: 10 }}>
          <button
            type="button"
            className="choice-btn"
            onClick={() => {
              const prev = history[history.length - 1]!;
              setPegs(prev);
              setHistory(history.slice(0, -1));
              setSelected(null);
            }}
          >
            ביטול צעד
          </button>
          <button
            type="button"
            className="choice-btn"
            onClick={() => {
              setPegs(board.initial);
              setHistory([]);
              setSelected(null);
            }}
          >
            מההתחלה
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 12. SUDOKU (4x4 PICTURES/NUMBERS, 6x6 & 9x9 UNIQUE-SOLUTION GENERATOR)
 * ========================================================================== */

const SUDOKU_ANIMALS = [
  { pic: "object_face_bear", name: "דוב" },
  { pic: "object_face_lion", name: "אריה" },
  { pic: "object_face_rabbit", name: "ארנב" },
  { pic: "object_frog", name: "צפרדע" },
] as const;

interface SudokuRound {
  wide: number;
  high: number;
  size: number;
  full: number[];
  clues: number[];
  pictured: boolean;
  around: number[][];
}

function buildSudokuPeerTable(wide: number, high: number): number[][] {
  const size = wide * high;
  const groups: number[][] = [];
  for (let i = 0; i < size; i++) {
    groups.push(Array.from({ length: size }, (_, c) => i * size + c));
    groups.push(Array.from({ length: size }, (_, r) => r * size + i));
    const top = Math.floor(i / high) * high;
    const left = (i % high) * wide;
    groups.push(
      Array.from(
        { length: size },
        (_, k) => (top + Math.floor(k / wide)) * size + left + (k % wide),
      ),
    );
  }
  return Array.from({ length: size * size }, (_, cell) => {
    const s = new Set<number>();
    for (const g of groups) {
      if (g.includes(cell)) for (const x of g) if (x !== cell) s.add(x);
    }
    return Array.from(s);
  });
}

function countSudokuSolutions(
  board: number[],
  size: number,
  around: number[][],
  limit = 2,
): number {
  let bestCell = -1;
  let bestBits = 0;
  let bestCnt = 99;
  for (let c = 0; c < board.length; c++) {
    if (board[c] !== 0) continue;
    let bits = (2 << size) - 2;
    for (const peer of around[c]!) bits &= ~(1 << board[peer]!);
    const cnt = popcount(bits);
    if (cnt < bestCnt) {
      bestCnt = cnt;
      bestCell = c;
      bestBits = bits;
      if (cnt < 2) break;
    }
  }
  if (bestCell < 0) return 1;
  if (bestCnt === 0) return 0;
  let sum = 0;
  for (let n = 1; n <= size && sum < limit; n++) {
    if (((bestBits >>> n) & 1) === 0) continue;
    board[bestCell] = n;
    sum += countSudokuSolutions(board, size, around, limit - sum);
  }
  board[bestCell] = 0;
  return sum;
}

function makeSudokuRound(
  wide: number,
  high: number,
  blanks: number,
  pictured = false,
): SudokuRound {
  const size = wide * high;
  const around = buildSudokuPeerTable(wide, high);
  const nums = shuffleArray(Array.from({ length: size }, (_, i) => i + 1));
  const orderAxis = (groups: number, inside: number) =>
    shuffleArray(Array.from({ length: groups }, (_, g) => g)).flatMap((g) =>
      shuffleArray(Array.from({ length: inside }, (_, i) => g * inside + i)),
    );
  const rows = orderAxis(wide, high);
  const cols = orderAxis(high, wide);
  const full = Array.from({ length: size * size }, (_, cell) => {
    const y = rows[Math.floor(cell / size)]!;
    const shift = (y % high) * wide + Math.floor(y / high);
    return nums[(shift + cols[cell % size]!) % size]!;
  });

  const clues = [...full];
  let empty = 0;
  for (const cell of shuffleArray(
    Array.from({ length: size * size }, (_, i) => i),
  )) {
    if (empty >= blanks) break;
    const saved = clues[cell]!;
    clues[cell] = 0;
    if (countSudokuSolutions([...clues], size, around, 2) === 1) {
      empty++;
    } else {
      clues[cell] = saved;
    }
  }
  return { wide, high, size, full, clues, pictured, around };
}

function dealSudokuRounds(level: Level): SudokuRound[] {
  if (level === 2) {
    return [makeSudokuRound(2, 2, 10), makeSudokuRound(3, 2, 18)];
  }
  if (level === 3) {
    return [makeSudokuRound(3, 2, 22), makeSudokuRound(3, 3, 44)];
  }
  return [
    makeSudokuRound(2, 2, 6, true),
    makeSudokuRound(2, 2, 8, true),
    makeSudokuRound(2, 2, 8, false),
  ];
}

function SudokuGame(props: GameEngineProps) {
  const {
    level,
    stage,
    dealNonce,
    solved,
    hintActive,
    configureStage,
    submitAnswer,
    dismissHint,
  } = props;

  const rounds = useMemo(
    () =>
      DealHistory.dealFresh(
        `SUDOKU:${level}:${dealNonce}`,
        (d) => d.map((r) => r.clues.slice(0, 12).join(",")).join(";"),
        () => dealSudokuRounds(level),
      ),
    [level, dealNonce],
  );

  const round = rounds[stage] ?? rounds[0]!;
  const [values, setValues] = useState<number[]>(round.clues);
  const [notes, setNotes] = useState<Record<number, number[]>>({});
  const [chosen, setChosen] = useState<number>(
    Math.max(0, round.clues.indexOf(0)),
  );
  const [pencil, setPencil] = useState<boolean>(false);

  useEffect(() => {
    setValues(round.clues);
    setNotes({});
    setChosen(Math.max(0, round.clues.indexOf(0)));
    setPencil(false);
  }, [round]);

  useEffect(() => {
    configureStage({
      total: rounds.length,
      question: round.pictured ? "כל חיה פעם אחת!" : "כל מספר פעם אחת!",
      source:
        round.size > 4
          ? "בכל שורה, טור ומלבן עבה — מצב עיפרון רושם אפשרויות קטנות"
          : "בכל שורה, בכל טור ובכל ריבוע עבה",
      hasHint: true,
    });
  }, [round.pictured, round.size, rounds.length, configureStage]);

  const shown = solved ? round.full : values;

  const clashing = useMemo(() => {
    const s = new Set<number>();
    for (let c = 0; c < shown.length; c++) {
      if (shown[c] === 0) continue;
      if (round.around[c]!.some((p) => shown[p] === shown[c])) s.add(c);
    }
    return s;
  }, [shown, round.around]);

  const hintCell = useMemo(() => {
    if (!hintActive || solved) return -1;
    const wrong = values.findIndex((v, i) => v !== 0 && v !== round.full[i]);
    if (wrong >= 0) return wrong;
    const single = values.findIndex((v, i) => {
      if (v !== 0) return false;
      let bits = (2 << round.size) - 2;
      for (const p of round.around[i]!) bits &= ~(1 << values[p]!);
      return popcount(bits) === 1;
    });
    return single >= 0 ? single : values.indexOf(0);
  }, [hintActive, solved, values, round]);

  const writeNumber = (num: number, cell = chosen) => {
    if (solved || round.clues[cell] !== 0) return;
    dismissHint();
    setChosen(cell);
    if (pencil && num !== 0) {
      if (values[cell] !== 0) return;
      const cur = new Set(notes[cell] ?? []);
      if (cur.has(num)) cur.delete(num);
      else cur.add(num);
      setNotes({ ...notes, [cell]: Array.from(cur).sort((a, b) => a - b) });
      return;
    }

    const next = [...values];
    next[cell] = next[cell] === num ? 0 : num;
    setValues(next);
    const nextNotes = { ...notes };
    delete nextNotes[cell];
    for (const p of round.around[cell]!) {
      if (nextNotes[p]) {
        nextNotes[p] = nextNotes[p]!.filter((x) => x !== num);
      }
    }
    setNotes(nextNotes);

    if (!next.includes(0)) {
      const ok = next.every((v, i) => v === round.full[i]);
      submitAnswer(ok, {
        completionSpeech: ok ? "הסודוקו מלא!" : undefined,
      });
    }
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 12,
        width: "100%",
      }}
    >
      {/* Sudoku Grid */}
      <div
        dir="ltr"
        style={{
          width: "min(90vw, 370px)",
          aspectRatio: "1 / 1",
          background: "#173836",
          padding: 4,
          borderRadius: 14,
          display: "grid",
          gridTemplateColumns: `repeat(${round.size}, minmax(0, 1fr))`,
          gridTemplateRows: `repeat(${round.size}, minmax(0, 1fr))`,
        }}
      >
        {shown.map((val, cell) => {
          const x = cell % round.size;
          const y = Math.floor(cell / round.size);
          const isClue = round.clues[cell] !== 0;
          const isSel = !solved && chosen === cell;
          const isHint = hintCell === cell;
          const isClash = !solved && clashing.has(cell);
          const cellNotes = notes[cell] ?? [];

          return (
            <button
              key={cell}
              type="button"
              disabled={solved}
              data-destination={
                !solved && !isClue && (!pencil || !val)
                  ? String(cell)
                  : undefined
              }
              onClick={() => setChosen(cell)}
              style={{
                background: isHint
                  ? "#FFE599"
                  : isClash
                    ? "#FFD7CD"
                    : isSel
                      ? "#D3F2EC"
                      : isClue
                        ? "#F5F1E6"
                        : "#FFFFFF",
                borderTop:
                  y % round.high === 0
                    ? "2.5px solid #173836"
                    : "0.5px solid #B9C8C5",
                borderLeft:
                  x % round.wide === 0
                    ? "2.5px solid #173836"
                    : "0.5px solid #B9C8C5",
                borderRight:
                  x === round.size - 1
                    ? "2.5px solid #173836"
                    : "0.5px solid #B9C8C5",
                borderBottom:
                  y === round.size - 1
                    ? "2.5px solid #173836"
                    : "0.5px solid #B9C8C5",
                padding: 2,
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
                fontWeight: isClue ? 900 : 700,
                color: isClash ? "#B52F1E" : isClue ? "#173836" : "#1D6B63",
                fontSize: round.size === 9 ? "1.05rem" : "1.3rem",
                cursor: solved ? "default" : "pointer",
              }}
            >
              {val > 0 ? (
                round.pictured ? (
                  <ArtImage
                    stem={SUDOKU_ANIMALS[val - 1]!.pic}
                    style={{
                      width: "80%",
                      height: "80%",
                      objectFit: "contain",
                    }}
                  />
                ) : (
                  val
                )
              ) : cellNotes.length > 0 ? (
                <span
                  style={{
                    fontSize: "0.62rem",
                    color: "#526A67",
                    lineHeight: 1.05,
                    wordBreak: "break-all",
                  }}
                >
                  {cellNotes.join(" ")}
                </span>
              ) : null}
            </button>
          );
        })}
      </div>

      {/* Input Pad */}
      {!solved && (
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            gap: 8,
            alignItems: "center",
          }}
        >
          <div
            dir="ltr"
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 8,
              justifyContent: "center",
            }}
          >
            {Array.from({ length: round.size }, (_, i) => {
              const num = i + 1;
              const isHintNum = hintCell >= 0 && round.full[hintCell] === num;
              return (
                <button
                  key={num}
                  type="button"
                  {...drag(
                    (cell) => writeNumber(num, Number(cell)),
                    round.pictured ? "img" : undefined,
                  )}
                  onClick={() =>
                    writeNumber(num, isHintNum ? hintCell : chosen)
                  }
                  style={{
                    width: 52,
                    height: 52,
                    borderRadius: 12,
                    background: isHintNum ? "#FFF4D1" : "#FFFFFF",
                    border: isHintNum
                      ? "3px solid #E79D13"
                      : "2px solid #C8D6D3",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontWeight: 800,
                    fontSize: "1.2rem",
                    cursor: "pointer",
                  }}
                >
                  {round.pictured ? (
                    <ArtImage
                      stem={SUDOKU_ANIMALS[num - 1]!.pic}
                      style={{ width: 36, height: 36, objectFit: "contain" }}
                    />
                  ) : (
                    num
                  )}
                </button>
              );
            })}
          </div>

          <div style={{ display: "flex", gap: 10 }}>
            {round.size > 4 && (
              <button
                type="button"
                className="choice-btn"
                style={{
                  background: pencil ? "#FFD86B" : undefined,
                  fontWeight: 800,
                }}
                onClick={() => setPencil((p) => !p)}
              >
                ✏️ עיפרון {pencil ? "(פעיל)" : ""}
              </button>
            )}
            <button
              type="button"
              className="choice-btn"
              onClick={() => writeNumber(0)}
            >
              ⌫ מוחקים
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * EXPORTED DISPATCHER FOR BATCH 5 (12 GAMES)
 * ========================================================================== */

export default function PuzzlesMazesBoardsEngine(props: GameEngineProps) {
  switch (props.card.id) {
    case "DIRECTION_ODD":
      return <DirectionOddGame {...props} />;
    case "RIVER_CROSSING":
      return <RiverCrossingGame {...props} />;
    case "TOWER_OF_HANOI":
      return <TowerOfHanoiGame {...props} />;
    case "MAGIC_SQUARES":
      return <MagicSquaresGame {...props} />;
    case "MATCHSTICKS":
      return <MatchsticksGame {...props} />;
    case "SYMMETRY":
      return <SymmetryGame {...props} />;
    case "MAZE":
      return <MazeBoardGame props={props} gyro={false} />;
    case "GYRO_MAZE":
      return <MazeBoardGame props={props} gyro={true} />;
    case "CHESS":
      return <StrategyBoardGame props={props} chess={true} />;
    case "CHECKERS":
      return <StrategyBoardGame props={props} chess={false} />;
    case "PEG_SOLITAIRE":
      return <PegSolitaireGame {...props} />;
    case "SUDOKU":
      return <SudokuGame {...props} />;
    default:
      return null;
  }
}
