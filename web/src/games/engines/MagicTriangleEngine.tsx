"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useMemo, useState } from "react";
import styles from "./MagicTriangle.module.css";
import { drag } from "./drag";
import {
  type Slots,
  type Triangle,
  balanced,
  dealTriangles,
  place,
  suggestion,
  totals,
} from "./magicTriangle";

// One physical coordinate system for the illustrated rails, places and sums.
const corners = [
  [250, 45],
  [455, 395],
  [45, 395],
];
const sides = [
  { name: "ימין", x: 423, y: 174, fill: "#77c7ee", edge: "#367da6" },
  { name: "הבסיס", x: 250, y: 311, fill: "#ffc870", edge: "#b37824" },
  { name: "שמאל", x: 77, y: 174, fill: "#a397e0", edge: "#7256ad" },
];

function position(x: number, y: number) {
  return { left: `${x / 5}%`, top: `${y / 4.4}%` };
}

function slotPosition(index: number, count: number) {
  const span = count / 3;
  const side = Math.floor(index / span);
  const t = (index % span) / span;
  const [x, y] = corners[side];
  const [toX, toY] = corners[(side + 1) % 3];
  return position(x + (toX - x) * t, y + (toY - y) * t);
}

function Rails() {
  return (
    <svg aria-hidden="true" className={styles.rails} viewBox="0 0 500 440">
      <path d="M250 45 455 395H45Z" fill="#fff0c9" />
      <path d="M250 87 419 375H81Z" fill="#fff9e8" />
      {sides.map(({ name, edge, fill }, i) => {
        const [x1, y1] = corners[i];
        const [x2, y2] = corners[(i + 1) % 3];
        return (
          <g key={name} strokeLinecap="round">
            <line
              x1={x1}
              y1={y1 + 2}
              x2={x2}
              y2={y2 + 2}
              stroke={edge}
              strokeWidth="22"
            />
            <line
              x1={x1}
              y1={y1}
              x2={x2}
              y2={y2}
              stroke={fill}
              strokeWidth="18"
            />
            <line
              x1={x1}
              y1={y1 - 3}
              x2={x2}
              y2={y2 - 3}
              stroke="#fff9"
              strokeWidth="4"
              strokeDasharray="10 12"
            />
          </g>
        );
      })}
      <path
        d="M250 159q4 38 34 43-30 4-34 43-4-39-34-43 30-5 34-43"
        fill="#edb24e"
      />
      <path d="M250 159q4 38 34 43h-34Z" fill="#ffda65" />
      <path
        d="m295 209 5 12 11 5-11 5-5 12-5-12-11-5 11-5Zm-92 14 4 9 9 4-9 4-4 9-4-9-9-4 9-4Z"
        fill="#ffcf70"
      />
    </svg>
  );
}

