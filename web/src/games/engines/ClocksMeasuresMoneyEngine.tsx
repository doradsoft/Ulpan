"use client";

import { ArtImage } from "@/components/ArtImage";
import { FlipBook } from "@/components/FlipBook";
import { KeepPlaces } from "@/components/KeepPlaces";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import { ChoiceButton } from "@/games/engines/ChoiceButton";
import type { GameEngineProps } from "@/games/types";
import type React from "react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import {
  clockInstruction,
  clockReading,
  dialInstructions,
} from "./clockReading";
import { drag } from "./drag";
import { useSettledAnswer } from "./useSettledAnswer";

/* ============================================================================
 * SHARED HELPERS (LEVEL INDEX, RANDOM, TIME WORDS, SHEKELS)
 * ========================================================================== */

function levelIdx(level: Level): number {
  return level;
}

function randInt(min: number, max: number): number {
  return min + Math.floor(Math.random() * (max - min + 1));
}

function pickOne<T>(arr: readonly T[]): T {
  return arr[Math.floor(Math.random() * arr.length)] as T;
}

function clockMod720(m: number): number {
  return ((m % 720) + 720) % 720;
}

function clockHour12(minutes: number): number {
  const m = clockMod720(minutes);
  return ((Math.floor(m / 60) + 11) % 12) + 1;
}

function clockMinute(minutes: number): number {
  return ((minutes % 60) + 60) % 60;
}

function clockDigital12(minutes: number): string {
  const h = clockHour12(minutes);
  const m = clockMinute(minutes);
  return `${h}:${String(m).padStart(2, "0")}`;
}

function dayTimeText(minutes: number, full: boolean): string {
  const mNorm = ((minutes % 1440) + 1440) % 1440;
  const h24 = Math.floor(mNorm / 60);
  const min = mNorm % 60;
  if (full) {
    return `${String(h24).padStart(2, "0")}:${String(min).padStart(2, "0")}`;
  }
  const h12 = ((h24 + 11) % 12) + 1;
  return `${h12}:${String(min).padStart(2, "0")}`;
}

function durationWords(minutes: number): string {
  const exact: Record<number, string> = {
    15: "רבע שעה",
    30: "חצי שעה",
    45: "שלושת רבעי שעה",
    60: "שעה",
    75: "שעה ורבע",
    90: "שעה וחצי",
    120: "שעתיים",
    150: "שעתיים וחצי",
    180: "שלוש שעות",
  };
  if (exact[minutes]) return exact[minutes];
  const rem = minutes % 60;
  if (minutes < 60) return `${rem} דקות`;
  if (minutes < 120) return `שעה ו־${rem} דקות`;
  return `שעתיים ו־${rem} דקות`;
}

function moneyText(agorot: number): string {
  if (agorot < 100) return `${agorot}\u00A0אג׳`;
  return agorot % 100 === 0
    ? `₪${Math.floor(agorot / 100)}`
    : `₪${Math.floor(agorot / 100)}.${String(agorot % 100).padStart(2, "0")}`;
}

const MONEY_COINS = [10, 50, 100, 200, 500, 1000] as const;
const MONEY_NOTES = [2000, 5000, 10000, 20000] as const;
const MONEY_CASH = [...MONEY_COINS, ...MONEY_NOTES] as const;

function fewestCash(sum: number): number[] {
  let rest = sum;
  const pieces: number[] = [];
  for (let i = MONEY_CASH.length - 1; i >= 0; i--) {
    const piece = MONEY_CASH[i] as number;
    while (rest >= piece) {
      pieces.push(piece);
      rest -= piece;
    }
  }
  return pieces;
}

function MoneyBadge({
  agorot,
  size = 54,
}: {
  agorot: number;
  size?: number;
}) {
  const isNote = agorot >= 2000;
  if (isNote) {
    const noteColors: Record<number, { bg: string; border: string }> = {
      2000: { bg: "#C9483B", border: "#8E2B20" },
      5000: { bg: "#3B9B59", border: "#216A38" },
      10000: { bg: "#D59528", border: "#986411" },
      20000: { bg: "#2E7AC2", border: "#1B4E82" },
    };
    const palette = noteColors[agorot] ?? { bg: "#3B9B59", border: "#216A38" };
    const w = Math.round(size * 1.48);
    const h = Math.round(size * 0.84);
    return (
      <div
        dir="ltr"
        style={{
          width: w,
          height: h,
          borderRadius: 10,
          background: palette.bg,
          border: `3px solid ${palette.border}`,
          color: "#FFFFFF",
          display: "inline-flex",
          alignItems: "center",
          justifyContent: "center",
          fontWeight: 800,
          fontSize: Math.max(13, Math.round(size * 0.3)),
          boxShadow: "0 2px 5px rgba(0,0,0,0.16)",
          userSelect: "none",
        }}
      >
        {moneyText(agorot)}
      </div>
    );
  }
  const coinPalette =
    agorot === 1000
      ? { bg: "#F4D160", ring: "#AD8622", inner: "#E4E8EE" }
      : agorot === 100 || agorot === 200 || agorot === 500
        ? { bg: "#DCE3EC", ring: "#8996A6", inner: "#EFF3F8" }
        : { bg: "#E7BA5A", ring: "#A77A21", inner: "#F7DC94" };
  return (
    <div
      dir="ltr"
      style={{
        width: size,
        height: size,
        borderRadius: "50%",
        background: `radial-gradient(circle, ${coinPalette.inner} 48%, ${coinPalette.bg} 52%)`,
        border: `3px solid ${coinPalette.ring}`,
        color: "#1F2D3A",
        display: "inline-flex",
        alignItems: "center",
        justifyContent: "center",
        fontWeight: 800,
        fontSize: Math.max(11, Math.round(size * (agorot < 100 ? 0.25 : 0.3))),
        boxShadow: "0 2px 4px rgba(0,0,0,0.15)",
        userSelect: "none",
      }}
    >
      {moneyText(agorot)}
    </div>
  );
}

/* ============================================================================
 * 1. CLOCK (ANALOG CLOCK: READ, SET, HOURS, MINUTES, HANDS)
 * ========================================================================== */

type ClockMode = "read" | "set" | "hours" | "minutes" | "hands";

interface ClockLesson {
  mode: ClockMode;
  step: number;
  target: number; // minutes 0..719
  start: number;
  choices: number[];
  pieces: number[];
}

function dealClockLessons(level: Level): ClockLesson[] {
  const li = levelIdx(level);
  const step = ([60, 60, 15, 5] as const)[li] ?? 60;
  const blanks = ([3, 3, 6, 12] as const)[li] ?? 3;
  const hours = shuffleArray([0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]);
  const marks = shuffleArray([0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11]);
  const quarters = [0, 15, 30, 45];
  let mins: number[];
  if (step === 60) {
    mins = new Array(8).fill(0);
  } else if (step === 15) {
    const q1 = shuffleArray(quarters);
    const q2 = shuffleArray(quarters);
    mins = q1.flatMap((v, idx) => [v, q2[idx] ?? 0]);
  } else {
    const nonQ = shuffleArray([5, 10, 20, 25, 35, 40, 50, 55]);
    const mixed = randInt(0, 2);
    mins = shuffleArray([
      ...nonQ.slice(0, 8 - mixed),
      ...shuffleArray(quarters).slice(0, mixed),
    ]);
  }

  const spare = hours.slice(8);
  const handSteps: number[] = [];
  for (let m = step; m < 60; m += step) handSteps.push(m);
  const handMinutes = step === 60 ? [0, 0] : shuffleArray(handSteps);

  const readDistractors = (time: number): number[] => {
    const nearby = Math.random() < 0.5 ? 60 : -60;
    let changes: number[];
    if (step === 60) {
      changes = [0, nearby, pickOne([-180, -120, 120, 180])];
    } else {
      const sign1 = Math.random() < 0.5 ? step : -step;
      const sign2 = Math.random() < 0.5 ? step : -step;
      changes = pickOne([
        [0, nearby, step, -step],
        [0, nearby, step, 2 * step],
        [0, nearby, -step, -2 * step],
        [0, nearby, nearby + sign1, sign2],
        [0, 60, -60, sign1],
      ]);
    }
    return shuffleArray(changes).map((c) => clockMod720(time + c));
  };

  const groups: ClockLesson[][] = [];
  for (let g = 0; g < 4; g++) {
    const h0 = hours[2 * g] ?? 0;
    const h1 = hours[2 * g + 1] ?? 1;
    const m0 = mins[2 * g] ?? 0;
    const m1 = mins[2 * g + 1] ?? 0;
    const t0 = clockMod720(h0 * 60 + m0);
    const t1 = clockMod720(h1 * 60 + m1);

    const readLesson: ClockLesson = {
      mode: "read",
      step,
      target: t0,
      start: t0,
      choices: readDistractors(t0),
      pieces: [],
    };

    const startHour = (h1 + randInt(1, 11)) % 12;
    const candMins: number[] = [];
    for (let m = 0; m < 60; m += step) {
      if (m !== m1) candMins.push(m);
    }
    const startMin = candMins.length > 0 ? pickOne(candMins) : 0;
    const setLesson: ClockLesson = {
      mode: "set",
      step,
      target: t1,
      start: clockMod720(startHour * 60 + startMin),
      choices: [],
      pieces: [],
    };

    let checkpoint: ClockLesson;
    if (g === 0 || g === 2) {
      const pcs =
        g === 0 ? marks.slice(0, blanks) : marks.slice(12 - blanks, 12);
      checkpoint = {
        mode: g === 0 || step === 60 ? "hours" : "minutes",
        step,
        target: t1,
        start: t1,
        choices: [],
        pieces: shuffleArray(pcs),
      };
    } else {
      const hm = handMinutes[Math.floor(g / 2)] ?? 0;
      let spIdx = spare.findIndex(
        (sh) => (Math.floor(hm / 5) - sh + 12) % 12 >= 2,
      );
      if (spIdx < 0) spIdx = 0;
      const chosenHour = spare.splice(spIdx, 1)[0] ?? 3;
      const target = clockMod720(chosenHour * 60 + hm);
      checkpoint = {
        mode: "hands",
        step,
        target,
        start: target,
        choices: [],
        pieces: shuffleArray([0, 1]), // 0 = short (hours), 1 = long (minutes)
      };
    }

    const pair =
      li >= 2 && Math.random() < 0.5
        ? [setLesson, readLesson]
        : [readLesson, setLesson];
    groups.push([...pair, checkpoint]);
  }
  const finalGroups = li >= 2 ? shuffleArray(groups) : groups;
  return finalGroups.flat();
}

function clockTip(lesson: ClockLesson): string {
  switch (lesson.mode) {
    case "read":
      if (lesson.step === 60) return "בשעה עגולה המחוג הארוך מצביע על 12";
      return lesson.step === 5
        ? "בין כל שתי שנתות עבות יש חמש דקות"
        : "בין כל שני מספרים סמוכים יש חמש דקות";
    case "set":
      return lesson.step === 60
        ? "הזיזו את המחוג הקצר לשעה המבוקשת"
        : "סובבו את המחוגים או כוונו בעזרת הכפתורים";
    case "hours":
      return "השעה 12 למעלה, והשעות מתקדמות בכיוון השעון";
    case "minutes":
      return "הדקות מתחילות למעלה ומתקדמות בחמישיות";
    case "hands":
      return "המחוג הקצר מראה שעות והארוך מראה דקות";
  }
}

