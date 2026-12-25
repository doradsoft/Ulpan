"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import { loadGeneratedText } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";

interface CountryCard {
  name: string;
  region: string;
  map: string;
}

interface ContinentDealRound {
  regions: string[];
  deck: CountryCard[];
}

function dealContinentRounds(
  cards: CountryCard[],
  level: Level,
): ContinentDealRound[] {
  const total = level === 1 ? 6 : level === 2 ? 8 : 10;
  const targetCount = level === 1 ? 3 : level === 2 ? 4 : 6;
  const pools = new Map<string, CountryCard[]>();
  for (const c of shuffleArray(cards)) {
    if (!pools.has(c.region)) pools.set(c.region, []);
    pools.get(c.region)!.push(c);
  }
  const order = shuffleArray(Array.from(pools.keys()));
  const roundRegions: string[][] =
    level === 1
      ? shuffleArray([
          order.slice(0, 3),
          order.slice(3, 6),
          [...order.slice(0, 2), order[3]],
        ])
      : shuffleArray(
          [0, 1, 2].map((stg) =>
            Array.from(
              { length: targetCount },
              (_, k) => order[(stg * targetCount + k) % order.length],
            ),
          ),
        );

  return roundRegions.map((regs) => {
    const deck: CountryCard[] = [];
    for (const r of regs) {
      const pool = pools.get(r)!;
      if (pool.length > 0) deck.push(pool.pop()!);
    }
    const flatExtras = shuffleArray(regs.flatMap((r) => pools.get(r) ?? []));
    for (const extra of flatExtras) {
      if (deck.length >= total) break;
      if (!deck.some((d) => d.name === extra.name)) {
        deck.push(extra);
        const p = pools.get(extra.region)!;
        const idx = p.findIndex((x) => x.name === extra.name);
        if (idx >= 0) p.splice(idx, 1);
      }
    }
    return {
      regions: shuffleArray(regs),
      deck: shuffleArray(deck),
    };
  });
}

