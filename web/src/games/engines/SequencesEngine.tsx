"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";

const SYMBOL_PIECES: Array<{
  id: string;
  name: string;
  color: string;
  render: (size: number) => React.ReactNode;
}> = [
  {
    id: "circle",
    name: "עיגול",
    color: "#E53935",
    render: (s) => (
      <circle
        cx={s / 2}
        cy={s / 2}
        r={s * 0.36}
        fill="#E53935"
        stroke="#133F39"
        strokeWidth={2}
      />
    ),
  },
  {
    id: "triangle",
    name: "משולש",
    color: "#1E88E5",
    render: (s) => (
      <polygon
        points={`${s / 2},${s * 0.14} ${s * 0.14},${s * 0.84} ${s * 0.86},${s * 0.84}`}
        fill="#1E88E5"
        stroke="#133F39"
        strokeWidth={2}
      />
    ),
  },
  {
    id: "star",
    name: "כוכב",
    color: "#F59E0B",
    render: (s) => (
      <polygon
        points={`${s * 0.5},${s * 0.1} ${s * 0.62},${s * 0.36} ${s * 0.9},${s * 0.39} ${s * 0.69},${s * 0.59} ${s * 0.75},${s * 0.88} ${s * 0.5},${s * 0.73} ${s * 0.25},${s * 0.88} ${s * 0.31},${s * 0.59} ${s * 0.1},${s * 0.39} ${s * 0.38},${s * 0.36}`}
        fill="#F59E0B"
        stroke="#133F39"
        strokeWidth={1.8}
      />
    ),
  },
  {
    id: "square",
    name: "ריבוע",
    color: "#2E7D32",
    render: (s) => (
      <rect
        x={s * 0.18}
        y={s * 0.18}
        width={s * 0.64}
        height={s * 0.64}
        rx={4}
        fill="#2E7D32"
        stroke="#133F39"
        strokeWidth={2}
      />
    ),
  },
  {
    id: "heart",
    name: "לב",
    color: "#EC407A",
    render: (s) => (
      <path
        d={`M ${s * 0.5} ${s * 0.84} C ${s * 0.14} ${s * 0.6} ${s * 0.1} ${s * 0.26} ${s * 0.32} ${s * 0.22} C ${s * 0.43} ${s * 0.2} ${s * 0.5} ${s * 0.3} ${s * 0.5} ${s * 0.34} C ${s * 0.5} ${s * 0.3} ${s * 0.57} ${s * 0.2} ${s * 0.68} ${s * 0.22} C ${s * 0.9} ${s * 0.26} ${s * 0.86} ${s * 0.6} ${s * 0.5} ${s * 0.84} Z`}
        fill="#EC407A"
        stroke="#133F39"
        strokeWidth={1.8}
      />
    ),
  },
  {
    id: "diamond",
    name: "מעוין",
    color: "#8E24AA",
    render: (s) => (
      <polygon
        points={`${s / 2},${s * 0.12} ${s * 0.84},${s / 2} ${s / 2},${s * 0.88} ${s * 0.16},${s / 2}`}
        fill="#8E24AA"
        stroke="#133F39"
        strokeWidth={2}
      />
    ),
  },
];

interface SequenceRound {
  symbols: boolean;
  terms: number[];
  hole: number;
  choices: number[];
  period: number;
  step: number;
}