function AnalogClockGame(props: GameEngineProps) {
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

  const lessons = useMemo(
    () =>
      DealHistory.dealFresh(
        `CLOCK:${level}:${dealNonce}`,
        (d) => `${d[0]?.mode}:${d[0]?.target}`,
        () => dealClockLessons(level),
      ),
    [level, dealNonce],
  );

  const lesson = lessons[stage] ?? lessons[0];
  const [time, setTime] = useState<number>(lesson?.start ?? 0);
  const [placed, setPlaced] = useState<number[]>([]);
  const [selectedPiece, setSelectedPiece] = useState<number | null>(null);
  const svgRef = useRef<SVGSVGElement | null>(null);
  const dragHandRef = useRef<"hour" | "minute" | null>(null);
  const clockCorrect =
    lesson?.mode === "set" && clockMod720(time) === clockMod720(lesson.target);
  const checkClock = () =>
    submitAnswer(clockCorrect, {
      completionSpeech: clockReading(lesson.target),
    });
  useSettledAnswer(lesson, time, !solved && clockCorrect, checkClock);

  useEffect(() => {
    if (!lesson) return;
    setTime(lesson.start);
    setPlaced([]);
    setSelectedPiece(lesson.pieces[0] ?? null);
  }, [lesson]);

  useEffect(() => {
    if (!lesson) return;
    const target = clockReading(lesson.target);
    const question =
      lesson.mode === "set" || lesson.mode === "hands"
        ? `${dialInstructions[lesson.mode].text}: ${target.text} (${clockDigital12(lesson.target)})`
        : dialInstructions[lesson.mode].text;
    configureStage({
      total: lessons.length,
      question,
      questionReading:
        lesson.mode === "set" || lesson.mode === "hands"
          ? clockInstruction(
              lesson.mode === "set" ? "setting" : "hands",
              target,
            )
          : dialInstructions[lesson.mode],
      source: clockTip(lesson),
      hasHint: true,
    });
  }, [lesson, lessons.length, configureStage]);

  if (!lesson) return null;

  const displayTime = solved ? lesson.target : time;
  const hourAngle = displayTime / 2;
  const minuteAngle = clockMinute(displayTime) * 6;

  const updatePointerAngle = (clientX: number, clientY: number) => {
    if (solved || lesson.mode !== "set" || !svgRef.current) return;
    const rect = svgRef.current.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top + rect.height / 2;
    const dx = clientX - cx;
    const dy = clientY - cy;
    const dist = Math.hypot(dx, dy) / (rect.width / 2);
    if (dist < 0.08) return;
    const deg = ((Math.atan2(dx, -dy) * 180) / Math.PI + 360) % 360;
    if (!dragHandRef.current) {
      dragHandRef.current =
        lesson.step === 60 || dist < 0.52 ? "hour" : "minute";
    }
    dismissHint();
    if (dragHandRef.current === "hour") {
      const hSlot = Math.round(deg / 30) % 12;
      const curMin = clockMinute(time);
      setTime(clockMod720(hSlot * 60 + curMin));
    } else {
      const snappedMin =
        (Math.round(deg / (6 * lesson.step)) * lesson.step) % 60;
      const curH = Math.floor(clockMod720(time) / 60);
      setTime(clockMod720(curH * 60 + snappedMin));
    }
  };

  const shiftSetTime = (deltaMin: number) => {
    if (solved || lesson.mode !== "set") return;
    dismissHint();
    setTime((prev) => clockMod720(prev + deltaMin));
  };

  const placeSlot = (mark: number, piece = selectedPiece) => {
    if (solved || piece === null || placed.includes(piece)) return;
    dismissHint();
    if (lesson.mode === "hours" || lesson.mode === "minutes") {
      if (placed.includes(mark) || !lesson.pieces.includes(mark)) return;
      if (piece === mark) {
        const next = [...placed, mark];
        setPlaced(next);
        const rem = lesson.pieces.filter((p) => !next.includes(p));
        setSelectedPiece(rem[0] ?? null);
        if (next.length === lesson.pieces.length) {
          submitAnswer(true, { completionSpeech: clockReading(lesson.target) });
        }
      } else {
        submitAnswer(false);
      }
    } else if (lesson.mode === "hands") {
      // 0 = short hour hand, 1 = long minute hand
      const expectedMark =
        piece === 0
          ? clockHour12(lesson.target) % 12
          : Math.floor(clockMinute(lesson.target) / 5);
      if (mark === expectedMark) {
        const next = [...placed, piece];
        setPlaced(next);
        const rem = lesson.pieces.filter((p) => !next.includes(p));
        setSelectedPiece(rem[0] ?? null);
        if (next.length === lesson.pieces.length) {
          submitAnswer(true, { completionSpeech: clockReading(lesson.target) });
        }
      } else {
        submitAnswer(false);
      }
    }
  };

  const showHourHand = lesson.mode !== "hands" || solved || placed.includes(0);
  const showMinuteHand =
    lesson.mode !== "hands" || solved || placed.includes(1);

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexWrap: "wrap",
        gap: 18,
        alignItems: "center",
        justifyContent: "center",
        width: "100%",
      }}
    >
      {/* Analog Clock Face (physical LTR clockwise dial) */}
      <div dir="ltr" style={{ flex: "0 0 auto" }}>
        <svg
          ref={svgRef}
          viewBox="-120 -120 240 240"
          style={{
            width: "min(76vw, 310px)",
            height: "min(76vw, 310px)",
            touchAction: lesson.mode === "set" ? "none" : "manipulation",
            cursor: lesson.mode === "set" && !solved ? "grab" : "default",
            userSelect: "none",
          }}
          onPointerDown={(e) => {
            if (lesson.mode !== "set" || solved) return;
            dragHandRef.current = null;
            e.currentTarget.setPointerCapture(e.pointerId);
            updatePointerAngle(e.clientX, e.clientY);
          }}
          onPointerMove={(e) => {
            if (e.buttons === 0 || lesson.mode !== "set") return;
            updatePointerAngle(e.clientX, e.clientY);
          }}
          onPointerUp={() => {
            dragHandRef.current = null;
          }}
          aria-label="שעון מחוגים"
        >
          <circle cx="0" cy="0" r="114" fill="#173836" />
          <circle cx="0" cy="0" r="110" fill="#1D6B63" />
          <circle
            cx="0"
            cy="0"
            r="102"
            fill="#FFFDF6"
            stroke="#D8A94B"
            strokeWidth="4"
          />

          {/* 60 Minute/Hour ticks */}
          {Array.from({ length: 60 }, (_, i) => {
            const rad = ((i * 6 - 90) * Math.PI) / 180;
            const major = i % 5 === 0;
            const r1 = major ? 90 : 94;
            const r2 = 98;
            return (
              <line
                key={i}
                x1={Math.cos(rad) * r1}
                y1={Math.sin(rad) * r1}
                x2={Math.cos(rad) * r2}
                y2={Math.sin(rad) * r2}
                stroke={major ? "#173836" : "#9BB2AE"}
                strokeWidth={major ? 2.8 : 1.2}
                strokeLinecap="round"
              />
            );
          })}

          {/* 12 Numeral / Slot Marks */}
          {Array.from({ length: 12 }, (_, mark) => {
            const rad = ((mark * 30 - 90) * Math.PI) / 180;
            const x = Math.cos(rad) * 74;
            const y = Math.sin(rad) * 74;
            const isPieceSlot =
              (lesson.mode === "hours" || lesson.mode === "minutes") &&
              lesson.pieces.includes(mark) &&
              !placed.includes(mark) &&
              !solved;
            const isHandTargetSlot = lesson.mode === "hands" && !solved;
            const showsNum =
              lesson.mode === "hours" || lesson.mode === "minutes"
                ? !lesson.pieces.includes(mark) ||
                  placed.includes(mark) ||
                  hintActive ||
                  solved
                : lesson.step > 5 || hintActive || solved;
            const label =
              lesson.mode === "minutes"
                ? String(mark * 5).padStart(2, "0")
                : String(mark === 0 ? 12 : mark);
            const hintedSlot =
              hintActive &&
              !solved &&
              ((isPieceSlot && selectedPiece === mark) ||
                (isHandTargetSlot &&
                  selectedPiece !== null &&
                  mark ===
                    (selectedPiece === 0
                      ? clockHour12(lesson.target) % 12
                      : Math.floor(clockMinute(lesson.target) / 5))));

            return (
              <g
                key={mark}
                data-destination={
                  isPieceSlot || isHandTargetSlot ? String(mark) : undefined
                }
                onClick={() => {
                  if (isPieceSlot || isHandTargetSlot) placeSlot(mark);
                }}
                style={{
                  cursor:
                    isPieceSlot || isHandTargetSlot ? "pointer" : "default",
                }}
              >
                {(isPieceSlot || isHandTargetSlot) && (
                  <circle
                    cx={x}
                    cy={y}
                    r={15}
                    fill={
                      hintedSlot
                        ? "#FFE599"
                        : isPieceSlot
                          ? "#EFF6F4"
                          : "transparent"
                    }
                    stroke={
                      hintedSlot
                        ? "#E79D13"
                        : isPieceSlot
                          ? "#1D6B63"
                          : "rgba(29,107,99,0.28)"
                    }
                    strokeWidth={hintedSlot ? 3 : 1.8}
                    strokeDasharray={isPieceSlot ? "3 2" : undefined}
                  />
                )}
                {showsNum && (
                  <text
                    x={x}
                    y={y + 5}
                    textAnchor="middle"
                    fontSize="15"
                    fontWeight="800"
                    fill={hintedSlot ? "#B56A00" : "#173836"}
                  >
                    {label}
                  </text>
                )}
              </g>
            );
          })}

          {/* Hint ghost hands in set mode */}
          {hintActive && lesson.mode === "set" && !solved && (
            <g opacity={0.35}>
              <line
                x1="0"
                y1="0"
                x2={Math.sin(((lesson.target / 2) * Math.PI) / 180) * 48}
                y2={-Math.cos(((lesson.target / 2) * Math.PI) / 180) * 48}
                stroke="#E79D13"
                strokeWidth="7"
                strokeLinecap="round"
              />
              <line
                x1="0"
                y1="0"
                x2={
                  Math.sin((clockMinute(lesson.target) * 6 * Math.PI) / 180) *
                  74
                }
                y2={
                  -Math.cos((clockMinute(lesson.target) * 6 * Math.PI) / 180) *
                  74
                }
                stroke="#E79D13"
                strokeWidth="4.5"
                strokeLinecap="round"
              />
            </g>
          )}

          {/* Hour Hand */}
          {showHourHand && (
            <line
              x1="0"
              y1="8"
              x2={Math.sin((hourAngle * Math.PI) / 180) * 48}
              y2={-Math.cos((hourAngle * Math.PI) / 180) * 48}
              stroke="#173836"
              strokeWidth="7"
              strokeLinecap="round"
            />
          )}

          {/* Minute Hand */}
          {showMinuteHand && (
            <line
              pointerEvents="none"
              x1="0"
              y1="10"
              x2={Math.sin((minuteAngle * Math.PI) / 180) * 74}
              y2={-Math.cos((minuteAngle * Math.PI) / 180) * 74}
              stroke="#D95338"
              strokeWidth="4.5"
              strokeLinecap="round"
            />
          )}

          <circle cx="0" cy="0" r="6" fill="#173836" />
          <circle cx="0" cy="0" r="2.5" fill="#FFD178" />
        </svg>
      </div>

      {/* Mode Controls */}
      <div
        style={{
          flex: "1 1 260px",
          maxWidth: 380,
          display: "flex",
          flexDirection: "column",
          gap: 10,
        }}
      >
        {lesson.mode === "read" && (
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
              gap: 10,
            }}
          >
            {lesson.choices.map((ch, idx) => {
              const isCorrect = ch === lesson.target;
              return (
                <ChoiceButton
                  key={`${ch}-${idx}`}
                  label={`${clockDigital12(ch)} · ${clockReading(ch).text}`}
                  onPreview={() => props.reader.speakReading(clockReading(ch))}
                  disabled={solved}
                  correct={solved && isCorrect}
                  selected={hintActive && isCorrect}
                  onSelect={() =>
                    submitAnswer(isCorrect, {
                      completionSpeech: clockReading(lesson.target),
                    })
                  }
                />
              );
            })}
          </div>
        )}

        {lesson.mode === "set" && (
          <div
            style={{
              display: "flex",
              flexDirection: "column",
              gap: 10,
              background: "#FFFDF6",
              border: "2px solid #DFD5BF",
              borderRadius: 16,
              padding: 14,
            }}
          >
            <button
              type="button"
              className="spoken-control"
              data-testid="clock-current-time"
              onClick={() =>
                props.reader.speakReading(clockReading(displayTime))
              }
              style={{
                background: "transparent",
                color: "inherit",
                fontFamily: "inherit",
                border: "none",
                textAlign: "center",
                fontWeight: 800,
                fontSize: "1.2rem",
              }}
            >
              השעון מכוון ל־{" "}
              <span dir="ltr" style={{ color: "var(--teal)" }}>
                {clockDigital12(displayTime)}
              </span>
            </button>
            <div
              style={{
                display: "grid",
                gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
                gap: 8,
              }}
            >
              <button
                type="button"
                className="choice-btn"
                disabled={solved}
                onClick={() => shiftSetTime(60)}
              >
                + שעה
              </button>
              <button
                type="button"
                className="choice-btn"
                disabled={solved}
                onClick={() => shiftSetTime(-60)}
              >
                − שעה
              </button>
              {lesson.step < 60 && (
                <>
                  <button
                    type="button"
                    className="choice-btn"
                    disabled={solved}
                    onClick={() => shiftSetTime(lesson.step)}
                  >
                    + {lesson.step} דק׳
                  </button>
                  <button
                    type="button"
                    className="choice-btn"
                    disabled={solved}
                    onClick={() => shiftSetTime(-lesson.step)}
                  >
                    − {lesson.step} דק׳
                  </button>
                </>
              )}
            </div>
            {!solved && (
              <button
                type="button"
                className="choice-btn"
                style={{
                  background: "var(--teal)",
                  color: "#FFFFFF",
                  fontWeight: 800,
                }}
                onClick={checkClock}
              >
                בדיקת השעה
              </button>
            )}
          </div>
        )}

        {(lesson.mode === "hours" || lesson.mode === "minutes") && !solved && (
          <div
            style={{
              display: "flex",
              flexDirection: "column",
              gap: 8,
              background: "#FFFDF6",
              border: "2px solid #DFD5BF",
              borderRadius: 16,
              padding: 12,
            }}
          >
            <div style={{ fontWeight: 700, textAlign: "center" }}>
              בחרו מספר והקישו על מקומו בשעון:
            </div>
            <div
              style={{
                display: "flex",
                flexWrap: "wrap",
                gap: 8,
                justifyContent: "center",
              }}
            >
              <KeepPlaces>
                {lesson.pieces
                  .filter((p) => !placed.includes(p))
                  .map((p) => {
                    const lbl =
                      lesson.mode === "minutes"
                        ? String(p * 5).padStart(2, "0")
                        : String(p === 0 ? 12 : p);
                    const active = selectedPiece === p;
                    return (
                      <button
                        key={p}
                        type="button"
                        {...drag((mark) => placeSlot(Number(mark), p))}
                        onClick={() => setSelectedPiece(p)}
                        style={{
                          minWidth: 46,
                          height: 44,
                          borderRadius: 12,
                          border: active
                            ? "3px solid #E79D13"
                            : "2px solid #C8D6D3",
                          background: active ? "#FFF4D1" : "#FFFFFF",
                          fontWeight: 800,
                          fontSize: "1.05rem",
                          cursor: "pointer",
                        }}
                      >
                        {lbl}
                      </button>
                    );
                  })}
              </KeepPlaces>
            </div>
          </div>
        )}

        {lesson.mode === "hands" && !solved && (
          <div
            style={{
              display: "flex",
              flexDirection: "column",
              gap: 8,
              background: "#FFFDF6",
              border: "2px solid #DFD5BF",
              borderRadius: 16,
              padding: 12,
            }}
          >
            <div style={{ fontWeight: 700, textAlign: "center" }}>
              בחרו מחוג והקישו על השעה או הדקה המתאימה בשעון:
            </div>
            <div style={{ display: "flex", gap: 10, justifyContent: "center" }}>
              <KeepPlaces>
                {lesson.pieces
                  .filter((p) => !placed.includes(p))
                  .map((p) => {
                    const active = selectedPiece === p;
                    return (
                      <button
                        key={p}
                        type="button"
                        {...drag((mark) => placeSlot(Number(mark), p))}
                        onClick={() => setSelectedPiece(p)}
                        style={{
                          padding: "10px 16px",
                          borderRadius: 12,
                          border: active
                            ? "3px solid #E79D13"
                            : "2px solid #C8D6D3",
                          background: active ? "#FFF4D1" : "#FFFFFF",
                          fontWeight: 800,
                          color: p === 0 ? "#173836" : "#D95338",
                          cursor: "pointer",
                        }}
                      >
                        {p === 0 ? "מחוג קצר (שעות)" : "מחוג ארוך (דקות)"}
                      </button>
                    );
                  })}
              </KeepPlaces>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

/* ============================================================================
 * 2. DIGITAL_CLOCK (12H/24H SETTING & 7-SEGMENT LED DIGIT FIXING)
 * ========================================================================== */

const SEG_DIGITS: readonly ReadonlySet<string>[] = [
  new Set(["a", "b", "c", "d", "e", "f"]), // 0
  new Set(["b", "c"]), // 1
  new Set(["a", "b", "d", "e", "g"]), // 2
  new Set(["a", "b", "c", "d", "g"]), // 3
  new Set(["b", "c", "f", "g"]), // 4
  new Set(["a", "c", "d", "f", "g"]), // 5
  new Set(["a", "c", "d", "e", "f", "g"]), // 6
  new Set(["a", "b", "c"]), // 7
  new Set(["a", "b", "c", "d", "e", "f", "g"]), // 8
  new Set(["a", "b", "c", "d", "f", "g"]), // 9
];

const SEG_VARIANTS: Record<number, ReadonlySet<string>> = {
  6: new Set(["c", "d", "e", "f", "g"]),
  7: new Set(["a", "b", "c", "f"]),
  9: new Set(["a", "b", "c", "f", "g"]),
};

const ALL_SEGMENTS = ["a", "b", "c", "d", "e", "f", "g"] as const;

function setEquals(a: ReadonlySet<string>, b: ReadonlySet<string>): boolean {
  if (a.size !== b.size) return false;
  for (const x of a) if (!b.has(x)) return false;
  return true;
}

function segmentMatchesDigit(lit: ReadonlySet<string>, digit: number): boolean {
  const std = SEG_DIGITS[digit];
  if (std && setEquals(lit, std)) return true;
  const alt = SEG_VARIANTS[digit];
  return Boolean(alt && setEquals(lit, alt));
}

function dayTimeDigits(minutes: number, full: boolean): (number | null)[] {
  const mNorm = ((minutes % 1440) + 1440) % 1440;
  const h24 = Math.floor(mNorm / 60);
  const min = mNorm % 60;
  const shownH = full ? h24 : ((h24 + 11) % 12) + 1;
  return [
    full || shownH >= 10 ? Math.floor(shownH / 10) : null,
    shownH % 10,
    Math.floor(min / 10),
    min % 10,
  ];
}

type DigitalStep =
  | {
      kind: "setting";
      targetMinutes: number;
      full: boolean;
      step: number;
      sign24Minutes: number | null;
      startMinutes: number;
    }
  | {
      kind: "fixing";
      targetMinutes: number;
      full: boolean;
      dead: number[];
    };

function turnDayHour(minutes: number, full: boolean, by: number): number {
  const cycle = full ? 1440 : 720;
  const base = full ? 0 : 360;
  return base + ((((minutes - base + by * 60) % cycle) + cycle) % cycle);
}

function turnDayMinute(minutes: number, by: number): number {
  const h = Math.floor(minutes / 60);
  const m = minutes % 60;
  return h * 60 + ((((m + by) % 60) + 60) % 60);
}

function dealDigitalSteps(level: Level): DigitalStep[] {
  const hours = shuffleArray([6, 7, 8, 9, 10, 11, 12, 13, 14, 15, 16, 17]);
  const makeSetting = (
    targetMinutes: number,
    full: boolean,
    step: number,
    sign24Minutes: number | null = null,
  ): DigitalStep => {
    const hShift = pickOne([-3, -2, 2, 3]);
    const mShift = step === 30 ? 30 : pickOne([-4, -3, 3, 4]) * step;
    const startMinutes = turnDayMinute(
      turnDayHour(targetMinutes, full, hShift),
      mShift,
    );
    return {
      kind: "setting",
      targetMinutes,
      full,
      step,
      sign24Minutes,
      startMinutes,
    };
  };

  if (level === 2) {
    const late = shuffleArray([35, 40, 45, 50, 55]);
    const early = shuffleArray([5, 10, 20, 25]);
    return [
      makeSetting((hours[0] ?? 8) * 60 + 15, false, 5),
      {
        kind: "fixing",
        targetMinutes: (hours[1] ?? 9) * 60 + (early[0] ?? 10),
        full: false,
        dead: [1, 2],
      },
      makeSetting((hours[2] ?? 10) * 60 + (late[0] ?? 40), false, 5),
      {
        kind: "fixing",
        targetMinutes: (hours[3] ?? 11) * 60 + (late[1] ?? 45),
        full: false,
        dead: [1, 2, 3],
      },
      makeSetting((hours[4] ?? 12) * 60 + (early[1] ?? 20), false, 5),
    ];
  }

  if (level === 3) {
    const mins = shuffleArray([0, 5, 10, 15, 20, 25, 30, 35, 40, 45, 50, 55]);
    const sign24 = randInt(13, 23) * 60 + (mins[2] ?? 15);
    const target12 = 360 + ((sign24 - 360) % 720);
    return [
      makeSetting(randInt(14, 17) * 60 + (mins[0] ?? 5), true, 5),
      {
        kind: "fixing",
        targetMinutes: randInt(18, 23) * 60 + (mins[1] ?? 20),
        full: true,
        dead: [0, 1, 2],
      },
      makeSetting(target12, false, 5, sign24),
      makeSetting(0 * 60 + (mins[3] ?? 30), true, 5),
      {
        kind: "fixing",
        targetMinutes: randInt(19, 23) * 60 + (mins[4] ?? 45),
        full: true,
        dead: [0, 1, 2, 3],
      },
    ];
  }

  return [
    makeSetting((hours[0] ?? 7) * 60, false, 30),
    {
      kind: "fixing",
      targetMinutes: (hours[1] ?? 8) * 60,
      full: false,
      dead: [1],
    },
    makeSetting((hours[2] ?? 9) * 60 + 30, false, 30),
    {
      kind: "fixing",
      targetMinutes: (hours[3] ?? 10) * 60 + 30,
      full: false,
      dead: [1],
    },
    {
      kind: "fixing",
      targetMinutes: (hours[4] ?? 11) * 60 + pickOne([0, 30]),
      full: false,
      dead: [1, 2],
    },
  ];
}

function SevenSegmentDigit({
  lit,
  hintDiff,
  interactive,
  onToggle,
}: {
  lit: ReadonlySet<string>;
  hintDiff?: ReadonlySet<string>;
  interactive: boolean;
  onToggle?: (seg: string) => void;
}) {
  const segRects: Record<
    string,
    { x: number; y: number; w: number; h: number }
  > = {
    a: { x: 10, y: 4, w: 44, h: 9 },
    b: { x: 51, y: 12, w: 9, h: 36 },
    c: { x: 51, y: 54, w: 9, h: 36 },
    d: { x: 10, y: 89, w: 44, h: 9 },
    e: { x: 4, y: 54, w: 9, h: 36 },
    f: { x: 4, y: 12, w: 9, h: 36 },
    g: { x: 10, y: 46, w: 44, h: 9 },
  };
  return (
    <svg
      viewBox="0 0 64 102"
      style={{ width: 58, height: 92, userSelect: "none" }}
    >
      {ALL_SEGMENTS.map((seg) => {
        const r = segRects[seg]!;
        const isOn = lit.has(seg);
        const isHint = hintDiff?.has(seg) ?? false;
        const fill = isOn
          ? "#38F29B"
          : isHint
            ? "#E79D13"
            : interactive
              ? "rgba(255,255,255,0.16)"
              : "rgba(255,255,255,0.06)";
        return (
          <rect
            key={seg}
            x={r.x}
            y={r.y}
            width={r.w}
            height={r.h}
            rx={4}
            fill={fill}
            style={{ cursor: interactive ? "pointer" : "default" }}
            onClick={() => {
              if (interactive && onToggle) onToggle(seg);
            }}
          />
        );
      })}
    </svg>
  );
}

function DigitalClockGame(props: GameEngineProps) {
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

  const steps = useMemo(
    () =>
      DealHistory.dealFresh(
        `DIGITAL_CLOCK:${level}:${dealNonce}`,
        (d) => d.map((st) => `${st.kind}${st.targetMinutes}`).join(";"),
        () => dealDigitalSteps(level),
      ),
    [level, dealNonce],
  );

  const step = steps[stage] ?? steps[0];
  const [curMinutes, setCurMinutes] = useState<number>(0);
  const [litMap, setLitMap] = useState<Record<number, string[]>>({});

  useEffect(() => {
    if (!step) return;
    if (step.kind === "setting") {
      setCurMinutes(step.startMinutes);
    } else {
      const init: Record<number, string[]> = {};
      for (const slot of step.dead) init[slot] = [];
      setLitMap(init);
    }
  }, [step]);

  useEffect(() => {
    if (!step) return;
    const target = clockReading(step.targetMinutes, step.full);
    const sign = step.kind === "setting" ? step.sign24Minutes : null;
    const instruction =
      sign === null
        ? clockInstruction(step.kind, target)
        : clockInstruction("station", clockReading(sign, true, true));
    const question =
      step.kind === "fixing"
        ? `תקנו את השעון כך שיראה ${dayTimeText(step.targetMinutes, step.full)} (${target.text})`
        : step.sign24Minutes !== null
          ? `כוונו שעון של 12 שעות לפי שלט התחנה (${dayTimeText(step.sign24Minutes, true)})`
          : instruction.text;
    const source =
      step.kind === "fixing"
        ? "הקישו על קווי הספרות החסרות כדי להדליק או לכבות אותם"
        : "כוונו את השעות והדקות עד שהשעון יראה את השעה המבוקשת";
    configureStage({
      total: steps.length,
      question,
      questionReading: instruction,
      source,
      hasHint: true,
    });
  }, [step, steps.length, configureStage]);

  if (!step) return null;

  const sign = step.kind === "setting" ? step.sign24Minutes : null;
  const targetReading = clockReading(step.targetMinutes, step.full);
  const requested =
    sign === null ? targetReading : clockReading(sign, true, true);
  const targetDigits = dayTimeDigits(step.targetMinutes, step.full);

  const adjustSetting = (hours: boolean, dir: number) => {
    if (solved || step.kind !== "setting") return;
    dismissHint();
    const next = hours
      ? turnDayHour(curMinutes, step.full, dir)
      : turnDayMinute(curMinutes, dir * step.step);
    setCurMinutes(next);
    if (next === step.targetMinutes) {
      submitAnswer(true, {
        completionSpeech: targetReading,
      });
    }
  };

  const toggleSegment = (slot: number, seg: string) => {
    if (solved || step.kind !== "fixing") return;
    dismissHint();
    const cur = new Set(litMap[slot] ?? []);
    if (cur.has(seg)) cur.delete(seg);
    else cur.add(seg);
    const nextMap = { ...litMap, [slot]: Array.from(cur) };
    setLitMap(nextMap);

    const allRight = step.dead.every((sl) => {
      const s = new Set(nextMap[sl] ?? []);
      const d = targetDigits[sl];
      if (d === null || d === undefined) return s.size === 0;
      return segmentMatchesDigit(s, d);
    });
    if (allRight) {
      submitAnswer(true, {
        completionSpeech: targetReading,
      });
    }
  };

  const shownDigits =
    step.kind === "setting"
      ? dayTimeDigits(solved ? step.targetMinutes : curMinutes, step.full)
      : targetDigits;

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 16,
        width: "100%",
      }}
    >
      {/* Prompt Card */}
      <button
        className="spoken-control"
        type="button"
        data-testid="clock-requested-time"
        onClick={() => props.reader.speakReading(requested)}
        style={{
          fontFamily: "inherit",
          color: "inherit",
          background: "#FFF7DC",
          border: "2px solid #E7B84E",
          borderRadius: 16,
          padding: "10px 20px",
          fontWeight: 800,
          fontSize: "1.2rem",
          textAlign: "center",
        }}
      >
        {step.kind === "setting" && step.sign24Minutes !== null ? (
          <span>
            שלט התחנה (24 שעות):{" "}
            <strong dir="ltr" style={{ color: "var(--teal)" }}>
              {dayTimeText(step.sign24Minutes, true)}
            </strong>
          </span>
        ) : (
          <span>
            השעה המבוקשת:{" "}
            <strong style={{ color: "var(--teal)" }}>
              <SpokenText
                text={requested.text}
                highlight={props.reader.highlightFor(requested.text)}
              />
            </strong>
            {step.kind === "fixing" && (
              <span dir="ltr" style={{ marginInlineStart: 10 }}>
                ({dayTimeText(step.targetMinutes, step.full)})
              </span>
            )}
          </span>
        )}
      </button>

      {/* Digital LED Housing (physical LTR HH:MM) */}
      <div
        dir="ltr"
        style={{
          background: "#1B222A",
          border: "5px solid #3C4856",
          borderRadius: 24,
          padding: "18px 24px",
          display: "flex",
          alignItems: "center",
          gap: 10,
          boxShadow: "0 8px 20px rgba(0,0,0,0.22)",
        }}
      >
        {[0, 1, 2, 3].map((slot) => {
          const isDead =
            step.kind === "fixing" && step.dead.includes(slot) && !solved;
          const d = shownDigits[slot];
          const lit: ReadonlySet<string> = isDead
            ? new Set(litMap[slot] ?? [])
            : d !== null && d !== undefined
              ? (SEG_DIGITS[d] ?? new Set())
              : new Set();

          let hintDiff: Set<string> | undefined;
          if (hintActive && isDead) {
            const want: ReadonlySet<string> =
              d !== null && d !== undefined
                ? (SEG_DIGITS[d] ?? new Set())
                : new Set();
            hintDiff = new Set();
            for (const s of ALL_SEGMENTS) {
              if (want.has(s) !== lit.has(s)) hintDiff.add(s);
            }
          }

          return (
            <div
              key={slot}
              style={{ display: "flex", alignItems: "center", gap: 10 }}
            >
              <div
                style={{
                  padding: 4,
                  borderRadius: 10,
                  border: isDead
                    ? "2px dashed rgba(231,157,19,0.7)"
                    : "2px solid transparent",
                }}
              >
                <SevenSegmentDigit
                  lit={lit}
                  hintDiff={hintDiff}
                  interactive={isDead}
                  onToggle={(seg) => toggleSegment(slot, seg)}
                />
              </div>
              {slot === 1 && (
                <div
                  style={{
                    display: "flex",
                    flexDirection: "column",
                    gap: 16,
                    padding: "0 4px",
                  }}
                >
                  <span
                    style={{
                      width: 10,
                      height: 10,
                      borderRadius: "50%",
                      background: "#38F29B",
                    }}
                  />
                  <span
                    style={{
                      width: 10,
                      height: 10,
                      borderRadius: "50%",
                      background: "#38F29B",
                    }}
                  />
                </div>
              )}
            </div>
          );
        })}
      </div>

      {/* Setting +/- Buttons */}
      {step.kind === "setting" && !solved && (
        <div
          dir="ltr"
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(2, minmax(120px, 160px))",
            gap: 12,
          }}
        >
          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <button
              type="button"
              className="choice-btn"
              onClick={() => adjustSetting(true, 1)}
            >
              ▲ שעות +
            </button>
            <button
              type="button"
              className="choice-btn"
              onClick={() => adjustSetting(true, -1)}
            >
              ▼ שעות −
            </button>
          </div>
          <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
            <button
              type="button"
              className="choice-btn"
              onClick={() => adjustSetting(false, 1)}
            >
              ▲ דקות +{step.step}
            </button>
            <button
              type="button"
              className="choice-btn"
              onClick={() => adjustSetting(false, -1)}
            >
              ▼ דקות −{step.step}
            </button>
          </div>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 3 & 4. DIGITAL_DURATION & ANALOG_DURATION (JOURNEY STORIES)
 * ========================================================================== */

type MissingPart = "end" | "start" | "length";

interface JourneyStory {
  id: string;
  startName: string;
  lengths: string[];
  endName: string;
  picture: string;
  asks: Partial<Record<MissingPart, string>>;
}

const JOURNEY_STORIES: readonly JourneyStory[] = [
  {
    id: "train",
    startName: "הרכבת יוצאת",
    lengths: ["נוסעת"],
    endName: "הרכבת מגיעה",
    picture: "object_train",
    asks: { end: "מתי הרכבת תגיע?", length: "כמה זמן הרכבת נוסעת?" },
  },
  {
    id: "bread",
    startName: "הלחם נכנס לתנור",
    lengths: ["נאפה"],
    endName: "הלחם מוכן",
    picture: "object_bread",
    asks: { end: "מתי הלחם יהיה מוכן?", length: "כמה זמן הלחם נאפה?" },
  },
  {
    id: "ride",
    startName: "יוצאים לרכוב",
    lengths: ["רוכבים"],
    endName: "חוזרים הביתה",
    picture: "object_bicycle",
    asks: { end: "מתי חוזרים הביתה?", length: "כמה זמן רוכבים?" },
  },
  {
    id: "match",
    startName: "המשחק מתחיל",
    lengths: ["משחקים"],
    endName: "המשחק נגמר",
    picture: "object_ball",
    asks: { end: "מתי המשחק נגמר?", length: "כמה זמן משחקים?" },
  },
  {
    id: "book",
    startName: "מתחילים לקרוא",
    lengths: ["קוראים"],
    endName: "מסיימים לקרוא",
    picture: "object_book",
    asks: { end: "מתי מסיימים לקרוא?", length: "כמה זמן קוראים?" },
  },
];

const CANDLES_STORY: JourneyStory = {
  id: "candles",
  startName: "מתחילים להתכונן",
  lengths: ["מתכוננים"],
  endName: "מדליקים נרות",
  picture: "object_candle",
  asks: { start: "מתי מתחילים להתכונן?" },
};

const WAIT_STORY: JourneyStory = {
  id: "wait",
  startName: "מגיעים לתחנה",
  lengths: ["מחכים"],
  endName: "הרכבת יוצאת",
  picture: "object_train",
  asks: { length: "כמה זמן מחכים לרכבת?" },
};

const ERRAND_STORY: JourneyStory = {
  id: "errand",
  startName: "יוצאים מהבית",
  lengths: ["נוסעים", "קונים"],
  endName: "מסיימים לקנות",
  picture: "object_car",
  asks: { end: "מתי מסיימים לקנות?" },
};

interface JourneyRound {
  missing: MissingPart;
  story: JourneyStory;
  start: number;
  lengths: number[];
  step: number;
  full: boolean;
  from: number;
  to: number;
}

function makeJourney(
  missing: MissingPart,
  story: JourneyStory,
  start: number,
  lengths: number[],
  step: number,
  full = false,
  lead = 0,
): JourneyRound {
  const total = lengths.reduce((a, b) => a + b, 0);
  const end = start + total;
  const from = (Math.floor((start - 1) / 60) - lead) * 60;
  const to = Math.max(Math.floor(end / 60) + 1, Math.floor(from / 60) + 2) * 60;
  return { missing, story, start, lengths, step, full, from, to };
}

function dealJourneys(level: Level, analog: boolean): JourneyRound[] {
  const daily = shuffleArray([...JOURNEY_STORIES]);
  const five = (a: number, b: number) =>
    randInt(Math.floor(a / 5), Math.floor(b / 5)) * 5;
  const hr = (a: number, b: number) => randInt(a, b) * 60;

  if (analog && level === 3) {
    return [
      makeJourney(
        "end",
        daily[0]!,
        hr(8, 10) + five(25, 50),
        [five(65, 100)],
        5,
      ),
      makeJourney(
        "length",
        daily[1]!,
        hr(13, 15) + five(20, 50),
        [five(35, 55)],
        5,
      ),
      makeJourney(
        "start",
        CANDLES_STORY,
        hr(15, 16) + five(35, 55),
        [five(35, 80)],
        5,
      ),
      makeJourney(
        "end",
        ERRAND_STORY,
        hr(13, 15) + five(5, 50),
        [five(15, 25), five(35, 55)],
        5,
      ),
      makeJourney(
        "length",
        daily[2]!,
        hr(8, 10) + five(20, 50),
        [five(65, 95)],
        5,
      ),
    ];
  }

  if (level === 2) {
    const candles = hr(16, 18) + pickOne([15, 30, 45]);
    const getReady = pickOne([45, 75, 90]);
    return [
      makeJourney(
        "end",
        daily[0]!,
        hr(8, 11) + 45,
        [30],
        15,
        false,
        randInt(0, 1),
      ),
      makeJourney(
        "length",
        daily[1]!,
        hr(14, 16) + 15,
        [pickOne([45, 75])],
        15,
        false,
        randInt(0, 1),
      ),
      makeJourney(
        "start",
        CANDLES_STORY,
        candles - getReady,
        [getReady],
        15,
        false,
        randInt(0, 1),
      ),
      makeJourney(
        "length",
        daily[2]!,
        hr(9, 11) + 45,
        [pickOne([30, 90])],
        15,
        false,
        randInt(0, 1),
      ),
      makeJourney(
        "end",
        daily[3]!,
        hr(14, 16) + 30,
        [pickOne([45, 75])],
        15,
        false,
        randInt(0, 1),
      ),
    ];
  }

  if (level === 3) {
    const nonTrain = daily.find((s) => s.id !== "train") ?? daily[0]!;
    return [
      makeJourney(
        "length",
        WAIT_STORY,
        hr(14, 18) + five(40, 55),
        [five(20, 35)],
        5,
        true,
        0,
      ),
      makeJourney(
        "end",
        JOURNEY_STORIES[0]!,
        23 * 60 + five(35, 50),
        [five(30, 50)],
        5,
        true,
        0,
      ),
      makeJourney(
        "start",
        CANDLES_STORY,
        hr(16, 17) + five(5, 25),
        [five(35, 55)],
        5,
        true,
        0,
      ),
      makeJourney(
        "end",
        ERRAND_STORY,
        hr(14, 17) + five(5, 25),
        [five(15, 25), five(30, 40)],
        5,
        true,
        0,
      ),
      makeJourney(
        "length",
        nonTrain,
        hr(12, 16) + five(25, 50),
        [five(65, 85)],
        5,
        true,
        0,
      ),
    ];
  }

  const lens = shuffleArray([30, 90, 120]);
  return [
    makeJourney("end", daily[0]!, hr(8, 11), [60], 30, false, randInt(0, 1)),
    makeJourney(
      "length",
      daily[1]!,
      hr(14, 16),
      [lens[0]!],
      30,
      false,
      randInt(0, 1),
    ),
    makeJourney(
      "end",
      daily[2]!,
      hr(8, 10) + 30,
      [lens[1]!],
      30,
      false,
      randInt(0, 1),
    ),
    makeJourney(
      "length",
      daily[3]!,
      hr(14, 15) + 30,
      [lens[2]!],
      30,
      false,
      randInt(0, 1),
    ),
    makeJourney("end", daily[4]!, hr(15, 16), [30], 30, false, randInt(0, 1)),
  ];
}

function DurationGame({
  props,
  analog,
}: {
  props: GameEngineProps;
  analog: boolean;
}) {
  const {
    card,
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
        `${card.id}:${level}:${dealNonce}`,
        (d) => d.map((r) => `${r.story.id}${r.start}`).join(";"),
        () => dealJourneys(level, analog),
      ),
    [card.id, level, dealNonce, analog],
  );

  const round = rounds[stage] ?? rounds[0];
  const totalLen = round ? round.lengths.reduce((a, b) => a + b, 0) : 0;
  const endMin = round ? round.start + totalLen : 0;
  const anchor = round ? (round.missing === "start" ? endMin : round.start) : 0;
  const goal = round ? (round.missing === "start" ? round.start : endMin) : 0;

  const [at, setAt] = useState<number>(anchor);
  const [timer, setTimer] = useState<number>(0);

  useEffect(() => {
    setAt(anchor);
    setTimer(0);
  }, [anchor]);

  useEffect(() => {
    if (!round) return;
    const question = round.story.asks[round.missing] ?? card.subtitle;
    const source = analog
      ? round.missing === "length"
        ? "סובבו את המחוג משעת ההתחלה עד השעה שבשעון הסיום"
        : round.missing === "end"
          ? "כוונו את המחוג קדימה לפי הזמן שעבר"
          : "כוונו את המחוג אחורה לפי הזמן שעובר"
      : round.missing === "end"
        ? "הזיזו את הסמן על קו הזמן אל שעת הסיום"
        : round.missing === "start"
          ? "הזיזו את הסמן אחורה על קו הזמן אל שעת ההתחלה"
          : "כוונו את הטיימר לזמן שעובר משעת ההתחלה עד שעת הסיום";
    configureStage({
      total: rounds.length,
      question,
      source,
      hasHint: true,
    });
  }, [round, rounds.length, analog, card.subtitle, configureStage]);

  if (!round) return null;

  const answerSpeech =
    round.missing === "length"
      ? durationWords(totalLen)
      : clockReading(goal, round.full);

  const adjustTimer = (hours: boolean, dir: number) => {
    if (solved) return;
    dismissHint();
    const next = hours
      ? ((((Math.floor(timer / 60) + dir) % 4) + 4) % 4) * 60 + (timer % 60)
      : Math.floor(timer / 60) * 60 +
        (((((timer % 60) + dir * round.step) % 60) + 60) % 60);
    setTimer(next);
    if (next === totalLen) {
      submitAnswer(true, { completionSpeech: answerSpeech });
    }
  };

  const shownAt = solved ? goal : at;
  const elapsedSlice = Math.abs(shownAt - anchor);

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        maxWidth: 760,
        margin: "0 auto",
      }}
    >
      {/* Story Strip */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "1fr auto 1fr",
          gap: 10,
          alignItems: "center",
          background: "#FFFDF6",
          border: "2px solid #DFD5BF",
          borderRadius: 18,
          padding: 12,
        }}
      >
        <div style={{ textAlign: "center" }}>
          <div style={{ fontWeight: 700, fontSize: "0.95rem" }}>
            {round.story.startName}
          </div>
          <div
            dir="ltr"
            style={{
              fontWeight: 800,
              fontSize: "1.2rem",
              color: round.missing === "start" ? "#D97706" : "var(--teal)",
            }}
          >
            {round.missing === "start" && !solved
              ? "??:??"
              : dayTimeText(round.start, round.full)}
          </div>
        </div>

        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 4,
            padding: "6px 12px",
            borderRadius: 14,
            background: "#FFF4D1",
            border: "1.5px solid #E7B84E",
          }}
        >
          <ArtImage
            stem={round.story.picture}
            style={{ width: 42, height: 42, objectFit: "contain" }}
          />
          <div style={{ fontWeight: 800, fontSize: "0.95rem" }}>
            {round.missing === "length" && !solved
              ? `${round.story.lengths.join(" + ")} · ?`
              : round.story.lengths
                  .map(
                    (nm, idx) =>
                      `${nm} (${durationWords(round.lengths[idx] ?? 0)})`,
                  )
                  .join(" + ")}
          </div>
        </div>

        <div style={{ textAlign: "center" }}>
          <div style={{ fontWeight: 700, fontSize: "0.95rem" }}>
            {round.story.endName}
          </div>
          <div
            dir="ltr"
            style={{
              fontWeight: 800,
              fontSize: "1.2rem",
              color: round.missing === "end" ? "#D97706" : "var(--teal)",
            }}
          >
            {round.missing === "end" && !solved
              ? "??:??"
              : dayTimeText(endMin, round.full)}
          </div>
        </div>
      </div>

      {/* Analog Dial Mode vs Digital Timeline/Timer Mode */}
      {analog ? (
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: 16,
            alignItems: "center",
            justifyContent: "center",
          }}
        >
          <div dir="ltr">
            <svg
              viewBox="-115 -115 230 230"
              style={{ width: 250, height: 250, userSelect: "none" }}
            >
              <circle cx="0" cy="0" r="108" fill="#1D6B63" />
              <circle
                cx="0"
                cy="0"
                r="98"
                fill="#FFF9EB"
                stroke="#A96626"
                strokeWidth="3"
              />
              {/* Elapsed Arc Indicator */}
              {elapsedSlice > 0 && (
                <circle
                  cx="0"
                  cy="0"
                  r="64"
                  fill="none"
                  stroke="rgba(242,179,61,0.45)"
                  strokeWidth="36"
                  strokeDasharray={`${Math.min(1, elapsedSlice / 60) * 2 * Math.PI * 64} 999`}
                  transform={`rotate(${(anchor % 60) * 6 - 90})`}
                />
              )}
              {elapsedSlice > 60 && (
                <circle
                  cx="0"
                  cy="0"
                  r="34"
                  fill="none"
                  stroke="rgba(99,183,164,0.55)"
                  strokeWidth="22"
                  strokeDasharray={`${Math.min(1, (elapsedSlice - 60) / 60) * 2 * Math.PI * 34} 999`}
                  transform={`rotate(${(anchor % 60) * 6 - 90})`}
                />
              )}
              {Array.from({ length: 12 }, (_, m) => {
                const rad = ((m * 30 - 90) * Math.PI) / 180;
                return (
                  <text
                    key={m}
                    x={Math.cos(rad) * 80}
                    y={Math.sin(rad) * 80 + 5}
                    textAnchor="middle"
                    fontSize="14"
                    fontWeight="800"
                    fill="#173836"
                  >
                    {m === 0 ? 12 : m}
                  </text>
                );
              })}
              {/* Hour & Minute hands for shownAt */}
              <line
                x1="0"
                y1="0"
                x2={Math.sin(((shownAt / 2) * Math.PI) / 180) * 46}
                y2={-Math.cos(((shownAt / 2) * Math.PI) / 180) * 46}
                stroke="#173836"
                strokeWidth="6"
                strokeLinecap="round"
              />
              <line
                x1="0"
                y1="0"
                x2={Math.sin((clockMinute(shownAt) * 6 * Math.PI) / 180) * 72}
                y2={-Math.cos((clockMinute(shownAt) * 6 * Math.PI) / 180) * 72}
                stroke="#D95338"
                strokeWidth="4"
                strokeLinecap="round"
              />
              <circle cx="0" cy="0" r="5" fill="#173836" />
            </svg>
          </div>

          <div
            style={{
              display: "flex",
              flexDirection: "column",
              gap: 10,
              minWidth: 230,
              background: "#FFFDF6",
              border: "2px solid #DFD5BF",
              borderRadius: 16,
              padding: 14,
            }}
          >
            <div style={{ textAlign: "center", fontWeight: 800 }}>
              שעה נוכחית:{" "}
              <span dir="ltr" style={{ color: "var(--teal)" }}>
                {dayTimeText(shownAt, false)}
              </span>
              <div style={{ fontSize: "0.95rem", color: "#6E5A3A" }}>
                זמן שעבר:{" "}
                {elapsedSlice > 0 ? durationWords(elapsedSlice) : "0 דקות"}
              </div>
              {hintActive && !solved && (
                <div style={{ fontSize: "0.9rem", color: "#D97706" }}>
                  רמז: היעד הוא {dayTimeText(goal, false)} (
                  {durationWords(totalLen)})
                </div>
              )}
            </div>
            {!solved && (
              <>
                <div style={{ display: "flex", gap: 8 }}>
                  <button
                    type="button"
                    className="choice-btn"
                    style={{ flex: 1 }}
                    onClick={() => {
                      dismissHint();
                      setAt((prev) =>
                        Math.min(
                          round.to,
                          Math.max(round.from, prev + round.step),
                        ),
                      );
                    }}
                  >
                    + {round.step} דק׳
                  </button>
                  <button
                    type="button"
                    className="choice-btn"
                    style={{ flex: 1 }}
                    onClick={() => {
                      dismissHint();
                      setAt((prev) =>
                        Math.min(
                          round.to,
                          Math.max(round.from, prev - round.step),
                        ),
                      );
                    }}
                  >
                    − {round.step} דק׳
                  </button>
                </div>
                <button
                  type="button"
                  className="choice-btn"
                  style={{
                    background: "var(--teal)",
                    color: "#FFFFFF",
                    fontWeight: 800,
                  }}
                  onClick={() =>
                    submitAnswer(at === goal, {
                      completionSpeech: answerSpeech,
                    })
                  }
                >
                  אישור
                </button>
              </>
            )}
          </div>
        </div>
      ) : round.missing === "length" ? (
        /* Digital Duration Timer */
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 12,
            background: "#FFFDF6",
            border: "2px solid #DFD5BF",
            borderRadius: 18,
            padding: 16,
          }}
        >
          <div
            dir="ltr"
            style={{
              background: "#1B222A",
              color: "#38F29B",
              fontFamily: "monospace",
              fontSize: "2.1rem",
              fontWeight: 800,
              padding: "10px 24px",
              borderRadius: 14,
            }}
          >
            {`${Math.floor((solved ? totalLen : timer) / 60)}:${String((solved ? totalLen : timer) % 60).padStart(2, "0")}`}
          </div>
          <div style={{ fontWeight: 700 }}>
            {(solved ? totalLen : timer) > 0
              ? durationWords(solved ? totalLen : timer)
              : "כוונו את משך הזמן"}
          </div>
          {hintActive && !solved && (
            <div style={{ color: "#D97706", fontWeight: 700 }}>
              רמז: הזמן שעובר הוא {durationWords(totalLen)}
            </div>
          )}
          {!solved && (
            <div
              dir="ltr"
              style={{
                display: "grid",
                gridTemplateColumns: "repeat(2, minmax(120px, 150px))",
                gap: 10,
              }}
            >
              <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <button
                  type="button"
                  className="choice-btn"
                  onClick={() => adjustTimer(true, 1)}
                >
                  ▲ שעות +
                </button>
                <button
                  type="button"
                  className="choice-btn"
                  onClick={() => adjustTimer(true, -1)}
                >
                  ▼ שעות −
                </button>
              </div>
              <div style={{ display: "flex", flexDirection: "column", gap: 6 }}>
                <button
                  type="button"
                  className="choice-btn"
                  onClick={() => adjustTimer(false, 1)}
                >
                  ▲ דקות +{round.step}
                </button>
                <button
                  type="button"
                  className="choice-btn"
                  onClick={() => adjustTimer(false, -1)}
                >
                  ▼ דקות −{round.step}
                </button>
              </div>
            </div>
          )}
        </div>
      ) : (
        /* Digital Timeline Slider */
        <div
          dir="ltr"
          style={{
            display: "flex",
            flexDirection: "column",
            gap: 10,
            background: "#FFFDF6",
            border: "2px solid #DFD5BF",
            borderRadius: 18,
            padding: 16,
          }}
        >
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              fontWeight: 800,
              fontSize: "0.95rem",
            }}
          >
            <span>{dayTimeText(round.from, round.full)}</span>
            <span style={{ color: "var(--teal)", fontSize: "1.2rem" }}>
              {dayTimeText(shownAt, round.full)}
            </span>
            <span>{dayTimeText(round.to, round.full)}</span>
          </div>
          <input
            type="range"
            min={round.from}
            max={round.to}
            step={round.step}
            value={shownAt}
            disabled={solved}
            onChange={(e) => {
              dismissHint();
              setAt(Number(e.target.value));
            }}
            style={{ width: "100%", accentColor: "#1D6B63" }}
          />
          {hintActive && !solved && (
            <div
              dir="rtl"
              style={{ textAlign: "center", color: "#D97706", fontWeight: 700 }}
            >
              רמז: השעה המבוקשת היא {dayTimeText(goal, round.full)}
            </div>
          )}
          {!solved && (
            <button
              type="button"
              dir="rtl"
              className="choice-btn"
              style={{
                background: "var(--teal)",
                color: "#FFFFFF",
                fontWeight: 800,
                alignSelf: "center",
                minWidth: 180,
              }}
              onClick={() => {
                if (at === anchor) return;
                submitAnswer(at === goal, { completionSpeech: answerSpeech });
              }}
            >
              בדיקה
            </button>
          )}
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 5. LENGTH_MEASURE (BRIDGE PLANKS, RULER RIBBON WORKSHOP & REAL-WORLD SIZES)
 * ========================================================================== */

