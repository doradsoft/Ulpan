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
import { useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import { TemperatureBoard } from "./TemperatureBoard";
import { type ThermalRound, thermalRound } from "./thermal";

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
          const chosen = DealHistory.dealFreshRounds(
            `MIX_COLORS:${level}`,
            (recipe) => recipe.join("|"),
            () => shuffleArray(matter.recipes).slice(0, count),
          );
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
          const others = matter.materials.filter(
            (m) => m.symbol !== water.symbol,
          );
          const samples = DealHistory.dealFreshRounds(
            `TEMP:${level}`,
            (s) => s.symbol,
            () =>
              level === 2
                ? shuffleArray([water, ...shuffleArray(others).slice(0, 2)])
                : shuffleArray(matter.materials).slice(0, 5),
          );
          setThermalRounds(samples.map((sample) => thermalRound(sample)));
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

  if (!curTemp) return null;
  return (
    <TemperatureBoard
      key={`${dealNonce}:${level}:${stage}:${curTemp.symbol}`}
      round={curTemp}
      hintActive={hintActive}
      reader={reader}
      solved={solved}
      submitAnswer={submitAnswer}
    />
  );
}
