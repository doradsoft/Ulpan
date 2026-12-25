"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton, CountableNumberView } from "./ChoiceButton";

interface NumberLogicRound {
  question: string;
  tip: string;
  clue: string;
  lines: string[];
  choices: string[];
  answer: string;
  quantities?: [number, number];
}

function makeNumericChoices(
  answer: number,
  minVal: number,
  maxVal: number,
  extra: number[] = [],
): string[] {
  const picked: number[] = [];
  const candidates = [
    ...shuffleArray(extra),
    ...shuffleArray([-1, 1, -2, 2, -3, 3, -5, 5].map((d) => answer + d)),
  ];
  for (const c of candidates) {
    if (c !== answer && c >= minVal && c <= maxVal && !picked.includes(c)) {
      picked.push(c);
      if (picked.length === 3) break;
    }
  }
  while (picked.length < 3) {
    const c = minVal + Math.floor(Math.random() * (maxVal - minVal + 1));
    if (c !== answer && !picked.includes(c)) picked.push(c);
  }
  return shuffleArray([answer, ...picked]).map(String);
}

function dealNumberLogic(gameId: string, level: Level): NumberLogicRound[] {
  if (gameId === "INEQUALITIES") {
    if (level === 1) {
      // Direct comparison of quantities 1 to 9 at LITTLE (spec.md)
      return Array.from({ length: 5 }, (_, idx) => {
        const a = 1 + Math.floor(Math.random() * 9);
        let b = idx === 0 ? a : 1 + Math.floor(Math.random() * 9);
        if (idx > 0 && b === a) b = (a % 9) + 1;
        const ans = a > b ? ">" : a < b ? "<" : "=";
        return {
          question: "איזה סימן מתאים בין שתי הקבוצות?",
          tip: "הצד הפתוח פונה אל הכמות הגדולה יותר",
          clue: `${a} ${ans} ${b}`,
          lines: [`${a} ? ${b}`],
          choices: [">", "<", "="],
          answer: ans,
          quantities: [a, b],
        };
      });
    }
    return Array.from({ length: 5 }, (_, idx) => {
      if (idx % 2 === 0) {
        const a = 3 + Math.floor(Math.random() * 9);
        const b = 2 + Math.floor(Math.random() * 8);
        const left = a * b;
        const delta =
          level === 3
            ? Math.floor(Math.random() * 7) - 3
            : Math.floor(Math.random() * 5) - 2;
        const right = left - delta;
        const ans = left > right ? ">" : left < right ? "<" : "=";
        return {
          question: "איזה סימן מתאים בין שני הביטויים?",
          tip: "חשבו את הערך של כל אגף והשוו ביניהם",
          clue: `${left} ${ans} ${right}`,
          lines: [`${a} × ${b}  ?  ${right}`],
          choices: [">", "<", "="],
          answer: ans,
        };
      }
      const k = 2 + Math.floor(Math.random() * 5);
      const x = (level === 3 ? -4 : 2) + Math.floor(Math.random() * 9);
      const bound = k * x + 1;
      return {
        question: "איזה מספר שלם מקיים את אי־השוויון?",
        tip: "הציבו כל אפשרות ובדקו אם אי־השוויון מתקיים",
        clue: `${k} × ${x} = ${k * x} < ${bound}`,
        lines: [`${k} × ? < ${bound}`],
        choices: shuffleArray([x, x + 2, x + 4, x + 6]).map(String),
        answer: String(x),
      };
    });
  }

  if (gameId === "PICTURE_EQUATIONS") {
    const sets = shuffleArray([
      ["🍏", "🍓", "🍋"],
      ["⚽", "🏀", "🎾"],
      ["🚌", "🚗", "🚲"],
      ["🎻", "🎺", "🎷"],
      ["🌻", "🌷", "🌹"],
      ["🥕", "🍅", "🌽"],
    ]).slice(0, 5);

    return sets.map(([x, y, z]) => {
      const [b, c] = shuffleArray([2, 3, 4, 5, 6, 7]);
      const a = b * c;
      const ans = level === 3 ? c + a * b : a + b + c;
      const ask =
        level === 3 ? `${z} + ${x} × ${y} = ?` : `${x} + ${y} + ${z} = ?`;
      return {
        question: "מצאו את הערך של כל ציור וחשבו את התוצאה",
        tip:
          level === 3
            ? "זכרו לחשב כפל לפני חיבור"
            : "מצאו קודם את הציור הראשון",
        clue: `${x}=${a}, ${y}=${b}, ${z}=${c}`,
        lines: [
          `${x} + ${x} = ${2 * a}`,
          `${y} + ${x} = ${a + b}`,
          `${x} ÷ ${y} = ${z}`,
          ask,
        ],
        choices: makeNumericChoices(ans, 1, 400, [(c + a) * b, a + b]),
        answer: String(ans),
      };
    });
  }

  if (gameId === "HIDDEN_DIGIT") {
    const symbols = shuffleArray(["★", "♦", "♥", "♣", "▲"]);
    const digits = shuffleArray([2, 3, 4, 5, 6, 7, 8, 9]).slice(0, 5);
    return digits.map((d, idx) => {
      const sym = symbols[idx];
      const other = 1 + ((d + 3) % 8);
      const twoDigit = 10 * other + d;
      const mult = level === 3 ? 3 + (idx % 4) : 2;
      const total = twoDigit * mult;
      return {
        question: "איזו ספרה מסתתרת מאחורי הסמל?",
        tip: "בדקו את ספרת האחדות ואת ההמרה לעשרות",
        clue: `${twoDigit} × ${mult} = ${total}, לכן ${sym} = ${d}`,
        lines: [`${other}${sym} × ${mult} = ${total}`, `${sym} = ?`],
        choices: makeNumericChoices(d, 1, 9),
        answer: String(d),
      };
    });
  }

  // NUMBER_FIGURES
  return Array.from({ length: 5 }, (_, idx) => {
    const k = 2 + (idx % (level === 3 ? 6 : 4));
    const offset = level === 3 ? 1 + (idx % 4) : 0;
    const inputs = [2, 4, 6, 8];
    const hideIdx = 3;
    const rows = inputs.map((inp, rIdx) => {
      const out = inp * k + offset;
      return rIdx === hideIdx ? `${inp}  ⟶  ?` : `${inp}  ⟶  ${out}`;
    });
    const ans = inputs[hideIdx] * k + offset;
    return {
      question: "גלו את החוקיות ומצאו את המספר החסר",
      tip: "בכל שורה פועלים לפי אותו כלל חשבוני",
      clue: offset > 0 ? `כופלים ב־${k} ומוסיפים ${offset}` : `כופלים ב־${k}`,
      lines: rows,
      choices: makeNumericChoices(ans, 1, 150),
      answer: String(ans),
    };
  });
}

