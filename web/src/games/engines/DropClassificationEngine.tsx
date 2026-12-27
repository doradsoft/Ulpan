"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import {
  type HebrewDay,
  preferMatching,
  shuffleArray,
} from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import {
  type ClassificationBookEntry,
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";
import { MatterSample, SampleContext } from "./MatterSample";
import { drag } from "./drag";

interface DropItem {
  id: string;
  name: string;
  image?: string;
  symbol?: string;
  destination: string;
  sizePct?: number;
  citation?: string;
  spreadCount?: number;
}

interface DropBoard {
  question: string;
  source: string;
  targets: Array<{ label: string; symbol?: string; vesselPct?: number }>;
  items: DropItem[];
}

function dealDropBoards(
  gameId: string,
  level: Level,
  today: HebrewDay,
  visual: VisualCurriculumJson,
  classBook: Record<string, ClassificationBookEntry> | null,
): DropBoard[] {
  if (gameId === "PLATES") {
    const count = [2, 3, 4, 4][level];
    const starts = shuffleArray([44, 47, 50, 53, 56]);
    const bread = visual.settings.find((s) => s.id === "BREAD")!;
    const others = preferMatching(
      visual.settings.filter((s) => s.id !== "BREAD"),
      today,
      (s, d) => d.matches(s.dates, s.portions),
    ).slice(0, 4);

    return shuffleArray([bread, ...others]).map((setting, idx) => {
      const minPct = starts[idx % starts.length];
      const pieces: DropItem[] = Array.from({ length: count }, (_, rank) => {
        const pct = Math.round(
          minPct + (rank * (100 - minPct)) / Math.max(1, count - 1),
        );
        return {
          id: `${setting.id}-${rank}`,
          name: `${setting.food} (${rank + 1})`,
          image: setting.image ?? undefined,
          destination: `${setting.vessel} ${rank + 1}`,
          sizePct: pct,
        };
      });
      const targets = shuffleArray(
        pieces.map((p) => ({ label: p.destination, vesselPct: p.sizePct })),
      );
      return {
        question: `התאימו כל ${setting.food} ל${setting.vessel} לפי הגודל`,
        source:
          setting.id === "BREAD"
            ? "וְאֶקְחָה פַת לֶחֶם · בראשית י״ח, ה׳"
            : "השוו את גודל המאכל למקום הפנוי בתוך הכלי",
        targets,
        items: shuffleArray(pieces),
      };
    });
  }

  if (gameId === "ARK") {
    const cleanPool = preferMatching(
      visual.animals.filter((a) => a.clean),
      today,
      (a, d) => d.matches(a.dates, a.portions),
    );
    const uncleanPool = preferMatching(
      visual.animals.filter((a) => !a.clean),
      today,
      (a, d) => d.matches(a.dates, a.portions),
    );
    let cIdx = 0;
    let uIdx = 0;
    return Array.from({ length: 5 }, () => {
      const [cCount, uCount] =
        level === 1
          ? [2, 2]
          : level === 2
            ? shuffleArray([
                [3, 3],
                [4, 2],
                [2, 4],
              ])[0]
            : shuffleArray([
                [4, 4],
                [5, 3],
                [3, 5],
              ])[0];

      const picked: DropItem[] = [];
      for (let i = 0; i < cCount; i += 1) {
        const a = cleanPool[cIdx % cleanPool.length];
        cIdx += 1;
        picked.push({
          id: `c-${a.image}-${i}`,
          name: a.name,
          image: a.image,
          destination: "טהורות · שביעיות",
          spreadCount: 7,
        });
      }
      for (let i = 0; i < uCount; i += 1) {
        const a = uncleanPool[uIdx % uncleanPool.length];
        uIdx += 1;
        picked.push({
          id: `u-${a.image}-${i}`,
          name: a.name,
          image: a.image,
          destination: "טמאות · זוגות",
          spreadCount: 2,
        });
      }
      return {
        question: "מיינו את בעלי החיים שבתיבה",
        source: "שִׁבְעָה שִׁבְעָה ... שְׁנַיִם אִישׁ וְאִשְׁתּוֹ · בראשית ז׳, ב׳",
        targets: shuffleArray([
          { label: "טהורות · שביעיות", symbol: "×7" },
          { label: "טמאות · זוגות", symbol: "×2" },
        ]),
        items: shuffleArray(picked),
      };
    });
  }

  if (gameId === "ROLES") {
    const labels: Record<string, string> = {
      KOHEN: "כהן",
      LEVI: "לוי",
      YISRAEL: "ישראל",
    };
    const groups = shuffleArray(["KOHEN", "LEVI", "YISRAEL"]);
    const pools: Record<string, typeof visual.roles> = {};
    for (const g of groups) {
      pools[g] = preferMatching(
        visual.roles.filter((r) => r.group === g),
        today,
        (r, d) => d.matches(r.dates, r.portions),
      );
    }
    const cursors: Record<string, number> = { KOHEN: 0, LEVI: 0, YISRAEL: 0 };

    return Array.from({ length: 5 }, (_, boardIdx) => {
      const items: DropItem[] = [];
      for (const g of groups) {
        const count =
          level === 3 || (level === 2 && groups[boardIdx % 3] === g) ? 2 : 1;
        for (let k = 0; k < count; k += 1) {
          const r = pools[g][cursors[g] % pools[g].length];
          cursors[g] += 1;
          items.push({
            id: `${g}-${r.image}-${cursors[g]}`,
            name: r.name,
            image: r.image,
            destination: labels[g],
            citation: r.source,
          });
        }
      }
      return {
        question: "למי מתאים כל תפקיד או מצווה — לכהן, ללוי או לישראל?",
        source: "המקור ההלכתי מופיע מתחת לכל כרטיס שמיינתם",
        targets: shuffleArray(Object.values(labels).map((l) => ({ label: l }))),
        items: shuffleArray(items),
      };
    });
  }

  // Science & Taxonomy Classification (STATES, MAGNETS, HORMONES, DOMAINS, KINGDOMS, PHYLA, CLASSES)
  const entry = classBook?.[gameId];
  if (!entry) return [];
  const isBiology = ["DOMAINS", "KINGDOMS", "PHYLA", "CLASSES"].includes(
    gameId,
  );
  const validGroups = shuffleArray(
    entry.groups
      .map((g) => ({
        ...g,
        items: isBiology ? g.items.filter((it) => Boolean(it.image)) : g.items,
      }))
      .filter((g) => g.items.length >= 1),
  );

  const cursors = validGroups.map(() => 0);
  const queues = validGroups.map((g) => shuffleArray(g.items));

  return Array.from({ length: 3 }, (_, bIdx) => {
    const quotas = validGroups.map((g, gIdx) => {
      if (level === 3) {
        if (validGroups.length === 3 && g.items.length >= 3)
          return [3, 2, 1][gIdx] ?? 2;
        return 2;
      }
      if (level === 2) return gIdx === bIdx % validGroups.length ? 2 : 1;
      return 1;
    });

    const items: DropItem[] = [];
    validGroups.forEach((grp, gIdx) => {
      const need = Math.min(quotas[gIdx], grp.items.length);
      for (let k = 0; k < need; k += 1) {
        const it = queues[gIdx][cursors[gIdx] % queues[gIdx].length];
        cursors[gIdx] += 1;
        items.push({
          id: `${grp.name}-${it.name}-${k}`,
          name: it.name,
          image: it.image,
          symbol: !it.image ? it.symbol : undefined,
          destination: grp.name,
        });
      }
    });

    return {
      question: entry.question,
      source: entry.source,
      targets: shuffleArray(
        validGroups.map((g) => ({ label: g.name, symbol: g.symbol })),
      ),
      items: shuffleArray(items),
    };
  });
}

export default function DropClassificationEngine({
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
  const [boards, setBoards] = useState<DropBoard[]>([]);
  const [placedIds, setPlacedIds] = useState<Set<string>>(new Set());
  const [selectedId, setSelectedId] = useState<string | null>(null);
  const [wrongTarget, setWrongTarget] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    const isVisual = ["PLATES", "ARK", "ROLES"].includes(card.id);
    const bookFile = ["STATES", "MAGNETS"].includes(card.id)
      ? "materials.json"
      : "life.json";

    Promise.all([
      loadGeneratedJson<VisualCurriculumJson>("visual.json"),
      isVisual
        ? Promise.resolve(null)
        : loadGeneratedJson<Record<string, ClassificationBookEntry>>(bookFile),
    ])
      .then(([vis, book]) => {
        if (!active) return;
        const dealt = DealHistory.dealFreshRounds(
          `DROP:${card.id}:${level}`,
          (b) =>
            b.items
              .map((x) => x.name)
              .sort()
              .join(","),
          () => dealDropBoards(card.id, level, today, vis, book),
        );
        setBoards(dealt);
      })
      .catch(() => {});

    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level, today]);

  const current = boards[stage];

  useEffect(() => {
    setPlacedIds(new Set());
    setSelectedId(null);
    setWrongTarget(null);
    if (!current) return;
    configureStage({
      total: boards.length,
      question: current.question,
      source: current.source,
      hasHint: true,
    });
  }, [boards.length, configureStage, current]);

  if (!current) return null;

  const remaining = current.items.filter((it) => !placedIds.has(it.id));
  const activeItem =
    current.items.find((it) => it.id === selectedId && !placedIds.has(it.id)) ??
    remaining[0] ??
    null;

  const dropOn = (targetLabel: string, itemOverride?: DropItem | null) => {
    const item = itemOverride ?? activeItem;
    if (solved || !item || placedIds.has(item.id)) return;
    if (item.destination !== targetLabel) {
      setWrongTarget(targetLabel);
      submitAnswer(false);
      setTimeout(() => setWrongTarget(null), 650);
      return;
    }

    const nextPlaced = new Set(placedIds);
    nextPlaced.add(item.id);
    setPlacedIds(nextPlaced);
    const nextRem = current.items.find((it) => !nextPlaced.has(it.id));
    setSelectedId(nextRem?.id ?? null);

    if (nextPlaced.size === current.items.length) {
      submitAnswer(true, {
        explanation: item.citation ?? current.source,
        completionSpeech: targetLabel,
      });
    } else {
      reader.speakText(targetLabel);
    }
  };

  const chemistry = card.id === "STATES" || card.id === "MAGNETS";
  return (
    <div
      className={chemistry ? "material-board" : undefined}
      data-drop-board={chemistry || undefined}
      style={{
        display: "flex",
        flexDirection: "column",
        gap: chemistry ? 10 : 16,
        width: "100%",
        maxWidth: 960,
        marginInline: "auto",
      }}
    >
      {chemistry && <SampleContext />}
      {/* Unplaced Pieces Tray */}
      {remaining.length > 0 && (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: chemistry
              ? "repeat(auto-fit, minmax(min(46%, 158px), 1fr))"
              : "repeat(auto-fit, minmax(min(100%, 148px), 1fr))",
            gap: 10,
          }}
        >
          {remaining.map((item) => {
            const isSel = activeItem?.id === item.id;
            return (
              <button
                key={item.id}
                type="button"
                draggable={!chemistry && !solved}
                onDragStart={(e) => {
                  setSelectedId(item.id);
                  e.dataTransfer.setData("text/plain", item.id);
                }}
                data-testid={`drop-item-${item.id}`}
                className={`choice-tile spoken-control ${isSel ? "choice-tile--selected" : ""}`}
                {...(chemistry
                  ? drag((destination) => dropOn(destination, item))
                  : {
                      style: {
                        flexDirection: "column" as const,
                        padding: 10,
                        minHeight: 112,
                      },
                    })}
                onClick={() => {
                  setSelectedId(item.id);
                  reader.speakText(item.name.replace(/\s*\(\d+\)$/, ""));
                }}
              >
                {item.image && (
                  <img
                    src={`/generated/art/${item.image}.webp`}
                    alt=""
                    style={{
                      width: item.sizePct
                        ? `${Math.round(item.sizePct * 0.72)}px`
                        : 60,
                      height: item.sizePct
                        ? `${Math.round(item.sizePct * 0.72)}px`
                        : 60,
                      objectFit: "contain",
                    }}
                  />
                )}
                {chemistry && item.symbol ? (
                  <MatterSample name={item.name} symbol={item.symbol} />
                ) : (
                  <>
                    {item.symbol && (
                      <span
                        className="physical-ltr"
                        style={{
                          fontSize: "1.3rem",
                          fontWeight: 900,
                          color: "var(--teal)",
                        }}
                      >
                        {item.symbol}
                      </span>
                    )}
                    <strong style={{ fontSize: "0.96rem" }}>{item.name}</strong>
                  </>
                )}
              </button>
            );
          })}
        </div>
      )}

      {/* Target Bins */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: `repeat(${Math.min(4, current.targets.length)}, minmax(0, 1fr))`,
          gap: chemistry ? "clamp(4px, 1.6cqi, 12px)" : 12,
        }}
      >
        {current.targets.map((target, idx) => {
          const sortedHere = current.items.filter(
            (it) => placedIds.has(it.id) && it.destination === target.label,
          );
          const isHint = hintActive && activeItem?.destination === target.label;

          return (
            <div
              key={target.label}
              data-testid={`drop-target-${idx}`}
              data-destination={chemistry ? target.label : undefined}
              onDragOver={(e) => e.preventDefault()}
              onDrop={(e) => {
                e.preventDefault();
                const draggedId = e.dataTransfer.getData("text/plain");
                const found = current.items.find((x) => x.id === draggedId);
                dropOn(target.label, found ?? activeItem);
              }}
              onClick={() => {
                if (activeItem) dropOn(target.label, activeItem);
                else reader.speakText(target.label);
              }}
              className={[
                "spoken-control",
                isHint ? "choice-tile--selected" : "",
                wrongTarget === target.label ? "choice-tile--wrong" : "",
              ]
                .filter(Boolean)
                .join(" ")}
              style={{
                background: "#FFFFFF",
                border: `2.5px solid ${
                  wrongTarget === target.label
                    ? "var(--error-edge)"
                    : isHint
                      ? "#E69A10"
                      : "var(--teal)"
                }`,
                borderRadius: 20,
                padding: chemistry ? "clamp(3px, 1cqi, 10px)" : 12,
                minHeight: chemistry ? "clamp(96px, 20dvh, 146px)" : 146,
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                gap: 8,
              }}
            >
              <div
                className={chemistry ? "material-target-label" : undefined}
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 6,
                  textAlign: "center",
                }}
              >
                {target.symbol && (
                  <span
                    className="physical-ltr"
                    style={{
                      background: "var(--teal-soft)",
                      borderRadius: 8,
                      padding: "2px 6px",
                      fontSize: "0.82rem",
                      fontWeight: 800,
                    }}
                  >
                    {target.symbol}
                  </span>
                )}
                <strong
                  style={{
                    fontSize: "clamp(0.95rem, 2.8vw, 1.15rem)",
                    color: "var(--teal)",
                  }}
                >
                  {target.label}
                </strong>
              </div>

              {target.vesselPct && (
                <div
                  aria-hidden="true"
                  style={{
                    width: `${Math.round(target.vesselPct * 0.78)}px`,
                    height: 18,
                    borderRadius: "0 0 18px 18px",
                    border: "3px solid var(--ink)",
                    borderTop: "none",
                    background: "var(--paper-warm)",
                  }}
                />
              )}

              <div
                style={{
                  display: "flex",
                  flexWrap: "wrap",
                  justifyContent: "center",
                  gap: 6,
                  width: "100%",
                }}
              >
                {sortedHere.map((it) => (
                  <div
                    key={it.id}
                    className={chemistry ? "sorted-material" : undefined}
                    style={{
                      background: "var(--success-bg)",
                      border: "1px solid var(--teal)",
                      borderRadius: 12,
                      padding: chemistry ? 3 : "4px 8px",
                      fontSize: "0.85rem",
                      fontWeight: 700,
                      textAlign: "center",
                    }}
                  >
                    {chemistry && it.symbol ? (
                      <button
                        type="button"
                        className="spoken-control sample-replay"
                        onClick={(event) => {
                          event.stopPropagation();
                          if (reader.soundOn) reader.speakText(it.name);
                        }}
                      >
                        <MatterSample name={it.name} symbol={it.symbol} />
                      </button>
                    ) : (
                      <div>
                        ✓ {it.name}
                        {it.spreadCount ? ` (×${it.spreadCount})` : ""}
                      </div>
                    )}
                    {it.citation && (
                      <div
                        style={{
                          fontSize: "0.75rem",
                          color: "var(--teal)",
                          marginTop: 2,
                        }}
                      >
                        {it.citation}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
