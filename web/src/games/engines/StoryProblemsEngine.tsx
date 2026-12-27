"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import { wordPictures } from "@/core/wordArt";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import { ObjectCounters, WordPictures } from "./WordPictures";

interface StoryRound {
  storyLines: string[];
  question: string;
  choices: string[];
  answer: string;
  hint: string;
  source: string;
  scratchHeaders?: string[];
  scratchRows?: string[];
  counts?: { noun: string; start: number; result: number };
}

function makePositiveOptions(
  result: number,
  mistakes: number[] = [],
  count = 4,
): string[] {
  const pool = [
    ...shuffleArray(mistakes),
    ...shuffleArray(
      [1, -1, 2, -2, 3, -3, 5, -5, 10, -10, 30, -30].map((d) => result + d),
    ),
  ];
  const out = [result];
  for (const c of pool) {
    if (c > 0 && !out.includes(c)) {
      out.push(c);
      if (out.length === count) break;
    }
  }
  let step = 1;
  while (out.length < count) {
    if (!out.includes(result + step)) out.push(result + step);
    step += 1;
  }
  return shuffleArray(out).map(String);
}

const singular: Record<string, string> = {
  עוגיות: "עוגייה",
  מדבקות: "מדבקה",
  גולות: "גולה",
  בננות: "בננה",
  מחברות: "מחברת",
};
const LITTLE_OBJECTS = Object.keys(singular);

function counted(noun: string, quantity: number) {
  return quantity === 1 ? `${singular[noun]} אחת` : `${quantity} ${noun}`;
}

