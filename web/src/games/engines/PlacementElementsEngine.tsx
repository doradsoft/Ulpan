"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type MatterCurriculumJson,
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";

const COMPASS_DIRS = [
  "צפון",
  "צפון־מזרח",
  "מזרח",
  "דרום־מזרח",
  "דרום",
  "דרום־מערב",
  "מערב",
  "צפון־מערב",
];

interface SpatialSlot {
  id: string;
  label: string;
  clue?: string;
  symbol?: string;
  atomicNumber?: number;
  ipa?: string;
  xPct: number; // physical LTR %
  yPct: number;
  given: boolean;
}

interface SpatialBoard {
  kind: "ELEMENTS" | "REFUGE" | "COMPASS";
  question: string;
  source: string;
  slots: SpatialSlot[];
  tray: SpatialSlot[];
  gridCols?: number;
  groupStart?: number;
  periodStart?: number;
  northRotationSteps?: number;
}

function dealCompass(level: Level): SpatialBoard[] {
  const configs: Array<{
    rot: number;
    activeIndices: number[];
    givenIndices: number[];
  }> =
    level === 1
      ? [
          { rot: 0, activeIndices: [0, 4], givenIndices: [] },
          { rot: 0, activeIndices: [2, 6], givenIndices: [0] },
          { rot: 0, activeIndices: [0, 2, 4], givenIndices: [] },
          { rot: 0, activeIndices: [0, 2, 4, 6], givenIndices: [] },
        ]
      : level === 2
        ? [
            { rot: 0, activeIndices: [0, 2, 4, 6], givenIndices: [] },
            { rot: 0, activeIndices: [1, 3, 5, 7], givenIndices: [0, 2, 4, 6] },
            { rot: 0, activeIndices: [1, 2, 3, 5, 6, 7], givenIndices: [0, 4] },
            {
              rot: [0, 2, 4, 6][Math.floor(Math.random() * 4)],
              activeIndices: [0, 1, 2, 3, 4, 5, 6, 7],
              givenIndices: [],
            },
          ]
        : shuffleArray([1, 2, 3, 4, 5, 6, 7])
            .slice(0, 4)
            .map((rot) => ({
              rot,
              activeIndices: [0, 1, 2, 3, 4, 5, 6, 7],
              givenIndices: [],
            }));

  return configs.map(({ rot, activeIndices, givenIndices }) => {
    const allIndices = Array.from(new Set([...activeIndices, ...givenIndices]));
    const slots: SpatialSlot[] = allIndices.map((dirIdx) => {
      // Physical clockwise 45° increments from North + rotation (East is always +90° clockwise from North!)
      const angleDeg = (dirIdx + rot) * 45 - 90;
      const rad = (angleDeg * Math.PI) / 180;
      return {
        id: `dir-${dirIdx}`,
        label: COMPASS_DIRS[dirIdx],
        xPct: 50 + 38 * Math.cos(rad),
        yPct: 50 + 38 * Math.sin(rad),
        given: givenIndices.includes(dirIdx),
      };
    });
    return {
      kind: "COMPASS",
      question: "מקמו את רוחות השמים סביב המצפן (החץ האדום מצביע לצפון)",
      source: "צָפֹנָה וָנֶגְבָּה וָקֵדְמָה וָיָמָּה · בראשית י״ג, י״ד",
      slots,
      tray: shuffleArray(slots.filter((s) => !s.given)),
      northRotationSteps: rot,
    };
  });
}