interface RibbonRound {
  kind: "ribbon";
  task: "match" | "order" | "gap";
  things: { tool: string; length: number }[];
  target: number; // mm
  step: number;
  shift: number;
  firstMark: number;
}

interface BridgeRound {
  kind: "bridge";
  planks: number[];
  friend: string;
}

interface SizesRound {
  kind: "sizes";
  items: {
    id: string;
    name: string;
    picture: string;
    mm: number;
    tag: string;
    also: string;
  }[];
  tags: string[];
}

type LengthRound = RibbonRound | BridgeRound | SizesRound;

function lengthText(mm: number, small = false): string {
  if (small) return `${mm}\u00A0מ״מ`;
  return mm % 10 === 0
    ? `${Math.floor(mm / 10)}\u00A0ס״מ`
    : `${Math.floor(mm / 10)}.${mm % 10}\u00A0ס״מ`;
}

function dealLengthRounds(level: Level): LengthRound[] {
  if (level === 0) {
    const friends = [
      "object_duck",
      "object_sheep",
      "object_rabbit",
      "object_hedgehog",
    ];
    const shorts = [[0.45], [0.4, 0.65], [0.5, 0.72], [0.6, 0.8]];
    return shorts.map((sh, i) => ({
      kind: "bridge",
      planks: shuffleArray([...sh, 1.16]),
      friend: friends[i] ?? "object_duck",
    }));
  }

  const tools = shuffleArray([
    "object_pencil",
    "object_brush",
    "object_key",
    "object_nail",
    "object_spoon",
  ]);
  const pickStep = (min: number, max: number, st: number) => {
    const arr: number[] = [];
    for (let v = min; v <= max; v++) if (v % st === 0) arr.push(v);
    return pickOne(arr);
  };
  const pickOdd = (min: number, max: number) => {
    const arr: number[] = [];
    for (let v = min; v <= max; v++) if (v % 5 !== 0) arr.push(v);
    return pickOne(arr);
  };

  if (level === 1) {
    const sizes = shuffleArray([4, 5, 6, 7, 8, 9, 10, 11, 12])
      .slice(0, 4)
      .map((x) => x * 10);
    return [
      {
        kind: "ribbon",
        task: "order",
        things: [],
        target: sizes[0]!,
        step: 10,
        shift: 0,
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "match",
        things: [{ tool: tools[0]!, length: sizes[1]! }],
        target: sizes[1]!,
        step: 10,
        shift: 0,
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "order",
        things: [],
        target: sizes[2]!,
        step: 10,
        shift: 0,
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "match",
        things: [{ tool: tools[1]!, length: sizes[3]! }],
        target: sizes[3]!,
        step: 10,
        shift: 0,
        firstMark: 0,
      },
    ];
  }

  if (level === 2) {
    const whole = pickStep(50, 100, 10);
    const half = pickStep(50, 90, 10) + 5;
    const base = pickStep(35, 55, 5);
    const gap = pickStep(20, 45, 5);
    return [
      {
        kind: "ribbon",
        task: "match",
        things: [{ tool: tools[0]!, length: whole }],
        target: whole,
        step: 5,
        shift: randInt(12, 34),
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "order",
        things: [],
        target: pickStep(30, 110, 10) + 5,
        step: 5,
        shift: 0,
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "match",
        things: [{ tool: tools[1]!, length: half }],
        target: half,
        step: 5,
        shift: randInt(12, 34),
        firstMark: 0,
      },
      {
        kind: "ribbon",
        task: "gap",
        things: [
          { tool: tools[2]!, length: base + gap },
          { tool: tools[3]!, length: base },
        ],
        target: gap,
        step: 5,
        shift: randInt(12, 34),
        firstMark: 0,
      },
    ];
  }

  // TEEN: ribbon 0, SizeBoard at stage 1, ribbons 1..3
  const first = pickOdd(55, 95);
  const second = pickOdd(45, 85);
  const base = pickOdd(35, 50);
  const gap = pickOdd(21, 45);
  const allSized = [
    {
      id: "ant",
      name: "נמלה",
      picture: "object_ant",
      mm: 5,
      tag: lengthText(5, true),
      also: "0.5\u00A0ס״מ",
    },
    Math.random() < 0.5
      ? {
          id: "pencil",
          name: "עיפרון",
          picture: "object_pencil",
          mm: 180,
          tag: lengthText(180, true),
          also: "18\u00A0ס״מ",
        }
      : {
          id: "shoe",
          name: "נעל",
          picture: "object_shoe",
          mm: 270,
          tag: lengthText(270, true),
          also: "27\u00A0ס״מ",
        },
    Math.random() < 0.5
      ? {
          id: "door",
          name: "דלת",
          picture: "object_door",
          mm: 2000,
          tag: lengthText(2000),
          also: "2\u00A0מטרים",
        }
      : {
          id: "elephant",
          name: "פיל",
          picture: "object_elephant",
          mm: 3000,
          tag: lengthText(3000),
          also: "3\u00A0מטרים",
        },
    {
      id: "bus",
      name: "אוטובוס",
      picture: "object_bus_side",
      mm: 12000,
      tag: "12\u00A0מטרים",
      also: "1,200\u00A0ס״מ",
    },
  ];
  const items = shuffleArray(allSized);
  const sizeRound: SizesRound = {
    kind: "sizes",
    items,
    tags: shuffleArray(items.map((x) => x.id)),
  };

  return [
    {
      kind: "ribbon",
      task: "order",
      things: [],
      target: pickOdd(31, 119),
      step: 1,
      shift: 0,
      firstMark: 0,
    },
    sizeRound,
    {
      kind: "ribbon",
      task: "match",
      things: [{ tool: tools[0]!, length: first }],
      target: first,
      step: 1,
      shift: randInt(12, 34),
      firstMark: 0,
    },
    {
      kind: "ribbon",
      task: "match",
      things: [{ tool: tools[1]!, length: second }],
      target: second,
      step: 1,
      shift: randInt(12, 34),
      firstMark: randInt(3, 7),
    },
    {
      kind: "ribbon",
      task: "gap",
      things: [
        { tool: tools[2]!, length: base + gap },
        { tool: tools[3]!, length: base },
      ],
      target: gap,
      step: 1,
      shift: randInt(12, 34),
      firstMark: 0,
    },
  ];
}