function dealSequences(gameId: string, level: Level): SequenceRound[] {
  if (gameId === "SYMBOL_SERIES") {
    const motifSets = [
      ["01"],
      ["001", "011", "010", "012", "021"],
      ["0011", "0102", "0120", "0112", "0123", "0012", "0122", "0212"],
      [
        "00102",
        "01021",
        "01210",
        "01203",
        "01123",
        "01231",
        "00121",
        "01230",
        "02102",
      ],
    ];
    const motifs = shuffleArray(motifSets[level]);
    const pool = [0, 1, 2, 3, 4, 5];
    const choiceCount = Math.min(4, level + 2);

    return shuffleArray(pool)
      .slice(0, 5)
      .map((first, stg) => {
        const palette = [
          first,
          ...shuffleArray(pool.filter((p) => p !== first)),
        ];
        const motif = motifs[stg % motifs.length];
        const pattern = Array.from(motif).map((ch) => palette[Number(ch)]);
        const count =
          2 * pattern.length + Math.floor(Math.random() * pattern.length);
        const terms = Array.from(
          { length: count + 1 },
          (_, i) => pattern[i % pattern.length],
        );
        const hole =
          level >= 2 && Math.random() < 0.35
            ? 1 + Math.floor(Math.random() * (terms.length - 2))
            : terms.length - 1;
        const answer = terms[hole];
        const used = shuffleArray(
          Array.from(new Set(pattern)).filter((x) => x !== answer),
        );
        const unused = shuffleArray(
          palette.filter((x) => x !== answer && !used.includes(x)),
        );
        const choices = shuffleArray([
          answer,
          ...[...used, ...unused].slice(0, choiceCount - 1),
        ]);
        return {
          symbols: true,
          terms,
          hole,
          choices,
          period: pattern.length,
          step: 0,
        };
      });
  }

  // ARITHMETIC_SERIES (LTR signed integer progression)
  const starts: Array<{ first: number; step: number; len: number }> = [];
  if (level === 1) {
    const ends = shuffleArray([5, 6, 7, 8, 9, 10]).slice(0, 5);
    for (const end of ends) {
      const step = end >= 9 && Math.random() < 0.6 ? 2 : 1;
      starts.push({ first: end - 4 * step, step, len: 5 });
    }
  } else {
    const stepPool = shuffleArray(
      Array.from(
        { length: level === 2 ? 9 : 15 },
        (_, i) => i + (level === 2 ? 2 : 4),
      ),
    );
    const signs = shuffleArray([1, 1, -1, -1, Math.random() < 0.5 ? 1 : -1]);
    for (let i = 0; i < 5; i += 1) {
      const mag = stepPool[i];
      const step = signs[i] * mag;
      const len = Math.random() < 0.5 ? 5 : 6;
      const span = (len - 1) * mag;
      let first: number;
      if (level === 3) {
        first =
          Math.floor(Math.random() * (2 * mag - 1)) -
          (mag - 1) -
          step * (1 + Math.floor(Math.random() * (len - 2)));
      } else {
        first =
          1 +
          Math.floor(Math.random() * Math.max(1, 90 - span)) +
          (step < 0 ? span : 0);
      }
      starts.push({ first, step, len });
    }
  }

  return starts.map(({ first, step, len }) => {
    const terms = Array.from({ length: len }, (_, i) => first + i * step);
    const hole =
      level >= 2 && Math.random() < 0.4
        ? 1 + Math.floor(Math.random() * (len - 2))
        : len - 1;
    const answer = terms[hole];
    const minV = level === 1 ? 1 : level === 2 ? 1 : -99;
    const maxV = level === 1 ? 10 : 99;
    const offsets = shuffleArray([-1, 1, -2, 2, -3, 3, step, -step, 2 * step]);
    const wrong: number[] = [];
    for (const off of offsets) {
      const cand = answer + off;
      if (
        cand >= minV &&
        cand <= maxV &&
        !terms.includes(cand) &&
        !wrong.includes(cand)
      ) {
        wrong.push(cand);
      }
    }
    while (wrong.length < 3) {
      const cand = minV + Math.floor(Math.random() * (maxV - minV + 1));
      if (cand !== answer && !terms.includes(cand) && !wrong.includes(cand))
        wrong.push(cand);
    }
    const count = level === 1 ? 3 : 4;
    return {
      symbols: false,
      terms,
      hole,
      choices: shuffleArray([answer, ...wrong.slice(0, count - 1)]),
      period: 0,
      step,
    };
  });
}