export default function MagicTriangleEngine(props: GameEngineProps) {
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(
        `MAGIC_TRIANGLE:${props.level}`,
        (t) => t.tray.join(","),
        () => dealTriangles(props.level),
      ),
    [props.level, props.dealNonce],
  );
  return (
    <Puzzle
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      board={rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Puzzle({
  board,
  total,
  configureStage,
  submitAnswer,
  solved,
  paused,
  hintActive,
  dismissHint,
}: GameEngineProps & { board: Triangle; total: number }) {
  const [history, setHistory] = useState<Slots[]>(() => [
    board.tray.map(() => null),
  ]);
  const slots = history[history.length - 1];
  const [selected, select] = useState<number>();
  const [rejected, reject] = useState(false);
  const locked = solved || paused;
  const full = !slots.includes(null);
  const hint = useMemo(
    () => (hintActive ? suggestion(board, slots, selected) : undefined),
    [hintActive, board, slots, selected],
  );
  const sums = totals(slots);
  const onBoard = selected !== undefined && slots.includes(selected);
  useEffect(() => {
    configureStage({
      total,
      question: "השוו את סכומי הצלעות",
      source: "כל מספר בפינה נכלל בשתי צלעות",
      hasHint: true,
      hintDurationMs: 4400,
    });
  }, [configureStage, total]);

  function change(next: Slots[]) {
    dismissHint();
    if (balanced(board, next[next.length - 1])) submitAnswer(true);
    else if (rejected) submitAnswer(true, { partial: true });
    reject(false);
    select(undefined);
    setHistory(next);
  }

  function put(value: number, destination: string) {
    if (locked) return;
    const next = place(
      board,
      slots,
      value,
      destination === "tray" ? "tray" : Number(destination),
    );
    if (next !== slots) change([...history, next]);
  }

  function choose(value: number) {
    dismissHint();
    select(selected === value ? undefined : value);
  }

  function check() {
    if (locked || !full) return;
    const accepted = balanced(board, slots);
    reject(!accepted);
    select(undefined);
    submitAnswer(accepted);
  }

  function tile(value: number) {
    return (
      <span
        className={styles.tile}
        data-tile={value}
        data-hint-source={hint?.value === value || undefined}
      >
        {value}
      </span>
    );
  }

  return (
    <div
      className={styles.layout}
      data-drop-board=""
      data-testid="magic-triangle"
    >
      <div
        className={styles.diagram}
        dir="ltr"
        role="group"
        aria-label="משולש המספרים"
        data-drop-tolerance=".22"
      >
        <Rails />
        {sides.map(({ name, x, y, edge }, i) => (
          <div
            className={styles.sum}
            key={name}
            data-side={i}
            data-review={rejected || undefined}
            style={{ ...position(x, y), borderColor: edge }}
            aria-label={`סכום צלע ${name} ${sums[i]}`}
          >
            <span>סכום</span>
            <strong>{sums[i]}</strong>
          </div>
        ))}
        {slots.map((value, i) => (
          <button
            key={i}
            type="button"
            className={styles.slot}
            style={slotPosition(i, slots.length)}
            data-destination={i}
            data-slot={i}
            data-hint-target={hint?.target === i || undefined}
            aria-label={`מקום ${i + 1}, ${value ?? "ריק"}`}
            aria-pressed={value === selected}
            disabled={locked}
            {...(value !== null
              ? drag((dest) => put(value, dest), "[data-tile]")
              : {})}
            onClick={() => {
              if (selected !== undefined && selected !== value)
                put(selected, String(i));
              else if (value !== null) choose(value);
            }}
          >
            {value !== null ? tile(value) : <span aria-hidden="true">?</span>}
          </button>
        ))}
      </div>
      <div className={styles.tools}>
        <strong>כל מספר בפינה נכלל בשתי צלעות</strong>
        <div
          className={styles.tray}
          data-destination="tray"
          dir="ltr"
          role="group"
          aria-label="מגש המספרים"
        >
          {board.tray.map((n) =>
            slots.includes(n) ? (
              <span key={n} className={styles.empty} aria-hidden="true" />
            ) : (
              <button
                key={n}
                type="button"
                disabled={locked}
                aria-pressed={selected === n}
                className={styles.number}
                onClick={() => choose(n)}
                {...drag((dest) => put(n, dest), "[data-tile]")}
              >
                {tile(n)}
              </button>
            ),
          )}
        </div>
        <span role="status" className={styles.status}>
          {solved
            ? "שלושת הסכומים שווים!"
            : hint
              ? `למשל, הזיזו את ${hint.value} למקום המסומן`
              : selected !== undefined
                ? `בחרו מקום למספר ${selected}`
                : rejected
                  ? "הסכומים שונים. נסו לשנות את הסדר"
                  : full
                    ? "בדקו אם הסכומים שווים"
                    : "גררו מספר או בחרו מספר ואז מקום"}
        </span>
        <div className={styles.controls}>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={locked || history.length <= 1}
            onClick={() => change(history.slice(0, -1))}
          >
            ביטול מהלך
          </button>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={locked || !onBoard}
            onClick={() => {
              if (selected !== undefined) put(selected, "tray");
            }}
          >
            החזרה למגש
          </button>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={locked || history.length <= 1}
            onClick={() => change(history.slice(0, 1))}
          >
            איפוס
          </button>
        </div>
        <button
          type="button"
          className={styles.check}
          onClick={check}
          disabled={locked || !full}
        >
          בדיקה
        </button>
      </div>
    </div>
  );
}