function LengthMeasureGame(props: GameEngineProps) {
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
        `LENGTH_MEASURE:${level}:${dealNonce}`,
        (d) =>
          d
            .map((r) => (r.kind === "ribbon" ? String(r.target) : r.kind))
            .join(","),
        () => dealLengthRounds(level),
      ),
    [level, dealNonce],
  );

  const round = rounds[stage] ?? rounds[0];
  const [cut, setCut] = useState<number>(10);
  const ribbon = round?.kind === "ribbon" ? round : undefined;
  const tol = ribbon?.step === 1 && ribbon.task !== "order" ? 1 : 0;
  const fits = !!ribbon && Math.abs(cut - ribbon.target) <= tol;
  const checkRibbon = () => {
    if (ribbon)
      submitAnswer(fits, {
        completionSpeech: lengthText(ribbon.target, ribbon.step === 1),
      });
  };
  useSettledAnswer(ribbon, cut, !solved && fits, checkRibbon);
  const [rulerAt, setRulerAt] = useState<number>(0);
  const [pickedTag, setPickedTag] = useState<string | null>(null);
  const [placedSizes, setPlacedSizes] = useState<string[]>([]);

  useEffect(() => {
    setCut(10);
    setRulerAt(0);
    setPickedTag(null);
    setPlacedSizes([]);
  }, [round]);

  useEffect(() => {
    if (!round) return;
    if (round.kind === "bridge") {
      configureStage({
        total: rounds.length,
        question: "איזה קרש מגיע לצד השני?",
        source: "בחרו את הקרש הארוך מספיק כדי לחצות את הנחל",
        hasHint: true,
      });
    } else if (round.kind === "sizes") {
      configureStage({
        total: rounds.length,
        question: "מה הגודל האמיתי?",
        source: "10 מ״מ הם 1 ס״מ, ו־100 ס״מ הם מטר אחד",
        hasHint: true,
      });
    } else {
      const q =
        round.task === "match"
          ? "גזרו סרט באורך של החפץ"
          : round.task === "order"
            ? `גזרו סרט לפי ההזמנה: ${lengthText(round.target, round.step === 1)}`
            : "בכמה ארוך החפץ העליון? גזרו סרט כזה";
      const src =
        round.firstMark > 0
          ? `הסרגל נשבר ומתחיל ב־${round.firstMark} ס״מ — החסירו את נקודת ההתחלה!`
          : round.shift > 0
            ? "יישרו את הסרגל העליון לתחילת החפץ, מדדו וגזרו למטה"
            : "מדדו בעזרת הסרגל וגזרו באורך המדויק";
      configureStage({
        total: rounds.length,
        question: q,
        source: src,
        hasHint: true,
      });
    }
  }, [round, rounds.length, configureStage]);

  if (!round) return null;

  if (round.kind === "bridge") {
    const maxIdx = round.planks.reduce(
      (best, val, idx, arr) => (val > (arr[best] ?? 0) ? idx : best),
      0,
    );
    return (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 14,
          alignItems: "center",
          width: "100%",
        }}
      >
        <div
          style={{
            width: "100%",
            maxWidth: 520,
            background:
              "linear-gradient(90deg, #86C56C 0 22%, #5BB5E5 22% 78%, #86C56C 78% 100%)",
            borderRadius: 18,
            padding: "18px 16px",
            display: "flex",
            alignItems: "center",
            justifyContent: "space-between",
          }}
        >
          <ArtImage
            stem={round.friend}
            style={{ width: 58, height: 58, objectFit: "contain" }}
          />
          <div
            style={{
              width: "56%",
              height: 16,
              background: solved ? "#A46B39" : "rgba(255,255,255,0.35)",
              borderRadius: 8,
            }}
          />
          <span style={{ fontSize: "1.6rem" }}>🏡</span>
        </div>

        <div
          style={{
            display: "flex",
            flexDirection: "column",
            gap: 10,
            width: "100%",
            maxWidth: 520,
          }}
        >
          {round.planks.map((p, idx) => {
            const isTarget = idx === maxIdx;
            return (
              <button
                key={idx}
                type="button"
                disabled={solved}
                onClick={() => submitAnswer(isTarget)}
                style={{
                  display: "flex",
                  alignItems: "center",
                  padding: "10px 14px",
                  borderRadius: 14,
                  border:
                    (solved && isTarget) || (hintActive && isTarget)
                      ? "3px solid #E79D13"
                      : "2px solid #D5C8AE",
                  background: "#FFFDF6",
                  cursor: solved ? "default" : "pointer",
                }}
              >
                <div
                  style={{
                    width: `${Math.min(100, Math.round((p / 1.16) * 86))}%`,
                    height: 22,
                    borderRadius: 8,
                    background: "linear-gradient(180deg, #BA7E45, #8F5B2B)",
                    border: "2px solid #6E431B",
                  }}
                />
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  if (round.kind === "sizes") {
    const placeTag = (tag: string | null, target: string) => {
      const item = round.items.find((candidate) => candidate.id === target);
      if (!item || !tag || solved || placedSizes.includes(target)) return;
      dismissHint();
      setPickedTag(null);
      if (tag !== target) {
        submitAnswer(false);
        return;
      }
      const next = [...placedSizes, target];
      setPlacedSizes(next);
      if (next.length === round.items.length) {
        submitAnswer(true, { completionSpeech: item.tag });
      }
    };
    return (
      <div
        data-drop-board
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 14,
          width: "100%",
        }}
      >
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(145px, 1fr))",
            gap: 12,
          }}
        >
          {round.items.map((item) => {
            const done = solved || placedSizes.includes(item.id);
            const isHint = hintActive && !done && pickedTag === item.id;
            return (
              <button
                key={item.id}
                type="button"
                disabled={done}
                data-destination={done ? undefined : item.id}
                onClick={() => placeTag(pickedTag, item.id)}
                style={{
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 6,
                  padding: 12,
                  borderRadius: 18,
                  background: done ? "#E9F9F0" : "#FFFFFF",
                  border: isHint
                    ? "3px solid #E79D13"
                    : done
                      ? "2.5px solid #2E8B45"
                      : "2px solid #DFD5BF",
                  cursor: done ? "default" : "pointer",
                }}
              >
                <ArtImage
                  stem={item.picture}
                  style={{ width: 68, height: 68, objectFit: "contain" }}
                />
                <div style={{ fontWeight: 800 }}>{item.name}</div>
                {done && (
                  <div
                    style={{
                      fontSize: "0.9rem",
                      fontWeight: 800,
                      color: "#1F7A46",
                    }}
                  >
                    {item.tag} ({item.also})
                  </div>
                )}
              </button>
            );
          })}
        </div>

        {!solved && (
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 10,
              justifyContent: "center",
            }}
          >
            <KeepPlaces>
              {round.tags
                .filter((id) => !placedSizes.includes(id))
                .map((id) => {
                  const it = round.items.find((x) => x.id === id)!;
                  const active = pickedTag === id;
                  return (
                    <button
                      key={id}
                      type="button"
                      {...drag((target) => placeTag(id, target))}
                      onClick={() => setPickedTag(active ? null : id)}
                      style={{
                        padding: "10px 18px",
                        borderRadius: 14,
                        border: active
                          ? "3px solid #E79D13"
                          : "2px solid #C8D6D3",
                        background: active ? "#FFF4D1" : "#FFFFFF",
                        fontWeight: 800,
                        fontSize: "1.05rem",
                        cursor: "pointer",
                      }}
                    >
                      {it.tag}
                    </button>
                  );
                })}
            </KeepPlaces>
          </div>
        )}
      </div>
    );
  }

  // Ribbon Workshop (physical LTR 0..140mm ruler)
  const shownCut = solved ? round.target : cut;

  return (
    <div
      dir="ltr"
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        maxWidth: 740,
        margin: "0 auto",
      }}
    >
      {round.task === "order" ? (
        <div
          dir="rtl"
          style={{
            background: "#FFF7DC",
            border: "2px solid #E7B84E",
            borderRadius: 16,
            padding: 14,
            textAlign: "center",
            fontWeight: 800,
            fontSize: "1.3rem",
          }}
        >
          הזמנת סרט באורך:{" "}
          <span style={{ color: "var(--teal)" }}>
            {lengthText(round.target, round.step === 1)}
          </span>
        </div>
      ) : (
        <div
          style={{
            background: "#FFFDF6",
            border: "2px solid #DFD5BF",
            borderRadius: 16,
            padding: 14,
            display: "flex",
            flexDirection: "column",
            gap: 10,
          }}
        >
          {/* Objects shifted by round.shift mm out of 140mm */}
          {round.things.map((th, idx) => (
            <div
              key={idx}
              style={{
                position: "relative",
                height: 34,
                background: "#F4EFE2",
                borderRadius: 8,
              }}
            >
              <div
                style={{
                  position: "absolute",
                  left: `${(round.shift / 140) * 100}%`,
                  width: `${(th.length / 140) * 100}%`,
                  top: 3,
                  bottom: 3,
                  background: idx === 0 ? "#3B82C4" : "#55A868",
                  borderRadius: 6,
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  color: "#FFFFFF",
                  fontWeight: 800,
                  fontSize: "0.82rem",
                }}
              >
                חפץ {idx + 1}
              </div>
            </div>
          ))}

          {/* Upper Measuring Ruler */}
          <div style={{ position: "relative", paddingTop: 4 }}>
            <div
              style={{
                marginLeft: `${(rulerAt / 140) * 100}%`,
                width: `${((140 - rulerAt) / 140) * 100}%`,
                background: "#FCE592",
                border: "2px solid #C6982B",
                borderRadius: 6,
                padding: "6px 0 4px",
                position: "relative",
                overflow: "hidden",
              }}
            >
              <div
                style={{
                  display: "flex",
                  justifyContent: "space-between",
                  fontSize: "0.72rem",
                  fontWeight: 800,
                  padding: "0 2px",
                }}
              >
                {Array.from(
                  { length: 15 - Math.floor(rulerAt / 10) },
                  (_, cm) => (
                    <span key={cm}>{cm + round.firstMark}</span>
                  ),
                )}
              </div>
            </div>
            {round.shift > 0 && !solved && (
              <div
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 8,
                  marginTop: 6,
                }}
              >
                <span
                  dir="rtl"
                  style={{ fontSize: "0.85rem", fontWeight: 700 }}
                >
                  הזזת סרגל המדידה:
                </span>
                <input
                  type="range"
                  min={0}
                  max={45}
                  step={1}
                  value={rulerAt}
                  onChange={(e) => {
                    const v = Number(e.target.value);
                    setRulerAt(
                      Math.abs(v - round.shift) <= 2 ? round.shift : v,
                    );
                  }}
                  style={{ flex: 1, accentColor: "#C6982B" }}
                />
                <button
                  type="button"
                  className="choice-btn"
                  style={{ padding: "4px 10px", fontSize: "0.82rem" }}
                  onClick={() => setRulerAt(round.shift)}
                >
                  יישור לחפץ
                </button>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Lower Cutting Board + Ribbon + 0..14 cm Ruler */}
      <div
        style={{
          background: "#FFFDF6",
          border: "2px solid #DFD5BF",
          borderRadius: 16,
          padding: 14,
          display: "flex",
          flexDirection: "column",
          gap: 10,
        }}
      >
        <div
          style={{
            position: "relative",
            height: 32,
            background: "#F3EDE0",
            borderRadius: 8,
            overflow: "hidden",
          }}
        >
          <div
            style={{
              width: `${(shownCut / 140) * 100}%`,
              height: "100%",
              background: "linear-gradient(90deg, #E85D75, #D6405B)",
              transition: "width 80ms linear",
            }}
          />
          {hintActive && !solved && (
            <div
              style={{
                position: "absolute",
                left: `${(round.target / 140) * 100}%`,
                top: 0,
                bottom: 0,
                width: 3,
                background: "#E79D13",
              }}
            />
          )}
        </div>

        {/* Lower Ruler Marks 0..14 cm */}
        <svg viewBox="0 0 280 34" style={{ width: "100%", height: 38 }}>
          <rect
            x="0"
            y="0"
            width="280"
            height="32"
            rx="4"
            fill="#FCE592"
            stroke="#C6982B"
            strokeWidth="1.5"
          />
          {Array.from({ length: 141 }, (_, mm) => {
            const x = mm * 2;
            const isCm = mm % 10 === 0;
            const isHalf = mm % 5 === 0;
            if (round.step === 10 && !isCm) return null;
            if (round.step === 5 && !isHalf) return null;
            const h = isCm ? 14 : isHalf ? 10 : 6;
            return (
              <g key={mm}>
                <line
                  x1={x}
                  y1={0}
                  x2={x}
                  y2={h}
                  stroke="#5A4210"
                  strokeWidth={isCm ? 1.4 : 0.8}
                />
                {isCm && (
                  <text
                    x={Math.min(274, Math.max(5, x))}
                    y={26}
                    textAnchor="middle"
                    fontSize="9"
                    fontWeight="800"
                    fill="#3D2C08"
                  >
                    {mm / 10}
                  </text>
                )}
              </g>
            );
          })}
        </svg>

        {!solved && (
          <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
            <input
              type="range"
              min={round.step}
              max={140}
              step={round.step}
              value={cut}
              onChange={(e) => {
                dismissHint();
                setCut(Number(e.target.value));
              }}
              style={{ width: "100%", accentColor: "#D6405B" }}
            />
            <div
              dir="rtl"
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                gap: 10,
              }}
            >
              <span style={{ fontWeight: 800 }}>
                אורך הסרט: {lengthText(cut, round.step === 1)}
              </span>
              <button
                type="button"
                className="choice-btn"
                style={{
                  background: "var(--teal)",
                  color: "#FFFFFF",
                  fontWeight: 800,
                }}
                onClick={checkRibbon}
              >
                ✂️ גזירת הסרט
              </button>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}

/* ============================================================================
 * 6. KITCHEN_MEASURE (CUP POURING, SPOONS COUNTING & GRAM SCALE WITH TARE)
 * ========================================================================== */

const KITCHEN_LIQUIDS = [
  { label: "מים:", color: "#6CC3EA" },
  { label: "חלב:", color: "#F2EFE4" },
  { label: "שמן:", color: "#F0C53C" },
  { label: "מיץ:", color: "#F29A3F" },
] as const;

const KITCHEN_POWDERS = [
  { label: "קמח:", color: "#F6EBD3" },
  { label: "סוכר:", color: "#FFFFFF" },
  { label: "אורז:", color: "#EFE8D5" },
] as const;

const KITCHEN_QUARTERS = [
  "כוס ריקה",
  "רבע כוס",
  "חצי כוס",
  "שלושת רבעי כוס",
  "כוס אחת",
] as const;

const SPOON_NAMES = [
  "קערה ריקה",
  "כף אחת",
  "שתי כפות",
  "שלוש כפות",
  "ארבע כפות",
  "חמש כפות",
  "שש כפות",
  "שבע כפות",
  "שמונה כפות",
] as const;

type KitchenStep =
  | {
      kind: "cup";
      question: string;
      liquid: number;
      marks: number;
      target: number;
      start: number;
      ml: number;
      line: boolean;
      recipe: string[];
    }
  | {
      kind: "spoons";
      powder: number;
      target: number;
      recipe: string[];
    }
  | {
      kind: "weigh";
      powder: number;
      target: number;
      start: number;
      bowl: number;
      recipe: string[];
    };

function dealKitchenSteps(level: Level): KitchenStep[] {
  const wet = shuffleArray([0, 1, 2, 3]);
  const dry = shuffleArray([0, 1, 2]);
  const step50 = (a: number, b: number) => randInt(a, b) * 50;

  if (level === 0) {
    return [
      {
        kind: "cup",
        question: "מלאו את הכוס עד הסוף",
        liquid: wet[0]!,
        marks: 8,
        target: 8,
        start: 0,
        ml: 0,
        line: false,
        recipe: [],
      },
      {
        kind: "cup",
        question: "מזגו עד הקו",
        liquid: wet[1]!,
        marks: 8,
        target: 4,
        start: 0,
        ml: 0,
        line: true,
        recipe: [],
      },
      {
        kind: "cup",
        question: "רוקנו את הכוס",
        liquid: wet[0]!,
        marks: 8,
        target: 0,
        start: 8,
        ml: 0,
        line: false,
        recipe: [],
      },
      {
        kind: "cup",
        question: "מזגו עד הקו",
        liquid: wet[2]!,
        marks: 8,
        target: pickOne([3, 5, 6]),
        start: 0,
        ml: 0,
        line: true,
        recipe: [],
      },
    ];
  }

  if (level === 1) {
    const targets = [2, ...shuffleArray([1, 3, 4]).slice(0, 2)];
    const cups: KitchenStep[] = targets.map((t, i) => ({
      kind: "cup",
      question: "מזגו לפי המתכון",
      liquid: wet[i]!,
      marks: 4,
      target: t,
      start: 0,
      ml: 0,
      line: false,
      recipe: [`${KITCHEN_LIQUIDS[wet[i]!]!.label} ${KITCHEN_QUARTERS[t]}`],
    }));
    const spTarget = randInt(2, 6);
    cups.splice(1, 0, {
      kind: "spoons",
      powder: dry[0]!,
      target: spTarget,
      recipe: [`${KITCHEN_POWDERS[dry[0]!]!.label} ${SPOON_NAMES[spTarget]}`],
    });
    return cups;
  }

  if (level === 2) {
    const pours = shuffleArray([2, 3, 4, 5, 6, 7, 8, 9]).slice(0, 2);
    const first = step50(5, 12);
    const there = step50(3, 8);
    const second = there + step50(3, 8);
    return [
      {
        kind: "cup",
        question: "מזגו לפי המתכון",
        liquid: wet[0]!,
        marks: 10,
        target: pours[0]!,
        start: 0,
        ml: 500,
        line: false,
        recipe: [
          `${KITCHEN_LIQUIDS[wet[0]!]!.label} ${pours[0]! * 50}\u00A0מ״ל`,
        ],
      },
      {
        kind: "weigh",
        powder: dry[0]!,
        target: first,
        start: 0,
        bowl: 0,
        recipe: [`${KITCHEN_POWDERS[dry[0]!]!.label} ${first}\u00A0גרם`],
      },
      {
        kind: "cup",
        question: "מזגו לפי המתכון",
        liquid: wet[1]!,
        marks: 10,
        target: pours[1]!,
        start: 0,
        ml: 500,
        line: false,
        recipe: [
          `${KITCHEN_LIQUIDS[wet[1]!]!.label} ${pours[1]! * 50}\u00A0מ״ל`,
        ],
      },
      {
        kind: "weigh",
        powder: dry[1]!,
        target: second,
        start: there,
        bowl: 0,
        recipe: [
          `${KITCHEN_POWDERS[dry[1]!]!.label} ${second}\u00A0גרם`,
          `כבר בקערה: ${there}\u00A0גרם`,
        ],
      },
    ];
  }

  // TEEN
  const litersMap: Record<number, string> = {
    250: "רבע ליטר",
    500: "חצי ליטר",
    750: "שלושת רבעי ליטר",
  };
  const kilosMap: Record<number, string> = {
    250: "רבע קילו",
    500: "חצי קילו",
  };
  const part = pickOne([250, 500, 750]);
  const plain = step50(5, 11);
  const kilo = pickOne([250, 500]);
  const dbl = Math.random() < 0.5;
  const base = dbl ? step50(5, 9) : step50(3, 8) * 2;
  const water = dbl ? base * 2 : base / 2;

  return [
    {
      kind: "cup",
      question: "מזגו לפי המתכון",
      liquid: wet[0]!,
      marks: 20,
      target: part / 50,
      start: 0,
      ml: 1000,
      line: false,
      recipe: [`${KITCHEN_LIQUIDS[wet[0]!]!.label} ${litersMap[part]}`],
    },
    {
      kind: "weigh",
      powder: dry[0]!,
      target: plain,
      start: 0,
      bowl: step50(3, 6),
      recipe: [`${KITCHEN_POWDERS[dry[0]!]!.label} ${plain}\u00A0גרם`],
    },
    {
      kind: "cup",
      question: "מזגו לפי המתכון",
      liquid: 0,
      marks: 20,
      target: water / 50,
      start: 0,
      ml: 1000,
      line: false,
      recipe: [
        `לשתי חלות: ${base}\u00A0מ״ל`,
        dbl ? "מכינים ארבע חלות" : "מכינים חלה אחת",
      ],
    },
    {
      kind: "weigh",
      powder: dry[1]!,
      target: kilo,
      start: 0,
      bowl: step50(3, 6),
      recipe: [`${KITCHEN_POWDERS[dry[1]!]!.label} ${kilosMap[kilo]}`],
    },
  ];
}

function KitchenMeasureGame(props: GameEngineProps) {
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

  const steps = useMemo(
    () =>
      DealHistory.dealFresh(
        `KITCHEN_MEASURE:${level}:${dealNonce}`,
        (d) => d.map((s) => `${s.kind}:${s.target}`).join(";"),
        () => dealKitchenSteps(level),
      ),
    [level, dealNonce],
  );

  const step = steps[stage] ?? steps[0];
  const [cupMark, setCupMark] = useState<number>(0);
  const [spoons, setSpoons] = useState<number>(0);
  const measured = step?.kind === "spoons" ? spoons : cupMark;
  useSettledAnswer(
    step,
    measured,
    !solved &&
      (step?.kind === "spoons" || step?.kind === "cup") &&
      measured === step.target,
    () => submitAnswer(true),
  );
  const [inside, setInside] = useState<number>(0);
  const [tare, setTare] = useState<number>(0);

  useEffect(() => {
    if (!step) return;
    if (step.kind === "cup") setCupMark(step.start);
    else if (step.kind === "spoons") setSpoons(0);
    else {
      setInside(step.start);
      setTare(0);
    }
  }, [step]);

  useEffect(() => {
    if (!step) return;
    const question =
      step.kind === "cup"
        ? step.question
        : step.kind === "spoons"
          ? "הוסיפו כפות לפי המתכון"
          : "שקלו לפי המתכון";
    const source =
      step.kind === "weigh" && step.bowl > 0
        ? "שימו לב: גם הקערה שוקלת! ניתן לאפס את המשקל (TARE) לפני השקילה"
        : "עקבו אחר המתכון ומדדו את הכמות המדויקת";
    configureStage({
      total: steps.length,
      question,
      source,
      hasHint: true,
    });
  }, [step, steps.length, configureStage]);

  if (!step) return null;

  return (
    <div
      style={{
        display: "flex",
        flexWrap: "wrap",
        gap: 16,
        alignItems: "stretch",
        justifyContent: "center",
        width: "100%",
        maxWidth: 760,
        margin: "0 auto",
      }}
    >
      {step.recipe.length > 0 && (
        <div
          style={{
            flex: "1 1 210px",
            maxWidth: 260,
            background: "#FFF7DC",
            border: "2px solid #E7B84E",
            borderRadius: 18,
            padding: 14,
            display: "flex",
            flexDirection: "column",
            justifyContent: "center",
            gap: 6,
            textAlign: "center",
          }}
        >
          <div style={{ fontWeight: 700, color: "#9A6B14" }}>המתכון</div>
          {step.recipe.map((line, i) => (
            <div key={i} style={{ fontWeight: 800, fontSize: "1.2rem" }}>
              {line}
            </div>
          ))}
        </div>
      )}

      <div
        style={{
          flex: "2 1 300px",
          background: "#FFFDF6",
          border: "2px solid #DFD5BF",
          borderRadius: 20,
          padding: 16,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 14,
        }}
      >
        {step.kind === "cup" &&
          (() => {
            const shown = solved ? step.target : cupMark;
            const liq = KITCHEN_LIQUIDS[step.liquid] ?? KITCHEN_LIQUIDS[0];
            const fillPct = (shown / step.marks) * 100;
            const labelFor = (m: number) =>
              step.ml > 0
                ? `${Math.round((step.ml / step.marks) * m)} מ״ל`
                : step.marks === 4
                  ? (KITCHEN_QUARTERS[m] ?? "")
                  : "";

            return (
              <>
                {/* Measuring Cup */}
                <div
                  style={{
                    position: "relative",
                    width: 170,
                    height: 210,
                    border: "4px solid #5B7B8C",
                    borderTop: "none",
                    borderRadius: "0 0 22px 22px",
                    background: "rgba(225,242,250,0.35)",
                    overflow: "hidden",
                  }}
                >
                  <div
                    style={{
                      position: "absolute",
                      left: 0,
                      right: 0,
                      bottom: 0,
                      height: `${fillPct * 0.88}%`,
                      background: liq.color,
                      transition: "height 140ms ease-out",
                    }}
                  />
                  {Array.from({ length: step.marks }, (_, idx) => {
                    const m = idx + 1;
                    const bottomPct = (m / step.marks) * 88;
                    const isTargetLine =
                      (step.line || hintActive) && m === step.target;
                    const showTxt =
                      step.marks <= 4 ||
                      (step.marks === 10 && m % 2 === 0) ||
                      (step.marks === 20 && m % 5 === 0);
                    return (
                      <div
                        key={m}
                        style={{
                          position: "absolute",
                          left: 0,
                          right: 0,
                          bottom: `${bottomPct}%`,
                          borderBottom: isTargetLine
                            ? "3px solid #E0562C"
                            : "1.5px solid rgba(57,67,78,0.45)",
                          paddingInlineStart: 6,
                          fontSize: "0.74rem",
                          fontWeight: 800,
                          color: isTargetLine ? "#C43C14" : "#273640",
                        }}
                      >
                        {showTxt ? labelFor(m) : ""}
                      </div>
                    );
                  })}
                </div>

                {!solved && (
                  <div
                    style={{
                      display: "flex",
                      flexWrap: "wrap",
                      gap: 10,
                      justifyContent: "center",
                    }}
                  >
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => {
                        dismissHint();
                        const next = Math.min(step.marks, cupMark + 1);
                        setCupMark(next);
                        if (
                          next === step.target &&
                          step.target === step.marks
                        ) {
                          submitAnswer(true);
                        }
                      }}
                    >
                      🫗 מזיגה (+1)
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => {
                        dismissHint();
                        const next = Math.max(0, cupMark - 1);
                        setCupMark(next);
                        if (next === step.target && step.target === 0) {
                          submitAnswer(true);
                        }
                      }}
                    >
                      ↩️ ריקון (−1)
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      style={{
                        background: "var(--teal)",
                        color: "#FFFFFF",
                        fontWeight: 800,
                      }}
                      onClick={() => {
                        if (cupMark === step.target) {
                          submitAnswer(true);
                        } else {
                          submitAnswer(false);
                        }
                      }}
                    >
                      בדיקת הכמות
                    </button>
                  </div>
                )}
              </>
            );
          })()}

        {step.kind === "spoons" &&
          (() => {
            const shown = solved ? step.target : spoons;
            return (
              <>
                <div
                  style={{
                    width: 190,
                    height: 120,
                    borderRadius: "0 0 95px 95px",
                    background: "#58A7C9",
                    border: "4px solid #397996",
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    justifyContent: "flex-end",
                    paddingBottom: 14,
                    color: "#FFFFFF",
                    fontWeight: 800,
                  }}
                >
                  <div style={{ fontSize: "1.35rem" }}>
                    {SPOON_NAMES[shown]}
                  </div>
                </div>
                {!solved && (
                  <div
                    style={{
                      display: "flex",
                      flexWrap: "wrap",
                      gap: 10,
                      justifyContent: "center",
                    }}
                  >
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => {
                        dismissHint();
                        const next = Math.min(8, spoons + 1);
                        setSpoons(next);
                        if (next > step.target) submitAnswer(false);
                      }}
                    >
                      🥄 הוספת כף
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => {
                        dismissHint();
                        setSpoons((p) => Math.max(0, p - 1));
                      }}
                    >
                      ↩️ החזרת כף
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      style={{
                        background: "var(--teal)",
                        color: "#FFFFFF",
                        fontWeight: 800,
                      }}
                      onClick={() => submitAnswer(spoons === step.target)}
                    >
                      ערבוב ואישור
                    </button>
                  </div>
                )}
              </>
            );
          })()}

        {step.kind === "weigh" &&
          (() => {
            const curInside = solved ? step.target : inside;
            const shownDial =
              step.bowl +
              curInside -
              (solved && step.bowl > 0 ? step.bowl : tare);
            const angle = (shownDial / 1000) * 360;

            const addGrams = (g: number) => {
              if (solved) return;
              dismissHint();
              const next = inside + g;
              if (next < 0 || step.bowl + next > 1000) return;
              setInside(next);
              if (next === step.target) {
                submitAnswer(true, { completionSpeech: `${step.target} גרם` });
                return;
              }
              const nextShown = step.bowl + next - tare;
              if (
                g > 0 &&
                (next > step.target ||
                  (tare === 0 && step.bowl > 0 && nextShown === step.target))
              ) {
                submitAnswer(false);
              }
            };

            return (
              <>
                <div dir="ltr">
                  <svg
                    viewBox="0 0 200 210"
                    style={{ width: 195, height: 205 }}
                  >
                    {/* Bowl */}
                    <path
                      d="M 35 18 L 165 18 Q 152 55 122 58 L 78 58 Q 48 55 35 18 Z"
                      fill="#58A7C9"
                    />
                    <rect
                      x="48"
                      y="58"
                      width="104"
                      height="8"
                      rx="4"
                      fill="#8A96A3"
                    />
                    <polygon
                      points="62,66 138,66 175,204 25,204"
                      fill="#D9534A"
                    />
                    <circle
                      cx="100"
                      cy="138"
                      r="56"
                      fill="#FFFDF6"
                      stroke="#7C2A25"
                      strokeWidth="3"
                    />
                    {Array.from({ length: 10 }, (_, i) => {
                      const g = i * 100;
                      const rad = ((g / 1000) * 360 - 90) * (Math.PI / 180);
                      return (
                        <text
                          key={g}
                          x={100 + Math.cos(rad) * 39}
                          y={138 + Math.sin(rad) * 39 + 3}
                          textAnchor="middle"
                          fontSize="8.5"
                          fontWeight="800"
                          fill="#39434E"
                        >
                          {g}
                        </text>
                      );
                    })}
                    <line
                      x1="100"
                      y1="138"
                      x2={100 + Math.sin((angle * Math.PI) / 180) * 46}
                      y2={138 - Math.cos((angle * Math.PI) / 180) * 46}
                      stroke="#E0562C"
                      strokeWidth="3.2"
                      strokeLinecap="round"
                    />
                    <circle cx="100" cy="138" r="5" fill="#39434E" />
                  </svg>
                </div>
                <div style={{ fontWeight: 800 }}>
                  תצוגת המשקל: {shownDial} גרם
                  {hintActive && !solved && step.bowl > 0 && tare === 0 && (
                    <span style={{ color: "#D97706", marginInlineStart: 8 }}>
                      (הקערה שוקלת {step.bowl} גרם — לחצו איפוס!)
                    </span>
                  )}
                </div>
                {!solved && (
                  <div
                    style={{
                      display: "flex",
                      flexWrap: "wrap",
                      gap: 8,
                      justifyContent: "center",
                    }}
                  >
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => addGrams(50)}
                    >
                      + 50 גרם
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => addGrams(100)}
                    >
                      + 100 גרם
                    </button>
                    <button
                      type="button"
                      className="choice-btn"
                      onClick={() => addGrams(-50)}
                    >
                      − 50 גרם
                    </button>
                    {step.bowl > 0 && (
                      <button
                        type="button"
                        className="choice-btn"
                        style={{
                          borderColor:
                            hintActive && tare === 0 ? "#E79D13" : undefined,
                          fontWeight: 800,
                        }}
                        onClick={() => {
                          dismissHint();
                          setTare(step.bowl + inside);
                        }}
                      >
                        ⚖️ איפוס משקל (0)
                      </button>
                    )}
                  </div>
                )}
              </>
            );
          })()}
      </div>
    </div>
  );
}

