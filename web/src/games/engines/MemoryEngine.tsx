"use client";

import { DealHistory } from "@/core/dealHistory";
import {
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useRef, useState } from "react";

import { PaintingCrop, PaintingDialog } from "./Painting";
import { type MemoryTile, dealMemoryBoards } from "./paintings";

export default function MemoryEngine({
  level,
  today,
  stage,
  dealNonce,
  solved,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [boards, setBoards] = useState<MemoryTile[][]>([]);
  const [flipped, setFlipped] = useState<string[]>([]);
  const [matchedPairs, setMatchedPairs] = useState<Set<string>>(new Set());
  const [lockedMiss, setLockedMiss] = useState(false);
  const [enlargedTile, setEnlargedTile] = useState<MemoryTile | null>(null);

  // Ephemeral in-memory local multiplayer (1–4 players, NEVER saved to localStorage per spec.md!)
  const [playerCount, setPlayerCount] = useState(1);
  const [seatNames, setSeatNames] = useState<string[]>(["", "", "", ""]);
  const [scores, setScores] = useState<number[]>([0, 0, 0, 0]);
  const [turn, setTurn] = useState(0);
  const [editingSeat, setEditingSeat] = useState<number | null>(null);
  const [draftName, setDraftName] = useState("");
  const revisionRef = useRef(0);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<VisualCurriculumJson>("visual.json")
      .then((vis) => {
        if (!active) return;
        const dealt = DealHistory.dealFresh(
          `MEMORY:${level}`,
          (bs) =>
            bs[0]
              .map((t) => t.crop.name)
              .sort()
              .join(","),
          () => dealMemoryBoards(vis, level, today),
        );
        setBoards(dealt);
        setScores([0, 0, 0, 0]);
        setTurn(0);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level, today]);

  const current = boards[stage];

  useEffect(() => {
    revisionRef.current += 1;
    setFlipped([]);
    setMatchedPairs(new Set());
    setLockedMiss(false);
    setEnlargedTile(null);

    // Leader opens the next board; cyclic tie scan from (stage % playerCount) per spec.md
    if (stage > 0 && playerCount > 1) {
      const activeScores = scores.slice(0, playerCount);
      const best = Math.max(...activeScores);
      const startSeat = stage % playerCount;
      for (let offset = 0; offset < playerCount; offset += 1) {
        const seat = (startSeat + offset) % playerCount;
        if (scores[seat] === best) {
          setTurn(seat);
          break;
        }
      }
    }

    if (!current) return;
    configureStage({
      total: boards.length,
      question: "מצאו את כל זוגות הפרטים מתוך ציורי התורה",
      source: "לחצו על שני קלפים הפוכים · אפשר לשחק יחיד או עד 4 שחקנים במכשיר",
      hasHint: false,
    });
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [boards.length, configureStage, current, playerCount, stage]);

  if (!current) return null;

  const displayName = (seat: number) =>
    seatNames[seat].trim() || `שחקן ${seat + 1}`;

  const changePlayerCount = (count: number) => {
    revisionRef.current += 1;
    setPlayerCount(count);
    setScores([0, 0, 0, 0]);
    setTurn(0);
    setFlipped([]);
    setMatchedPairs(new Set());
    setLockedMiss(false);
  };

  const flipCard = (tile: MemoryTile) => {
    if (matchedPairs.has(tile.pairId)) {
      reader.speakText(tile.crop.name);
      setEnlargedTile(tile);
      return;
    }
    if (solved || lockedMiss || flipped.includes(tile.uid)) return;

    // Speak name on every new flip, including final pair, without spoiling face-down cards (spec.md)
    reader.speakText(tile.crop.name);

    const nextFlipped = [...flipped, tile.uid];
    setFlipped(nextFlipped);
    if (nextFlipped.length < 2) return;

    const firstTile = current.find((t) => t.uid === nextFlipped[0])!;
    const rev = revisionRef.current + 1;
    revisionRef.current = rev;

    if (firstTile.pairId === tile.pairId) {
      const nextMatched = new Set(matchedPairs);
      nextMatched.add(tile.pairId);
      setMatchedPairs(nextMatched);
      setFlipped([]);

      const nextScores = [...scores];
      nextScores[turn] += 1;
      setScores(nextScores);

      if (nextMatched.size * 2 === current.length) {
        let winNote: string | undefined;
        if (playerCount > 1 && stage + 1 >= boards.length) {
          const active = nextScores.slice(0, playerCount);
          const best = Math.max(...active);
          const winners = active
            .map((sc, idx) => (sc === best ? displayName(idx) : null))
            .filter(Boolean);
          winNote = `מובילים: ${winners.join(" ו־")} (${best} זוגות)`;
        }
        submitAnswer(true, {
          explanation: winNote,
          completionSpeech: tile.crop.name,
        });
      }
    } else {
      // Miss locks board for 1.25s before concealment & advancing turn (spec.md)
      setLockedMiss(true);
      window.setTimeout(() => {
        if (revisionRef.current !== rev) return;
        setFlipped([]);
        setLockedMiss(false);
        if (playerCount > 1) {
          setTurn((t) => (t + 1) % playerCount);
        }
      }, 1250);
    }
  };

  const cols = current.length <= 4 ? 2 : current.length <= 12 ? 4 : 5;

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        maxWidth: 940,
        marginInline: "auto",
      }}
    >
      {/* Local Multiplayer Roster & Scoreboard */}
      <div
        style={{
          background: "#FFFFFF",
          border: "1.5px solid var(--border-warm)",
          borderRadius: 18,
          padding: "8px 12px",
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 8,
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
          <span style={{ fontWeight: 700, fontSize: "0.9rem" }}>שחקנים:</span>
          {[1, 2, 3, 4].map((cnt) => (
            <button
              key={cnt}
              type="button"
              data-testid={`memory-players-${cnt}`}
              className={`chip-btn ${playerCount === cnt ? "chip-btn--active" : ""}`}
              style={{ minHeight: 34, paddingInline: 10 }}
              onClick={() => changePlayerCount(cnt)}
            >
              {cnt === 1 ? "יחיד" : cnt}
            </button>
          ))}
        </div>

        {playerCount > 1 && (
          <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
            {Array.from({ length: playerCount }, (_, seat) => {
              const isTurn = turn === seat && !solved;
              return (
                <button
                  key={seat}
                  type="button"
                  data-testid={`memory-seat-${seat}`}
                  onClick={() => {
                    setEditingSeat(seat);
                    setDraftName(seatNames[seat]);
                  }}
                  className={`chip-btn ${isTurn ? "chip-btn--active" : ""}`}
                  style={{ minHeight: 36 }}
                >
                  <span>{displayName(seat)}</span>
                  <strong>({scores[seat]})</strong>
                </button>
              );
            })}
          </div>
        )}
      </div>

      {/* Card Grid */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: `repeat(${cols}, minmax(0, 1fr))`,
          gridAutoRows: "1fr",
          gap: "clamp(4px, 1.5vw, 10px)",
        }}
      >
        {current.map((tile, idx) => {
          const isOpen =
            flipped.includes(tile.uid) || matchedPairs.has(tile.pairId);
          return (
            <button
              key={tile.uid}
              type="button"
              data-testid={`memory-card-${idx}`}
              aria-label={isOpen ? tile.crop.name : `קלף הפוך ${idx + 1}`}
              onClick={() => flipCard(tile)}
              className="spoken-control"
              style={{
                minHeight: current.length > 12 ? 96 : 118,
                borderRadius: 18,
                border: `2.5px solid ${
                  matchedPairs.has(tile.pairId) ? "var(--teal)" : "var(--ink)"
                }`,
                background: isOpen ? "#FFFFFF" : "var(--teal)",
                color: isOpen ? "var(--ink)" : "#FFFFFF",
                padding: "6px 3px",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "center",
                gap: 6,
              }}
            >
              {isOpen ? (
                <>
                  <PaintingCrop
                    scene={tile.scene}
                    crop={tile.crop}
                    height={current.length > 12 ? 54 : 68}
                  />
                  <strong
                    style={{
                      fontSize: "0.86rem",
                      overflowWrap: "anywhere",
                      lineHeight: 1.12,
                    }}
                  >
                    {tile.crop.name}
                  </strong>
                </>
              ) : (
                <span
                  style={{
                    fontSize: "clamp(0.9rem, 4.4vw, 1.6rem)",
                    fontWeight: 900,
                  }}
                >
                  אולפן
                </span>
              )}
            </button>
          );
        })}
      </div>

      {/* Seat Name Editor Modal (up to 12 chars, single line, clearing restores שחקן N) */}
      {editingSeat !== null && (
        <div
          className="modal-backdrop"
          role="dialog"
          aria-modal="true"
          aria-label="עריכת שם שחקן"
          onClick={(e) => {
            if (e.target === e.currentTarget) setEditingSeat(null);
          }}
        >
          <div className="modal-card" style={{ maxWidth: 380 }}>
            <div className="modal-header">
              <h2 style={{ margin: 0, fontSize: "1.2rem" }}>
                שם לשחקן {editingSeat + 1}
              </h2>
            </div>
            <div
              className="modal-body"
              style={{ display: "flex", flexDirection: "column", gap: 12 }}
            >
              <input
                type="text"
                dir="rtl"
                maxLength={12}
                value={draftName}
                placeholder={`שחקן ${editingSeat + 1}`}
                onChange={(e) =>
                  setDraftName(
                    e.target.value.replace(/[\r\n]/g, "").slice(0, 12),
                  )
                }
                style={{
                  padding: "10px 12px",
                  borderRadius: 12,
                  border: "2px solid var(--teal)",
                  fontSize: "1.1rem",
                }}
              />
              <div
                style={{ display: "flex", justifyContent: "flex-end", gap: 8 }}
              >
                <button
                  type="button"
                  className="chip-btn"
                  onClick={() => setEditingSeat(null)}
                >
                  ביטול
                </button>
                <button
                  type="button"
                  className="chip-btn chip-btn--active"
                  onClick={() => {
                    const idx = editingSeat;
                    setSeatNames((prev) => {
                      const next = [...prev];
                      next[idx] = draftName.trim().slice(0, 12);
                      return next;
                    });
                    setEditingSeat(null);
                  }}
                >
                  שמירה
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      {enlargedTile && (
        <PaintingDialog
          scene={enlargedTile.scene}
          showImage
          close={() => setEnlargedTile(null)}
        />
      )}
    </div>
  );
}
