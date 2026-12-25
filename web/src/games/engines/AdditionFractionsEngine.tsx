"use client";

import { DealHistory } from "@/core/dealHistory";
import { type HebrewDay, shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import {
  type HebrewCurriculumJson,
  type MathCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton, CountableNumberView } from "./ChoiceButton";

interface AdditionRound {
  a: number;
  b: number;
  symbol: string;
  itemName: string;
  source: string;
  choices: number[];
}

function makeAdditionDistractors(sum: number, count: number): number[] {
  const offsets =
    sum <= 30
      ? [-3, -2, -1, 1, 2, 3]
      : [-100, -30, -20, -11, -10, -9, -2, -1, 1, 2, 9, 10, 11, 20, 30, 100];
  const out = [sum];
  for (const off of shuffleArray(offsets)) {
    const cand = sum + off;
    if (cand > 0 && !out.includes(cand)) {
      out.push(cand);
      if (out.length === count) break;
    }
  }
  let k = 1;
  while (out.length < count) {
    if (!out.includes(sum + k)) out.push(sum + k);
    k += 1;
  }
  return shuffleArray(out);
}

function dealAddition(
  level: Level,
  numericMode: boolean,
  today: HebrewDay,
  heb: HebrewCurriculumJson,
): AdditionRound[] {
  const topicKeys = [
    ...heb.occasions.filter((o) => today.occasions.has(o)),
    ...today.parashot,
  ];
  const activeKey = topicKeys[0] ?? "FALLBACK";
  const resolvedKey =
    activeKey === "HIGH_HOLIDAYS" && today.month === 0 && today.day > 2
      ? "TESHUVA"
      : activeKey;
  const topic = heb.topics[resolvedKey] ?? heb.topics.FALLBACK;
  const objects = shuffleArray(topic.items);

  const choiceCount = level === 0 ? 2 : level === 1 ? 3 : 4;
  if (level === 0) {
    const babyPairs = shuffleArray<[number, number]>([
      [1, 1],
      [1, 2],
      [1, 3],
      [2, 2],
      [1, 4],
      [2, 3],
    ]).slice(0, 5);
    return babyPairs.map(([x, y], idx) => {
      const [a, b] = Math.random() < 0.5 ? [x, y] : [y, x];
      const obj = objects[idx % objects.length];
      return {
        a,
        b,
        symbol: obj.symbol,
        itemName: obj.item,
        source: topic.source,
        choices: makeAdditionDistractors(a + b, choiceCount),
      };
    });
  }

  const usedTotals = new Set<number>();
  return Array.from({ length: 5 }, (_, idx) => {
    let a = 1;
    let b = 1;
    for (let tries = 0; tries < 40; tries += 1) {
      if (level === 1) {
        const tot = 4 + Math.floor(Math.random() * 7);
        a = 1 + Math.floor(Math.random() * Math.min(7, tot - 1));
        b = tot - a;
      } else if (level === 2) {
        if (numericMode) {
          const tot = 20 + Math.floor(Math.random() * 80);
          a = 10 + Math.floor(Math.random() * (tot - 19));
          b = tot - a;
        } else {
          const tot = 11 + Math.floor(Math.random() * 8);
          a =
            Math.max(1, tot - 10) +
            Math.floor(
              Math.random() *
                (Math.min(10, tot - 1) - Math.max(1, tot - 10) + 1),
            );
          b = tot - a;
        }
      } else if (numericMode) {
        const tot = 200 + Math.floor(Math.random() * 799);
        a = 100 + Math.floor(Math.random() * (tot - 199));
        b = tot - a;
      } else {
        const tot = 19 + Math.floor(Math.random() * 12);
        a = Math.max(4, tot - 15) + Math.floor(Math.random() * 6);
        b = Math.max(4, tot - a);
      }
      if (!usedTotals.has(a + b)) break;
    }
    usedTotals.add(a + b);
    const obj = objects[idx % objects.length];
    return {
      a,
      b,
      symbol: obj.symbol,
      itemName: obj.item,
      source: topic.source,
      choices: makeAdditionDistractors(a + b, choiceCount),
    };
  });
}

interface FractionTarget {
  n: number;
  d: number;
  label: string;
  totalFruits?: number;
  rightN?: number;
  rightD?: number;
}

export default function AdditionFractionsEngine({
  card,
  level,
  today,
  stage,
  dealNonce,
  solved,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [numericMode, setNumericMode] = useState(false);
  const [modeNonce, setModeNonce] = useState(0);
  const [addRounds, setAddRounds] = useState<AdditionRound[]>([]);
  const [fracRounds, setFracRounds] = useState<FractionTarget[]>([]);

  // Interactive states for SLICES, BASKET, ADDITION
  const [filledSlots, setFilledSlots] = useState<number[]>([]);
  const [selectedFruits, setSelectedFruits] = useState<Set<number>>(new Set());
  const [showCounts, setShowCounts] = useState(false);
  const [wrongChoice, setWrongChoice] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    if (card.id === "ADDITION") {
      loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
        .then((heb) => {
          if (!active) return;
          setAddRounds(dealAddition(level, numericMode, today, heb));
        })
        .catch(() => {});
    } else {
      loadGeneratedJson<MathCurriculumJson>("math.json")
        .then((math) => {
          if (!active) return;
          const maxDen = level === 1 ? 4 : level === 2 ? 6 : 10;
          if (card.id === "SLICES") {
            const pool = [
              ...math.fractions.filter((f) => f.d <= maxDen),
              ...(level === 1 ? [{ n: 2, d: 4, label: "שני רבעים" }] : []),
            ];
            setFracRounds(shuffleArray(pool).slice(0, 5));
          } else if (card.id === "BASKET") {
            const [minT, maxT] =
              level === 1 ? [3, 8] : level === 2 ? [6, 12] : [10, 16];
            const candidates: FractionTarget[] = [];
            for (let tot = minT; tot <= maxT; tot += 1) {
              for (const f of math.fractions.filter((x) => x.d <= maxDen)) {
                if ((tot * f.n) % f.d === 0) {
                  candidates.push({ ...f, totalFruits: tot });
                }
              }
            }
            setFracRounds(shuffleArray(candidates).slice(0, 5));
          } else {
            // SCALES
            const pool = math.weights.filter((w) => w.d <= maxDen);
            const deals: FractionTarget[] = Array.from(
              { length: 5 },
              (_, idx) => {
                if (idx === 0) {
                  const base = math.fractions.filter(
                    (x) => x.d * 2 <= Math.max(4, maxDen),
                  )[0] ?? {
                    n: 1,
                    d: 2,
                    label: "חצי",
                  };
                  return { ...base, rightN: base.n * 2, rightD: base.d * 2 };
                }
                const [p1, p2] = shuffleArray(pool);
                return { ...p1, rightN: p2.n, rightD: p2.d };
              },
            );
            setFracRounds(shuffleArray(deals));
          }
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level, modeNonce, numericMode, today]);

  const curAdd = addRounds[stage];
  const curFrac = fracRounds[stage];

  useEffect(() => {
    setFilledSlots([]);
    setSelectedFruits(new Set());
    setShowCounts(false);
    setWrongChoice(null);

    if (card.id === "ADDITION" && curAdd) {
      configureStage({
        total: addRounds.length,
        question: numericMode
          ? `כמה זה ${curAdd.a} ועוד ${curAdd.b}?`
          : `כמה ${curAdd.itemName} יש בסך הכל?`,
        source: curAdd.source,
        hasHint: false,
      });
    } else if (card.id === "SLICES" && curFrac) {
      configureStage({
        total: fracRounds.length,
        question: `הניחו פרוסות בעוגה לפי השבר ${curFrac.n}/${curFrac.d}`,
        source: "בראשית י״ח, ו׳ · לחצו על הערימה או על גזרה בעוגה ואז על בדיקה",
      });
    } else if (card.id === "BASKET" && curFrac) {
      configureStage({
        total: fracRounds.length,
        question: `בחרו ${curFrac.n}/${curFrac.d} מתוך ${curFrac.totalFruits} הרימונים למשלוח מנות`,
        source: "דברים ח׳, ח׳ · לחצו על הרימונים ואז על בדיקה",
      });
    } else if (card.id === "SCALES" && curFrac) {
      configureStage({
        total: fracRounds.length,
        question: "השוו בין השברים שעל כפות המאזניים",
        source: "ויקרא י״ט, ל״ו · איזו כף כבדה יותר או שהמאזניים מאוזנים?",
      });
    }
  }, [
    addRounds.length,
    card.id,
    configureStage,
    curAdd,
    curFrac,
    fracRounds.length,
    numericMode,
  ]);

  const pickAdd = useCallback(
    (idx: number) => {
      if (solved || !curAdd || idx < 0 || idx >= curAdd.choices.length) return;
      const val = curAdd.choices[idx];
      if (val !== curAdd.a + curAdd.b) {
        setWrongChoice(idx);
        submitAnswer(false);
        return;
      }
      setWrongChoice(null);
      submitAnswer(true, { completionSpeech: String(val) });
    },
    [curAdd, solved, submitAnswer],
  );

  useEffect(() => {
    if (card.id !== "ADDITION") return;
    const onKey = (e: KeyboardEvent) => {
      if (solved || !curAdd) return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= curAdd.choices.length) {
        e.preventDefault();
        pickAdd(n - 1);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [card.id, curAdd, pickAdd, solved]);

  if (card.id === "ADDITION") {
    if (!curAdd) return null;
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
        <div style={{ display: "flex", justifyContent: "center", gap: 8 }}>
          <button
            type="button"
            className={`chip-btn ${!numericMode ? "chip-btn--active" : ""}`}
            onClick={() => {
              if (numericMode) {
                setNumericMode(false);
                setModeNonce((n) => n + 1);
              }
            }}
          >
            פריטים
          </button>
          <button
            type="button"
            className={`chip-btn ${numericMode ? "chip-btn--active" : ""}`}
            onClick={() => {
              if (!numericMode) {
                setNumericMode(true);
                setModeNonce((n) => n + 1);
              }
            }}
          >
            מספרים
          </button>
        </div>

        <div
          className="physical-ltr"
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 22,
            padding: 18,
            display: "flex",
            flexWrap: "wrap",
            alignItems: "center",
            justifyContent: "center",
            gap: 16,
          }}
        >
          {[curAdd.a, curAdd.b].map((operand, idx) => (
            <div
              key={idx}
              style={{ display: "flex", alignItems: "center", gap: 16 }}
            >
              {idx === 1 && (
                <span style={{ fontSize: "2.2rem", fontWeight: 900 }}>+</span>
              )}
              <button
                type="button"
                className="spoken-control"
                onClick={() => {
                  setShowCounts((v) => !v);
                  reader.speakText(String(operand));
                }}
                style={{
                  background: "var(--paper)",
                  border: "2px solid var(--teal)",
                  borderRadius: 18,
                  padding: "14px 18px",
                  minWidth: 120,
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 6,
                }}
              >
                {numericMode ? (
                  <span
                    style={{
                      fontSize: "2.3rem",
                      fontWeight: 900,
                      color: "var(--teal)",
                    }}
                  >
                    {operand}
                  </span>
                ) : (
                  <>
                    <div
                      style={{
                        display: "flex",
                        flexWrap: "wrap",
                        justifyContent: "center",
                        gap: 4,
                        maxWidth: 180,
                        fontSize: "1.65rem",
                      }}
                    >
                      {Array.from({ length: operand }, (_, k) => (
                        <span key={k}>{curAdd.symbol}</span>
                      ))}
                    </div>
                    {(showCounts || solved) && (
                      <strong style={{ color: "var(--teal)" }}>
                        {operand}
                      </strong>
                    )}
                  </>
                )}
              </button>
            </div>
          ))}
          <span style={{ fontSize: "2.2rem", fontWeight: 900 }}>=</span>
          <span
            style={{
              fontSize: "2.3rem",
              fontWeight: 900,
              color: "var(--teal)",
            }}
          >
            {solved ? curAdd.a + curAdd.b : "?"}
          </span>
        </div>

        <div className="choice-grid">
          {curAdd.choices.map((val, idx) => (
            <ChoiceButton
              key={`${val}-${idx}`}
              label={String(val)}
              badge={idx + 1}
              dir="ltr"
              disabled={solved}
              correct={solved && val === curAdd.a + curAdd.b}
              wrong={!solved && wrongChoice === idx}
              testId={`addition-choice-${idx}`}
              onSelect={() => pickAdd(idx)}
              onPreview={() => reader.speakText(String(val))}
            >
              {level === 0 ? (
                <CountableNumberView value={val} />
              ) : (
                <span style={{ fontSize: "1.6rem", fontWeight: 900 }}>
                  {val}
                </span>
              )}
            </ChoiceButton>
          ))}
        </div>
      </div>
    );
  }

  if (!curFrac) return null;

  if (card.id === "SLICES") {
    const cx = 110;
    const cy = 110;
    const r = 92;
    return (
      <div className="dual-pane-board">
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
          <svg viewBox="0 0 220 220" style={{ width: 220, height: 220 }}>
            {Array.from({ length: curFrac.d }, (_, idx) => {
              const a0 = (idx / curFrac.d) * Math.PI * 2 - Math.PI / 2;
              const a1 = ((idx + 1) / curFrac.d) * Math.PI * 2 - Math.PI / 2;
              const x0 = cx + r * Math.cos(a0);
              const y0 = cy + r * Math.sin(a0);
              const x1 = cx + r * Math.cos(a1);
              const y1 = cy + r * Math.sin(a1);
              const large = 1 / curFrac.d > 0.5 ? 1 : 0;
              const filled = filledSlots.includes(idx);
              return (
                <path
                  key={idx}
                  data-testid={`cake-slot-${idx}`}
                  d={`M ${cx} ${cy} L ${x0} ${y0} A ${r} ${r} 0 ${large} 1 ${x1} ${y1} Z`}
                  fill={filled ? "#F59E0B" : "#FFF8EA"}
                  stroke="#133F39"
                  strokeWidth={2.2}
                  style={{ cursor: solved ? "default" : "pointer" }}
                  onClick={() => {
                    if (solved) return;
                    setFilledSlots((prev) =>
                      prev.includes(idx)
                        ? prev.filter((x) => x !== idx)
                        : [...prev, idx],
                    );
                  }}
                />
              );
            })}
          </svg>
          <strong>
            נבחרו {filledSlots.length} מתוך {curFrac.d} פרוסות
          </strong>
        </div>

        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 12,
          }}
        >
          <button
            type="button"
            className="choice-tile spoken-control"
            data-testid="slice-pile"
            disabled={solved || filledSlots.length >= curFrac.d}
            onClick={() => {
              const nextEmpty = Array.from(
                { length: curFrac.d },
                (_, i) => i,
              ).find((i) => !filledSlots.includes(i));
              if (nextEmpty !== undefined)
                setFilledSlots((p) => [...p, nextEmpty]);
            }}
          >
            🍰 הוספת פרוסה מהערימה
          </button>

          <div style={{ display: "flex", gap: 10 }}>
            <button
              type="button"
              className="chip-btn"
              disabled={solved || filledSlots.length === 0}
              onClick={() => setFilledSlots((p) => p.slice(0, -1))}
            >
              ביטול פרוסה
            </button>
            <button
              type="button"
              className="chip-btn chip-btn--active"
              data-testid="check-slices"
              disabled={solved || filledSlots.length === 0}
              onClick={() => {
                submitAnswer(filledSlots.length === curFrac.n, {
                  completionSpeech: curFrac.label,
                });
              }}
            >
              בדיקה
            </button>
          </div>
        </div>
      </div>
    );
  }

  if (card.id === "BASKET") {
    const total = curFrac.totalFruits ?? 6;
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
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 22,
            padding: 18,
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(72px, 1fr))",
            gap: 10,
            width: "100%",
            maxWidth: 680,
          }}
        >
          {Array.from({ length: total }, (_, idx) => {
            const on = selectedFruits.has(idx);
            return (
              <button
                key={idx}
                type="button"
                disabled={solved}
                data-testid={`pomegranate-${idx}`}
                aria-pressed={on}
                aria-label={`רימון ${idx + 1}`}
                onClick={() => {
                  setSelectedFruits((prev) => {
                    const next = new Set(prev);
                    if (next.has(idx)) next.delete(idx);
                    else next.add(idx);
                    return next;
                  });
                }}
                style={{
                  height: 74,
                  borderRadius: 16,
                  border: `2.5px solid ${on ? "var(--teal)" : "var(--border-warm)"}`,
                  background: on ? "var(--success-bg)" : "var(--paper)",
                  fontSize: "2rem",
                  cursor: solved ? "default" : "pointer",
                }}
              >
                🍎
              </button>
            );
          })}
        </div>

        <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
          <strong>
            נבחרו {selectedFruits.size} מתוך {total} (יעד:{" "}
            <span className="physical-ltr">
              {curFrac.n}/{curFrac.d}
            </span>
            )
          </strong>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            data-testid="check-basket"
            disabled={solved || selectedFruits.size === 0}
            onClick={() => {
              // Integer cross-product scoring: selected * d === total * n (spec.md)
              submitAnswer(
                selectedFruits.size * curFrac.d === total * curFrac.n,
                {
                  completionSpeech: curFrac.label,
                },
              );
            }}
          >
            בדיקה
          </button>
        </div>
      </div>
    );
  }

  // SCALES (מאזני שברים)
  const leftN = curFrac.n;
  const leftD = curFrac.d;
  const rightN = curFrac.rightN ?? 1;
  const rightD = curFrac.rightD ?? 2;
  const crossDiff = leftN * rightD - rightN * leftD;
  const expected: "LEFT" | "EQUAL" | "RIGHT" =
    crossDiff > 0 ? "LEFT" : crossDiff < 0 ? "RIGHT" : "EQUAL";

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 18,
        width: "100%",
        maxWidth: 800,
        marginInline: "auto",
      }}
    >
      <div
        className="physical-ltr"
        style={{
          display: "grid",
          gridTemplateColumns: "1fr auto 1fr",
          alignItems: "center",
          gap: 18,
          width: "100%",
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 20,
        }}
      >
        <button
          type="button"
          className="choice-tile spoken-control"
          onClick={() => reader.speakText(`${leftN}/${leftD}`)}
          style={{
            flexDirection: "column",
            minHeight: 110,
            fontSize: "1.8rem",
            fontWeight: 900,
          }}
        >
          <span>{leftN}</span>
          <span style={{ width: 42, height: 3, background: "var(--ink)" }} />
          <span>{leftD}</span>
        </button>

        <span style={{ fontSize: "2.4rem" }} aria-hidden="true">
          ⚖️
        </span>

        <button
          type="button"
          className="choice-tile spoken-control"
          onClick={() => reader.speakText(`${rightN}/${rightD}`)}
          style={{
            flexDirection: "column",
            minHeight: 110,
            fontSize: "1.8rem",
            fontWeight: 900,
          }}
        >
          <span>{rightN}</span>
          <span style={{ width: 42, height: 3, background: "var(--ink)" }} />
          <span>{rightD}</span>
        </button>
      </div>

      <div className="choice-grid">
        {(
          [
            ["LEFT", `הכף השמאלית (${leftN}/${leftD}) כבדה יותר`],
            ["EQUAL", "הכפות שוות (מאוזן)"],
            ["RIGHT", `הכף הימנית (${rightN}/${rightD}) כבדה יותר`],
          ] as const
        ).map(([code, label], idx) => (
          <ChoiceButton
            key={code}
            label={label}
            badge={idx + 1}
            disabled={solved}
            correct={solved && code === expected}
            wrong={!solved && wrongChoice === idx}
            testId={`scale-choice-${code}`}
            onSelect={() => {
              if (code !== expected) {
                setWrongChoice(idx);
                submitAnswer(false);
              } else {
                setWrongChoice(null);
                submitAnswer(true, {
                  explanation: `${leftN}/${leftD} ${
                    expected === "LEFT" ? ">" : expected === "RIGHT" ? "<" : "="
                  } ${rightN}/${rightD}`,
                });
              }
            }}
          />
        ))}
      </div>
    </div>
  );
}