/* ============================================================================
 * 7. SHEKELS (ISRAELI COINS & NOTES + BALANCE HEAPS)
 * ========================================================================== */

type MoneyTaskKind = "machine" | "pay" | "breakUp" | "change" | "fewest";

interface SaleRound {
  kind: "sale";
  task: MoneyTaskKind;
  goods: { id: string; price: number }[];
  paid: number;
  drawer: number[];
  counts: boolean;
}

interface BalanceRound {
  kind: "balance";
  heaps: [number[], number[]];
}

type ShekelStep = SaleRound | BalanceRound;

function dealShekelSteps(level: Level): ShekelStep[] {
  const toys = [
    "balloon",
    "drum",
    "car",
    "rocket",
    "boat",
    "bell",
    "train",
    "crown",
    "elephant",
    "duck",
    "ring",
  ];
  const littleGoods = [
    "apple",
    "candy",
    "pencil",
    "cookie",
    "balloon",
    "banana",
    "lemon",
    "strawberry",
    "egg",
    "flower",
    "carrot",
  ];
  const bigGoods = [
    "book",
    "umbrella",
    "hammer",
    "socks",
    "drum",
    "scissors",
    "bell",
    "jug",
    "bouquet",
    "pants",
    "corn",
    "grapes",
  ];
  const largeGoods = ["coat", "glasses", "drum", "umbrella", "clock", "pants"];

  const pickUneven = (min: number, max: number) => {
    const arr: number[] = [];
    for (let v = min; v <= max; v++) if (v % 10 !== 0) arr.push(v * 100);
    return pickOne(arr);
  };

  if (level === 0) {
    const gifts = shuffleArray(toys);
    const coins = [100, 200, 500, 1000];
    return shuffleArray(coins).map((coin, idx) => {
      const others = shuffleArray(coins.filter((c) => c !== coin)).slice(
        0,
        Math.min(idx + 1, 3),
      );
      return {
        kind: "sale",
        task: "machine",
        goods: [{ id: gifts[idx]!, price: coin }],
        paid: 0,
        drawer: shuffleArray([...others, coin]),
        counts: false,
      };
    });
  }

  if (level === 1) {
    const sums = shuffleArray([300, 400, 600, 700, 800, 900]).slice(0, 2);
    const gNames = shuffleArray(littleGoods);
    const drawer = [100, 200, 500, 1000];
    const small = [100, 200, 500];
    const paidBreak = pickOne([200, 500, 1000]);
    return [
      {
        kind: "sale",
        task: "pay",
        goods: [{ id: gNames[0]!, price: sums[0]! }],
        paid: 0,
        drawer: small,
        counts: true,
      },
      {
        kind: "sale",
        task: "breakUp",
        goods: [],
        paid: paidBreak,
        drawer: small.filter((c) => c < paidBreak),
        counts: true,
      },
      {
        kind: "sale",
        task: "pay",
        goods: [{ id: gNames[1]!, price: sums[1]! }],
        paid: 0,
        drawer,
        counts: true,
      },
      {
        kind: "sale",
        task: "change",
        goods: [{ id: gNames[2]!, price: randInt(3, 9) * 100 }],
        paid: 1000,
        drawer: small,
        counts: true,
      },
    ];
  }

  if (level === 2) {
    const gNames = shuffleArray(bigGoods);
    const drawer = [50, 100, 200, 500, 1000, 2000, 5000];
    const paidBreak = pickOne([100, 2000, 5000, 10000]);
    const chSpec = pickOne([
      { paid: 2000, min: 11, max: 18 },
      { paid: 5000, min: 21, max: 44 },
      { paid: 10000, min: 52, max: 89 },
    ]);

    let balance: BalanceRound | null = null;
    while (!balance) {
      const few = Array.from({ length: randInt(1, 2) }, () =>
        pickOne([1000, 2000, 5000]),
      );
      const many = Array.from({ length: randInt(4, 6) }, () =>
        pickOne([50, 100, 200, 500, 1000]),
      );
      const diff = Math.abs(
        few.reduce((a, b) => a + b, 0) - many.reduce((a, b) => a + b, 0),
      );
      if (diff >= 100 && diff <= 1500) {
        const pair = shuffleArray([
          [...few].sort((a, b) => b - a),
          [...many].sort((a, b) => b - a),
        ]);
        balance = { kind: "balance", heaps: [pair[0]!, pair[1]!] };
      }
    }

    return [
      {
        kind: "sale",
        task: "pay",
        goods: [{ id: gNames[0]!, price: randInt(3, 9) * 100 + 50 }],
        paid: 0,
        drawer: drawer.slice(0, 5),
        counts: true,
      },
      {
        kind: "sale",
        task: "breakUp",
        goods: [],
        paid: paidBreak,
        drawer: drawer.filter((c) => c < paidBreak),
        counts: true,
      },
      balance,
      {
        kind: "sale",
        task: "change",
        goods: [{ id: gNames[1]!, price: pickUneven(chSpec.min, chSpec.max) }],
        paid: chSpec.paid,
        drawer: drawer.slice(0, 6),
        counts: true,
      },
      {
        kind: "sale",
        task: "pay",
        goods: [{ id: gNames[2]!, price: pickUneven(21, 98) }],
        paid: 0,
        drawer,
        counts: true,
      },
    ];
  }

  // TEEN
  const ag = (a: number, b: number) =>
    randInt(a, b) * 100 + pickOne([10, 20, 30, 40, 60, 70, 80, 90]);
  const names = shuffleArray(bigGoods);
  const drawer = MONEY_CASH.slice(0, -1);
  const exactCandidates: number[] = [];
  for (let s = 71; s <= 199; s++) {
    if (s % 10 !== 0) {
      const cnt = fewestCash(s * 100).length;
      if (cnt >= 4 && cnt <= 6) exactCandidates.push(s * 100);
    }
  }
  const exact = pickOne(exactCandidates);
  const large =
    shuffleArray(largeGoods).find((g) => !names.slice(0, 6).includes(g)) ??
    "coat";

  return [
    {
      kind: "sale",
      task: "change",
      goods: [{ id: names[5]!, price: ag(2, 8) }],
      paid: 1000,
      drawer: drawer.slice(0, 6),
      counts: false,
    },
    {
      kind: "sale",
      task: "fewest",
      goods: [{ id: large, price: exact }],
      paid: 0,
      drawer: [...MONEY_CASH],
      counts: false,
    },
    {
      kind: "sale",
      task: "change",
      goods: [
        { id: names[0]!, price: ag(12, 18) },
        { id: names[1]!, price: ag(5, 19) },
      ],
      paid: 5000,
      drawer: [...drawer],
      counts: false,
    },
    {
      kind: "sale",
      task: "change",
      goods: [
        { id: names[2]!, price: randInt(12, 19) * 100 },
        { id: names[3]!, price: randInt(15, 29) * 100 },
        { id: names[4]!, price: randInt(11, 24) * 100 + 50 },
      ],
      paid: 10000,
      drawer: [...drawer],
      counts: false,
    },
  ];
}