export default function ContinentsEngine({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [rounds, setRounds] = useState<ContinentDealRound[]>([]);
  const [slots, setSlots] = useState<Array<CountryCard | null>>([
    null,
    null,
    null,
  ]);
  const [nextIdx, setNextIdx] = useState(3);
  const [placedCount, setPlacedCount] = useState(0);
  const [selectedSlot, setSelectedSlot] = useState<number | null>(null);
  const [wrongTarget, setWrongTarget] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    loadGeneratedText("continents.tsv")
      .then((tsv) => {
        if (!active) return;
        const allCards = tsv
          .split(/\r?\n/)
          .filter((l) => l.trim().length > 0)
          .map((l) => l.split("\t"))
          .filter((f) => f.length >= 5)
          .map((f) => {
            const rawMap = f[4].trim();
            return {
              name: f[0],
              region: f[2],
              map: rawMap.startsWith("world_") ? rawMap : `world_${rawMap}`,
            };
          });
        const dealt = DealHistory.dealFresh(
          `CONTINENTS:${level}`,
          (rs) =>
            rs[0].deck
              .map((d) => d.name)
              .sort()
              .join(","),
          () => dealContinentRounds(allCards, level),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    if (!current) return;
    setSlots([
      current.deck[0] ?? null,
      current.deck[1] ?? null,
      current.deck[2] ?? null,
    ]);
    setNextIdx(3);
    setPlacedCount(0);
    setSelectedSlot(0);
    setWrongTarget(null);
    configureStage({
      total: rounds.length,
      question: "גררו או בחרו כל מדינה ושייכו ליבשת שלה",
      source: `מוינו 0 מתוך ${current.deck.length}`,
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  if (!current) return null;

  const activeSlot =
    selectedSlot !== null && slots[selectedSlot]
      ? selectedSlot
      : slots.findIndex((s) => s !== null);
  const activeCountry = activeSlot >= 0 ? slots[activeSlot] : null;
  const hintRegionIdx =
    hintActive && activeCountry
      ? current.regions.indexOf(activeCountry.region)
      : -1;

  const placeInto = (regionIdx: number, fromSlot = activeSlot) => {
    if (solved || fromSlot < 0 || !slots[fromSlot]) return;
    const card = slots[fromSlot]!;
    const region = current.regions[regionIdx];
    if (card.region !== region) {
      setWrongTarget(regionIdx);
      submitAnswer(false);
      setTimeout(() => setWrongTarget(null), 700);
      return;
    }

    // Replace ONLY the successful card in its own slot (spec.md)
    const nextSlots = [...slots];
    if (nextIdx < current.deck.length) {
      nextSlots[fromSlot] = current.deck[nextIdx];
      setNextIdx((n) => n + 1);
    } else {
      nextSlots[fromSlot] = null;
    }
    setSlots(nextSlots);
    const newCount = placedCount + 1;
    setPlacedCount(newCount);

    const nextAvailable = nextSlots.findIndex((s) => s !== null);
    setSelectedSlot(nextAvailable >= 0 ? nextAvailable : null);

    if (newCount >= current.deck.length) {
      submitAnswer(true, { completionSpeech: region });
    } else {
      reader.speakText(region);
    }
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 16,
        width: "100%",
        maxWidth: 960,
        marginInline: "auto",
      }}
    >
      <div
        style={{ textAlign: "center", fontWeight: 700, color: "var(--teal)" }}
      >
        מדינות שמוינו: {placedCount} מתוך {current.deck.length}
      </div>

      {/* 3 Fixed Country Slots */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: "repeat(3, minmax(0, 1fr))",
          gap: 10,
        }}
      >
        {slots.map((country, idx) => {
          if (!country) {
            return (
              <div
                key={`empty-${idx}`}
                style={{
                  minHeight: 150,
                  borderRadius: 18,
                  border: "2px dashed var(--border-warm)",
                  opacity: 0.45,
                }}
              />
            );
          }
          const isSel = activeSlot === idx;
          return (
            <button
              key={`${country.name}-${idx}`}
              type="button"
              draggable={!solved}
              onDragStart={(e) => {
                setSelectedSlot(idx);
                e.dataTransfer.setData("text/plain", String(idx));
              }}
              data-testid={`country-slot-${idx}`}
              className={`choice-tile spoken-control ${isSel ? "choice-tile--selected" : ""}`}
              style={{ flexDirection: "column", padding: 10, minHeight: 150 }}
              onClick={() => {
                setSelectedSlot(idx);
                reader.speakText(country.name);
              }}
            >
              <div
                className="physical-ltr"
                style={{
                  width: "100%",
                  maxWidth: 160,
                  borderRadius: 10,
                  overflow: "hidden",
                }}
              >
                <ArtImage stem={country.map} className="continent-card-map" />
                <style>
                  {
                    ".continent-card-map { width: 100%; height: auto; display: block; }"
                  }
                </style>
              </div>
              <strong style={{ fontSize: "clamp(0.92rem, 2.8vw, 1.15rem)" }}>
                {country.name}
              </strong>
            </button>
          );
        })}
      </div>

      {/* Fixed Continent Targets */}
      <div className="choice-grid">
        {current.regions.map((reg, idx) => (
          <button
            key={reg}
            type="button"
            data-testid={`continent-target-${idx}`}
            onDragOver={(e) => e.preventDefault()}
            onDrop={(e) => {
              e.preventDefault();
              const slotStr = e.dataTransfer.getData("text/plain");
              const parsed = Number.parseInt(slotStr, 10);
              placeInto(idx, Number.isNaN(parsed) ? activeSlot : parsed);
            }}
            className={[
              "choice-tile spoken-control",
              hintRegionIdx === idx ? "choice-tile--selected" : "",
              wrongTarget === idx ? "choice-tile--wrong" : "",
              solved ? "choice-tile--correct" : "",
            ]
              .filter(Boolean)
              .join(" ")}
            style={{ minHeight: 68, fontSize: "1.15rem" }}
            onClick={() => {
              if (activeCountry) placeInto(idx);
              else reader.speakText(reg);
            }}
          >
            <strong>{reg}</strong>
          </button>
        ))}
      </div>
    </div>
  );
}
