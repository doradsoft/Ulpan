"use client";

import { DealHistory } from "@/core/dealHistory";
import { type HebrewDay, shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type HebrewCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useRef, useState } from "react";

interface TypingWordDeal {
  word: string;
  source: string;
  wordReading: Reading | null;
  letterReadings: Reading[];
}

export function normalizeHebrewTypingDraft(raw: string): string {
  return raw.replace(/[\u0591-\u05C7\u200E\u200F]/g, "").replace(/^\s+/, "");
}

/**
 * Pure prefix-lock reducer matching spec.md TYPING rules:
 * - Ignores proposals over 48 UTF-16 code units.
 * - Locks the longest correct prefix against deletion or replacement.
 * - Retains at most ONE wrong Unicode scalar after that prefix and blocks further additions until deleted.
 */
export function applyPrefixLockedTyping(
  target: string,
  prevLockedLen: number,
  proposedRaw: string,
  currentDraft: string,
): { draft: string; lockedLen: number; hasWrongChar: boolean } {
  if (proposedRaw.length > 48) {
    const lockedChars = Array.from(target).slice(0, prevLockedLen).join("");
    return {
      draft: currentDraft,
      lockedLen: prevLockedLen,
      hasWrongChar:
        Array.from(currentDraft).length > Array.from(lockedChars).length,
    };
  }

  const targetScalars = Array.from(target);
  const propScalars = Array.from(normalizeHebrewTypingDraft(proposedRaw));

  // Locked prefix can never shrink
  let locked = prevLockedLen;
  if (propScalars.length < locked) {
    const restored = targetScalars.slice(0, locked).join("");
    return { draft: restored, lockedLen: locked, hasWrongChar: false };
  }

  // Verify prefix stays intact; if IME replaced inside locked prefix, restore locked prefix
  for (let i = 0; i < locked; i += 1) {
    if (propScalars[i] !== targetScalars[i]) {
      const restored = targetScalars.slice(0, locked).join("");
      return { draft: restored, lockedLen: locked, hasWrongChar: false };
    }
  }

  let wrongScalar: string | null = null;
  for (let i = locked; i < propScalars.length; i += 1) {
    if (
      locked < targetScalars.length &&
      propScalars[i] === targetScalars[locked]
    ) {
      locked += 1;
    } else {
      wrongScalar = propScalars[i];
      break;
    }
  }

  const lockedText = targetScalars.slice(0, locked).join("");
  const finalDraft = wrongScalar ? lockedText + wrongScalar : lockedText;
  return {
    draft: finalDraft,
    lockedLen: locked,
    hasWrongChar: wrongScalar !== null,
  };
}

function dealTypingWords(
  heb: HebrewCurriculumJson,
  level: Level,
  today: HebrewDay,
): TypingWordDeal[] {
  const keys = [
    ...heb.occasions.filter((o) => today.occasions.has(o)),
    ...today.parashot,
  ];
  const sourceKeys = keys.length > 0 ? keys : ["FALLBACK"];
  const pools = sourceKeys
    .map((k) => {
      const resolved =
        k === "HIGH_HOLIDAYS" && today.month === 0 && today.day > 2
          ? "TESHUVA"
          : k;
      const t = heb.topics[resolved];
      if (!t) return null;
      const filtered = t.words.filter((w) =>
        level === 1
          ? Array.from(w).length <= 4
          : level === 3
            ? Array.from(w).length >= 5
            : true,
      );
      return {
        source: t.source,
        words: shuffleArray(filtered.length > 0 ? filtered : t.words),
      };
    })
    .filter((x): x is { source: string; words: string[] } => x !== null);

  const chosen: TypingWordDeal[] = [];
  const seen = new Set<string>();
  let turn = 0;
  while (chosen.length < 5 && turn < 60) {
    const pool = pools[turn % pools.length];
    turn += 1;
    const nextWord = pool.words.find((w) => !seen.has(w));
    if (!nextWord) continue;
    seen.add(nextWord);
    const pair = heb.readings[nextWord];
    const wordReading = pair ? new Reading(pair[0], pair[1]) : null;
    const letterReadings = Array.from(nextWord)
      .map((ch) => heb.letters[ch])
      .filter(Boolean)
      .map((l) => new Reading(l.name, l.ipa));
    chosen.push({
      word: nextWord,
      source: pool.source,
      wordReading,
      letterReadings,
    });
  }
  return chosen;
}