function ShekelsGame(props: GameEngineProps) {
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

  const steps = useMemo(
    () =>
      DealHistory.dealFresh(
        `SHEKELS:${level}:${dealNonce}`,
        (d) =>
          d
            .map((s) =>
              s.kind === "balance"
                ? `bal:${s.heaps[0].length}`
                : `${s.task}:${s.paid}:${s.goods[0]?.price ?? 0}`,
            )
            .join(";"),
        () => dealShekelSteps(level),
      ),
    [level, dealNonce],
  );

  const step = steps[stage] ?? steps[0];
  const [tray, setTray] = useState<number[]>([]);

  useEffect(() => {
    setTray([]);
  }, [step]);

  useEffect(() => {
    if (!step) return;
    if (step.kind === "balance") {
      configureStage({
        total: steps.length,
        question: "איפה יש יותר כסף?",
        source: "הרבה מטבעות הם לא תמיד הרבה כסף",
        hasHint: true,
      });
    } else {
      const qMap: Record<MoneyTaskKind, string> = {
        machine: "איזה מטבע מתאים למספר?",
        pay: "שלמו בדיוק את המחיר",
        breakUp: "פרטו לכסף קטן",
        change: "החזירו ללקוח עודף",
        fewest: "שלמו בכמה שפחות מטבעות ושטרות",
      };
      const srcMap: Record<MoneyTaskKind, string> = {
        machine: "הכניסו את המטבע המתאים למכונה",
        pay: "הקישו על מטבע במגש כדי להחזיר אותו לקופה",
        breakUp: "אותו סכום, במטבעות ובשטרות קטנים יותר",
        change: "חשבו כמה עודף מגיע ללקוח והניחו במגש",
        fewest: "התחילו מהשטרות והמטבעות הגדולים ביותר",
      };
      configureStage({
        total: steps.length,
        question: qMap[step.task],
        source: srcMap[step.task],
        hasHint: true,
      });
    }
  }, [step, steps.length, configureStage]);

  if (!step) return null;

  if (step.kind === "balance") {
    const sums = [
      step.heaps[0].reduce((a, b) => a + b, 0),
      step.heaps[1].reduce((a, b) => a + b, 0),
    ] as const;
    const targetSide = sums[0] > sums[1] ? 0 : 1;

    return (
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
          gap: 16,
          width: "100%",
          maxWidth: 700,
          margin: "0 auto",
        }}
      >
        {[0, 1].map((side) => {
          const isTarget = side === targetSide;
          return (
            <button
              key={side}
              type="button"
              disabled={solved}
              onClick={() =>
                submitAnswer(isTarget, {
                  completionSpeech: moneyText(sums[targetSide]),
                })
              }
              style={{
                background: solved && isTarget ? "#E6F8EC" : "#FFFDF6",
                border:
                  (solved && isTarget) || (hintActive && isTarget)
                    ? "3px solid #E79D13"
                    : "2px solid #C8D6D3",
                borderRadius: 20,
                padding: 16,
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "space-between",
                gap: 12,
                cursor: solved ? "default" : "pointer",
                transform: solved
                  ? `translateY(${isTarget ? "8px" : "-8px"})`
                  : undefined,
                transition: "transform 220ms ease",
              }}
            >
              <div
                style={{
                  display: "flex",
                  flexWrap: "wrap",
                  gap: 8,
                  justifyContent: "center",
                }}
              >
                {step.heaps[side as 0 | 1].map((val, idx) => (
                  <MoneyBadge key={idx} agorot={val} size={46} />
                ))}
              </div>
              <div
                style={{
                  width: "85%",
                  height: 10,
                  borderRadius: 6,
                  background: "#C98F3C",
                }}
              />
              {solved && (
                <div style={{ fontWeight: 800, fontSize: "1.15rem" }}>
                  {moneyText(sums[side as 0 | 1])}
                </div>
              )}
            </button>
          );
        })}
      </div>
    );
  }

  const totalGoodsPrice = step.goods.reduce((a, b) => a + b.price, 0);
  const target =
    step.task === "breakUp"
      ? step.paid
      : step.task === "change"
        ? step.paid - totalGoodsPrice
        : totalGoodsPrice;
  const sum = tray.reduce((a, b) => a + b, 0);
  const minPiecesCount = fewestCash(target).length;
  const hintNext =
    hintActive && !solved
      ? step.drawer
          .filter((v) => v <= target - sum)
          .reduce((m, v) => Math.max(m, v), 0)
      : 0;

  const checkTray = (nextTray: number[]) => {
    const s = nextTray.reduce((a, b) => a + b, 0);
    if (s === target) {
      if (step.task === "fewest" && nextTray.length > minPiecesCount) {
        submitAnswer(false);
      } else {
        submitAnswer(true, { completionSpeech: moneyText(target) });
      }
    }
  };

  const trayFull = tray.length >= 12;
  const putCoin = (val: number) => {
    if (solved || trayFull) return;
    dismissHint();
    if (step.task === "machine") {
      if (val === target) {
        setTray([val]);
        submitAnswer(true, { completionSpeech: moneyText(target) });
      } else {
        submitAnswer(false);
      }
      return;
    }
    const next = [...tray, val];
    setTray(next);
    checkTray(next);
  };

  const removeAt = (idx: number) => {
    if (solved) return;
    dismissHint();
    const next = tray.filter((_, i) => i !== idx);
    setTray(next);
    checkTray(next);
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        maxWidth: 740,
        margin: "0 auto",
      }}
    >
      {/* Counter: Goods & Paid Money */}
      <div
        style={{
          display: "flex",
          flexWrap: "wrap",
          gap: 12,
          alignItems: "center",
          justifyContent: "center",
          background: "#FFFDF6",
          border: "2px solid #DFD5BF",
          borderRadius: 18,
          padding: 14,
        }}
      >
        {step.goods.map((g, idx) => (
          <div
            key={idx}
            style={{
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              gap: 4,
              background: "#FFFFFF",
              border: "1.5px solid #E5DEC9",
              borderRadius: 14,
              padding: "8px 14px",
            }}
          >
            <ArtImage
              stem={`object_${g.id}`}
              style={{ width: 56, height: 56, objectFit: "contain" }}
            />
            <span
              dir="ltr"
              style={{
                background: "#FFE36B",
                padding: "2px 10px",
                borderRadius: 8,
                fontWeight: 800,
              }}
            >
              {moneyText(g.price)}
            </span>
          </div>
        ))}

        {step.paid > 0 && (
          <div
            style={{
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              gap: 6,
              padding: "8px 16px",
              borderRadius: 14,
              background: "#EFF7F4",
              border: "1.5px solid #B7D6CE",
            }}
          >
            <span style={{ fontWeight: 700, fontSize: "0.9rem" }}>
              {step.task === "breakUp" ? "לפרוט:" : "הלקוח שילם:"}
            </span>
            <MoneyBadge agorot={step.paid} size={52} />
          </div>
        )}
      </div>

      {/* Payment Tray */}
      {step.task !== "machine" && (
        <div
          data-destination={solved ? undefined : "payment"}
          style={{
            minHeight: 96,
            background: "#2F6F62",
            border: "5px solid #8A5B36",
            borderRadius: 20,
            padding: 12,
            display: "flex",
            flexDirection: "column",
            justifyContent: "space-between",
            gap: 8,
          }}
        >
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 8,
              alignItems: "center",
              justifyContent: "center",
            }}
          >
            {tray.length === 0 ? (
              <span
                style={{ color: "rgba(255,255,255,0.75)", fontWeight: 700 }}
              >
                הקישו על המטבעות והשטרות למטה כדי להניח במגש
              </span>
            ) : (
              tray.map((val, idx) => (
                <button
                  key={idx}
                  type="button"
                  disabled={solved}
                  onClick={() => removeAt(idx)}
                  style={{
                    background: "transparent",
                    border: "none",
                    padding: 0,
                    cursor: solved ? "default" : "pointer",
                  }}
                  title="החזרה לקופה"
                >
                  <MoneyBadge agorot={val} size={48} />
                </button>
              ))
            )}
          </div>
          {(step.counts || sum > target || solved) && tray.length > 0 && (
            <div
              dir="ltr"
              style={{
                alignSelf: "flex-start",
                background: "#FFFFFF",
                color: sum > target ? "#C92F2F" : "#173836",
                padding: "2px 10px",
                borderRadius: 8,
                fontWeight: 800,
              }}
            >
              {moneyText(sum)}
              {step.task === "fewest" &&
              sum === target &&
              tray.length > minPiecesCount
                ? " (אפשר בפחות!)"
                : ""}
            </div>
          )}
        </div>
      )}

      {/* Cash Drawer */}
      {!solved && (
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            gap: 10,
            justifyContent: "center",
          }}
        >
          {step.drawer.map((val) => {
            const lit = hintNext === val;
            return (
              <button
                key={val}
                type="button"
                {...(step.task !== "machine" && !trayFull
                  ? drag(() => putCoin(val), "div")
                  : {})}
                onClick={() => putCoin(val)}
                style={{
                  padding: 8,
                  borderRadius: 16,
                  background: lit ? "#FFF4D1" : "#FFFFFF",
                  border: lit ? "3px solid #E79D13" : "2px solid #DFD5BF",
                  cursor: "pointer",
                }}
              >
                <MoneyBadge agorot={val} size={52} />
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 8. SMART_SHOPPING (BUDGET SHELF, MEAL EXPIRY FRIDGE & RECEIPT CHECK)
 * ========================================================================== */

type ShopMeasure = "grams" | "liters" | "units";

interface ProductDef {
  id: string;
  he: string;
  pic: string;
  measure: ShopMeasure;
}

const SHOP_PRODUCTS: Record<string, ProductDef> = {
  pasta: { id: "pasta", he: "פסטה", pic: "object_pasta", measure: "grams" },
  rice: { id: "rice", he: "אורז", pic: "object_rice", measure: "grams" },
  almonds: {
    id: "almonds",
    he: "שקדים",
    pic: "object_almonds",
    measure: "grams",
  },
  juice: {
    id: "juice",
    he: "מיץ",
    pic: "object_juice_bottle",
    measure: "liters",
  },
  yogurt: {
    id: "yogurt",
    he: "יוגורט",
    pic: "object_yogurt_cup",
    measure: "units",
  },
  socks: { id: "socks", he: "גרביים", pic: "object_socks", measure: "units" },
  soap: { id: "soap", he: "סבון", pic: "object_soap", measure: "units" },
  notebook: {
    id: "notebook",
    he: "מחברת",
    pic: "object_notebook",
    measure: "units",
  },
  snack: { id: "snack", he: "חטיף", pic: "object_snack", measure: "units" },
  bread: { id: "bread", he: "לחם", pic: "object_bread", measure: "units" },
  milk: { id: "milk", he: "חלב", pic: "object_milk_carton", measure: "units" },
  corn: { id: "corn", he: "תירס", pic: "object_corn", measure: "units" },
  strawberry: {
    id: "strawberry",
    he: "תות",
    pic: "object_strawberry",
    measure: "units",
  },
  grapes: { id: "grapes", he: "ענבים", pic: "object_grapes", measure: "units" },
  apple: { id: "apple", he: "תפוח", pic: "object_apple", measure: "units" },
  pencil: {
    id: "pencil",
    he: "עיפרון",
    pic: "object_pencil",
    measure: "units",
  },
};

type ShopPromo =
  | { kind: "plain" }
  | { kind: "oneFree" }
  | { kind: "half" }
  | { kind: "pair"; value: number }
  | { kind: "percent"; value: number }
  | { kind: "off"; value: number };

function promoCost(promo: ShopPromo, price: number, count: number): number {
  switch (promo.kind) {
    case "plain":
      return price * count;
    case "oneFree":
      return price * Math.floor((count + 1) / 2);
    case "half":
      return price * count - Math.floor(count / 2) * Math.floor(price / 2);
    case "pair":
      return Math.floor(count / 2) * promo.value + (count % 2) * price;
    case "percent":
      return Math.floor((price * count * (100 - promo.value)) / 100);
    case "off":
      return (price - promo.value) * count;
  }
}

function promoBadge(promo: ShopPromo): string | null {
  switch (promo.kind) {
    case "plain":
      return null;
    case "oneFree":
      return "1+1";
    case "half":
      return "השני בחצי מחיר";
    case "pair":
      return `2 ב־${moneyText(promo.value)}`;
    case "percent":
      return `${promo.value}% הנחה`;
    case "off":
      return `${moneyText(promo.value)} הנחה`;
  }
}

function measureText(measure: ShopMeasure, n: number): string {
  if (measure === "grams") {
    if (n === 1000) return "1 ק״ג";
    if (n === 1500) return "1.5 ק״ג";
    if (n === 2000) return "2 ק״ג";
    if (n === 3000) return "3 ק״ג";
    return `${n} גרם`;
  }
  if (measure === "liters") return `${n} ליטר`;
  return n === 1 ? "יחידה 1" : `${n} יחידות`;
}

interface ShopPack {
  product: string;
  amount: number;
  price: number; // agorot
  deal: ShopPromo;
}

interface ShopTripTask {
  kind: "shop";
  list: { product: string; amount: number }[];
  packs: ShopPack[];
  best: number[];
  budget: number;
}

interface MealPlanTask {
  kind: "meals";
  days: number;
  foods: { id: number; product: string; last: number }[];
}

interface ReceiptTask {
  kind: "receipt";
  goods: { pack: ShopPack; count: number }[];
  lines: {
    product: string;
    count: number;
    amount: number;
    right: number;
    mistake: string | null;
  }[];
}

type ShoppingRound = ShopTripTask | MealPlanTask | ReceiptTask;

function computeCheapestPacks(
  list: { product: string; amount: number }[],
  packs: ShopPack[],
): number[] {
  const best = new Array<number>(packs.length).fill(0);
  for (const need of list) {
    const places = packs
      .map((p, idx) => (p.product === need.product ? idx : -1))
      .filter((idx) => idx >= 0);
    let minPrice = Number.MAX_SAFE_INTEGER;
    let minCount = Number.MAX_SAFE_INTEGER;

    const fill = (at: number, left: number, paid: number, counts: number[]) => {
      if (left <= 0) {
        const totalCnt = counts.reduce((a, b) => a + b, 0);
        if (paid < minPrice || (paid === minPrice && totalCnt < minCount)) {
          minPrice = paid;
          minCount = totalCnt;
          places.forEach((pl, i) => {
            best[pl] = counts[i] ?? 0;
          });
        }
        return;
      }
      if (at >= places.length) return;
      const pk = packs[places[at]!]!;
      const maxC = Math.ceil(left / pk.amount);
      for (let c = 0; c <= maxC; c++) {
        fill(
          at + 1,
          left - c * pk.amount,
          paid + promoCost(pk.deal, pk.price, c),
          [...counts, c],
        );
      }
    };
    fill(0, need.amount, 0, []);
  }
  return best;
}

function makeShopTrip(
  list: { product: string; amount: number }[],
  allPacks: ShopPack[],
): ShopTripTask {
  const packs = list.flatMap((need) =>
    shuffleArray(allPacks.filter((p) => p.product === need.product)),
  );
  const best = computeCheapestPacks(list, packs);
  const budget = packs.reduce(
    (acc, pk, i) => acc + promoCost(pk.deal, pk.price, best[i] ?? 0),
    0,
  );
  return { kind: "shop", list, packs, best, budget };
}

function dealMealPlan(days: number, extra: number): MealPlanTask {
  const fresh = ["yogurt", "milk", "bread", "strawberry", "grapes", "apple"];
  for (let tries = 0; tries < 80; tries++) {
    const lasts = Array.from({ length: days }, (_, d) => randInt(d, days - 1));
    const urgent = lasts.filter((l) => l < days - 1).length;
    const isIdentity = lasts.every((l, i) => l === i);
    if (urgent < 2 || isIdentity) continue;
    const extras = Array.from({ length: extra }, () => randInt(0, days - 3));
    const allLasts = [...lasts, ...extras];
    const prods = shuffleArray(fresh);
    return {
      kind: "meals",
      days,
      foods: shuffleArray(
        allLasts.map((last, idx) => ({
          id: idx,
          product: prods[idx]!,
          last,
        })),
      ),
    };
  }
  return {
    kind: "meals",
    days: 4,
    foods: [
      { id: 0, product: "milk", last: 1 },
      { id: 1, product: "yogurt", last: 0 },
      { id: 2, product: "bread", last: 2 },
      { id: 3, product: "apple", last: 3 },
    ],
  };
}

function dealReceiptCheck(size: number, mistakesCount: number): ReceiptTask {
  const soldPrices: Record<string, number> = {
    bread: 8,
    milk: 7,
    corn: 13,
    pasta: 6,
    rice: 9,
    juice: 12,
    soap: 5,
    notebook: 10,
    almonds: 21,
    socks: 15,
    apple: 3,
    pencil: 4,
  };
  const names = shuffleArray(Object.keys(soldPrices));
  const hard = mistakesCount > 1;
  const offer: ShopPromo | null = hard
    ? Math.random() < 0.5
      ? { kind: "oneFree" }
      : { kind: "half" }
    : null;

  const goods = names.slice(0, size).map((product, i) => {
    const base = (soldPrices[product] ?? 5) * 100;
    if (i === 0 && offer) {
      return {
        pack: { product, amount: 1, price: base * 2, deal: offer },
        count: 2,
      };
    }
    return {
      pack: {
        product,
        amount: 1,
        price: base + (hard ? pickOne([0, 50, 90]) : 0),
        deal: { kind: "plain" } as ShopPromo,
      },
      count: 1,
    };
  });

  const kinds = shuffleArray([
    "חייבו פעמיים",
    "המחיר לא נכון",
    "את זה לא קנינו",
    ...(hard ? ["המבצע לא ירד"] : []),
  ]).slice(0, mistakesCount);

  const lines: ReceiptTask["lines"] = [];
  goods.forEach((item, i) => {
    const right = promoCost(item.pack.deal, item.pack.price, item.count);
    if (i === 0 && kinds.includes("המבצע לא ירד")) {
      lines.push({
        product: item.pack.product,
        count: item.count,
        amount: item.pack.price * item.count,
        right,
        mistake: "המבצע לא ירד",
      });
    } else if (i === 1 && kinds.includes("המחיר לא נכון")) {
      lines.push({
        product: item.pack.product,
        count: item.count,
        amount: right + pickOne([200, 300, 500]),
        right,
        mistake: "המחיר לא נכון",
      });
    } else {
      lines.push({
        product: item.pack.product,
        count: item.count,
        amount: right,
        right,
        mistake: null,
      });
    }
    if (i === 2 && kinds.includes("חייבו פעמיים")) {
      lines.push({
        product: item.pack.product,
        count: item.count,
        amount: right,
        right: 0,
        mistake: "חייבו פעמיים",
      });
    }
  });

  if (kinds.includes("את זה לא קנינו")) {
    const extraP = names[size] ?? "pencil";
    lines.push({
      product: extraP,
      count: 1,
      amount: (soldPrices[extraP] ?? 4) * 100,
      right: 0,
      mistake: "את זה לא קנינו",
    });
  }

  return {
    kind: "receipt",
    goods: shuffleArray(goods),
    lines: shuffleArray(lines),
  };
}

function dealShoppingRounds(level: Level): ShoppingRound[] {
  const pk = (
    product: string,
    amount: number,
    shekels: number,
    deal: ShopPromo = { kind: "plain" },
  ): ShopPack => ({
    product,
    amount,
    price: shekels * 100,
    deal,
  });

  const pasta = [pk("pasta", 500, 6), pk("pasta", 1000, 11)];
  const juice = [pk("juice", 1, 7), pk("juice", 2, 15)];
  const yogurt = [pk("yogurt", 1, 4), pk("yogurt", 4, 14)];
  const rice = [pk("rice", 500, 5), pk("rice", 1000, 8), pk("rice", 2000, 18)];
  const almonds = [
    pk("almonds", 250, 10),
    pk("almonds", 400, 18),
    pk("almonds", 500, 21),
  ];

  if (level !== 3) {
    return [
      Math.random() < 0.5
        ? makeShopTrip(
            [{ product: "pasta", amount: pickOne([1000, 1500, 2000]) }],
            pasta,
          )
        : makeShopTrip([{ product: "yogurt", amount: randInt(4, 6) }], yogurt),
      makeShopTrip([{ product: "juice", amount: pickOne([2, 4]) }], juice),
      dealMealPlan(4, 0),
      makeShopTrip(
        [
          { product: "rice", amount: pickOne([1000, 1500, 2000]) },
          { product: "soap", amount: 2 },
        ],
        [...rice.slice(0, 2), pk("soap", 1, 9), pk("soap", 1, 6)],
      ),
      dealReceiptCheck(4, 1),
    ];
  }

  const deals = shuffleArray([
    makeShopTrip(
      [{ product: "socks", amount: 3 }],
      [pk("socks", 1, 20, { kind: "oneFree" }), pk("socks", 1, 12)],
    ),
    makeShopTrip(
      [{ product: "soap", amount: 2 }],
      [
        pk("soap", 1, 12, { kind: "half" }),
        pk("soap", 1, 12, { kind: "percent", value: 30 }),
      ],
    ),
    makeShopTrip(
      [{ product: "snack", amount: 2 }],
      [pk("snack", 1, 13, { kind: "pair", value: 2400 }), pk("snack", 1, 11)],
    ),
    makeShopTrip(
      [{ product: "notebook", amount: 2 }],
      [
        pk("notebook", 1, 20, { kind: "percent", value: 25 }),
        pk("notebook", 1, 20, { kind: "off", value: 400 }),
        pk("notebook", 1, 22, { kind: "half" }),
      ],
    ),
  ]);

  const first =
    Math.random() < 0.5
      ? makeShopTrip(
          [{ product: "almonds", amount: pickOne([750, 1000]) }],
          almonds,
        )
      : makeShopTrip([{ product: "rice", amount: 3000 }], rice);

  const last =
    Math.random() < 0.5
      ? makeShopTrip(
          [
            { product: "juice", amount: 3 },
            { product: "soap", amount: 2 },
          ],
          [...juice, pk("soap", 1, 8, { kind: "half" }), pk("soap", 1, 7)],
        )
      : makeShopTrip(
          [
            { product: "yogurt", amount: 6 },
            { product: "snack", amount: 3 },
          ],
          [
            ...yogurt,
            pk("snack", 1, 8, { kind: "oneFree" }),
            pk("snack", 1, 6),
          ],
        );

  return [
    first,
    deals[0]!,
    dealMealPlan(5, 1),
    deals[1]!,
    dealReceiptCheck(5, 2),
    last,
  ];
}

const MEAL_DAYS = ["ראשון", "שני", "שלישי", "רביעי", "חמישי"] as const;

function mealSchedulePossible(
  plan: (number | null)[],
  foods: MealPlanTask["foods"],
): boolean {
  const used = new Set(plan.filter((x): x is number => x !== null));
  const rest = foods
    .filter((f) => !used.has(f.id))
    .sort((a, b) => a.last - b.last);
  for (let d = 0; d < plan.length; d++) {
    if (plan[d] !== null) continue;
    const idx = rest.findIndex((f) => f.last >= d);
    if (idx < 0) return false;
    rest.splice(idx, 1);
  }
  return true;
}

function SmartShoppingGame(props: GameEngineProps) {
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
        `SMART_SHOPPING:${level}:${dealNonce}`,
        (d) => d.map((r) => r.kind).join(";"),
        () => dealShoppingRounds(level),
      ),
    [level, dealNonce],
  );

  const round = rounds[stage] ?? rounds[0];
  const [cart, setCart] = useState<number[]>([]);
  const [mealPlan, setMealPlan] = useState<(number | null)[]>([]);
  const [pickedFood, setPickedFood] = useState<number | null>(null);
  const [foundLines, setFoundLines] = useState<number[]>([]);

  useEffect(() => {
    setCart([]);
    setPickedFood(null);
    setFoundLines([]);
    if (round?.kind === "meals") {
      setMealPlan(new Array<number | null>(round.days).fill(null));
    }
  }, [round]);

  useEffect(() => {
    if (!round) return;
    if (round.kind === "shop") {
      configureStage({
        total: rounds.length,
        question: `קנו הכול בתקציב (${moneyText(round.budget)})`,
        source: "משווים את המחיר לאותה כמות. תרגיל לימודי, לא ייעוץ צרכני",
        hasHint: true,
      });
    } else if (round.kind === "meals") {
      configureStage({
        total: rounds.length,
        question: "מה אוכלים כל יום?",
        source:
          round.foods.length > round.days
            ? "יש יותר אוכל מימים — מה שנשאר היה עדיף לא לקנות"
            : "קודם אוכלים את מה שמתקלקל ראשון",
        hasHint: true,
      });
    } else {
      const mCnt = round.lines.filter((l) => l.mistake !== null).length;
      configureStage({
        total: rounds.length,
        question: mCnt === 1 ? "מצאו את הטעות בקבלה" : "מצאו שתי טעויות בקבלה",
        source: "השוו בין המוצרים שקנינו ובין השורות שבקבלה",
        hasHint: true,
      });
    }
  }, [round, rounds.length, configureStage]);

  if (!round) return null;

  if (round.kind === "shop") {
    const countOf = (pkIdx: number, cList = cart) =>
      cList.filter((i) => i === pkIdx).length;
    const calcSum = (cList = cart) =>
      round.packs.reduce(
        (acc, pk, idx) =>
          acc + promoCost(pk.deal, pk.price, countOf(idx, cList)),
        0,
      );
    const boughtAmount = (prod: string, cList = cart) =>
      cList.reduce(
        (acc, idx) =>
          acc +
          (round.packs[idx]?.product === prod ? round.packs[idx]!.amount : 0),
        0,
      );
    const isFull = (cList = cart) =>
      round.list.every((n) => boughtAmount(n.product, cList) >= n.amount);

    const curSum = calcSum();
    const hintPackIdx =
      hintActive && !solved
        ? round.packs.findIndex(
            (_, idx) => countOf(idx) < (round.best[idx] ?? 0),
          )
        : -1;

    const cartFull = cart.length >= 10;
    const addPack = (pkIdx: number) => {
      if (solved || cartFull) return;
      dismissHint();
      const next = [...cart, pkIdx];
      setCart(next);
      if (isFull(next)) {
        const s = calcSum(next);
        if (s <= round.budget) {
          submitAnswer(true, { completionSpeech: "קנינו בתקציב!" });
        } else {
          submitAnswer(false, {
            explanation: "אפשר לשלם פחות — הקישו על מוצר בעגלה להחזרה",
          });
        }
      }
    };

    const removeCartAt = (place: number) => {
      if (solved) return;
      dismissHint();
      const next = cart.filter((_, i) => i !== place);
      setCart(next);
      if (isFull(next) && calcSum(next) <= round.budget) {
        submitAnswer(true, { completionSpeech: "קנינו בתקציב!" });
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
          maxWidth: 760,
          margin: "0 auto",
        }}
      >
        {/* Shopping List + Budget Bar */}
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(220px, 1fr))",
            gap: 10,
          }}
        >
          <div
            style={{
              background: "#FFF7D6",
              border: "2px solid #E4C768",
              borderRadius: 14,
              padding: "8px 14px",
            }}
          >
            <div style={{ fontWeight: 800, marginBottom: 4 }}>רשימת קניות:</div>
            {round.list.map((need, idx) => {
              const def = SHOP_PRODUCTS[need.product]!;
              const done = boughtAmount(need.product) >= need.amount;
              return (
                <div
                  key={idx}
                  style={{
                    fontWeight: 700,
                    color: done ? "#2E8B45" : "var(--ink)",
                  }}
                >
                  {done ? "✓ " : "• "}
                  {def.he} — {measureText(def.measure, need.amount)}
                </div>
              );
            })}
          </div>

          <div
            style={{
              background: "#FFFDF6",
              border: "2px solid #DFD5BF",
              borderRadius: 14,
              padding: "8px 14px",
              display: "flex",
              flexDirection: "column",
              justifyContent: "center",
              gap: 6,
            }}
          >
            <div
              style={{
                display: "flex",
                justifyContent: "space-between",
                fontWeight: 800,
              }}
            >
              <span>תקציב: {moneyText(round.budget)}</span>
              <span
                style={{
                  color: curSum > round.budget ? "#C92F2F" : "#2E8B45",
                }}
              >
                בעגלה: {moneyText(curSum)}
              </span>
            </div>
            <div
              style={{
                height: 14,
                borderRadius: 999,
                background: "#E3E0D6",
                overflow: "hidden",
              }}
            >
              <div
                style={{
                  width: `${Math.min(100, (curSum / Math.max(1, round.budget)) * 100)}%`,
                  height: "100%",
                  background: curSum > round.budget ? "#D9483B" : "#55B06B",
                }}
              />
            </div>
          </div>
        </div>

        {/* Store Shelf Packages */}
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(150px, 1fr))",
            gap: 10,
            background: "#F3E3C6",
            borderRadius: 16,
            padding: 12,
          }}
        >
          {round.packs.map((pk, idx) => {
            const def = SHOP_PRODUCTS[pk.product]!;
            const badge = promoBadge(pk.deal);
            const pic =
              pk.product === "yogurt" && pk.amount === 4
                ? "object_yogurt_four"
                : def.pic;
            const lit = hintPackIdx === idx;
            return (
              <button
                key={idx}
                type="button"
                disabled={solved}
                {...(!solved && !cartFull
                  ? drag(() => addPack(idx), "img")
                  : {})}
                onClick={() => addPack(idx)}
                style={{
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 4,
                  padding: 10,
                  borderRadius: 14,
                  background: "#FFFFFF",
                  border: lit ? "3px solid #E79D13" : "2px solid #DFD5BF",
                  cursor: solved ? "default" : "pointer",
                }}
              >
                {badge && (
                  <span
                    style={{
                      background: "#E0562C",
                      color: "#FFFFFF",
                      fontSize: "0.78rem",
                      fontWeight: 800,
                      padding: "2px 8px",
                      borderRadius: 999,
                    }}
                  >
                    {badge}
                  </span>
                )}
                <ArtImage
                  stem={pic}
                  style={{ width: 54, height: 54, objectFit: "contain" }}
                />
                <div style={{ fontWeight: 800 }}>
                  {def.he}{" "}
                  {!(def.measure === "units" && pk.amount === 1)
                    ? `(${measureText(def.measure, pk.amount)})`
                    : ""}
                </div>
                <div
                  dir="ltr"
                  style={{
                    background: "#FFE36B",
                    padding: "2px 10px",
                    borderRadius: 8,
                    fontWeight: 800,
                  }}
                >
                  {moneyText(pk.price)}
                </div>
              </button>
            );
          })}
        </div>

        {/* Cart */}
        <div
          data-destination={solved ? undefined : "cart"}
          style={{
            minHeight: 74,
            background: "#EFF3F6",
            border: "3px solid #7C8794",
            borderRadius: 16,
            padding: 10,
            display: "flex",
            flexWrap: "wrap",
            gap: 8,
            alignItems: "center",
          }}
        >
          <span style={{ fontWeight: 800, marginInlineEnd: 6 }}>🛒 עגלה:</span>
          {cart.length === 0 ? (
            <span style={{ color: "#607080" }}>
              הקישו על מוצרים במדף כדי להוסיף
            </span>
          ) : (
            cart.map((pkIdx, place) => {
              const pk = round.packs[pkIdx]!;
              const def = SHOP_PRODUCTS[pk.product]!;
              return (
                <button
                  key={place}
                  type="button"
                  disabled={solved}
                  onClick={() => removeCartAt(place)}
                  style={{
                    padding: "4px 10px",
                    borderRadius: 10,
                    border: "1.5px solid #BDC8D2",
                    background: "#FFFFFF",
                    fontWeight: 700,
                    cursor: solved ? "default" : "pointer",
                  }}
                >
                  {def.he} ({measureText(def.measure, pk.amount)}) ✕
                </button>
              );
            })
          )}
        </div>
      </div>
    );
  }

  if (round.kind === "meals") {
    const usedIds = new Set(mealPlan.filter((x): x is number => x !== null));
    const firstFreeDay = mealPlan.indexOf(null);
    const hintFood =
      hintActive && !solved && firstFreeDay >= 0
        ? (round.foods
            .filter((f) => !usedIds.has(f.id) && f.last >= firstFreeDay)
            .sort((a, b) => a.last - b.last)[0] ?? null)
        : null;

    const assignToDay = (day: number, id = pickedFood) => {
      if (solved || id === null || usedIds.has(id) || mealPlan[day] !== null)
        return;
      dismissHint();
      const food = round.foods.find((f) => f.id === id);
      if (!food) return;
      setPickedFood(null);
      if (food.last < day) {
        submitAnswer(false);
        return;
      }
      const next = [...mealPlan];
      next[day] = food.id;
      if (!mealSchedulePossible(next, round.foods)) {
        submitAnswer(false);
        return;
      }
      setMealPlan(next);
      if (next.every((x) => x !== null)) {
        submitAnswer(true, { completionSpeech: "שמרנו על האוכל!" });
      }
    };

    return (
      <div
        data-drop-board
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 14,
          width: "100%",
          maxWidth: 740,
          margin: "0 auto",
        }}
      >
        {/* Days of the Week Columns */}
        <div
          style={{
            display: "grid",
            gridTemplateColumns: `repeat(${round.days}, minmax(0, 1fr))`,
            gap: 8,
          }}
        >
          {Array.from({ length: round.days }, (_, day) => {
            const fid = mealPlan[day];
            const food = round.foods.find((f) => f.id === fid);
            const def = food ? SHOP_PRODUCTS[food.product]! : null;
            const lit =
              !solved &&
              ((hintActive && firstFreeDay === day) ||
                (pickedFood !== null && fid === null));
            return (
              <button
                key={day}
                type="button"
                disabled={solved || fid !== null}
                data-destination={
                  solved || fid !== null ? undefined : String(day)
                }
                onClick={() => assignToDay(day)}
                style={{
                  borderRadius: 14,
                  overflow: "hidden",
                  border: lit
                    ? "3px solid #E79D13"
                    : fid !== null
                      ? "2.5px solid #3FA35B"
                      : "2px solid #B8D4E3",
                  background: "#FFFFFF",
                  padding: 0,
                  minHeight: 112,
                  display: "flex",
                  flexDirection: "column",
                  cursor: solved || fid !== null ? "default" : "pointer",
                }}
              >
                <div
                  style={{
                    background: "#2F78C8",
                    color: "#FFFFFF",
                    fontWeight: 800,
                    padding: "4px 6px",
                    width: "100%",
                    textAlign: "center",
                    fontSize: "0.9rem",
                  }}
                >
                  {MEAL_DAYS[day]}
                </div>
                <div
                  style={{
                    flex: 1,
                    width: "100%",
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    justifyContent: "center",
                    padding: 6,
                  }}
                >
                  {def ? (
                    <>
                      <ArtImage
                        stem={def.pic}
                        style={{ width: 46, height: 46, objectFit: "contain" }}
                      />
                      <span style={{ fontSize: "0.82rem", fontWeight: 700 }}>
                        {def.he}
                      </span>
                    </>
                  ) : (
                    <span style={{ color: "#95AAB8", fontSize: "0.85rem" }}>
                      פנוי
                    </span>
                  )}
                </div>
              </button>
            );
          })}
        </div>

        {/* Fridge Items */}
        {!solved && (
          <div
            style={{
              background: "#DCEEF7",
              border: "4px solid #AEBAC6",
              borderRadius: 20,
              padding: 12,
              display: "flex",
              flexWrap: "wrap",
              gap: 10,
              justifyContent: "center",
            }}
          >
            <KeepPlaces>
              {round.foods
                .filter((f) => !usedIds.has(f.id))
                .map((food) => {
                  const def = SHOP_PRODUCTS[food.product]!;
                  const active =
                    pickedFood === food.id || hintFood?.id === food.id;
                  return (
                    <button
                      key={food.id}
                      type="button"
                      {...drag(
                        (day) => assignToDay(Number(day), food.id),
                        "img",
                      )}
                      onClick={() =>
                        setPickedFood(pickedFood === food.id ? null : food.id)
                      }
                      style={{
                        width: 118,
                        padding: 8,
                        borderRadius: 16,
                        background: "#FFFFFF",
                        border: active
                          ? "3px solid #E79D13"
                          : "2px solid #DFD5BF",
                        display: "flex",
                        flexDirection: "column",
                        alignItems: "center",
                        gap: 4,
                        cursor: "pointer",
                      }}
                    >
                      <ArtImage
                        stem={def.pic}
                        style={{ width: 48, height: 48, objectFit: "contain" }}
                      />
                      <span style={{ fontWeight: 800, fontSize: "0.9rem" }}>
                        {def.he}
                      </span>
                      <span
                        style={{
                          background: "#FFE36B",
                          borderRadius: 8,
                          padding: "2px 6px",
                          fontSize: "0.78rem",
                          fontWeight: 800,
                        }}
                      >
                        טוב עד {MEAL_DAYS[food.last]}
                      </span>
                    </button>
                  );
                })}
            </KeepPlaces>
          </div>
        )}
      </div>
    );
  }

  // ReceiptCheck
  const totalMistakes = round.lines.filter((l) => l.mistake !== null).length;
  const hintLineIdx =
    hintActive && !solved
      ? round.lines.findIndex(
          (l, idx) => l.mistake !== null && !foundLines.includes(idx),
        )
      : -1;

  const tapReceiptLine = (idx: number) => {
    if (solved) return;
    dismissHint();
    const tapped = round.lines[idx]!;
    let hitIdx = tapped.mistake !== null ? idx : -1;
    if (hitIdx < 0) {
      hitIdx = round.lines.findIndex(
        (l) => l.mistake === "חייבו פעמיים" && l.product === tapped.product,
      );
    }
    if (hitIdx < 0) {
      submitAnswer(false);
      return;
    }
    if (foundLines.includes(hitIdx)) return;
    const next = [...foundLines, hitIdx];
    setFoundLines(next);
    if (next.length === totalMistakes) {
      submitAnswer(true, { completionSpeech: "הקבלה תוקנה!" });
    }
  };

  return (
    <div
      style={{
        display: "grid",
        gridTemplateColumns: "repeat(auto-fit, minmax(260px, 1fr))",
        gap: 14,
        width: "100%",
        maxWidth: 760,
        margin: "0 auto",
      }}
    >
      {/* Bought Goods on Conveyor Belt */}
      <div
        style={{
          background: "#F4EFE2",
          border: "2px solid #D7CCB6",
          borderRadius: 18,
          padding: 12,
          display: "flex",
          flexDirection: "column",
          gap: 8,
        }}
      >
        <div style={{ fontWeight: 800 }}>מה שבאמת קנינו:</div>
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
            gap: 8,
          }}
        >
          {round.goods.map((item, idx) => {
            const def = SHOP_PRODUCTS[item.pack.product]!;
            const badge = promoBadge(item.pack.deal);
            return (
              <div
                key={idx}
                style={{
                  background: "#FFFFFF",
                  borderRadius: 12,
                  padding: 8,
                  border: "1.5px solid #E3DAC7",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 2,
                }}
              >
                {badge && (
                  <span
                    style={{
                      background: "#E0562C",
                      color: "#FFFFFF",
                      fontSize: "0.72rem",
                      fontWeight: 800,
                      padding: "1px 6px",
                      borderRadius: 999,
                    }}
                  >
                    {badge}
                  </span>
                )}
                <ArtImage
                  stem={def.pic}
                  style={{ width: 42, height: 42, objectFit: "contain" }}
                />
                <span style={{ fontWeight: 800, fontSize: "0.9rem" }}>
                  {def.he} {item.count > 1 ? `×${item.count}` : ""}
                </span>
                <span
                  dir="ltr"
                  style={{
                    background: "#FFE36B",
                    borderRadius: 6,
                    padding: "1px 8px",
                    fontSize: "0.85rem",
                    fontWeight: 800,
                  }}
                >
                  {moneyText(item.pack.price)}
                </span>
              </div>
            );
          })}
        </div>
      </div>

      {/* Receipt Paper */}
      <div
        style={{
          background: "#FFFFFF",
          border: "2px dashed #AEB7C0",
          borderRadius: 16,
          padding: 14,
          display: "flex",
          flexDirection: "column",
          gap: 8,
        }}
      >
        <div
          style={{
            fontWeight: 800,
            textAlign: "center",
            borderBottom: "1px solid #E1E6EB",
            paddingBottom: 6,
          }}
        >
          🧾 קבלה — הקישו על שורה שגויה
        </div>
        {round.lines.map((line, idx) => {
          const def = SHOP_PRODUCTS[line.product]!;
          const isFound = foundLines.includes(idx);
          const isHint = hintLineIdx === idx;
          return (
            <button
              key={idx}
              type="button"
              disabled={solved || isFound}
              onClick={() => tapReceiptLine(idx)}
              style={{
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                padding: "8px 12px",
                borderRadius: 10,
                border: isHint
                  ? "2.5px solid #E79D13"
                  : isFound
                    ? "2px solid #D9483B"
                    : "1.5px solid #E4E8EC",
                background: isFound
                  ? "#FFEAE6"
                  : isHint
                    ? "#FFF6D6"
                    : "#FAFBFD",
                cursor: solved || isFound ? "default" : "pointer",
                fontWeight: 700,
              }}
            >
              <span>
                {def.he} {line.count > 1 ? `(${line.count} יח׳)` : ""}
                {isFound && line.mistake ? ` — ${line.mistake}` : ""}
              </span>
              <span
                dir="ltr"
                style={{
                  textDecoration: isFound ? "line-through" : undefined,
                  fontWeight: 800,
                }}
              >
                {moneyText(line.amount)}
              </span>
            </button>
          );
        })}
      </div>
    </div>
  );
}