export default function PlacementElementsEngine({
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
  const [boards, setBoards] = useState<SpatialBoard[]>([]);
  const [placed, setPlaced] = useState<Set<string>>(new Set());
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [wrongId, setWrongId] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    if (card.id === "COMPASS") {
      setBoards(dealCompass(level));
    } else if (card.id === "REFUGE") {
      loadGeneratedJson<VisualCurriculumJson>("visual.json")
        .then((vis) => {
          if (!active) return;
          const allCities: SpatialSlot[] = vis.cities.map((c) => ({
            id: c.name,
            label: c.name,
            clue: level <= 2 ? c.region : undefined,
            xPct: (c.x / 1000) * 100,
            yPct: (c.y / 1200) * 100,
            given: false,
          }));

          const rounds: SpatialBoard[] =
            level === 1
              ? [
                  allCities.filter((_, i) => vis.cities[i].west),
                  allCities.filter((_, i) => !vis.cities[i].west),
                ].map((subset, idx) => ({
                  kind: "REFUGE" as const,
                  question:
                    idx === 0
                      ? "מקמו את ערי המקלט שממערב לירדן"
                      : "מקמו את ערי המקלט שממזרח לירדן",
                  source: "יהושע כ׳, ז׳–ח׳ · מכות ט׳ ע״ב",
                  slots: allCities.map((c) => ({
                    ...c,
                    given: !subset.some((s) => s.id === c.id),
                  })),
                  tray: shuffleArray(subset),
                }))
              : [
                  {
                    kind: "REFUGE",
                    question: "מקמו את שש ערי המקלט משני עברי הירדן",
                    source: "יהושע כ׳, ז׳–ח׳ · מכות ט׳ ע״ב",
                    slots: allCities,
                    tray: shuffleArray(allCities),
                  },
                ];
          setBoards(rounds);
        })
        .catch(() => {});
    } else {
      // ELEMENTS (Periodic Table blocks in physical IUPAC LTR order)
      loadGeneratedJson<MatterCurriculumJson>("matter.json")
        .then((matter) => {
          if (!active) return;
          const vacateCount = level === 2 ? 3 : 5;
          const chosenBlocks = DealHistory.dealFresh(
            `ELEMENTS:${level}`,
            (bs) => bs.map((b) => `${b.group}-${b.period}`).join(","),
            () => shuffleArray(matter.blocks).slice(0, 4),
          );

          const built: SpatialBoard[] = chosenBlocks.map((b) => {
            const indices = shuffleArray(
              Array.from({ length: b.elements.length }, (_, i) => i),
            );
            const missingSet = new Set(
              indices.slice(0, Math.min(vacateCount, b.elements.length - 1)),
            );
            const slots: SpatialSlot[] = b.elements.map((el, idx) => ({
              id: el.symbol,
              label: el.name.replace(/\|/g, ""),
              ipa: el.ipa,
              symbol: el.symbol,
              atomicNumber: el.number,
              xPct: ((idx % b.columns) / b.columns) * 100,
              yPct:
                (Math.floor(idx / b.columns) /
                  (b.elements.length / b.columns)) *
                100,
              given: !missingSet.has(idx),
            }));
            return {
              kind: "ELEMENTS",
              question: "מקמו את היסודות החסרים במקומם בטבלה המחזורית",
              source: `IUPAC · טורים ${b.group}–${b.group + b.columns - 1}`,
              slots,
              tray: shuffleArray(slots.filter((s) => !s.given)),
              gridCols: b.columns,
              groupStart: b.group,
              periodStart: b.period,
            };
          });
          setBoards(built);
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level]);

  const current = boards[stage];

  useEffect(() => {
    setPlaced(new Set());
    setSelectedId(null);
    setWrongId(null);
    if (!current) return;
    configureStage({
      total: boards.length,
      question: current.question,
      source: current.source,
      hasHint: true,
    });
  }, [boards.length, configureStage, current]);

  if (!current) return null;

  const remaining = current.tray.filter((t) => !placed.has(t.id));
  const activePiece =
    remaining.find((t) => t.id === selectedId) ?? remaining[0] ?? null;

  const speakPiece = (p: SpatialSlot) => {
    if (p.ipa) reader.speakReading(new Reading(p.label, p.ipa));
    else reader.speakText(p.label);
  };

  const placeOn = (slot: SpatialSlot) => {
    if (solved || slot.given || placed.has(slot.id)) {
      speakPiece(slot);
      return;
    }
    if (!activePiece) return;
    if (activePiece.id !== slot.id) {
      setWrongId(slot.id);
      submitAnswer(false);
      setTimeout(() => setWrongId(null), 650);
      return;
    }

    const next = new Set(placed);
    next.add(slot.id);
    setPlaced(next);
    const nextRem = current.tray.find((t) => !next.has(t.id));
    setSelectedId(nextRem?.id ?? null);

    if (next.size === current.tray.length) {
      submitAnswer(true, {
        completionSpeech: slot.ipa
          ? new Reading(slot.label, slot.ipa)
          : slot.label,
      });
    } else {
      speakPiece(slot);
    }
  };

  return (
    <div className="dual-pane-board">
      {/* Physical Spatial Diagram */}
      <div
        className="physical-ltr"
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 16,
          display: "flex",
          justifyContent: "center",
          alignItems: "center",
        }}
      >
        {current.kind === "ELEMENTS" ? (
          <div style={{ width: "100%", maxWidth: 460 }}>
            <div
              style={{
                display: "grid",
                gridTemplateColumns: `44px repeat(${current.gridCols ?? 3}, 1fr)`,
                gap: 6,
                alignItems: "center",
              }}
            >
              <div />
              {Array.from({ length: current.gridCols ?? 3 }, (_, col) => (
                <div
                  key={col}
                  style={{
                    textAlign: "center",
                    fontWeight: 800,
                    color: "var(--teal)",
                    fontSize: "0.85rem",
                  }}
                >
                  {(current.groupStart ?? 1) + col}
                </div>
              ))}

              {Array.from(
                { length: current.slots.length / (current.gridCols ?? 3) },
                (_, rIdx) => (
                  <div key={`row-${rIdx}`} style={{ display: "contents" }}>
                    <div
                      style={{
                        textAlign: "center",
                        fontWeight: 800,
                        color: "var(--teal)",
                      }}
                    >
                      {(current.periodStart ?? 1) + rIdx}
                    </div>
                    {current.slots
                      .slice(
                        rIdx * (current.gridCols ?? 3),
                        (rIdx + 1) * (current.gridCols ?? 3),
                      )
                      .map((slot) => {
                        const isFilled = slot.given || placed.has(slot.id);
                        const isHint =
                          hintActive && activePiece?.id === slot.id;
                        return (
                          <button
                            key={slot.id}
                            type="button"
                            data-testid={`element-slot-${slot.id}`}
                            onClick={() => placeOn(slot)}
                            style={{
                              minHeight: 74,
                              borderRadius: 12,
                              border: `2px solid ${
                                wrongId === slot.id
                                  ? "var(--error-edge)"
                                  : isHint
                                    ? "#E69A10"
                                    : "var(--teal)"
                              }`,
                              background: slot.given
                                ? "#D9F1F4"
                                : placed.has(slot.id)
                                  ? "var(--success-bg)"
                                  : isHint
                                    ? "var(--amber-highlight)"
                                    : "var(--paper)",
                              padding: 4,
                              cursor: "pointer",
                              display: "flex",
                              flexDirection: "column",
                              alignItems: "center",
                              justifyContent: "center",
                            }}
                          >
                            {isFilled ? (
                              <>
                                <span
                                  style={{
                                    fontSize: "0.72rem",
                                    fontWeight: 700,
                                  }}
                                >
                                  {slot.atomicNumber}
                                </span>
                                <strong style={{ fontSize: "1.15rem" }}>
                                  {slot.symbol}
                                </strong>
                                <span
                                  dir="rtl"
                                  style={{
                                    fontSize: "0.76rem",
                                    fontWeight: 700,
                                  }}
                                >
                                  {slot.label}
                                </span>
                              </>
                            ) : (
                              <strong
                                style={{
                                  fontSize: "1.1rem",
                                  color: "var(--teal)",
                                }}
                              >
                                {level === 2 ? slot.atomicNumber : "?"}
                              </strong>
                            )}
                          </button>
                        );
                      })}
                  </div>
                ),
              )}
            </div>
          </div>
        ) : (
          /* REFUGE Map or COMPASS Rose (both physical north-up / true clockwise!) */
          <div
            style={{
              position: "relative",
              width: "100%",
              maxWidth: 380,
              aspectRatio: current.kind === "REFUGE" ? "10 / 12" : "1 / 1",
              background:
                current.kind === "REFUGE" ? "#EEF7F0" : "var(--paper)",
              borderRadius: current.kind === "COMPASS" ? "50%" : 18,
              border: "2px solid var(--teal)",
              overflow: "hidden",
            }}
          >
            {current.kind === "REFUGE" ? (
              /* Schematic Jordan River + Kinneret + Dead Sea */
              <svg
                viewBox="0 0 100 120"
                style={{ width: "100%", height: "100%" }}
              >
                <text
                  x={8}
                  y={12}
                  fontSize={5}
                  fontWeight="bold"
                  fill="#126558"
                >
                  צפון ↑
                </text>
                <ellipse cx={58} cy={27} rx={4.5} ry={6.5} fill="#60A5FA" />
                <path
                  d="M 58 10 L 58 21 M 58 33 Q 56 58 56 80"
                  stroke="#3B82F6"
                  strokeWidth={2.4}
                  fill="none"
                />
                <ellipse cx={56} cy={92} rx={5.5} ry={12} fill="#2563EB" />
              </svg>
            ) : (
              <svg
                viewBox="0 0 100 100"
                style={{ width: "100%", height: "100%" }}
              >
                <circle
                  cx={50}
                  cy={50}
                  r={24}
                  fill="none"
                  stroke="#DFCEB3"
                  strokeWidth={1.5}
                />
                <g
                  transform={`rotate(${(current.northRotationSteps ?? 0) * 45} 50 50)`}
                >
                  <polygon points="50,18 44,50 56,50" fill="#DC2626" />
                  <polygon points="50,82 44,50 56,50" fill="#94A3B8" />
                  <circle cx={50} cy={50} r={4} fill="#133F39" />
                </g>
              </svg>
            )}

            {current.slots.map((slot) => {
              const isFilled = slot.given || placed.has(slot.id);
              const isHint = hintActive && activePiece?.id === slot.id;
              return (
                <button
                  key={slot.id}
                  type="button"
                  dir="rtl"
                  data-testid={`spatial-slot-${slot.id}`}
                  onClick={() => placeOn(slot)}
                  style={{
                    position: "absolute",
                    left: `${slot.xPct}%`,
                    top: `${slot.yPct}%`,
                    transform: "translate(-50%, -50%)",
                    minWidth: 68,
                    minHeight: 36,
                    padding: "4px 8px",
                    borderRadius: 12,
                    border: `2px solid ${
                      wrongId === slot.id
                        ? "var(--error-edge)"
                        : isHint
                          ? "#E69A10"
                          : "var(--ink)"
                    }`,
                    background: isFilled
                      ? "var(--success-bg)"
                      : isHint
                        ? "var(--amber-highlight)"
                        : "#FFFFFF",
                    fontSize: "0.82rem",
                    fontWeight: 800,
                    cursor: "pointer",
                  }}
                >
                  {isFilled ? slot.label : (slot.clue ?? "?")}
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Shuffled Piece Tray */}
      <div className="choice-grid">
        {remaining.map((item) => {
          const isSel = activePiece?.id === item.id;
          return (
            <button
              key={item.id}
              type="button"
              data-testid={`spatial-piece-${item.id}`}
              className={`choice-tile spoken-control ${isSel ? "choice-tile--selected" : ""}`}
              style={{ flexDirection: "column", minHeight: 64 }}
              onClick={() => {
                setSelectedId(item.id);
                speakPiece(item);
              }}
            >
              {item.symbol && (
                <span
                  className="physical-ltr"
                  style={{ fontSize: "1.2rem", color: "var(--teal)" }}
                >
                  {item.atomicNumber ? `${item.atomicNumber} · ` : ""}
                  {item.symbol}
                </span>
              )}
              <strong>{item.label}</strong>
            </button>
          );
        })}
      </div>
    </div>
  );
}
