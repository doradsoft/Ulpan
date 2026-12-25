"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import { loadGeneratedText } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";

interface PatternRound {
  family: string;
  columns: number;
  source: string;
  clue: string;
  cells: number[];
  hole: number;
  choices: number[];
}

const QUESTIONS: Record<string, string> = {
  ODD_ONE: "מה יוצא דופן?",
  MOTION_PATTERNS: "מה הצורה הבאה?",
  VISUAL_MATRIX: "מה חסר בלוח?",
  SHAPE_ANALOGY: "איזו צורה משלימה את הקשר?",
  PATTERN_PATCH: "מה החלק החסר?",
  PAPER_FOLDING: "היכן יהיו החורים כשנפתח את הדף?",
};

function parsePatternDeck(rawText: string, level: Level): PatternRound[] {
  const families = new Map<string, PatternRound[]>();
  let header: string[] = [];

  for (const line of rawText.split(/\r?\n/)) {
    const trimmed = line.trim();
    if (!trimmed) continue;
    if (trimmed.startsWith("@")) {
      header = trimmed.slice(1).split("|");
      continue;
    }
    if (!header[1]?.includes(String(level))) continue;
    const [left, right] = trimmed.split("/");
    const rawCells = left.trim().split(/\s+/);
    const hole = rawCells.findIndex((c) => c.startsWith("?"));
    const cells = rawCells.map((c) =>
      Number.parseInt(c.replace(/^\?+/, ""), 10),
    );
    const distractors = right
      .trim()
      .split(/\s+/)
      .map((c) => Number.parseInt(c, 10));
    const fam = header[0];
    if (!families.has(fam)) families.set(fam, []);
    families.get(fam)!.push({
      family: fam,
      columns: Number.parseInt(header[2], 10),
      source: header[3],
      clue: header[4],
      cells,
      hole,
      choices: distractors,
    });
  }

  const names = Array.from(families.keys()).sort();
  const pools = new Map<string, PatternRound[]>();
  for (const n of names) {
    pools.set(n, shuffleArray(families.get(n)!));
  }

  let order: string[] = [];
  const result: PatternRound[] = [];
  for (let i = 0; i < 5; i += 1) {
    if (order.length === 0) order = shuffleArray(names);
    const fam = order.pop()!;
    const pool = pools.get(fam);
    if (!pool || pool.length === 0) continue;
    const p = pool.pop()!;
    const isOdd = p.columns === 0;
    const count = level === 1 && !isOdd ? 3 : 4;
    const answer = p.cells[p.hole];
    const pickedWrong = shuffleArray(p.choices).slice(0, count - 1);
    result.push({
      ...p,
      choices: shuffleArray([answer, ...pickedWrong]),
    });
  }
  return result;
}

/** Sprite tile cropped cleanly from 8x8 WebP sheet (64 icons per sheet). */
function PatternTile({
  gameId,
  tileId,
  size,
}: {
  gameId: string;
  tileId: number;
  size: number;
}) {
  const sheet = Math.floor(tileId / 64);
  const col = tileId % 8;
  const row = Math.floor((tileId % 64) / 8);
  const posX = (col / 7) * 100;
  const posY = (row / 7) * 100;
  const url = `/generated/art/pattern_${gameId.toLowerCase()}_${sheet}.webp`;

  return (
    <span
      aria-hidden="true"
      style={{
        display: "inline-block",
        width: size,
        height: size,
        backgroundImage: `url("${url}")`,
        backgroundSize: "800% 800%",
        backgroundPosition: `${posX}% ${posY}%`,
        backgroundRepeat: "no-repeat",
      }}
    />
  );
}