/* ============================================================================
 * 9. CURRENCY (POSTCARDS, EXCHANGE COUNTER, WORLD SHOPS & RATE SLIDER)
 * ========================================================================== */

type WorldCode = "ILS" | "USD" | "EUR" | "GBP" | "JPY" | "CHF";

interface CurrencyInfo {
  code: WorldCode;
  name: string;
  country: string;
  symbol: string;
  picture: string;
  color: string;
}

const WORLD_CURRENCIES: Record<WorldCode, CurrencyInfo> = {
  ILS: {
    code: "ILS",
    name: "שקל",
    country: "ישראל",
    symbol: "₪",
    picture: "object_card_israel",
    color: "#2F78C8",
  },
  USD: {
    code: "USD",
    name: "דולר",
    country: "ארצות הברית",
    symbol: "$",
    picture: "object_card_usa",
    color: "#4E8F5B",
  },
  EUR: {
    code: "EUR",
    name: "אירו",
    country: "צרפת",
    symbol: "€",
    picture: "object_card_france",
    color: "#C77D2E",
  },
  GBP: {
    code: "GBP",
    name: "לירה שטרלינג",
    country: "בריטניה",
    symbol: "£",
    picture: "object_card_britain",
    color: "#7A5BA8",
  },
  JPY: {
    code: "JPY",
    name: "ין",
    country: "יפן",
    symbol: "¥",
    picture: "object_card_japan",
    color: "#B8465A",
  },
  CHF: {
    code: "CHF",
    name: "פרנק",
    country: "שווייץ",
    symbol: "Fr",
    picture: "object_card_switzerland",
    color: "#2F8C94",
  },
};

interface ExchangeRateRow {
  code: WorldCode;
  sell: number; // agorot
  buy?: number; // agorot
  per: number;
}

function rateToShekels(
  rate: ExchangeRateRow,
  units: number,
  agorot?: number,
): number {
  return Math.floor((units * (agorot ?? rate.sell)) / rate.per / 100);
}

type CurrencyRound =
  | {
      kind: "postcards";
      cards: WorldCode[];
      notes: WorldCode[];
      codes: boolean;
    }
  | {
      kind: "exchange";
      rates: ExchangeRateRow[];
      question: string;
      story: string;
      picture: string;
      tag: string;
      payCurrency: WorldCode;
      drawer: number[];
      target: number;
      live: boolean;
      trap?: number;
      reason?: string;
    }
  | {
      kind: "shops";
      rates: ExchangeRateRow[];
      shops: { code: WorldCode; price: number }[];
    }
  | {
      kind: "rate";
      start: number;
      target: number;
    };

function dealCurrencyRounds(level: Level): CurrencyRound[] {
  const shekelPieces = [1, 2, 5, 10, 20, 50, 100, 200];

  if (level !== 3) {
    const first = shuffleArray<WorldCode>([
      "ILS",
      "USD",
      "EUR",
      pickOne<WorldCode>(["GBP", "JPY", "CHF"]),
    ]);
    const second = shuffleArray<WorldCode>([
      "USD",
      "EUR",
      ...shuffleArray<WorldCode>(["ILS", "GBP", "JPY", "CHF"]).slice(0, 2),
    ]);
    const dollar: ExchangeRateRow = {
      code: "USD",
      sell: pickOne([300, 400]),
      per: 1,
    };
    const euro: ExchangeRateRow = {
      code: "EUR",
      sell: pickOne([400, 500]),
      per: 1,
    };
    const usdPrice = randInt(4, 12);
    const eurCount = randInt(3, 12);
    const haveShekels = rateToShekels(euro, eurCount);

    return [
      {
        kind: "postcards",
        cards: first,
        notes: shuffleArray(first),
        codes: false,
      },
      {
        kind: "exchange",
        rates: [dollar],
        question: "שלמו בשקלים",
        story: `המחיר: $${usdPrice}`,
        picture: "object_camera",
        tag: `$${usdPrice}`,
        payCurrency: "ILS",
        drawer: shekelPieces.slice(0, 6),
        target: rateToShekels(dollar, usdPrice),
        live: true,
      },
      {
        kind: "postcards",
        cards: second,
        notes: shuffleArray(second),
        codes: true,
      },
      {
        kind: "exchange",
        rates: [euro],
        question: "החליפו לאירו",
        story: `יש לנו ₪${haveShekels}`,
        picture: "object_suitcase",
        tag: `₪${haveShekels}`,
        payCurrency: "EUR",
        drawer: [1, 2, 5, 10, 20],
        target: eurCount,
        live: true,
      },
    ];
  }

  // TEEN
  const board: ExchangeRateRow[] = [
    { code: "USD", sell: 370, buy: 350, per: 1 },
    { code: "EUR", sell: 410, buy: 390, per: 1 },
  ];
  const makeCounter = (customerBuys: boolean): CurrencyRound => {
    const rate = pickOne(board);
    const info = WORLD_CURRENCIES[rate.code];
    const amount = pickOne([50, 100]);
    const buyRate = rate.buy ?? rate.sell;
    return {
      kind: "exchange",
      rates: board,
      question: customerBuys ? "כמה הוא משלם?" : "כמה הוא מקבל?",
      story: `${customerBuys ? "הלקוח קונה" : "הלקוח מוכר"} ${info.symbol}${amount}`,
      picture: "object_suitcase",
      tag: `${info.symbol}${amount}`,
      payCurrency: "ILS",
      drawer: shekelPieces,
      target: rateToShekels(rate, amount, customerBuys ? rate.sell : buyRate),
      live: false,
      trap: rateToShekels(rate, amount, customerBuys ? buyRate : rate.sell),
      reason: customerBuys
        ? "הדלפק מוכר לו (שער מכירה)"
        : "הדלפק קונה ממנו (שער קנייה)",
    };
  };

  const abroad: ExchangeRateRow =
    Math.random() < 0.5
      ? { code: "USD", sell: randInt(32, 38) * 10, per: 1 }
      : { code: "JPY", sell: 250, per: 100 };
  const abroadPrice =
    abroad.code === "USD"
      ? pickOne([20, 30, 40, 50])
      : pickOne([400, 600, 800, 1000]);
  const abroadInfo = WORLD_CURRENCIES[abroad.code];

  let shopsRound: Extract<CurrencyRound, { kind: "shops" }> | null = null;
  for (let tries = 0; tries < 60 && !shopsRound; tries++) {
    const rates: ExchangeRateRow[] = [
      { code: "USD", sell: randInt(32, 38) * 10, per: 1 },
      { code: "EUR", sell: randInt(39, 44) * 10, per: 1 },
      { code: "JPY", sell: 250, per: 100 },
    ];
    const shops = shuffleArray([
      { code: "USD" as WorldCode, price: pickOne([10, 20]) },
      { code: "EUR" as WorldCode, price: pickOne([10, 20]) },
      { code: "JPY" as WorldCode, price: pickOne([1200, 1600, 2000, 2800]) },
    ]);
    const sorted = [...shops]
      .map((sh) => {
        const r = rates.find((x) => x.code === sh.code)!;
        return rateToShekels(r, sh.price);
      })
      .sort((a, b) => a - b);
    if (sorted[1]! - sorted[0]! >= 3 && sorted[2]! - sorted[1]! >= 3) {
      shopsRound = { kind: "shops", rates, shops };
    }
  }
  if (!shopsRound) {
    shopsRound = {
      kind: "shops",
      rates: [
        { code: "USD", sell: 350, per: 1 },
        { code: "EUR", sell: 410, per: 1 },
        { code: "JPY", sell: 250, per: 100 },
      ],
      shops: [
        { code: "USD", price: 10 },
        { code: "EUR", price: 20 },
        { code: "JPY", price: 2000 },
      ],
    };
  }

  const drop = Math.random() < 0.5;
  const allCodes = shuffleArray<WorldCode>([
    "ILS",
    "USD",
    "EUR",
    "GBP",
    "JPY",
    "CHF",
  ]);

  return [
    {
      kind: "postcards",
      cards: allCodes,
      notes: shuffleArray(allCodes),
      codes: true,
    },
    {
      kind: "exchange",
      rates: [abroad],
      question: "שלמו בשקלים",
      story: `המחיר: ${abroadInfo.symbol}${abroadPrice}`,
      picture: "object_camera",
      tag: `${abroadInfo.symbol}${abroadPrice}`,
      payCurrency: "ILS",
      drawer: shekelPieces,
      target: rateToShekels(abroad, abroadPrice),
      live: false,
    },
    makeCounter(true),
    shopsRound,
    makeCounter(false),
    {
      kind: "rate",
      start: drop ? 400 : 330,
      target: drop
        ? pickOne([330, 340, 350, 360])
        : pickOne([370, 380, 390, 400]),
    },
  ];
}