function dealStories(gameId: string, level: Level): StoryRound[] {
  if (gameId === "WORD_PROBLEMS") {
    if (level === 1) {
      // LITTLE: 1 starting quantity + 1 addition or subtraction up to 10, 3 choices, 5 distinct objects (spec.md)
      const operations = shuffleArray([
        true,
        false,
        true,
        false,
        Math.random() < 0.5,
      ]);
      const totals = shuffleArray([1, 2, 3, 4, 5, 6, 7, 8, 9, 10]);
      return shuffleArray(LITTLE_OBJECTS).map((obj, idx) => {
        const isAdd = operations[idx];
        const index = totals.findIndex((n) => (isAdd ? n > 1 : n < 10));
        const [result] = totals.splice(index, 1);
        const start = isAdd
          ? 1 + Math.floor(Math.random() * (result - 1))
          : result + 1 + Math.floor(Math.random() * (10 - result));
        const delta = Math.abs(result - start);
        return {
          storyLines: [
            `${start === 1 ? "הייתה" : "היו"} על השולחן ${counted(obj, start)}.`,
            `${isAdd ? "הוסיפו עוד" : "לקחו משם"} ${counted(obj, delta)}.`,
          ],
          question: `כמה ${obj} יש עכשיו?`,
          counts: { noun: obj, start, result },
          choices: shuffleArray([
            result,
            ...shuffleArray(
              [1, 2, 3, 4, 5, 6, 7, 8, 9, 10].filter((n) => n !== result),
            ).slice(0, 2),
          ]).map(String),
          answer: String(result),
          hint: isAdd ? `חברו ${start} + ${delta}` : `חסרו ${start} − ${delta}`,
          source: "בעיות מילוליות · פעולה אחת עד 10",
        };
      });
    }

    // BIG & TEEN: multi-step stories + Gross/Net/Tare (#63) + Israeli Bottle Deposit (#65)
    const rounds: StoryRound[] = [];
    for (const obj of shuffleArray(LITTLE_OBJECTS).slice(0, 3)) {
      const bags = 4 + Math.floor(Math.random() * 5);
      const each = 5 + Math.floor(Math.random() * 5);
      const extra = 3 + Math.floor(Math.random() * 6);
      const total = bags * each + extra;
      rounds.push({
        storyLines: [
          `בכל קופסה יש ${each} ${obj}, ויש ${bags} קופסאות.`,
          `בנוסף הניחו בצד עוד ${extra} ${obj}.`,
        ],
        question: `כמה ${obj} יש בסך הכל?`,
        choices: makePositiveOptions(total, [bags + each + extra, bags * each]),
        answer: String(total),
        hint: "הכפילו את מספר הקופסאות בכמות שבכל קופסה והוסיפו את השאר",
        source: "סדר פעולות חשבון בבעיה מילולית",
      });
    }

    // Gross / Net / Tare (#63)
    const tare = 250;
    const net = level === 3 ? 650 : 500;
    const gross = tare + net;
    rounds.push({
      storyLines: [
        `צנצנת דבש מלאה שוקלת (ברוטו) ${gross} גרם.`,
        `הצנצנת הריקה לבדה שוקלת (טרה) ${tare} גרם.`,
      ],
      question: "מה משקל הדבש בלבד (נטו) בגרמים?",
      choices: makePositiveOptions(net, [gross + tare, tare]),
      answer: String(net),
      hint: "נטו = ברוטו פחות טרה",
      source: "משקל ברוטו, נטו וטרה",
    });

    // Israeli Bottle Deposit (#65) — 30 agorot small, 120 agorot large (in shekels/agorot)
    const smallBottles = level === 3 ? 10 : 5;
    const depositAg = smallBottles * 30;
    rounds.push({
      storyLines: [
        "דמי הפיקדון לבקבוק משקה קטן בישראל הם 30 אגורות.",
        `המשפחה החזירה למכונת המיחזור ${smallBottles} בקבוקים קטנים.`,
      ],
      question: "כמה אגורות פיקדון תקבל המשפחה בסך הכל?",
      choices: makePositiveOptions(depositAg, [
        smallBottles + 30,
        depositAg - 30,
      ]),
      answer: String(depositAg),
      hint: `כפלו ${smallBottles} כפול 30 אגורות`,
      source: "חוק הפיקדון על מכלי משקה",
    });

    return shuffleArray(rounds);
  }

  if (gameId === "TRAVEL") {
    const names = shuffleArray([
      "דוד",
      "אורי",
      "יוסף",
      "יעקב",
      "מאיר",
      "נועם",
      "עמית",
      "אלון",
    ]);
    return Array.from({ length: 5 }, (_, idx) => {
      const r1 = names[(idx * 2) % names.length];
      const r2 = names[(idx * 2 + 1) % names.length];
      const v1 = [15, 20, 25, 30, 40][idx];
      const t1 = 2 + (idx % 3);
      const dist = v1 * t1;
      return {
        storyLines: [
          `${r1} רוכב במהירות קבועה של ${v1} קמ״ש במשך ${t1} שעות.`,
          `${r2} עובר מסלול קצר יותר ב־10 ק״מ.`,
        ],
        question: `כמה קילומטרים עבר ${r1}?`,
        choices: makePositiveOptions(dist, [v1 + t1, dist - 10]),
        answer: String(dist),
        hint: "דרך שווה מהירות כפול זמן",
        source:
          "דרך = מהירות × זמן (טבלת הטיוטה לעזרתכם ואינה משפיעה על הניקוד)",
        scratchHeaders: ["רוכב", "מהירות (קמ״ש)", "זמן (שעות)", "דרך (ק״מ)"],
        scratchRows: [r1, r2],
      };
    });
  }

  // ELECTRIC_POWER
  const devices = shuffleArray([
    "קומקום",
    "מאוורר",
    "פנס",
    "תנור",
    "מקרר",
    "מנוע",
  ]);
  return Array.from({ length: 5 }, (_, idx) => {
    const d1 = devices[idx % devices.length];
    const d2 = devices[(idx + 1) % devices.length];
    const voltage = [12, 24, 230, 12, 24][idx];
    const currentAmp = [2, 3, 5, 4, 5][idx];
    const power = voltage * currentAmp;
    return {
      storyLines: [
        `ה${d1} פועל במתח של ${voltage} וולט וזורם בו זרם של ${currentAmp} אמפר.`,
        `לצידו פועל גם ${d2}.`,
      ],
      question: `מה ההספק החשמלי של ה${d1} בוואט?`,
      choices: makePositiveOptions(power, [
        voltage + currentAmp,
        Math.max(1, voltage - currentAmp),
      ]),
      answer: String(power),
      hint: "הספק (בוואט) שווה מתח (בוולט) כפול זרם (באמפר)",
      source: "P = V × I (טבלת הטיוטה לעזרתכם ואינה משפיעה על הניקוד)",
      scratchHeaders: ["מכשיר", "מתח (V)", "זרם (A)", "הספק (W)"],
      scratchRows: [d1, d2],
    };
  });
}

