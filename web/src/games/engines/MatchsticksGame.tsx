"use client";

import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useMemo, useState } from "react";
import { drag } from "./drag";
import {
  type StickRound,
  dealMatchsticks,
  hasStick,
  moveStick,
  movedCount,
  startingPlaces,
  stickMask,
} from "./sticks";

const heads = ["#ef6253", "#ffbc37", "#55cd8b", "#55baff", "#bf95fe"];
const fills = ["#ffd35a", "#7fd1e8", "#ff9e8a", "#a9de8b", "#c9a6ec"];

export function MatchsticksGame(props: GameEngineProps) {
  const { level, stage, dealNonce } = props;
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(
        `MATCHSTICKS:${level}`,
        (r) => `${r.kind}:${r.start}-${r.goal}`,
        () => dealMatchsticks(level),
      ),
    [level, dealNonce],
  );
  return (
    <StickBoard
      {...props}
      key={`${level}:${stage}:${dealNonce}`}
      round={rounds[stage] ?? rounds[0]}
      total={rounds.length}
    />
  );
}

function StickBoard({
  round,
  total,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
  reader,
}: GameEngineProps & { round: StickRound; total: number }) {
  const first = useMemo(() => startingPlaces(round), [round]);
  const [history, setHistory] = useState([first]);
  const [lifted, setLifted] = useState<number | null>(null);
  const [portrait, setPortrait] = useState(false);
  const at = history[history.length - 1];
  const moved = movedCount(first, at);
  const mask = stickMask(at);
  const { places, fixed } = portrait && round.tall ? round.tall : round;
  const { question, order, source, completion } = instructions(round);
  const { resolveReading } = reader;
  useEffect(() => {
    const narrow = window.matchMedia(
      "(max-width: 600px) and (orientation: portrait)",
    );
    const resize = () => setPortrait(narrow.matches);
    resize();
    narrow.addEventListener("change", resize);
    return () => narrow.removeEventListener("change", resize);
  }, []);
  useEffect(() => {
    const reading = resolveReading(order);
    configureStage({
      total,
      question,
      source,
      hasHint: true,
      hintDurationMs: 12_000,
      narration: reading ? [reading] : [],
    });
  }, [configureStage, resolveReading, total, question, order, source]);

  const points = [...places, ...fixed].flat();
  const xs = points.map(([x]) => x);
  const ys = points.map(([, y]) => y);
  const left = Math.min(...xs) - 0.45;
  const top = Math.min(...ys) - 0.45;
  const width = Math.max(...xs) - left + 0.45;
  const height = Math.max(...ys) - top + 0.45;
  const whole = round.faces?.filter((f) => (mask & f.mask) === f.mask);
  const extra = whole && whole.reduce((a, f) => a | f.mask, 0n) !== mask;
  const showHint = hintActive && !solved;
  // A player may have taken away a stick needed for the sample solution.
  // Offer Undo first rather than suggesting a move they can no longer make.
  const offRoute = at.some(
    (p, i) =>
      p !== first[i] &&
      (hasStick(round.goal, first[i]) || (p >= 0 && !hasStick(round.goal, p))),
  );
  const from =
    showHint && !offRoute
      ? places.findIndex(
          (_, i) => hasStick(mask, i) && !hasStick(round.goal, i),
        )
      : -1;
  const to =
    showHint && !offRoute && !round.remove
      ? places.findIndex(
          (_, i) => !hasStick(mask, i) && hasStick(round.goal, i),
        )
      : -1;

  const undo = (all: boolean) => {
    setLifted(null);
    setHistory(all ? [first] : history.slice(0, -1));
    submitAnswer(true, { partial: true });
  };
  const place = (start: number, end: number) => {
    if (solved) return;
    const next = moveStick(round, at, start, end);
    setLifted(null);
    if (!next) return;
    setHistory([...history, next]);
    if (round.right(stickMask(next)))
      submitAnswer(true, { completionSpeech: completion });
    else if (movedCount(first, next) === round.moves)
      submitAnswer(false, { retryWord: "עוד לא!" });
    else submitAnswer(true, { partial: true });
  };
  const choose = (i: number) => {
    if (solved) return;
    dismissHint();
    if (round.remove) {
      if (hasStick(mask, i)) place(i, -1);
    } else if (hasStick(mask, i)) {
      if (lifted === i) setLifted(null);
      else if (moved < round.moves || first[at.indexOf(i)] !== i) setLifted(i);
    } else if (lifted !== null) place(lifted, i);
  };

  return (
    <div
      data-testid="stick-game"
      data-kind={round.kind}
      style={{
        display: "grid",
        justifyItems: "center",
        gap: 10,
        width: "100%",
      }}
    >
      <div
        style={{
          display: "flex",
          justifyContent: "center",
          alignItems: "center",
          gap: "4px 16px",
          flexWrap: "wrap",
          color: "var(--teal)",
          fontWeight: 800,
        }}
      >
        <button
          type="button"
          className="spoken-control"
          onClick={() => reader.speakText(order)}
          style={{
            border: 0,
            color: "inherit",
            background: "transparent",
            font: "inherit",
            cursor: "pointer",
          }}
        >
          <SpokenText text={order} highlight={reader.highlightFor(order)} />
        </button>
        <span>
          {round.remove ? "הוסרו" : "הוזזו"} {moved} מתוך {round.moves}
        </span>
        {whole && (
          <span>
            {round.kind === "squares" ? "ריבועים" : "משולשים"} {whole.length}{" "}
            מתוך {round.target}
            {extra && whole.length === round.target
              ? " · נשארו מקלות מיותרים"
              : ""}
          </span>
        )}
      </div>

      <div
        dir="ltr"
        data-drop-board
        className="stick-board"
        style={{
          width: "100%",
          maxWidth: 720,
          background: "radial-gradient(ellipse at 55% 40%, #285849, #16372f)",
          border: "5px solid #996035",
          borderRadius: 22,
          boxShadow: "inset 0 2px 14px #001b1870, 0 4px 0 #704426",
        }}
      >
        <svg
          viewBox={`${left} ${top} ${width} ${height}`}
          style={{
            display: "block",
            width: "100%",
            height: "clamp(202px, 45dvh, 410px)",
            userSelect: "none",
          }}
        >
          {whole?.map(({ mask: outlineKey, outline }, index) => (
            <polygon
              key={String(outlineKey)}
              points={outline.map((point) => point.join(",")).join(" ")}
              fill={fills[index % fills.length]}
              fillOpacity={solved ? 0.65 : 0.3}
              pointerEvents="none"
            />
          ))}
          {round.kind === "fish" && solved && (
            <FishEye round={round} mask={mask} />
          )}
          {fixed.map(([[x1, y1], [x2, y2]], idx) => (
            <line
              key={idx}
              x1={x1}
              y1={y1}
              x2={x2}
              y2={y2}
              stroke="#e3bd81"
              strokeWidth={0.15}
              strokeLinecap="round"
            />
          ))}
          {places.map(([[x1, y1], [x2, y2]], i) => {
            const index = at.indexOf(i);
            const on = index !== -1;
            const selected = lifted === i;
            const hint = i === from || i === to;
            const movable =
              on && !solved && (moved < round.moves || first[index] !== i);
            const destination = !on && !solved && !round.remove;
            const x = Math.min(x1, x2) - 0.13;
            const y = Math.min(y1, y2) - 0.13;
            const w = Math.abs(x2 - x1) + 0.26;
            const h = Math.abs(y2 - y1) + 0.26;
            return (
              <g
                key={i}
                role="button"
                tabIndex={movable || (destination && lifted !== null) ? 0 : -1}
                aria-label={`${on ? "מקל" : "מקום פנוי"} ${i + 1}`}
                aria-pressed={selected}
                data-hint={hint ? (i === from ? "from" : "to") : undefined}
                data-destination={destination ? String(i) : undefined}
                {...(movable && !round.remove
                  ? drag((end) => place(i, Number(end)), "svg")
                  : {})}
                onClick={() => choose(i)}
                onKeyDown={(event) => {
                  if (event.key === " " || event.key === "Enter") {
                    event.preventDefault();
                    choose(i);
                  }
                }}
                style={{
                  cursor: movable
                    ? round.remove
                      ? "pointer"
                      : "grab"
                    : destination
                      ? "pointer"
                      : "default",
                }}
              >
                {/* A plain horizontal or vertical SVG line has zero-area bounds. */}
                <rect
                  x={-0.15}
                  y={-0.26}
                  width={Math.hypot(x2 - x1, y2 - y1) + 0.3}
                  height={0.52}
                  rx={0.2}
                  transform={`translate(${x1} ${y1}) rotate(${(Math.atan2(y2 - y1, x2 - x1) * 180) / Math.PI})`}
                  fill="transparent"
                />
                {!on ? (
                  <line
                    x1={x1}
                    y1={y1}
                    x2={x2}
                    y2={y2}
                    stroke={
                      hint
                        ? "#ffd04e"
                        : lifted !== null
                          ? "#ffffff62"
                          : "#ffffff25"
                    }
                    strokeWidth={hint ? 0.18 : 0.1}
                    strokeDasharray="0.13 0.16"
                    strokeLinecap="round"
                  />
                ) : (
                  <svg
                    x={x}
                    y={y}
                    width={w}
                    height={h}
                    viewBox={`${x} ${y} ${w} ${h}`}
                  >
                    <line
                      x1={x1}
                      y1={y1}
                      x2={x2}
                      y2={y2}
                      stroke={
                        selected ? "#57fbb9" : hint ? "#ffd04e" : "#f5cb89"
                      }
                      strokeWidth={selected || hint ? 0.21 : 0.145}
                      strokeLinecap="round"
                    />
                    <circle
                      cx={x1 + (x2 - x1) * 0.16}
                      cy={y1 + (y2 - y1) * 0.16}
                      r={0.11}
                      fill={heads[index % heads.length]}
                    />
                  </svg>
                )}
              </g>
            );
          })}
        </svg>
      </div>
      <div style={{ display: "flex", gap: 10, maxWidth: 420, width: "100%" }}>
        {[false, true].map((all) => (
          <button
            type="button"
            key={String(all)}
            data-testid={all ? "stick-reset" : "stick-undo"}
            disabled={solved || history.length === 1}
            onClick={() => undo(all)}
            style={{
              padding: "8px 12px",
              border: "1px solid #c8c0df",
              borderRadius: 16,
              font: "inherit",
              fontWeight: 700,
              color: "var(--ink)",
              flex: 1,
              cursor: solved || history.length === 1 ? "default" : "pointer",
              background: !all && showHint && offRoute ? "#ffd04e" : "#ebe5fa",
              opacity: solved || history.length === 1 ? 0.55 : 1,
            }}
          >
            {all ? "מההתחלה" : "צעד אחורה"}
          </button>
        ))}
      </div>
    </div>
  );
}