export default function NumberLogicEngine({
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
  const [rounds, setRounds] = useState<NumberLogicRound[]>([]);
  const [wrongIndex, setWrongIndex] = useState<number | null>(null);

  useEffect(() => {
    const dealt = DealHistory.dealFresh(
      `NUMLOGIC:${card.id}:${level}`,
      (rs) => rs[0].lines.join("|"),
      () => dealNumberLogic(card.id, level),
    );
    setRounds(dealt);
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setWrongIndex(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: current.question,
      source: current.tip,
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  const choose = useCallback(
    (idx: number) => {
      if (solved || !current || idx < 0 || idx >= current.choices.length)
        return;
      const ok = current.choices[idx] === current.answer;
      if (!ok) {
        setWrongIndex(idx);
        submitAnswer(false);
        return;
      }
      setWrongIndex(null);
      submitAnswer(true, {
        explanation: current.clue,
        completionSpeech: current.choices[idx],
      });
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

  return (
    <div className="dual-pane-board">
      <div
        className="physical-ltr"
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 18,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 10,
        }}
      >
        {current.quantities ? (
          <div style={{ display: "flex", alignItems: "center", gap: 18 }}>
            <div
              style={{
                background: "var(--paper)",
                padding: 12,
                borderRadius: 16,
                border: "2px solid var(--teal)",
              }}
            >
              <CountableNumberView value={current.quantities[0]} />
            </div>
            <span
              style={{
                fontSize: "2.2rem",
                fontWeight: 900,
                color: "var(--teal)",
              }}
            >
              {solved ? current.answer : "?"}
            </span>
            <div
              style={{
                background: "var(--paper)",
                padding: 12,
                borderRadius: 16,
                border: "2px solid var(--teal)",
              }}
            >
              <CountableNumberView value={current.quantities[1]} />
            </div>
          </div>
        ) : (
          current.lines.map((line, idx) => (
            <div
              key={idx}
              style={{
                fontSize: "clamp(1.25rem, 3.8vw, 1.7rem)",
                fontWeight: 800,
                background: line.includes("?") ? "#FFEDC1" : "var(--paper)",
                padding: "8px 16px",
                borderRadius: 14,
                width: "100%",
                textAlign: "center",
              }}
            >
              {solved ? line.replace("?", current.answer) : line}
            </div>
          ))
        )}

        {hintActive && (
          <div
            dir="rtl"
            style={{
              background: "var(--amber-highlight)",
              borderRadius: 12,
              padding: "6px 14px",
              fontWeight: 800,
              textAlign: "center",
            }}
          >
            💡 {current.clue}
          </div>
        )}
      </div>

      <div className="choice-grid">
        {current.choices.map((ch, idx) => (
          <ChoiceButton
            key={`${ch}-${idx}`}
            label={ch}
            badge={idx + 1}
            dir="ltr"
            disabled={solved}
            correct={solved && ch === current.answer}
            wrong={!solved && wrongIndex === idx}
            testId={`numlogic-choice-${idx}`}
            onSelect={() => choose(idx)}
            onPreview={() => reader.speakText(ch)}
          />
        ))}
      </div>
    </div>
  );
}