export default function StoryProblemsEngine({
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
  const [rounds, setRounds] = useState<StoryRound[]>([]);
  const [wrongIndex, setWrongIndex] = useState<number | null>(null);
  const [scratch, setScratch] = useState<Record<string, string>>({});

  useEffect(() => {
    const dealt = DealHistory.dealFreshRounds(
      `STORY:${card.id}:${level}`,
      (r) => r.storyLines.join("|"),
      () => dealStories(card.id, level),
    );
    setRounds(dealt);
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setWrongIndex(null);
    setScratch({});
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: current.question,
      source: current.source,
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
        explanation: current.hint,
        completionSpeech: current.choices[idx],
      });
    },
    [current, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (solved || !current) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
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
  const { counts } = current;
  const stem = counts && wordPictures(counts.noun)[0];
  const illustrationText = [...current.storyLines, current.question].join(" ");

  return (
    <div className="dual-pane-board story-board">
      <div
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 16,
          display: "flex",
          flexDirection: "column",
          gap: 10,
        }}
      >
        {counts && stem ? (
          <ObjectCounters
            stem={stem}
            start={counts.start}
            result={counts.result}
          />
        ) : (
          <WordPictures text={illustrationText} />
        )}
        {current.storyLines.map((line, i) => (
          <p
            key={i}
            style={{
              margin: 0,
              fontSize: "1.18rem",
              fontWeight: 700,
              lineHeight: 1.6,
            }}
          >
            {line}
          </p>
        ))}

        {/* Editable Scratch Table independent of scoring for TRAVEL & ELECTRIC_POWER (spec.md) */}
        {current.scratchHeaders && current.scratchRows && (
          <div style={{ overflowX: "auto", marginTop: 6 }}>
            <table
              data-testid="scratch-table"
              style={{
                width: "100%",
                borderCollapse: "collapse",
                fontSize: "0.9rem",
              }}
            >
              <thead>
                <tr>
                  {current.scratchHeaders.map((h) => (
                    <th
                      key={h}
                      style={{
                        border: "1px solid var(--border-warm)",
                        background: "var(--paper-warm)",
                        padding: "6px 8px",
                      }}
                    >
                      {h}
                    </th>
                  ))}
                </tr>
              </thead>
              <tbody>
                {current.scratchRows.map((rowName, rIdx) => (
                  <tr key={rowName}>
                    <td
                      style={{
                        border: "1px solid var(--border-warm)",
                        padding: "6px 8px",
                        fontWeight: 800,
                      }}
                    >
                      {rowName}
                    </td>
                    {current.scratchHeaders!.slice(1).map((col, cIdx) => {
                      const k = `${rIdx}-${cIdx}`;
                      return (
                        <td
                          key={col}
                          style={{
                            border: "1px solid var(--border-warm)",
                            padding: 4,
                          }}
                        >
                          <input
                            type="text"
                            inputMode="numeric"
                            dir="ltr"
                            aria-label={`טיוטה ${rowName} ${col}`}
                            value={scratch[k] ?? ""}
                            onChange={(e) =>
                              setScratch((s) => ({ ...s, [k]: e.target.value }))
                            }
                            style={{
                              width: "100%",
                              padding: "4px 6px",
                              borderRadius: 8,
                              border: "1px solid var(--border-warm)",
                              textAlign: "center",
                            }}
                          />
                        </td>
                      );
                    })}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {hintActive && (
          <div
            style={{
              background: "var(--amber-highlight)",
              borderRadius: 12,
              padding: "8px 14px",
              fontWeight: 800,
            }}
          >
            💡 {current.hint}
          </div>
        )}
      </div>

      <div className={stem ? "choice-grid counter-answers" : "choice-grid"}>
        {current.choices.map((ch, idx) => (
          <ChoiceButton
            key={`${ch}-${idx}`}
            label={ch}
            badge={idx + 1}
            dir="ltr"
            disabled={solved}
            correct={solved && ch === current.answer}
            wrong={!solved && wrongIndex === idx}
            testId={`story-choice-${idx}`}
            onSelect={() => choose(idx)}
            onPreview={() => reader.speakText(ch)}
          >
            {stem ? (
              <span className="counter-answer">
                <strong>{ch}</strong>
                <ObjectCounters stem={stem} result={Number(ch)} />
              </span>
            ) : undefined}
          </ChoiceButton>
        ))}
      </div>
    </div>
  );
}