function CurrencyGame(props: GameEngineProps) {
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
        `CURRENCY:${level}:${dealNonce}`,
        (d) => d.map((r) => r.kind).join(";"),
        () => dealCurrencyRounds(level),
      ),
    [level, dealNonce],
  );

  const round = rounds[stage] ?? rounds[0];
  const [matchedCodes, setMatchedCodes] = useState<WorldCode[]>([]);
  const [pickedCode, setPickedCode] = useState<WorldCode | null>(null);
  const [tray, setTray] = useState<number[]>([]);
  const [chosenShops, setChosenShops] = useState<WorldCode[]>([]);
  const [rateVal, setRateVal] = useState<number>(360);

  useEffect(() => {
    setMatchedCodes([]);
    setPickedCode(null);
    setTray([]);
    setChosenShops([]);
    if (round?.kind === "rate") setRateVal(round.start);
  }, [round]);

  useEffect(() => {
    if (!round) return;
    if (round.kind === "postcards") {
      configureStage({
        total: rounds.length,
        question: "איך משלמים כאן?",
        source: round.codes
          ? "בכל העולם כותבים לכל מטבע קוד של שלוש אותיות"
          : "לכל מטבע בעולם יש סימן מיוחד",
        hasHint: true,
      });
    } else if (round.kind === "exchange") {
      configureStage({
        total: rounds.length,
        question: round.question,
        source: "שערי תרגול בלבד, לא השער של היום",
        hasHint: true,
      });
    } else if (round.kind === "shops") {
      configureStage({
        total: rounds.length,
        question: "סדרו את החנויות מהזול ליקר",
        source: "אותה מצלמה בשלוש מדינות — המירו לשקלים והשוו",
        hasHint: true,
      });
    } else {
      configureStage({
        total: rounds.length,
        question: `הזיזו את שער הדולר כך שמזוודה של $100 תעלה ₪${round.target}`,
        source: "כשהשער יורד השקל מתחזק, וכשהשער עולה השקל נחלש",
        hasHint: true,
      });
    }
  }, [round, rounds.length, configureStage]);

  if (!round) return null;

  const renderRateBoard = (rates: ExchangeRateRow[]) => {
    const hasBuy = rates.some((r) => r.buy !== undefined);
    return (
      <div
        style={{
          background: "#20242C",
          color: "#FFE36B",
          borderRadius: 14,
          padding: 12,
          display: "flex",
          flexDirection: "column",
          gap: 6,
        }}
      >
        {hasBuy && (
          <div
            style={{
              display: "grid",
              gridTemplateColumns: "1fr 1fr 1fr",
              textAlign: "center",
              fontSize: "0.82rem",
              color: "#CBD5E1",
              fontWeight: 700,
            }}
          >
            <span>מטבע</span>
            <span>קנייה</span>
            <span>מכירה</span>
          </div>
        )}
        {rates.map((r, i) => {
          const info = WORLD_CURRENCIES[r.code];
          return (
            <div
              key={i}
              dir="ltr"
              style={{
                display: "grid",
                gridTemplateColumns: hasBuy ? "1fr 1fr 1fr" : "1fr 1fr",
                textAlign: "center",
                background: "#343A46",
                borderRadius: 8,
                padding: "6px 10px",
                fontWeight: 800,
              }}
            >
              <span>
                {info.symbol}
                {r.per}
              </span>
              {hasBuy && <span>{moneyText(r.buy ?? r.sell)}</span>}
              <span>{moneyText(r.sell)}</span>
            </div>
          );
        })}
      </div>
    );
  };

  if (round.kind === "postcards") {
    const nextHint =
      hintActive && !solved
        ? (pickedCode ??
          round.notes.find((c) => !matchedCodes.includes(c)) ??
          null)
        : null;

    return (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 14,
          width: "100%",
          maxWidth: 740,
          margin: "0 auto",
        }}
      >
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(150px, 1fr))",
            gap: 10,
          }}
        >
          {round.cards.map((code) => {
            const info = WORLD_CURRENCIES[code];
            const done = solved || matchedCodes.includes(code);
            const lit = !done && (nextHint === code || pickedCode !== null);
            return (
              <button
                key={code}
                type="button"
                disabled={done}
                onClick={() => {
                  if (!pickedCode || done) return;
                  dismissHint();
                  if (pickedCode === code) {
                    const next = [...matchedCodes, code];
                    setMatchedCodes(next);
                    setPickedCode(null);
                    if (next.length === round.cards.length) {
                      submitAnswer(true, {
                        completionSpeech: "טסנו סביב העולם!",
                      });
                    }
                  } else {
                    setPickedCode(null);
                    submitAnswer(false);
                  }
                }}
                style={{
                  borderRadius: 14,
                  padding: 10,
                  background: done ? "#ECFDF3" : "#FFFFFF",
                  border:
                    nextHint === code
                      ? "3px solid #E79D13"
                      : done
                        ? "2.5px solid #3FA35B"
                        : lit
                          ? "2px dashed #1D6B63"
                          : "2px solid #DFD5BF",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 6,
                  cursor: done ? "default" : "pointer",
                }}
              >
                <ArtImage
                  stem={info.picture}
                  style={{
                    width: "100%",
                    height: 76,
                    objectFit: "cover",
                    borderRadius: 8,
                  }}
                />
                <div style={{ fontWeight: 800 }}>
                  {done ? `${info.country} · ${info.name}` : info.country}
                </div>
              </button>
            );
          })}
        </div>

        {!solved && (
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 10,
              justifyContent: "center",
            }}
          >
            {round.notes
              .filter((c) => !matchedCodes.includes(c))
              .map((code) => {
                const info = WORLD_CURRENCIES[code];
                const active = pickedCode === code || nextHint === code;
                return (
                  <button
                    key={code}
                    type="button"
                    dir="ltr"
                    onClick={() =>
                      setPickedCode(pickedCode === code ? null : code)
                    }
                    style={{
                      minWidth: 84,
                      height: 50,
                      borderRadius: 12,
                      background: info.color,
                      color: "#FFFFFF",
                      fontWeight: 800,
                      fontSize: "1.15rem",
                      border: active
                        ? "4px solid #E79D13"
                        : "2px solid rgba(255,255,255,0.65)",
                      cursor: "pointer",
                    }}
                  >
                    {round.codes ? info.code : info.symbol}
                  </button>
                );
              })}
          </div>
        )}
      </div>
    );
  }

  if (round.kind === "exchange") {
    const sum = tray.reduce((a, b) => a + b, 0);
    const payInfo = WORLD_CURRENCIES[round.payCurrency];
    const hintPiece =
      hintActive && !solved
        ? round.drawer
            .filter((v) => v <= round.target - sum)
            .reduce((m, v) => Math.max(m, v), 0)
        : 0;

    const trayFull = tray.length >= 14;
    const addPiece = (val: number) => {
      if (solved || trayFull) return;
      dismissHint();
      const next = [...tray, val].sort((a, b) => b - a);
      setTray(next);
      const nextSum = next.reduce((a, b) => a + b, 0);
      if (nextSum === round.target) {
        submitAnswer(true, {
          completionSpeech: `${payInfo.symbol}${round.target}`,
        });
      }
    };

    const removeAt = (idx: number) => {
      if (solved) return;
      dismissHint();
      const next = tray.filter((_, i) => i !== idx);
      setTray(next);
      const nextSum = next.reduce((a, b) => a + b, 0);
      if (nextSum === round.target) {
        submitAnswer(true, {
          completionSpeech: `${payInfo.symbol}${round.target}`,
        });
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
          maxWidth: 740,
          margin: "0 auto",
        }}
      >
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(230px, 1fr))",
            gap: 12,
          }}
        >
          {renderRateBoard(round.rates)}
          <div
            style={{
              background: "#FFFFFF",
              border: "2px solid #DFD5BF",
              borderRadius: 14,
              padding: 12,
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              gap: 6,
            }}
          >
            <div style={{ fontWeight: 800 }}>{round.story}</div>
            <ArtImage
              stem={round.picture}
              style={{ width: 60, height: 60, objectFit: "contain" }}
            />
            <span
              dir="ltr"
              style={{
                background: "#FFE36B",
                borderRadius: 8,
                padding: "2px 12px",
                fontWeight: 800,
                fontSize: "1.15rem",
              }}
            >
              {round.tag}
            </span>
          </div>
        </div>

        {/* Tray */}
        <div
          data-destination={solved ? undefined : "payment"}
          style={{
            minHeight: 88,
            background: "#2F6F62",
            border: "5px solid #8A5B36",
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
              flexWrap: "wrap",
              gap: 8,
              justifyContent: "center",
            }}
          >
            {tray.map((val, idx) => (
              <button
                key={idx}
                type="button"
                disabled={solved}
                onClick={() => removeAt(idx)}
                style={{
                  background: "transparent",
                  border: "none",
                  padding: 0,
                  cursor: solved ? "default" : "pointer",
                }}
              >
                {round.payCurrency === "ILS" ? (
                  <MoneyBadge agorot={val * 100} size={46} />
                ) : (
                  <div
                    dir="ltr"
                    style={{
                      padding: "8px 14px",
                      borderRadius: 10,
                      background: payInfo.color,
                      color: "#FFFFFF",
                      fontWeight: 800,
                    }}
                  >
                    {payInfo.symbol}
                    {val}
                  </div>
                )}
              </button>
            ))}
          </div>
          {tray.length > 0 && (
            <div
              dir="ltr"
              style={{
                alignSelf: "flex-start",
                background: "#FFFFFF",
                padding: "2px 10px",
                borderRadius: 8,
                fontWeight: 800,
                color: sum > round.target ? "#C92F2F" : "#173836",
              }}
            >
              {payInfo.symbol}
              {sum}
              {round.trap !== undefined && sum === round.trap && round.reason
                ? ` (${round.reason})`
                : ""}
            </div>
          )}
        </div>

        {/* Drawer */}
        {!solved && (
          <div
            style={{
              display: "flex",
              flexWrap: "wrap",
              gap: 8,
              justifyContent: "center",
            }}
          >
            {round.drawer.map((val) => {
              const lit = hintPiece === val;
              return (
                <button
                  key={val}
                  type="button"
                  {...(trayFull ? {} : drag(() => addPiece(val), "div"))}
                  onClick={() => addPiece(val)}
                  style={{
                    padding: 8,
                    borderRadius: 14,
                    background: lit ? "#FFF4D1" : "#FFFFFF",
                    border: lit ? "3px solid #E79D13" : "2px solid #DFD5BF",
                    cursor: "pointer",
                  }}
                >
                  {round.payCurrency === "ILS" ? (
                    <MoneyBadge agorot={val * 100} size={48} />
                  ) : (
                    <div
                      dir="ltr"
                      style={{
                        padding: "10px 16px",
                        borderRadius: 10,
                        background: payInfo.color,
                        color: "#FFFFFF",
                        fontWeight: 800,
                      }}
                    >
                      {payInfo.symbol}
                      {val}
                    </div>
                  )}
                </button>
              );
            })}
          </div>
        )}
      </div>
    );
  }

  if (round.kind === "shops") {
    const shekelsFor = (code: WorldCode, price: number) => {
      const r = round.rates.find((x) => x.code === code)!;
      return rateToShekels(r, price);
    };
    const ordered = [...round.shops].sort(
      (a, b) => shekelsFor(a.code, a.price) - shekelsFor(b.code, b.price),
    );
    const nextExpected = ordered[chosenShops.length]?.code;

    return (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 14,
          width: "100%",
          maxWidth: 740,
          margin: "0 auto",
        }}
      >
        {renderRateBoard(round.rates)}
        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          {round.shops.map((sh) => {
            const info = WORLD_CURRENCIES[sh.code];
            const place = chosenShops.indexOf(sh.code);
            const done = solved || place >= 0;
            const lit = hintActive && !solved && nextExpected === sh.code;
            return (
              <button
                key={sh.code}
                type="button"
                disabled={done}
                onClick={() => {
                  dismissHint();
                  if (sh.code === nextExpected) {
                    const next = [...chosenShops, sh.code];
                    setChosenShops(next);
                    if (next.length === round.shops.length) {
                      submitAnswer(true, { completionSpeech: "מהזול ליקר!" });
                    }
                  } else {
                    submitAnswer(false);
                  }
                }}
                style={{
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "space-between",
                  padding: 12,
                  borderRadius: 16,
                  background: done ? "#ECFDF3" : "#FFFFFF",
                  border: lit
                    ? "3px solid #E79D13"
                    : done
                      ? "2.5px solid #3FA35B"
                      : "2px solid #DFD5BF",
                  cursor: done ? "default" : "pointer",
                }}
              >
                <div style={{ display: "flex", alignItems: "center", gap: 12 }}>
                  <ArtImage
                    stem="object_camera"
                    style={{ width: 46, height: 46, objectFit: "contain" }}
                  />
                  <span style={{ fontWeight: 800, fontSize: "1.05rem" }}>
                    חנות ב{info.country}
                  </span>
                </div>
                <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
                  {done && (
                    <span
                      dir="ltr"
                      style={{ color: "#1E6B36", fontWeight: 800 }}
                    >
                      (= ₪{shekelsFor(sh.code, sh.price)})
                    </span>
                  )}
                  <span
                    dir="ltr"
                    style={{
                      background: "#FFE36B",
                      padding: "4px 12px",
                      borderRadius: 8,
                      fontWeight: 800,
                      fontSize: "1.1rem",
                    }}
                  >
                    {info.symbol}
                    {sh.price}
                  </span>
                  {place >= 0 && (
                    <span
                      style={{
                        background: "#3FA35B",
                        color: "#FFFFFF",
                        borderRadius: 999,
                        padding: "2px 10px",
                        fontWeight: 800,
                      }}
                    >
                      #{place + 1}
                    </span>
                  )}
                </div>
              </button>
            );
          })}
        </div>
      </div>
    );
  }

  // RateMove ($100 suitcase)
  const shownRate = solved ? round.target : rateVal;
  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        maxWidth: 640,
        margin: "0 auto",
      }}
    >
      {renderRateBoard([{ code: "USD", sell: shownRate, per: 1 }])}
      <div
        style={{
          background: "#FFFFFF",
          border: "2px solid #DFD5BF",
          borderRadius: 18,
          padding: 16,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 8,
        }}
      >
        <span
          dir="ltr"
          style={{
            background: "#FFE36B",
            padding: "4px 14px",
            borderRadius: 8,
            fontWeight: 800,
            fontSize: "1.2rem",
          }}
        >
          $100
        </span>
        <ArtImage
          stem="object_suitcase"
          style={{ width: 72, height: 72, objectFit: "contain" }}
        />
        <div
          dir="ltr"
          style={{
            fontSize: "1.8rem",
            fontWeight: 800,
            color: shownRate === round.target ? "#2E8B45" : "#B53A24",
          }}
        >
          ₪{shownRate}
        </div>
        {hintActive && !solved && (
          <div style={{ color: "#D97706", fontWeight: 700 }}>
            רמז: מכוונים לשער {moneyText(round.target)} לדולר אחד
          </div>
        )}
      </div>

      {!solved && (
        <div
          dir="ltr"
          style={{
            display: "flex",
            flexDirection: "column",
            gap: 10,
            background: "#FFFDF6",
            border: "2px solid #DFD5BF",
            borderRadius: 16,
            padding: 14,
          }}
        >
          <input
            type="range"
            min={300}
            max={430}
            step={10}
            value={rateVal}
            onChange={(e) => {
              dismissHint();
              setRateVal(Number(e.target.value));
            }}
            style={{ width: "100%", accentColor: "#1D6B63" }}
          />
          <button
            type="button"
            dir="rtl"
            className="choice-btn"
            style={{
              background: "var(--teal)",
              color: "#FFFFFF",
              fontWeight: 800,
            }}
            onClick={() =>
              submitAnswer(rateVal === round.target, {
                completionSpeech:
                  round.target < round.start ? "השקל התחזק!" : "השקל נחלש!",
              })
            }
          >
            אישור השער
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 10. HEBREW_CALENDAR (MOLAD / DEHIYOT 5786 & LEAP 5787 FLIPBOOK)
 * ========================================================================== */

const CAL_DAY_LETTERS = [
  "",
  "א׳",
  "ב׳",
  "ג׳",
  "ד׳",
  "ה׳",
  "ו׳",
  "ז׳",
  "ח׳",
  "ט׳",
  "י׳",
  "י״א",
  "י״ב",
  "י״ג",
  "י״ד",
  "ט״ו",
  "ט״ז",
  "י״ז",
  "י״ח",
  "י״ט",
  "כ׳",
  "כ״א",
  "כ״ב",
  "כ״ג",
  "כ״ד",
  "כ״ה",
  "כ״ו",
  "כ״ז",
  "כ״ח",
  "כ״ט",
  "ל׳",
] as const;

const CAL_WEEKDAY_SHORT = ["א׳", "ב׳", "ג׳", "ד׳", "ה׳", "ו׳", "ש׳"] as const;
const CAL_WEEKDAY_FULL = [
  "יום ראשון",
  "יום שני",
  "יום שלישי",
  "יום רביעי",
  "יום חמישי",
  "יום שישי",
  "יום שבת",
] as const;
const CAL_GREG_MONTHS = [
  "",
  "ינואר",
  "פברואר",
  "מרץ",
  "אפריל",
  "מאי",
  "יוני",
  "יולי",
  "אוגוסט",
  "ספטמבר",
  "אוקטובר",
  "נובמבר",
  "דצמבר",
] as const;

interface HebrewMonthPage {
  year: number;
  yearLabel: string;
  monthSlot: number;
  name: string;
  daysCount: number;
  firstWeekday: number;
  startEpochDay: number;
}

function isHebrewLeap(year: number): boolean {
  return (7 * year + 1) % 19 < 7;
}

function roshHashanahEpoch(year: number): number {
  const months = Math.floor((235 * year - 234) / 19);
  const hour = 1080;
  const molad = 5 * hour + 204 + months * ((29 * 24 + 12) * hour + 793);
  let day = 1 + Math.floor(molad / (24 * hour));
  const time = molad % (24 * hour);
  const wd = day % 7;
  if (
    time >= 18 * hour ||
    (wd === 2 && !isHebrewLeap(year) && time >= 9 * hour + 204) ||
    (wd === 1 && isHebrewLeap(year - 1) && time >= 15 * hour + 589)
  ) {
    day += 1;
  }
  const wd2 = day % 7;
  return wd2 === 0 || wd2 === 3 || wd2 === 5 ? day + 1 : day;
}

function epochToGregorian(epochDay: number): [number, number, number] {
  const jdn = epochDay + 347997;
  const l0 = jdn + 68569;
  const n = Math.floor((4 * l0) / 146097);
  const l1 = l0 - Math.floor((146097 * n + 3) / 4);
  const i = Math.floor((4000 * (l1 + 1)) / 1461001);
  const l2 = l1 - Math.floor((1461 * i) / 4) + 31;
  const j = Math.floor((80 * l2) / 2447);
  const day = l2 - Math.floor((2447 * j) / 80);
  const l3 = Math.floor(j / 11);
  const month = j + 2 - 12 * l3;
  const year = 100 * (n - 49) + i + l3;
  return [year, month, day];
}

function buildYearPages(year: number): HebrewMonthPage[] {
  const start = roshHashanahEpoch(year);
  const next = roshHashanahEpoch(year + 1);
  const length = next - start;
  const leap = length > 355;
  const yearLabel =
    year === 5786 ? "תשפ״ו" : year === 5787 ? "תשפ״ז" : String(year);
  const lengths = [
    30,
    length % 10 === 5 ? 30 : 29,
    length % 10 === 3 ? 29 : 30,
    29,
    30,
    leap ? 30 : 0,
    29,
    30,
    29,
    30,
    29,
    30,
    29,
  ];
  const names = [
    "תשרי",
    "חשוון",
    "כסלו",
    "טבת",
    "שבט",
    "אדר א׳",
    leap ? "אדר ב׳" : "אדר",
    "ניסן",
    "אייר",
    "סיוון",
    "תמוז",
    "אב",
    "אלול",
  ];
  const pages: HebrewMonthPage[] = [];
  let cur = start;
  for (let slot = 0; slot < lengths.length; slot++) {
    const len = lengths[slot]!;
    if (len <= 0) continue;
    pages.push({
      year,
      yearLabel,
      monthSlot: slot,
      name: names[slot]!,
      daysCount: len,
      firstWeekday: cur % 7,
      startEpochDay: cur,
    });
    cur += len;
  }
  return pages;
}

function monthBadge(monthSlot: number, day: number): string | null {
  if (monthSlot === 0 && (day === 1 || day === 2)) return "ר״ה";
  if (monthSlot === 0 && day === 10) return "כיפור";
  if (monthSlot === 0 && day === 15) return "סוכות";
  if (monthSlot === 0 && day === 22) return "ש״ת";
  if (monthSlot === 2 && day === 25) return "חנוכה";
  if (monthSlot === 4 && day === 15) return "ט״ו בשבט";
  if (monthSlot === 6 && day === 14) return "פורים";
  if (monthSlot === 7 && day === 15) return "פסח";
  if (monthSlot === 8 && day === 18) return "ל״ג בעומר";
  if (monthSlot === 8 && day === 28) return "ירושלים";
  if (monthSlot === 9 && day === 6) return "שבועות";
  if (day === 1 || day === 30) return "ר״ח";
  return null;
}

interface CalendarTask {
  pages: HebrewMonthPage[];
  startPage: number;
  canFlip: boolean;
  showGregorian: boolean;
  prompt: string;
  hintText: string;
  targets: string[]; // "monthIndex:day"
}

function dealCalendarTasks(level: Level): CalendarTask[] {
  const p5786 = buildYearPages(5786);
  const p5787 = buildYearPages(5787);
  const wdOf = (p: HebrewMonthPage, d: number) => (p.firstWeekday + d - 1) % 7;

  if (level === 0 || level === 1) {
    const m1 = randInt(0, p5786.length - 1);
    const wd1 = pickOne([0, 1, 5, 6]);
    const page1 = p5786[m1]!;
    const colTargets: string[] = [];
    for (let d = 1; d <= page1.daysCount; d++) {
      if (wdOf(page1, d) === wd1) colTargets.push(`0:${d}`);
    }

    const page2 = p5786[(m1 + 2) % p5786.length]!;
    const wd2 = pickOne([0, 5, 6]);
    const pickFirst = Math.random() < 0.5;
    const matching: number[] = [];
    for (let d = 1; d <= page2.daysCount; d++) {
      if (wdOf(page2, d) === wd2) matching.push(d);
    }
    const day2 = pickFirst ? matching[0]! : matching[matching.length - 1]!;

    const kislev = p5786.find((p) => p.monthSlot === 2)!;
    const kd = pickOne([11, 14, 25]);
    const shvat = p5786.find((p) => p.monthSlot === 4)!;

    return shuffleArray([
      {
        pages: [page1],
        startPage: 0,
        canFlip: false,
        showGregorian: false,
        prompt: `סמנו את כל ${CAL_WEEKDAY_FULL[wd1]} בחודש ${page1.name}`,
        hintText: `חפשו את עמודת ${CAL_WEEKDAY_SHORT[wd1]} וסמנו את כל הימים שבה`,
        targets: colTargets,
      },
      {
        pages: [page2],
        startPage: 0,
        canFlip: false,
        showGregorian: false,
        prompt: `סמנו את ${CAL_WEEKDAY_FULL[wd2]} ${pickFirst ? "הראשון" : "האחרון"} בחודש ${page2.name}`,
        hintText: `עקבו אחרי עמודת ${CAL_WEEKDAY_SHORT[wd2]}`,
        targets: [`0:${day2}`],
      },
      {
        pages: [kislev],
        startPage: 0,
        canFlip: false,
        showGregorian: false,
        prompt: `סמנו את ${CAL_DAY_LETTERS[kd]} בכסלו`,
        hintText: `מצאו בלוח את התאריך ${CAL_DAY_LETTERS[kd]}`,
        targets: [`0:${kd}`],
      },
      {
        pages: [shvat],
        startPage: 0,
        canFlip: false,
        showGregorian: false,
        prompt: "סמנו את ט״ו בשבט (ראש השנה לאילנות)",
        hintText: "חפשו את היום ה־15 בחודש (ט״ו)",
        targets: ["0:15"],
      },
    ]);
  }

  if (level === 2) {
    const shvatIdx = p5786.findIndex((p) => p.monthSlot === 4);
    const nisanIdx = p5786.findIndex((p) => p.monthSlot === 7);
    const sivanIdx = p5786.findIndex((p) => p.monthSlot === 9);
    const iyarIdx = p5786.findIndex((p) => p.monthSlot === 8);
    const jump = pickOne([5, 7]);
    const nisan = p5786[nisanIdx]!;
    const [gy, gm, gd] = epochToGregorian(p5786[iyarIdx]!.startEpochDay + 17);

    return shuffleArray([
      {
        pages: p5786,
        startPage: 2,
        canFlip: true,
        showGregorian: true,
        prompt: "דפדפו לחודש שבט וסמנו את ט״ו בשבט",
        hintText: "דפדפו קדימה מכסלו דרך טבת אל שבט וסמנו ט״ו",
        targets: [`${shvatIdx}:15`],
      },
      {
        pages: p5786,
        startPage: nisanIdx,
        canFlip: true,
        showGregorian: true,
        prompt: `היום ${CAL_WEEKDAY_FULL[wdOf(nisan, 3)]} ג׳ בניסן — סמנו מה התאריך בעוד ${jump === 7 ? "שבוע בדיוק" : "5 ימים"}`,
        hintText: `ספרו ${jump} ימים קדימה מג׳ בניסן`,
        targets: [`${nisanIdx}:${3 + jump}`],
      },
      {
        pages: p5786,
        startPage: nisanIdx,
        canFlip: true,
        showGregorian: true,
        prompt: "דפדפו לחודש סיוון וסמנו את חג השבועות (ו׳ בסיוון)",
        hintText: "עברו מניסן דרך אייר אל סיוון וסמנו ו׳",
        targets: [`${sivanIdx}:6`],
      },
      {
        pages: p5786,
        startPage: iyarIdx,
        canFlip: true,
        showGregorian: true,
        prompt: `סמנו בלוח את התאריך העברי המקביל ל־${gd} ב${CAL_GREG_MONTHS[gm]} ${gy}`,
        hintText: "הציצו בתאריך הלועזי הקטן בתחתית כל משבצת בחודש אייר",
        targets: [`${iyarIdx}:18`],
      },
    ]);
  }

  // TEEN
  const iyarIdx = p5786.findIndex((p) => p.monthSlot === 8);
  const sivanIdx = p5786.findIndex((p) => p.monthSlot === 9);
  const adar1Idx = p5787.findIndex((p) => p.monthSlot === 5);
  const adar2Idx = p5787.findIndex((p) => p.monthSlot === 6);
  const shvatIdx = p5786.findIndex((p) => p.monthSlot === 4);
  const [gy, gm, gd] = epochToGregorian(p5786[1]!.startEpochDay + 6);

  return shuffleArray([
    {
      pages: p5786,
      startPage: iyarIdx,
      canFlip: true,
      showGregorian: true,
      prompt: "היום כ״ז באייר — דפדפו קדימה וסמנו מה יהיה התאריך בעוד 6 ימים",
      hintText: "באייר יש 29 ימים בלבד, ולכן בעוד 6 ימים כבר נמצאים בסיוון",
      targets: [`${sivanIdx}:4`],
    },
    {
      pages: p5787,
      startPage: adar1Idx,
      canFlip: true,
      showGregorian: true,
      prompt: "בשנה המעוברת תשפ״ז — דפדפו לחודש שבו חוגגים פורים וסמנו י״ד בו",
      hintText: "בשנה מעוברת חוגגים פורים באדר ב׳ (מגילה ו׳ ב׳)",
      targets: [`${adar2Idx}:14`],
    },
    {
      pages: p5786,
      startPage: shvatIdx - 1,
      canFlip: true,
      showGregorian: true,
      prompt:
        "דפדפו לחודש שבט המלא (30 יום) וסמנו את היום הראשון של ראש חודש אדר (ל׳ בשבט)",
      hintText: "אחרי חודש מלא בן 30 יום יש ראש חודש של יומיים: ל׳ וא׳",
      targets: [`${shvatIdx}:30`],
    },
    {
      pages: p5786,
      startPage: 0,
      canFlip: true,
      showGregorian: true,
      prompt: `דפדפו מתשרי קדימה וסמנו את התאריך העברי שחל ב־${gd} ב${CAL_GREG_MONTHS[gm]} ${gy}`,
      hintText: `דפדפו לחשוון וחפשו את התאריך הלועזי ${gd}/${gm}`,
      targets: ["1:7"],
    },
  ]);
}

function HebrewCalendarGame(props: GameEngineProps) {
  const { level, stage, dealNonce } = props;
  const tasks = useMemo(
    () =>
      DealHistory.dealFresh(
        `HEBREW_CALENDAR:${level}:${dealNonce}`,
        (d) => d[0]?.prompt ?? "",
        () => dealCalendarTasks(level),
      ),
    [level, dealNonce],
  );

  return (
    <CalendarBoard
      key={`${level}:${dealNonce}:${stage}`}
      {...props}
      task={tasks[stage] ?? tasks[0]}
      total={tasks.length}
    />
  );
}

function CalendarBoard({
  task,
  total,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps & { task: CalendarTask; total: number }) {
  const [pageIdx, setPageIdx] = useState(task.startPage);
  const [found, setFound] = useState<string[]>([]);

  useEffect(() => {
    configureStage({
      total,
      question: task.prompt,
      source: hintActive ? task.hintText : "מצאו וסמנו בלוח השנה העברי",
      hasHint: true,
    });
  }, [task, total, hintActive, configureStage]);

  const month = task.pages[pageIdx];
  const firstG = epochToGregorian(month.startEpochDay);
  const lastG = epochToGregorian(month.startEpochDay + month.daysCount - 1);
  const gregHeader =
    firstG[1] === lastG[1]
      ? `${CAL_GREG_MONTHS[firstG[1]]} ${firstG[0]}`
      : `${CAL_GREG_MONTHS[firstG[1]]}–${CAL_GREG_MONTHS[lastG[1]]} ${lastG[0]}`;
  const hintKey =
    hintActive && !solved
      ? (task.targets.find((t) => !found.includes(t)) ?? null)
      : null;

  const tapDay = (day: number) => {
    if (solved) return;
    dismissHint();
    const key = `${pageIdx}:${day}`;
    if (found.includes(key)) return;
    if (task.targets.includes(key)) {
      const next = [...found, key];
      setFound(next);
      if (next.length === task.targets.length) {
        submitAnswer(true, {
          completionSpeech: `${CAL_DAY_LETTERS[day]} ב${month.name}`,
        });
      }
    } else {
      submitAnswer(false);
    }
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 10,
        width: "100%",
        maxWidth: 540,
        margin: "0 auto",
      }}
    >
      {hintActive && !solved && (
        <div
          style={{
            background: "#FFF4D1",
            border: "1.5px solid #E79D13",
            borderRadius: 12,
            padding: "6px 12px",
            fontWeight: 700,
            textAlign: "center",
          }}
        >
          💡 {task.hintText}
        </div>
      )}

      <FlipBook
        axis="vertical"
        page={pageIdx}
        pageCount={task.canFlip ? task.pages.length : 1}
        onTurn={setPageIdx}
        previous="החודש הקודם"
        next="החודש הבא"
        disabled={solved}
        hintPage={hintKey ? Number(hintKey.split(":")[0]) : undefined}
        title={
          <>
            <div style={{ fontSize: "1.2rem" }}>
              {month.name} {month.yearLabel}
            </div>
            <div style={{ fontSize: "0.8rem", color: "#FFF2C6" }}>
              {task.showGregorian
                ? `${gregHeader} · ${month.daysCount} ימים`
                : `${month.daysCount} ימים`}
            </div>
          </>
        }
      >
        {(index) => {
          const month = task.pages[index];
          const weeks = Math.ceil((month.firstWeekday + month.daysCount) / 7);
          return (
            <>
              {/* Weekday Headers (RTL: א׳ .. ש׳) */}
              <div
                style={{
                  display: "grid",
                  gridTemplateColumns: "repeat(7, minmax(0, 1fr))",
                  gap: 4,
                }}
              >
                {CAL_WEEKDAY_SHORT.map((wd, i) => (
                  <div
                    key={wd}
                    style={{
                      textAlign: "center",
                      fontWeight: 800,
                      fontSize: "0.85rem",
                      padding: "4px 0",
                      borderRadius: 6,
                      background: i === 6 ? "#FFEDC1" : "#E7F2EE",
                    }}
                  >
                    {wd}
                  </div>
                ))}
              </div>

              {/* Month Grid */}
              <div
                style={{
                  display: "grid",
                  // Five and six-week months share the same sheet. The last
                  // date on the next month must fit even during a partial turn.
                  gridAutoRows: "minmax(0, 1fr)",
                  height: "max(356px, 22.25rem)",
                  gap: 4,
                }}
              >
                {Array.from({ length: weeks }, (_, w) => (
                  <div
                    key={w}
                    style={{
                      display: "grid",
                      gridTemplateColumns: "repeat(7, minmax(0, 1fr))",
                      gap: 4,
                    }}
                  >
                    {Array.from({ length: 7 }, (_, wd) => {
                      const day = w * 7 + wd - month.firstWeekday + 1;
                      if (day < 1 || day > month.daysCount) {
                        return <div key={wd} style={{ minHeight: 46 }} />;
                      }
                      const key = `${index}:${day}`;
                      const isFound =
                        found.includes(key) ||
                        (solved && task.targets.includes(key));
                      const isHint = hintKey === key;
                      const badge = monthBadge(month.monthSlot, day);
                      const greg = epochToGregorian(
                        month.startEpochDay + day - 1,
                      );

                      return (
                        <button
                          key={wd}
                          type="button"
                          disabled={solved}
                          aria-pressed={isFound}
                          data-hint={isHint || undefined}
                          onClick={() => tapDay(day)}
                          style={{
                            minHeight: 48,
                            lineHeight: 1.1,
                            padding: "3px 2px",
                            borderRadius: 8,
                            background: isFound
                              ? "#CCF1DF"
                              : isHint
                                ? "#FFE599"
                                : wd === 6
                                  ? "#FFF6DD"
                                  : badge
                                    ? "#F0F7FF"
                                    : "#FFFFFF",
                            border: isFound
                              ? "2px solid #1F9D55"
                              : isHint
                                ? "2.5px solid #D8943A"
                                : "1px solid #D4DDD9",
                            display: "flex",
                            flexDirection: "column",
                            alignItems: "center",
                            justifyContent: "center",
                            cursor: solved ? "default" : "pointer",
                          }}
                        >
                          <span
                            style={{ fontWeight: 800, fontSize: "0.86rem" }}
                          >
                            {CAL_DAY_LETTERS[day]}
                          </span>
                          {badge ? (
                            <span
                              style={{
                                fontSize: "0.66rem",
                                fontWeight: 800,
                                color: "var(--teal)",
                                lineHeight: 1.1,
                              }}
                            >
                              {badge}
                            </span>
                          ) : null}
                          {task.showGregorian ? (
                            <span
                              dir="ltr"
                              style={{ fontSize: "0.66rem", color: "#5D7673" }}
                            >
                              {greg[2]}/{greg[1]}
                            </span>
                          ) : null}
                        </button>
                      );
                    })}
                  </div>
                ))}
              </div>
            </>
          );
        }}
      </FlipBook>
    </div>
  );
}

/* ============================================================================
 * EXPORTED DISPATCHER FOR BATCH 4 (10 GAMES)
 * ========================================================================== */

export default function ClocksMeasuresMoneyEngine(props: GameEngineProps) {
  switch (props.card.id) {
    case "CLOCK":
      return <AnalogClockGame {...props} />;
    case "DIGITAL_CLOCK":
      return <DigitalClockGame {...props} />;
    case "DIGITAL_DURATION":
      return <DurationGame props={props} analog={false} />;
    case "ANALOG_DURATION":
      return <DurationGame props={props} analog={true} />;
    case "LENGTH_MEASURE":
      return <LengthMeasureGame {...props} />;
    case "KITCHEN_MEASURE":
      return <KitchenMeasureGame {...props} />;
    case "SHEKELS":
      return <ShekelsGame {...props} />;
    case "SMART_SHOPPING":
      return <SmartShoppingGame {...props} />;
    case "CURRENCY":
      return <CurrencyGame {...props} />;
    case "HEBREW_CALENDAR":
      return <HebrewCalendarGame {...props} />;
    default:
      return null;
  }
}
