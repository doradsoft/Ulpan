"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import {
  type HebrewDay,
  preferMatching,
  shuffleArray,
} from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type MatterCurriculumJson,
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";

interface PaintRound {
  colors: Array<{ name: string; ipa: string; hex: string }>;
  hole: number;
  options: Array<{ name: string; ipa: string; hex: string }>;
}

interface SizeRound {
  animals: Array<{ name: string; image: string; cm: number }>;
  askTallest: boolean;
  proportional: boolean;
  answerIdx: number;
}

interface ThermalRound {
  name: string;
  ipa: string;
  symbol: string;
  melt: number;
  boil: number;
  low: number;
  high: number;
  startMelt: number;
  startBoil: number;
}

export default function PaintSizeTempEngine({
  card,
  level,
  today,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [paintRounds, setPaintRounds] = useState<PaintRound[]>([]);
  const [sizeRounds, setSizeRounds] = useState<SizeRound[]>([]);
  const [thermalRounds, setThermalRounds] = useState<ThermalRound[]>([]);
  const [wrongIdx, setWrongIdx] = useState<number | null>(null);

  // Thermal state
  const [lowerVal, setLowerVal] = useState(0);
  const [upperVal, setUpperVal] = useState(100);
  const [lowerLocked, setLowerLocked] = useState(false);
  const [upperLocked, setUpperLocked] = useState(false);

  useEffect(() => {
    let active = true;
    if (card.id === "MIX_COLORS") {
      loadGeneratedJson<MatterCurriculumJson>("matter.json")
        .then((matter) => {
          if (!active) return;
          const byName = new Map(
            matter.paints.map((p) => [p.name.replace(/\|/g, ""), p]),
          );
          const width = level === 1 ? 2 : 4;
          const count = width + 2;
          const chosen = shuffleArray(matter.recipes).slice(0, count);
          const hideInputs =
            level === 2
              ? new Set(
                  shuffleArray(
                    Array.from({ length: count }, (_, i) => i),
                  ).slice(0, 3),
                )
              : new Set<number>();

          const rounds: PaintRound[] = chosen.map((rec, idx) => {
            const p0 = byName.get(rec[0])!;
            const p1 = byName.get(rec[1])!;
            const p2 = byName.get(rec[2])!;
            const colors = [...shuffleArray([p0, p1]), p2];
            const hole = hideInputs.has(idx)
              ? Math.random() < 0.5
                ? 0
                : 1
              : 2;
            const target = colors[hole];
            const distractors = shuffleArray(
              matter.paints.filter((p) => !colors.some((c) => c.hex === p.hex)),
            ).slice(0, width - 1);
            return {
              colors,
              hole,
              options: shuffleArray([target, ...distractors]),
            };
          });
          setPaintRounds(rounds);
        })
        .catch(() => {});
    } else if (card.id === "SIZE_COMPARE") {
      loadGeneratedJson<VisualCurriculumJson>("visual.json")
        .then((vis) => {
          if (!active) return;
          const pool = preferMatching(
            vis.animals.filter(
              (a): a is typeof a & { cm: number } => a.cm !== null,
            ),
            today,
            (a, d) => d.matches(a.dates, a.portions),
          );
          const count = level === 3 ? 3 : 2;
          const minRatio = level === 0 ? 2.0 : 1.55;
          const rounds: SizeRound[] = [];

          for (let r = 0; r < 5; r += 1) {
            const askTallest = level === 0 ? true : r % 2 === 0;
            let group = shuffleArray(pool).slice(0, count);
            for (let tries = 0; tries < 50; tries += 1) {
              const cand = shuffleArray(pool).slice(0, count);
              const sorted = [...cand].sort((a, b) => a.cm - b.cm);
              let valid = true;
              for (let k = 1; k < sorted.length; k += 1) {
                if (sorted[k].cm / sorted[k - 1].cm < minRatio) valid = false;
              }
              if (
                level <= 1 &&
                sorted[sorted.length - 1].cm / sorted[0].cm > 5.3
              )
                valid = false;
              if (valid) {
                group = cand;
                break;
              }
            }
            const targetCm = askTallest
              ? Math.max(...group.map((a) => a.cm))
              : Math.min(...group.map((a) => a.cm));
            rounds.push({
              animals: group,
              askTallest,
              proportional: level <= 1,
              answerIdx: group.findIndex((a) => a.cm === targetCm),
            });
          }
          setSizeRounds(rounds);
        })
        .catch(() => {});
    } else {
      // TEMPERATURE
      loadGeneratedJson<MatterCurriculumJson>("matter.json")
        .then((matter) => {
          if (!active) return;
          const water =
            matter.materials.find((m) => m.symbol === "H₂O") ??
            matter.materials[0];
          const others = shuffleArray(
            matter.materials.filter((m) => m.symbol !== water.symbol),
          );
          const samples =
            level === 2
              ? shuffleArray([water, ...others.slice(0, 2)])
              : shuffleArray(matter.materials).slice(0, 5);

          const rounds: ThermalRound[] = samples.map((s) => {
            const spread = Math.max(20, s.boil - s.melt);
            const low = s.melt - Math.round(spread * 0.35);
            const high = s.boil + Math.round(spread * 0.35);
            const span = high - low;
            return {
              ...s,
              low,
              high,
              startMelt: low + Math.round(span * 0.2),
              startBoil: high - Math.round(span * 0.2),
            };
          });
          setThermalRounds(
            DealHistory.dealFresh(
              `TEMP:${level}`,
              (rs) => rs.map((r) => r.symbol).join(","),
              () => rounds,
            ),
          );
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level, today]);

  const curPaint = paintRounds[stage];
  const curSize = sizeRounds[stage];
  const curTemp = thermalRounds[stage];

  useEffect(() => {
    setWrongIdx(null);
    if (card.id === "MIX_COLORS" && curPaint) {
      configureStage({
        total: paintRounds.length,
        question:
          curPaint.hole === 2
            ? "איזה צבע נקבל בערבוב?"
            : "איזה צבע חסר בתערובת?",
        source: "מערבבים צבעי ציור · הגוון בפועל תלוי בסוג הפיגמנטים ובכמויות",
        hasHint: true,
      });
    } else if (card.id === "SIZE_COMPARE" && curSize) {
      const q =
        curSize.animals.length === 3
          ? curSize.askTallest
            ? "איזו חיה הכי גבוהה?"
            : "איזו חיה הכי נמוכה?"
          : curSize.askTallest
            ? "איזו חיה גבוהה יותר?"
            : "איזו חיה נמוכה יותר?";
      configureStage({
        total: sizeRounds.length,
        question: q,
        source: "השוואת גובה כתף אופייני של פרט בוגר בסנטימטרים",
        hasHint: false,
      });
    } else if (card.id === "TEMPERATURE" && curTemp) {
      setLowerVal(curTemp.startMelt);
      setUpperVal(curTemp.startBoil);
      setLowerLocked(false);
      setUpperLocked(false);
      configureStage({
        total: thermalRounds.length,
        question: `כוונו את נקודות ההתכה והרתיחה של ${curTemp.name.replace(/\|/g, "")}`,
        narration: [new Reading(curTemp.name, curTemp.ipa)],
        source: "ערכים מקורבים במעלות צלזיוס (°C) בלחץ של אטמוספרה אחת",
        hasHint: true,
      });
    }
  }, [
    card.id,
    configureStage,
    curPaint,
    curSize,
    curTemp,
    paintRounds.length,
    sizeRounds.length,
    thermalRounds.length,
  ]);

  const tryLockThermal = useCallback(
    (nextLow: number, nextHigh: number) => {
      if (!curTemp || solved) return;
      const snapTol = Math.max(
        1,
        Math.round((curTemp.high - curTemp.low) * 0.02),
      );
      let lLocked = lowerLocked;
      let uLocked = upperLocked;

      if (!lLocked && Math.abs(nextLow - curTemp.melt) <= snapTol) {
        setLowerVal(curTemp.melt);
        lLocked = true;
        setLowerLocked(true);
      }
      if (!uLocked && Math.abs(nextHigh - curTemp.boil) <= snapTol) {
        setUpperVal(curTemp.boil);
        uLocked = true;
        setUpperLocked(true);
      }
      if (lLocked && uLocked) {
        submitAnswer(true, {
          explanation: `${curTemp.name.replace(/\|/g, "")} (${curTemp.symbol}): התכה ${curTemp.melt}°C, רתיחה ${curTemp.boil}°C`,
        });
      }
    },
    [curTemp, lowerLocked, solved, submitAnswer, upperLocked],
  );

  if (card.id === "MIX_COLORS") {
    if (!curPaint) return null;
    const target = curPaint.colors[curPaint.hole];
    return (
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 16,
          width: "100%",
          maxWidth: 820,
          marginInline: "auto",
        }}
      >
        <div
          className="physical-ltr"
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 22,
            padding: 18,
            display: "flex",
            alignItems: "center",
            justifyContent: "center",
            gap: 14,
          }}
        >
          {curPaint.colors.map((c, idx) => (
            <div
              key={idx}
              style={{ display: "flex", alignItems: "center", gap: 14 }}
            >
              {idx > 0 && (
                <span style={{ fontSize: "2rem", fontWeight: 900 }}>
                  {idx === 1 ? "+" : "="}
                </span>
              )}
              {idx === curPaint.hole && !solved && !hintActive ? (
                <div
                  style={{
                    width: 78,
                    height: 78,
                    borderRadius: 20,
                    background: "#FFEDC1",
                    border: "2.5px dashed var(--teal)",
                    display: "flex",
                    alignItems: "center",
                    justifyContent: "center",
                    fontSize: "2rem",
                    fontWeight: 900,
                  }}
                >
                  ?
                </div>
              ) : (
                <button
                  type="button"
                  className="spoken-control"
                  onClick={() =>
                    reader.speakReading(new Reading(c.name, c.ipa))
                  }
                  style={{
                    background: "var(--paper)",
                    border: "1.5px solid var(--border-warm)",
                    borderRadius: 18,
                    padding: 10,
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    gap: 4,
                  }}
                >
                  <span
                    style={{
                      width: 48,
                      height: 48,
                      borderRadius: "50%",
                      background: `#${c.hex}`,
                      border: "2px solid var(--ink)",
                    }}
                  />
                  <strong dir="rtl">{c.name.replace(/\|/g, "")}</strong>
                </button>
              )}
            </div>
          ))}
        </div>

        <div className="choice-grid">
          {curPaint.options.map((opt, idx) => {
            const clean = opt.name.replace(/\|/g, "");
            const isTarget = opt.hex === target.hex;
            return (
              <ChoiceButton
                key={opt.hex}
                label={clean}
                badge={idx + 1}
                disabled={solved}
                selected={hintActive && isTarget}
                correct={solved && isTarget}
                wrong={!solved && wrongIdx === idx}
                testId={`mix-choice-${idx}`}
                onSelect={() => {
                  if (!isTarget) {
                    setWrongIdx(idx);
                    submitAnswer(false);
                  } else {
                    setWrongIdx(null);
                    submitAnswer(true, {
                      completionSpeech: new Reading(opt.name, opt.ipa),
                    });
                  }
                }}
                onPreview={() =>
                  reader.speakReading(new Reading(opt.name, opt.ipa))
                }
              >
                <span
                  style={{
                    width: 34,
                    height: 34,
                    borderRadius: "50%",
                    background: `#${opt.hex}`,
                    border: "2px solid var(--ink)",
                    flex: "none",
                  }}
                />
                <strong>{clean}</strong>
              </ChoiceButton>
            );
          })}
        </div>
      </div>
    );
  }

  if (card.id === "SIZE_COMPARE") {
    if (!curSize) return null;
    const maxCm = Math.max(...curSize.animals.map((a) => a.cm));
    return (
      <div
        style={{
          display: "grid",
          gridTemplateColumns: `repeat(${curSize.animals.length}, minmax(0, 1fr))`,
          gap: 14,
          width: "100%",
          maxWidth: 880,
          marginInline: "auto",
        }}
      >
        {curSize.animals.map((animal, idx) => {
          const scale = curSize.proportional
            ? Math.max(0.34, animal.cm / maxCm)
            : 0.85;
          const isAnswer = idx === curSize.answerIdx;
          return (
            <ChoiceButton
              key={animal.image}
              label={animal.name}
              badge={idx + 1}
              disabled={solved}
              correct={solved && isAnswer}
              wrong={!solved && wrongIdx === idx}
              testId={`size-choice-${idx}`}
              onSelect={() => {
                if (!isAnswer) {
                  setWrongIdx(idx);
                  submitAnswer(false);
                } else {
                  setWrongIdx(null);
                  submitAnswer(true, {
                    explanation: curSize.animals
                      .map((a) => `${a.name}: ${a.cm} ס״מ`)
                      .join(" · "),
                    completionSpeech: animal.name,
                  });
                }
              }}
              onPreview={() => reader.speakText(animal.name)}
            >
              <div
                style={{
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  justifyContent: "flex-end",
                  minHeight: 170,
                  gap: 8,
                }}
              >
                <div
                  style={{
                    width: `${Math.round(scale * 136)}px`,
                    height: `${Math.round(scale * 136)}px`,
                    display: "flex",
                    alignItems: "flex-end",
                    justifyContent: "center",
                  }}
                >
                  <ArtImage stem={animal.image} className="size-animal-img" />
                  <style>
                    {
                      ".size-animal-img { width: 100%; height: 100%; object-fit: contain; }"
                    }
                  </style>
                </div>
                <strong>{animal.name}</strong>
                {solved && (
                  <span style={{ color: "var(--teal)", fontSize: "0.9rem" }}>
                    {animal.cm} ס״מ
                  </span>
                )}
              </div>
            </ChoiceButton>
          );
        })}
      </div>
    );
  }

  // TEMPERATURE (התכה ורתיחה)
  if (!curTemp) return null;
  const cleanName = curTemp.name.replace(/\|/g, "");

  return (
    <div className="dual-pane-board">
      {/* Visual 3-Phase Fluid Column */}
      <div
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
        <div style={{ fontSize: "1.3rem", fontWeight: 800 }}>
          {cleanName}{" "}
          <span className="physical-ltr" style={{ color: "var(--teal)" }}>
            ({curTemp.symbol})
          </span>
        </div>

        <div
          style={{
            width: 150,
            borderRadius: 20,
            overflow: "hidden",
            border: "2.5px solid var(--ink)",
            display: "flex",
            flexDirection: "column",
            textAlign: "center",
            fontWeight: 800,
          }}
        >
          <div style={{ background: "#E0F2FE", padding: "18px 8px" }}>גז</div>
          <div
            style={{
              background: upperLocked ? "var(--success-bg)" : "#FFE5AC",
              padding: "6px 8px",
              borderBlock: "2px solid var(--ink)",
            }}
            className="physical-ltr"
          >
            רתיחה: {hintActive ? `${curTemp.boil} °C` : `${upperVal} °C`}{" "}
            {upperLocked ? "✓" : ""}
          </div>
          <div style={{ background: "#BAE6FD", padding: "22px 8px" }}>נוזל</div>
          <div
            style={{
              background: lowerLocked ? "var(--success-bg)" : "#FFE5AC",
              padding: "6px 8px",
              borderBlock: "2px solid var(--ink)",
            }}
            className="physical-ltr"
          >
            התכה: {hintActive ? `${curTemp.melt} °C` : `${lowerVal} °C`}{" "}
            {lowerLocked ? "✓" : ""}
          </div>
          <div style={{ background: "#CBD5E1", padding: "18px 8px" }}>מוצק</div>
        </div>
      </div>

      {/* Independent Boiling & Melting Controls with ±1 °C step buttons */}
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 16,
          width: "100%",
        }}
      >
        {/* Upper divider: Boiling point */}
        <div
          style={{
            background: "#FFFFFF",
            border: `2px solid ${upperLocked ? "var(--teal)" : "var(--border-warm)"}`,
            borderRadius: 18,
            padding: 14,
          }}
        >
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              fontWeight: 800,
              marginBottom: 8,
            }}
          >
            <span>גבול עליון · נקודת רתיחה</span>
            <span className="physical-ltr">
              {upperVal} °C {upperLocked ? "✓" : ""}
            </span>
          </div>
          <div
            className="physical-ltr"
            style={{ display: "flex", alignItems: "center", gap: 8 }}
          >
            <button
              type="button"
              className="icon-pill-btn"
              disabled={upperLocked || solved}
              aria-label="הורדת נקודת רתיחה במעלה אחת"
              onClick={() => {
                const next = Math.max(lowerVal + 2, upperVal - 1);
                setUpperVal(next);
                tryLockThermal(lowerVal, next);
              }}
            >
              −1°
            </button>
            <input
              type="range"
              aria-label="נקודת רתיחה"
              data-testid="boiling-slider"
              min={curTemp.low}
              max={curTemp.high}
              disabled={upperLocked || solved}
              value={upperVal}
              onChange={(e) => {
                const raw = Number(e.target.value);
                setUpperVal(Math.max(lowerVal + 2, raw));
              }}
              onPointerUp={() => tryLockThermal(lowerVal, upperVal)}
              onKeyUp={() => tryLockThermal(lowerVal, upperVal)}
              style={{ flex: 1 }}
            />
            <button
              type="button"
              className="icon-pill-btn"
              disabled={upperLocked || solved}
              aria-label="העלאת נקודת רתיחה במעלה אחת"
              onClick={() => {
                const next = Math.min(curTemp.high, upperVal + 1);
                setUpperVal(next);
                tryLockThermal(lowerVal, next);
              }}
            >
              +1°
            </button>
          </div>
        </div>

        {/* Lower divider: Melting point */}
        <div
          style={{
            background: "#FFFFFF",
            border: `2px solid ${lowerLocked ? "var(--teal)" : "var(--border-warm)"}`,
            borderRadius: 18,
            padding: 14,
          }}
        >
          <div
            style={{
              display: "flex",
              justifyContent: "space-between",
              fontWeight: 800,
              marginBottom: 8,
            }}
          >
            <span>גבול תחתון · נקודת התכה</span>
            <span className="physical-ltr">
              {lowerVal} °C {lowerLocked ? "✓" : ""}
            </span>
          </div>
          <div
            className="physical-ltr"
            style={{ display: "flex", alignItems: "center", gap: 8 }}
          >
            <button
              type="button"
              className="icon-pill-btn"
              disabled={lowerLocked || solved}
              aria-label="הורדת נקודת התכה במעלה אחת"
              onClick={() => {
                const next = Math.max(curTemp.low, lowerVal - 1);
                setLowerVal(next);
                tryLockThermal(next, upperVal);
              }}
            >
              −1°
            </button>
            <input
              type="range"
              aria-label="נקודת התכה"
              data-testid="melting-slider"
              min={curTemp.low}
              max={curTemp.high}
              disabled={lowerLocked || solved}
              value={lowerVal}
              onChange={(e) => {
                const raw = Number(e.target.value);
                setLowerVal(Math.min(upperVal - 2, raw));
              }}
              onPointerUp={() => tryLockThermal(lowerVal, upperVal)}
              onKeyUp={() => tryLockThermal(lowerVal, upperVal)}
              style={{ flex: 1 }}
            />
            <button
              type="button"
              className="icon-pill-btn"
              disabled={lowerLocked || solved}
              aria-label="העלאת נקודת התכה במעלה אחת"
              onClick={() => {
                const next = Math.min(upperVal - 2, lowerVal + 1);
                setLowerVal(next);
                tryLockThermal(next, upperVal);
              }}
            >
              +1°
            </button>
          </div>
        </div>
      </div>
    </div>
  );
}