export default function PatternsEngine({
  card,
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [rounds, setRounds] = useState<PatternRound[]>([]);
  const [wrongIndex, setWrongIndex] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    loadGeneratedText(`pattern_${card.id.toLowerCase()}.txt`)
      .then((txt) => {
        if (!active) return;
        const dealt = DealHistory.dealFresh(
          `PATTERN:${card.id}:${level}`,
          (rs) => `${rs[0]?.family}:${rs[0]?.cells.join(",")}`,
          () => parsePatternDeck(txt, level),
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
    setWrongIndex(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: QUESTIONS[card.id] ?? card.title,
      source: current.source,
      hasHint: true,
    });
  }, [card.id, card.title, configureStage, current, rounds.length]);

  const choose = useCallback(
    (idx: number) => {
      if (solved || !current || idx < 0 || idx >= current.choices.length)
        return;
      const answer = current.cells[current.hole];
      const ok = current.choices[idx] === answer;
      if (!ok) {
        setWrongIndex(idx);
        submitAnswer(false);
        return;
      }
      setWrongIndex(null);
      submitAnswer(true, { explanation: current.clue });
    },
    [current, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (solved || !current) return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= current.choices.length) {
        e.preventDefault();
        choose(n - 1);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choose, current, solved]);

  if (!current) return null;

  const isOdd = current.columns === 0;
  const continuous = card.id === "PATTERN_PATCH";
  const answer = current.cells[current.hole];

  return (
    <div className="dual-pane-board">
      {!isOdd && (
        <div
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 22,
            padding: 16,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 10,
          }}
        >
          <div
            dir={continuous ? "ltr" : "rtl"}
            style={{
              display: "grid",
              gridTemplateColumns: `repeat(${current.columns}, auto)`,
              gap: continuous ? 0 : 6,
              justifyContent: "center",
            }}
          >
            {current.cells.map((tileId, idx) => {
              const blank = idx === current.hole && !solved;
              const tileSide = current.columns >= 4 ? 64 : 82;
              return (
                <div
                  key={idx}
                  data-testid={`pattern-cell-${idx}`}
                  style={{
                    width: tileSide,
                    height: tileSide,
                    borderRadius: continuous ? 0 : 10,
                    border:
                      !continuous || blank
                        ? `2px solid ${idx === current.hole ? "var(--teal)" : "#AAC9C3"}`
                        : "none",
                    background: blank ? "#FFEDC1" : "#FFFFFF",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: "1.6rem",
                    fontWeight: 900,
                    color: "var(--teal)",
                  }}
                >
                  {blank ? (
                    "?"
                  ) : (
                    <PatternTile
                      gameId={card.id}
                      tileId={tileId}
                      size={continuous ? tileSide : tileSide - 6}
                    />
                  )}
                </div>
              );
            })}
          </div>
          <div
            style={{
              fontWeight: 700,
              color: "var(--teal)",
              textAlign: "center",
            }}
          >
            {hintActive || solved ? `💡 ${current.clue}` : current.source}
          </div>
        </div>
      )}

      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 10,
          width: "100%",
        }}
      >
        {isOdd && (
          <div
            style={{
              fontWeight: 800,
              color: "var(--teal)",
              textAlign: "center",
            }}
          >
            {hintActive || solved ? `💡 ${current.clue}` : current.source}
          </div>
        )}
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
            gap: 12,
          }}
        >
          {current.choices.map((tileId, idx) => {
            const isRight = solved && tileId === answer;
            const isWrong = !solved && wrongIndex === idx;
            return (
              <button
                key={`${tileId}-${idx}`}
                type="button"
                disabled={solved}
                aria-label={`אפשרות ${idx + 1}`}
                data-testid={`pattern-choice-${idx}`}
                onClick={() => choose(idx)}
                className={[
                  "choice-tile spoken-control",
                  isRight ? "choice-tile--correct" : "",
                  isWrong ? "choice-tile--wrong" : "",
                ]
                  .filter(Boolean)
                  .join(" ")}
                style={{ minHeight: 108, flexDirection: "column", padding: 10 }}
              >
                <span className="key-badge">
                  {isRight ? "✓" : isWrong ? "×" : idx + 1}
                </span>
                <PatternTile gameId={card.id} tileId={tileId} size={74} />
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
}
