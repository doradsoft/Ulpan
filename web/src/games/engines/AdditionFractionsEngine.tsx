"use client";

import { DealHistory } from "@/core/dealHistory";
import { type HebrewDay, shuffleArray } from "@/core/hebrewCalendar";
import { Reading, spokenNumber } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type HebrewCurriculumJson,
  type MathCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton, CountableNumberView } from "./ChoiceButton";
import { drag } from "./drag";
import { type FractionTarget, dealScales, fractionId } from "./scales";
import { useSettledAnswer } from "./useSettledAnswer";

interface AdditionRound {
  a: number;
  b: number;
  symbol: string;
  itemName: string;
  source: string;
  choices: number[];
  palette: number;
}

const sumQuestion = new Reading("מה ה|סכום?", "mˈa ha|sχˈum");
const countQuestion = new Reading("כ|מה יש ב|י|חד?", "kˈa|ma jˈeʃ be|jˈa|χad");

export function dealAddition(
  level: Level,
  numericMode: boolean,
  today: HebrewDay,
  heb: HebrewCurriculumJson,
): AdditionRound[] {
  const keys = [
    ...heb.occasions.filter((o) => today.occasions.has(o)),
    ...today.parashot,
  ];
  const queues = (keys.length ? keys : ["FALLBACK"]).map((key) => {
    const topic =
      heb.topics[
        key === "HIGH_HOLIDAYS" && today.month === 0 && today.day > 2
          ? "TESHUVA"
          : key
      ] ?? heb.topics.FALLBACK;
    return shuffleArray(topic.items).map((item) => ({
      ...item,
      source: topic.source,
    }));
  });
  const objects = new Map<string, (typeof queues)[number][number]>();
  while (objects.size < 5 && queues.some((q) => q.length)) {
    for (const queue of queues) {
      let next = queue.pop();
      while (next && objects.has(next.symbol)) next = queue.pop();
      if (next) objects.set(next.symbol, next);
    }
  }
  const picks = [...objects.values()];
  const [minSum, maxSum, minOperand, maxOperand] = [
    [2, 5, 1, 4],
    [4, 10, 1, 7],
    numericMode ? [20, 99, 10, 89] : [11, 18, 1, 10],
    numericMode ? [200, 999, 100, 899] : [19, 30, 4, 15],
  ][level];
  const pairs =
    level === 0
      ? shuffleArray([
          [1, 1],
          [1, 2],
          [1, 3],
          [2, 2],
          [1, 4],
          [2, 3],
        ])
          .slice(0, 5)
          .map(([a, b]) => (Math.random() < 0.5 ? [a, b] : [b, a]))
      : shuffleArray(
          Array.from({ length: maxSum - minSum + 1 }, (_, i) => minSum + i),
        )
          .slice(0, 5)
          .map((sum) => {
            const low = Math.max(minOperand, sum - maxOperand);
            const high = Math.min(maxOperand, sum - minOperand);
            const a = low + Math.floor(Math.random() * (high - low + 1));
            return [a, sum - a];
          });
  const palettes = shuffleArray([0, 1, 2, 3]);
  const steps = maxSum <= 30 ? [1, 2, 3] : [1, 2, 9, 10, 11, 20, 30, 100];
  return pairs.map(([a, b], i) => {
    const sum = a + b;
    const distractors = steps
      .flatMap((d) => [sum - d, sum + d])
      .filter((value) => value >= 1 && value <= maxSum);
    const wrong = shuffleArray(distractors).slice(0, Math.min(3, level + 1));
    const obj = picks[i % picks.length];
    return {
      a,
      b,
      symbol: obj.symbol,
      itemName: obj.item,
      source: obj.source,
      palette: palettes[i % 4],
      choices: shuffleArray([...wrong, sum]),
    };
  });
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
  restartGame,
}: GameEngineProps) {
  const [numericMode, setNumericMode] = useState(false);
  const [addRounds, setAddRounds] = useState<AdditionRound[]>([]);
  const [fracRounds, setFracRounds] = useState<FractionTarget[]>([]);

  // Interactive states for SLICES, BASKET, ADDITION
  const [filledSlots, setFilledSlots] = useState<number[]>([]);
  const [selectedFruits, setSelectedFruits] = useState<Set<number>>(new Set());
  const [showCounts, setShowCounts] = useState([false, false]);
  const [wrongChoice, setWrongChoice] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    if (card.id === "ADDITION") {
      loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
        .then((heb) => {
          if (!active) return;
          setAddRounds(
            DealHistory.dealFresh<AdditionRound[]>(
              `ADDITION:${level}:${numericMode}`,
              (rounds) => `${rounds[0].a}+${rounds[0].b}/${rounds[0].symbol}`,
              () => dealAddition(level, numericMode, today, heb),
            ),
          );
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
            setFracRounds(
              DealHistory.dealFreshRounds(`SLICES:${level}`, fractionId, () =>
                shuffleArray(pool).slice(0, 5),
              ),
            );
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
            setFracRounds(
              DealHistory.dealFreshRounds(`BASKET:${level}`, fractionId, () =>
                shuffleArray(candidates).slice(0, 5),
              ),
            );
          } else {
            setFracRounds(
              DealHistory.dealFreshRounds(`SCALES:${level}`, fractionId, () =>
                dealScales(math, level),
              ),
            );
          }
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level, numericMode, today]);

  const curAdd = addRounds[stage];
  const curFrac = fracRounds[stage];
  const count = card.id === "SLICES" ? filledSlots.length : selectedFruits.size;
  const matched =
    !!curFrac &&
    (card.id === "SLICES"
      ? count === curFrac.n
      : card.id === "BASKET" &&
        count * curFrac.d === (curFrac.totalFruits ?? 6) * curFrac.n);
  const checkPart = () =>
    submitAnswer(matched, { completionSpeech: curFrac.label });
  useSettledAnswer(curFrac, count, !solved && matched, checkPart);

  useEffect(() => {
    setFilledSlots([]);
    setSelectedFruits(new Set());
    setShowCounts([false, false]);
    setWrongChoice(null);

    if (card.id === "ADDITION" && curAdd) {
      configureStage({
        total: addRounds.length,
        question: (numericMode ? sumQuestion : countQuestion).text,
        questionReading: numericMode ? sumQuestion : countQuestion,
        source: numericMode
          ? "לחצו על מספר כדי לשמוע אותו"
          : `${curAdd.itemName} · ${curAdd.source} · לחצו על קבוצה כדי לגלות כמה יש בה`,
        hasHint: false,
      });
    } else if (card.id === "SLICES" && curFrac) {
      configureStage({
        total: fracRounds.length,
        question: `הניחו פרוסות בעוגה לפי השבר ${curFrac.n}/${curFrac.d}`,
        source:
          "בראשית י״ח, ו׳ · לחצו על הערימה או על גזרה בעוגה והמתינו או לחצו על בדיקה",
      });
    } else if (card.id === "BASKET" && curFrac) {
      configureStage({
        total: fracRounds.length,
        question: `בחרו ${curFrac.n}/${curFrac.d} מתוך ${curFrac.totalFruits} הרימונים למשלוח מנות`,
        source: "דברים ח׳, ח׳ · לחצו על הרימונים והמתינו או לחצו על בדיקה",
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
      submitAnswer(true, { completionSpeech: spokenNumber(val) });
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
      <div className="addition-board">
        <div className="addition-mode">
          {["פריטים", "מספרים"].map((name, i) => (
            <button
              key={name}
              type="button"
              aria-pressed={numericMode === (i === 1)}
              onClick={() => {
                if (numericMode === (i === 1)) return;
                setNumericMode(i === 1);
                restartGame();
              }}
            >
              {name}
            </button>
          ))}
        </div>
        <div
          className="addition-equation"
          dir="ltr"
          data-palette={curAdd.palette}
          data-numbers={numericMode}
        >
          {[curAdd.a, curAdd.b].map((operand, idx) => {
            const visible = numericMode || showCounts[idx] || solved;
            const columns = Math.ceil(
              Math.sqrt(Math.max(curAdd.a, curAdd.b) * 0.75),
            );
            return (
              <div key={idx}>
                <button
                  className="spoken-control"
                  type="button"
                  data-testid={`addend-${idx}`}
                  aria-label={
                    visible ? String(operand) : `${curAdd.itemName}, ${operand}`
                  }
                  onClick={() => {
                    if (!numericMode && !solved)
                      setShowCounts((prev) =>
                        prev.map((v, i) => (i === idx ? !v : v)),
                      );
                    if (numericMode || solved || !visible)
                      reader.speakReading(spokenNumber(operand));
                  }}
                >
                  {visible ? (
                    operand
                  ) : (
                    <span
                      className="addition-objects"
                      style={
                        {
                          "--columns": columns,
                          "--rows": Math.ceil(
                            Math.max(curAdd.a, curAdd.b) / columns,
                          ),
                        } as React.CSSProperties
                      }
                    >
                      {Array.from({ length: operand }, (_, k) => (
                        <span key={k}>{curAdd.symbol}</span>
                      ))}
                    </span>
                  )}
                </button>
                <span>{idx === 0 ? "+" : "="}</span>
              </div>
            );
          })}
          <strong data-testid="addition-result" data-solved={solved}>
            {solved ? curAdd.a + curAdd.b : "?"}
          </strong>
        </div>
        <div className="addition-choices">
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
              onPreview={() => reader.speakReading(spokenNumber(val))}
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
    const addSlice = (slot: number) => {
      if (solved || filledSlots.includes(slot)) return;
      setFilledSlots((prev) => [...prev, slot]);
    };
    return (
      <div className="dual-pane-board" data-drop-board>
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
                  data-destination={solved || filled ? undefined : String(idx)}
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
            {...drag((slot) => addSlice(Number(slot)), "span")}
            onClick={() => {
              const nextEmpty = Array.from(
                { length: curFrac.d },
                (_, i) => i,
              ).find((i) => !filledSlots.includes(i));
              if (nextEmpty !== undefined) addSlice(nextEmpty);
            }}
          >
            <span aria-hidden="true">🍰</span> הוספת פרוסה מהערימה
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
              onClick={checkPart}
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
            onClick={checkPart}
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