function FishEye({ round, mask }: { round: StickRound; mask: bigint }) {
  // The only two corners with three sticks are the fin roots.
  const ends = round.places.filter((_, i) => hasStick(mask, i)).flat();
  const bases = ends.filter(
    (p) => ends.filter((q) => p[0] === q[0] && p[1] === q[1]).length === 3,
  );
  const x = bases[0][0];
  const y = bases.reduce((sum, p) => sum + p[1], 0) / bases.length;
  const r = 1 / Math.SQRT2;
  return (
    <g transform={`translate(${x} ${y})`} pointerEvents="none">
      <polygon points={`${-r},0 0,${-r} ${r},0 0,${r}`} fill="#ff9956" />
      <circle cx={0.25} cy={-0.12} r={0.16} fill="white" />
      <circle cx={0.29} cy={-0.12} r={0.08} fill="#17332c" />
    </g>
  );
}

export function instructions(round: StickRound) {
  const number = ["", "", "שני", "שלושה", "ארבעה", "חמישה", "שישה"][
    round.target ?? 0
  ];
  const order = round.remove
    ? "מסירים שני מקלות"
    : ["", "מזיזים מקל אחד", "מזיזים שני מקלות", "מזיזים שלושה מקלות"][
        round.moves
      ];
  if (round.kind === "fish")
    return {
      question: "הופכים את הדג!",
      order,
      source: "הדג שוחה שמאלה ורוצה לשחות ימינה",
      completion: "הדג שוחה ימינה!",
    };
  if (round.target)
    return {
      question: `עושים ${number} ${round.kind === "squares" ? "ריבועים" : "משולשים"}!`,
      order,
      source: "סופרים גדולים וקטנים, בלי מקלות מיותרים",
      completion: "בדיוק!",
    };
  return {
    question: "מתקנים את התרגיל!",
    order,
    source: "לכל מקל שמזיזים מוצאים מקום אחר",
    completion: "התרגיל נכון!",
  };
}
