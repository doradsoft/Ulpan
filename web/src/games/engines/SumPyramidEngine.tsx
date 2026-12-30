"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useMemo, useState } from "react";
import styles from "./SumPyramid.module.css";
import {
  type Pyramid,
  begin,
  check,
  dealPyramids,
  deduction,
  edit,
  offset,
} from "./sumPyramid";

export default function SumPyramidEngine(props: GameEngineProps) {
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(
        `SUM_PYRAMID:${props.level}`,
        (p) => p.values.join(","),
        () => dealPyramids(props.level),
      ),
    [props.level, props.dealNonce],
  );
  return (
    <Tower
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      board={rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Tower({
  board,
  total,
  configureStage,
  submitAnswer,
  solved,
  paused,
  hintActive,
  dismissHint,
}: GameEngineProps & { board: Pyramid; total: number }) {
  const [work, setWork] = useState(() => begin(board));
  const { rows, values, given, triples } = board;
  const { known, drafts, errors } = work;
  const hint = hintActive
    ? deduction(triples, known, work.selected)
    : undefined;
  const selected = hint?.target ?? work.selected;
  const locked = solved || paused || selected < 0;
  const canCheck = !locked && !!drafts[selected];

  useEffect(() => {
    configureStage({
      total,
      question: "השלימו את הפירמידה",
      source: "כל לבנה היא סכום שתי הלבנים שמתחתיה",
      hasHint: true,
      hintDurationMs: 4400,
    });
  }, [configureStage, total]);

  const act = useCallback(
    (key: string) => {
      if (locked) return;
      const current = selected === work.selected ? work : { ...work, selected };
      let proposal = current;
      if (key !== "Enter") {
        proposal = edit(current, key);
        if (proposal === current) return;
        dismissHint();
        if (Number(proposal.drafts[selected]) !== board.values[selected]) {
          setWork(proposal);
          return;
        }
      }
      const next = check(board, proposal);
      if (next === current) return;
      setWork(next);
      submitAnswer(next.known[selected], { partial: next.selected >= 0 });
    },
    [board, work, selected, locked, dismissHint, submitAnswer],
  );

  useEffect(() => {
    if (locked) return;
    function keydown(e: KeyboardEvent) {
      if (
        e.ctrlKey ||
        e.metaKey ||
        e.altKey ||
        e.isComposing ||
        (e.target instanceof Element &&
          e.target.closest("dialog,input,textarea"))
      )
        return;
      if (
        !/^[0-9]$/.test(e.key) &&
        e.key !== "Backspace" &&
        e.key !== "Delete" &&
        !(canCheck && e.key === "Enter")
      )
        return;
      e.preventDefault();
      act(e.key);
    }
    window.addEventListener("keydown", keydown);
    return () => window.removeEventListener("keydown", keydown);
  }, [act, locked, canCheck]);

  return (
    <div className={styles.layout} data-testid="sum-pyramid">
      <div className={styles.tower}>
        <strong>כל לבנה היא סכום שתי הלבנים שמתחתיה</strong>
        <div
          className={styles.pyramid}
          dir="ltr"
          role="group"
          aria-label="פירמידת מספרים"
          data-rows={rows}
          style={{
            gridTemplateColumns: `repeat(${2 * rows},minmax(0,1fr))`,
            gridTemplateRows: `repeat(${rows},minmax(0,1fr))`,
          }}
        >
          {Array.from({ length: rows }, (_, row) =>
            Array.from({ length: row + 1 }, (_, col) => {
              const i = offset(row) + col;
              const text = known[i] ? String(values[i]) : drafts[i];
              const support = !!hint && (i === hint.a || i === hint.b);
              const correct = known[i] && !given[i];
              return (
                <button
                  type="button"
                  key={i}
                  className={styles.brick}
                  disabled={locked || known[i]}
                  style={{
                    gridColumn: `${rows - row + 2 * col} / span 2`,
                    gridRow: row + 1,
                  }}
                  aria-label={`שורה ${row + 1}, לבנה ${col + 1}, ${text || "ריקה"}${correct ? ", נכון" : errors[i] ? ", נסו שוב" : ""}`}
                  aria-pressed={i === selected}
                  data-brick={i}
                  data-given={given[i] || undefined}
                  data-selected={i === selected || undefined}
                  data-correct={correct || undefined}
                  data-error={errors[i] || undefined}
                  data-support={support || undefined}
                  data-inferred={hint?.target === i || undefined}
                  onClick={() => {
                    dismissHint();
                    setWork({ ...work, selected: i });
                  }}
                >
                  <span>{text || "?"}</span>
                  {(correct || errors[i]) && <b>{correct ? "✓" : "×"}</b>}
                </button>
              );
            }),
          )}
        </div>
      </div>
      <div className={styles.tools}>
        <div className={styles.message} role="status">
          {hint ? (
            <bdi dir="ltr">
              {values[hint.a]} {hint.op} {values[hint.b]} = ?
            </bdi>
          ) : solved ? (
            "הפירמידה הושלמה!"
          ) : errors[selected] ? (
            "נסו שוב"
          ) : (
            "הקלידו את המספר החסר"
          )}
        </div>
        <div
          className={styles.pad}
          role="group"
          aria-label="מקשי מספרים"
          dir="ltr"
        >
          {Array.from("123456789", (digit) => (
            <button
              key={digit}
              type="button"
              disabled={locked}
              onClick={() => act(digit)}
            >
              {digit}
            </button>
          ))}
          <button
            type="button"
            disabled={!canCheck}
            aria-label="מחיקה"
            onClick={() => act("Backspace")}
          >
            <svg
              width="26"
              height="24"
              viewBox="0 0 26 24"
              aria-hidden="true"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinejoin="round"
              fill="none"
            >
              <path d="M23 4H9L1 12l8 8h14Z M11 8l8 8m0-8-8 8" />
            </svg>
          </button>
          <button type="button" disabled={locked} onClick={() => act("0")}>
            0
          </button>
          <button
            type="button"
            className={styles.check}
            disabled={!canCheck}
            onClick={() => act("Enter")}
          >
            בדיקה
          </button>
        </div>
      </div>
    </div>
  );
}
