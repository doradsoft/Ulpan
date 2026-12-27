"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import {
  type SacredCurriculumJson,
  loadGeneratedJson,
  loadGeneratedText,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";

interface SacredSlotItem {
  id: string;
  label: string;
  yearLabel?: string;
  portraits?: string[];
}

interface SacredPlacementRound {
  title: string;
  question: string;
  source: string;
  slotHints: string[];
  expected: SacredSlotItem[]; // ordered 0..N-1
  tray: SacredSlotItem[];
  bannerColors?: string[];
}

// Lead banner colors per Bamidbar Rabbah 2:7 (Judah sky-blue, Reuben red, Ephraim black, Dan sapphire)
const BANNER_COLORS = ["#38BDF8", "#DC2626", "#1F2937", "#1D4ED8"];

export default function SacredTimelinesEngine({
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
  const [rounds, setRounds] = useState<SacredPlacementRound[]>([]);
  const [placed, setPlaced] = useState<Record<number, SacredSlotItem>>({});
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [wrongSlot, setWrongSlot] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    if (card.id === "CAMPS" || card.id === "TRIBES") {
      loadGeneratedJson<SacredCurriculumJson>("sacred.json")
        .then((sacred) => {
          if (!active) return;
          if (card.id === "CAMPS") {
            const items = sacred.camps.map((c, i) => ({
              id: `camp-${i}`,
              label: c,
            }));
            const desert: SacredPlacementRound = {
              title: sacred.formations.DESERT.title,
              question: sacred.formations.DESERT.question,
              source: sacred.formations.DESERT.source,
              slotHints: [
                "מהחוץ פנימה · דגלי השבטים סביב",
                "הלויים סביב המשכן",
                "מן החצר פנימה",
              ],
              expected: items,
              tray: shuffleArray(items),
            };
            const city: SacredPlacementRound = {
              title: sacred.formations.CITY.title,
              question: sacred.formations.CITY.question,
              source: sacred.formations.CITY.source,
              slotHints: [
                "משערי ירושלים עד הר הבית",
                "מכניסת הר הבית עד שער העזרה",
                "משער העזרה פנימה · רמב״ם בית הבחירה ז׳, י״א",
              ],
              expected: items,
              tray: shuffleArray(items),
            };
            setRounds(
              level >= 2 ? shuffleArray([desert, city]) : [desert, city],
            );
          } else {
            // TRIBES: Encampment (REST) + both travel interpretations (BOX כתיבה, COLUMN כקורה)
            const dirHints = [
              "מזרח (קדמה)",
              "דרום (תימנה)",
              "מערב (ימה)",
              "צפון (צפונה)",
            ];
            const colHints = [
              "ראשון במסע",
              "שני במסע",
              "שלישי במסע",
              "רביעי במסע",
            ];
            const formations = shuffleArray(["REST", "BOX", "COLUMN"] as const);
            const built: SacredPlacementRound[] = formations.map((fKey) => {
              const f = sacred.formations[fKey];
              const reps = sacred.banners.map((group, gIdx) => {
                const pick = group[Math.floor(Math.random() * group.length)];
                return { id: `${fKey}-${gIdx}`, label: pick };
              });
              return {
                title: f.title,
                question: f.question,
                source: f.source,
                slotHints: fKey === "COLUMN" ? colHints : dirHints,
                expected: reps,
                tray: shuffleArray(reps),
                bannerColors: BANNER_COLORS,
              };
            });
            setRounds(built);
          }
        })
        .catch(() => {});
    } else {
      // FIRST_ZION & CHIEF_RABBIS
      Promise.all([
        loadGeneratedText(`${card.id.toLowerCase()}.tsv`),
        loadGeneratedText("rabbi_portraits.tsv"),
        loadGeneratedJson<SacredCurriculumJson>("sacred.json"),
      ])
        .then(([rosterTsv, portraitsTsv, sacred]) => {
          if (!active) return;
          const portraitMap = new Map<string, string>();
          for (const line of portraitsTsv.split(/\r?\n/)) {
            const [name, stem] = line.split("\t");
            if (name && stem) portraitMap.set(name.trim(), stem.trim());
          }
          const rows = rosterTsv
            .split(/\r?\n/)
            .filter((l) => l.trim().length > 0)
            .map((l) => l.split("\t"))
            .map((cols) => {
              const names: string[] = [];
              for (let i = 2; i < cols.length; i += 2) {
                names.push(cols[i].replace(/\|/g, ""));
              }
              return {
                year: Number.parseInt(cols[0], 10),
                date: cols[1],
                names,
              };
            });

          const dealt = DealHistory.dealFresh(
            `TIMELINE:${card.id}:${level}`,
            (rs) => rs[0].expected.map((e) => e.label).join(","),
            () => {
              const sample = shuffleArray(rows).slice(0, 9);
              const f =
                card.id === "FIRST_ZION"
                  ? sacred.formations.INDIVIDUAL
                  : sacred.formations.JOINT;
              return [0, 3, 6].map((offset) => {
                const triple = sample
                  .slice(offset, offset + 3)
                  .sort((a, b) => a.year - b.year);
                const expected: SacredSlotItem[] = triple.map((t) => ({
                  id: `${t.year}-${t.names.join("-")}`,
                  label: t.names.join(" · "),
                  yearLabel: t.date,
                  portraits: t.names
                    .map((n) => portraitMap.get(n))
                    .filter((p): p is string => Boolean(p)),
                }));
                return {
                  title: f.title,
                  question: f.question,
                  source: f.source,
                  slotHints: triple.map((t, idx) =>
                    level <= 2 ? t.date : `תקופה ${idx + 1} (מהמוקדם למאוחר)`,
                  ),
                  expected,
                  tray: shuffleArray(expected),
                };
              });
            },
          );
          setRounds(dealt);
        })
        .catch(() => {});
    }
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setPlaced({});
    setSelectedId(null);
    setWrongSlot(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: current.question,
      source: `${current.title} · ${current.source}`,
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  if (!current) return null;

  const placedIds = new Set(Object.values(placed).map((p) => p.id));
  const remaining = current.tray.filter((t) => !placedIds.has(t.id));
  const activePiece =
    remaining.find((t) => t.id === selectedId) ?? remaining[0] ?? null;

  const placeAt = (slotIdx: number, pieceOverride?: SacredSlotItem | null) => {
    const piece = pieceOverride ?? activePiece;
    if (solved || !piece || placed[slotIdx]) return;
    if (current.expected[slotIdx].id !== piece.id) {
      setWrongSlot(slotIdx);
      submitAnswer(false);
      setTimeout(() => setWrongSlot(null), 650);
      return;
    }

    const nextPlaced = { ...placed, [slotIdx]: piece };
    setPlaced(nextPlaced);
    const nextRem = current.tray.find(
      (t) =>
        t.id !== piece.id &&
        !Object.values(nextPlaced).some((p) => p.id === t.id),
    );
    setSelectedId(nextRem?.id ?? null);

    if (Object.keys(nextPlaced).length === current.expected.length) {
      submitAnswer(true, {
        explanation: `${current.title} · ${current.source}`,
        completionSpeech: piece.label.replace(/ · /g, " "),
      });
    } else {
      reader.speakText(piece.label.replace(/ · /g, " "));
    }
  };

  return (
    <div className="dual-pane-board">
      {/* Ordered Destination Slots (schematic diagram / chronological spine) */}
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
        <div
          style={{ fontWeight: 800, color: "var(--teal)", textAlign: "center" }}
        >
          {current.title}
        </div>

        {current.expected.map((exp, idx) => {
          const filled = placed[idx];
          const bannerHex = current.bannerColors?.[idx];
          const showHint = hintActive && !filled;

          return (
            <button
              key={exp.id}
              type="button"
              data-testid={`sacred-slot-${idx}`}
              onDragOver={(e) => e.preventDefault()}
              onDrop={(e) => {
                e.preventDefault();
                const pid = e.dataTransfer.getData("text/plain");
                const found = remaining.find((r) => r.id === pid);
                placeAt(idx, found ?? activePiece);
              }}
              onClick={() => {
                if (filled) {
                  reader.speakText(filled.label.replace(/ · /g, " "));
                } else {
                  placeAt(idx);
                }
              }}
              className={[
                "choice-tile spoken-control",
                filled ? "choice-tile--correct" : "",
                wrongSlot === idx ? "choice-tile--wrong" : "",
                showHint ? "choice-tile--selected" : "",
              ]
                .filter(Boolean)
                .join(" ")}
              style={{
                justifyContent: "space-between",
                minHeight: 68,
                paddingInline: 14,
              }}
            >
              <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                <span
                  className="key-badge"
                  style={
                    bannerHex
                      ? { background: bannerHex, color: "#FFFFFF" }
                      : undefined
                  }
                >
                  {idx + 1}
                </span>
                <span style={{ fontSize: "0.9rem", color: "var(--teal)" }}>
                  {current.slotHints[idx]}
                </span>
              </div>

              <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                {filled ? (
                  <>
                    {filled.portraits?.map((stem) => (
                      <ArtImage
                        key={stem}
                        stem={stem}
                        className="rabbi-thumb"
                      />
                    ))}
                    <strong>✓ {filled.label}</strong>
                  </>
                ) : showHint ? (
                  <strong style={{ color: "#9A5B00" }}>{exp.label}</strong>
                ) : (
                  <span style={{ opacity: 0.6 }}>בחרו מיקום</span>
                )}
              </div>
            </button>
          );
        })}
        <style>
          {
            ".rabbi-thumb { width: 38px; height: 38px; border-radius: 50%; object-fit: cover; }"
          }
        </style>
      </div>

      {/* Shuffled Tray */}
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 10,
          width: "100%",
        }}
      >
        {remaining.map((item) => {
          const isSel = activePiece?.id === item.id;
          return (
            <button
              key={item.id}
              type="button"
              draggable={!solved}
              onDragStart={(e) => {
                setSelectedId(item.id);
                e.dataTransfer.setData("text/plain", item.id);
              }}
              data-testid={`sacred-piece-${item.id}`}
              className={`choice-tile spoken-control ${isSel ? "choice-tile--selected" : ""}`}
              style={{ minHeight: 68, justifyContent: "center", gap: 10 }}
              onClick={() => {
                setSelectedId(item.id);
                reader.speakText(item.label.replace(/ · /g, " "));
              }}
            >
              {item.portraits?.map((stem) => (
                <ArtImage key={stem} stem={stem} className="rabbi-thumb" />
              ))}
              <div>
                {level === 1 && item.yearLabel && (
                  <div style={{ fontSize: "0.82rem", color: "var(--teal)" }}>
                    {item.yearLabel}
                  </div>
                )}
                <strong>{item.label}</strong>
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}