export default function SequencesEngine({
  card,
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [rounds, setRounds] = useState<SequenceRound[]>([]);
  const [wrongIndex, setWrongIndex] = useState<number | null>(null);

  useEffect(() => {
    const dealt = DealHistory.dealFresh(
      `SEQ:${card.id}:${level}`,
      (rs) => rs[0].terms.join(","),
      () => dealSequences(card.id, level),
    );
    setRounds(dealt);
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setWrongIndex(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: current.symbols
        ? "איזה סמל ממשיך את הדגם?"
        : "מה המספר החסר בסדרה?",
      source: current.symbols
        ? "קראו כל שורה מימין לשמאל והמשיכו את הדגם"
        : "בכל צעד מוסיפים או מחסרים את אותו מספר משמאל לימין",
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  const pick = useCallback(
    (idx: number) => {
      if (solved || !current || idx < 0 || idx >= current.choices.length)
        return;
      const val = current.choices[idx];
      const ok = val === current.terms[current.hole];
      if (!ok) {
        setWrongIndex(idx);
        submitAnswer(false);
        return;
      }
      setWrongIndex(null);
      const ruleText = current.symbols
        ? `הדגם חוזר בכל ${current.period} סמלים`
        : current.step > 0
          ? `בכל צעד מוסיפים ${current.step}`
          : `בכל צעד מחסרים ${-current.step}`;
      const spoken = current.symbols ? SYMBOL_PIECES[val].name : String(val);
      submitAnswer(true, { explanation: ruleText, completionSpeech: spoken });
    },
    [current, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (solved || !current) return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= current.choices.length) {
        e.preventDefault();
        pick(n - 1);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [current, pick, solved]);

  if (!current) return null;

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 16,
        width: "100%",
        maxWidth: 880,
        marginInline: "auto",
      }}
    >
      {/* Sequence Strip (RTL for symbols, physical LTR for arithmetic numbers!) */}
      <div
        dir={current.symbols ? "rtl" : "ltr"}
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 16,
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "center",
          gap: 10,
        }}
      >
        {current.terms.map((term, idx) => {
          const isBlank = idx === current.hole && !solved;
          const isClue =
            hintActive &&
            current.symbols &&
            idx !== current.hole &&
            Math.abs(current.hole - idx) % current.period === 0;
          const label = current.symbols
            ? SYMBOL_PIECES[term].name
            : String(term);

          return (
            <button
              key={idx}
              type="button"
              className="spoken-control"
              aria-label={isBlank ? "מקום חסר" : label}
              onClick={() => {
                if (!isBlank) reader.speakText(label);
              }}
              style={{
                width: 64,
                height: 64,
                borderRadius: 16,
                border: `2.5px solid ${
                  idx === current.hole
                    ? "var(--teal)"
                    : isClue
                      ? "#E69A10"
                      : "var(--border-warm)"
                }`,
                background: isBlank
                  ? "#FFEDC1"
                  : isClue
                    ? "var(--amber-highlight)"
                    : "var(--paper)",
                display: "inline-flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: "1.45rem",
                fontWeight: 900,
              }}
            >
              {isBlank ? (
                "?"
              ) : current.symbols ? (
                <svg width={44} height={44} viewBox="0 0 44 44">
                  {SYMBOL_PIECES[term].render(44)}
                </svg>
              ) : (
                <span className="physical-ltr">{term}</span>
              )}
            </button>
          );
        })}
      </div>

      {hintActive && !current.symbols && (
        <div
          style={{
            background: "var(--amber-highlight)",
            borderRadius: 14,
            padding: "8px 14px",
            textAlign: "center",
            fontWeight: 800,
          }}
        >
          💡{" "}
          {current.step > 0
            ? `בכל צעד מוסיפים +${current.step}`
            : `בכל צעד מחסרים ${current.step}`}
        </div>
      )}

      {/* Answer Choices */}
      <div className="choice-grid">
        {current.choices.map((val, idx) => {
          const isAnswer = val === current.terms[current.hole];
          const label = current.symbols ? SYMBOL_PIECES[val].name : String(val);
          return (
            <ChoiceButton
              key={`${val}-${idx}`}
              label={label}
              badge={idx + 1}
              dir={current.symbols ? "rtl" : "ltr"}
              disabled={solved}
              correct={solved && isAnswer}
              wrong={!solved && wrongIndex === idx}
              testId={`sequence-choice-${idx}`}
              onSelect={() => pick(idx)}
              onPreview={() => reader.speakText(label)}
            >
              {current.symbols ? (
                <svg width={46} height={46} viewBox="0 0 46 46">
                  {SYMBOL_PIECES[val].render(46)}
                </svg>
              ) : (
                <span
                  className="physical-ltr"
                  style={{ fontSize: "1.45rem", fontWeight: 900 }}
                >
                  {val}
                </span>
              )}
            </ChoiceButton>
          );
        })}
      </div>
    </div>
  );
}