export default function TypingEngine({
  level,
  today,
  stage,
  dealNonce,
  solved,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [deals, setDeals] = useState<TypingWordDeal[]>([]);
  const [draft, setDraft] = useState("");
  const [lockedLen, setLockedLen] = useState(0);
  const [hasWrong, setHasWrong] = useState(false);
  const [rejectedMsg, setRejectedMsg] = useState<string | null>(null);
  const composingRef = useRef(false);
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((heb) => {
        if (!active) return;
        const dealt = DealHistory.dealFresh(
          `TYPING:${level}`,
          (ds) => ds.map((d) => d.word).join(","),
          () => dealTypingWords(heb, level, today),
        );
        setDeals(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level, today]);

  const current = deals[stage];

  useEffect(() => {
    setDraft("");
    setLockedLen(0);
    setHasWrong(false);
    setRejectedMsg(null);
    if (!current) return;
    const followUps = [
      ...(current.wordReading ? [current.wordReading] : []),
      ...current.letterReadings,
    ];
    configureStage({
      total: deals.length,
      question: "הקלידו את המילה",
      narration: followUps,
      source: current.source,
      hasHint: false,
    });
    inputRef.current?.focus();
  }, [configureStage, current, deals.length]);

  if (!current) return null;

  const targetScalars = Array.from(current.word);

  const handleChange = (rawVal: string) => {
    if (solved) return;
    setRejectedMsg(null);
    const next = applyPrefixLockedTyping(
      current.word,
      lockedLen,
      rawVal,
      draft,
    );
    setDraft(next.draft);
    setLockedLen(next.lockedLen);
    setHasWrong(next.hasWrongChar);
  };

  const handleSubmit = () => {
    if (solved || draft.trim().length === 0) return;
    if (lockedLen === targetScalars.length && !hasWrong) {
      setRejectedMsg(null);
      submitAnswer(true, {
        completionSpeech: current.wordReading ?? current.word,
      });
    } else {
      setRejectedMsg("המילה שונה מהדוגמה");
      submitAnswer(false);
    }
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 16,
        width: "100%",
        maxWidth: 680,
        marginInline: "auto",
      }}
    >
      <div
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 18,
          width: "100%",
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 12,
        }}
      >
        <div
          style={{ fontSize: "0.95rem", color: "var(--teal)", fontWeight: 800 }}
        >
          {current.source}
        </div>

        {/* Letter Cells with Individual Letter Audio & Status Checks */}
        <div
          dir="rtl"
          style={{
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 8,
          }}
        >
          {targetScalars.map((ch, idx) => {
            const isLocked = idx < lockedLen;
            const isErrHere = idx === lockedLen && hasWrong;
            const stateLabel = isLocked
              ? "נכון"
              : isErrHere
                ? "שגוי"
                : "טרם הוקלד";
            return (
              <button
                key={idx}
                type="button"
                aria-label={`${ch} (${stateLabel})`}
                onClick={() => {
                  const lr = current.letterReadings[idx];
                  if (lr) reader.speakReading(lr);
                }}
                className="spoken-control font-heading"
                style={{
                  width: 56,
                  height: 68,
                  borderRadius: 14,
                  border: `2.5px solid ${
                    isLocked
                      ? "var(--teal)"
                      : isErrHere
                        ? "var(--error-edge)"
                        : "var(--border-warm)"
                  }`,
                  background: isLocked
                    ? "var(--success-bg)"
                    : isErrHere
                      ? "var(--error-bg)"
                      : "var(--paper)",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  justifyContent: "center",
                  fontSize: "1.8rem",
                  fontWeight: 800,
                }}
              >
                <span>{ch}</span>
                <span style={{ fontSize: "0.75rem" }}>
                  {isLocked ? "✓" : isErrHere ? "✗" : "·"}
                </span>
              </button>
            );
          })}
        </div>

        <button
          type="button"
          className="chip-btn"
          onClick={() => {
            if (current.wordReading) {
              reader.speakReading(current.wordReading, {
                followUps: current.letterReadings,
              });
            }
          }}
        >
          🔊 השמעת המילה ואיות
        </button>
      </div>

      {/* Native Single-Line RTL Hebrew Input */}
      <form
        onSubmit={(e) => {
          e.preventDefault();
          handleSubmit();
        }}
        style={{
          display: "flex",
          gap: 10,
          width: "100%",
          justifyContent: "center",
        }}
      >
        <input
          ref={inputRef}
          type="text"
          dir="rtl"
          lang="he"
          autoComplete="off"
          autoCorrect="off"
          autoCapitalize="off"
          spellCheck={false}
          disabled={solved}
          data-testid="typing-input"
          aria-label="הקלידו את המילה"
          value={draft}
          onCompositionStart={() => {
            composingRef.current = true;
          }}
          onCompositionEnd={(e) => {
            composingRef.current = false;
            handleChange(e.currentTarget.value);
          }}
          onChange={(e) => {
            if (!composingRef.current) {
              handleChange(e.target.value);
            } else {
              setDraft(e.target.value);
            }
          }}
          onSelect={(e) => {
            const el = e.currentTarget;
            if (
              el.selectionStart !== el.value.length ||
              el.selectionEnd !== el.value.length
            ) {
              el.setSelectionRange(el.value.length, el.value.length);
            }
          }}
          style={{
            flex: 1,
            minWidth: 0,
            maxWidth: 340,
            padding: "12px 16px",
            borderRadius: 16,
            border: `2.5px solid ${hasWrong ? "var(--error-edge)" : "var(--teal)"}`,
            background: "#FFFFFF",
            fontSize: "1.5rem",
            fontWeight: 800,
            textDecoration: hasWrong ? "underline wavy #B52F1E" : "none",
          }}
        />
        <button
          type="button"
          className="chip-btn chip-btn--active"
          data-testid="typing-submit"
          disabled={solved || draft.trim().length === 0}
          onClick={handleSubmit}
        >
          בדיקה
        </button>
      </form>

      {rejectedMsg && (
        <div style={{ color: "var(--error-edge)", fontWeight: 800 }}>
          {rejectedMsg}
        </div>
      )}
    </div>
  );
}
