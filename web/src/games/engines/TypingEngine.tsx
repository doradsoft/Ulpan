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
import { useEffect, useState } from "react";
import { ExerciseKeyboard } from "./ExerciseKeyboard";
import { WordPictures } from "./WordPictures";

interface TypingWordDeal {
  word: string;
  source: string;
  wordReading: Reading | null;
  letterReadings: (Reading | null)[];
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
      .map((l) => (l ? new Reading(l.name, l.ipa) : null));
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

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((heb) => {
        if (!active) return;
        const dealt = DealHistory.dealFreshRounds(
          `TYPING:${level}`,
          (d) => d.word,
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
    if (!current) return;
    const followUps = [
      ...(current.wordReading ? [current.wordReading] : []),
      ...current.letterReadings.filter((r): r is Reading => !!r),
    ];
    configureStage({
      total: deals.length,
      question: "הקלידו את המילה",
      narration: followUps,
      source: current.source,
      hasHint: false,
      pauseAdvance: true,
    });
  }, [configureStage, current, deals.length]);

  if (!current) return null;

  const targetScalars = Array.from(current.word);

  return (
    <div className="typing-board">
      <ExerciseKeyboard
        key={current.word}
        target={current.word}
        label="הקלידו את המילה"
        language="HEBREW"
        reader={reader}
        solved={solved}
        onCheck={(_, correct) =>
          submitAnswer(correct, {
            completionSpeech: current.wordReading ?? current.word,
          })
        }
      >
        {({ lockedLen, hasWrongChar: hasWrong }) => (
          <div className="typing-panel">
            <div
              style={{
                fontSize: "0.95rem",
                color: "var(--teal)",
                fontWeight: 800,
              }}
            >
              {current.source}
            </div>

            {/* Letter Cells with Individual Letter Audio & Status Checks */}
            <div className="word-model">
              <WordPictures text={current.word} />
              <div className="typing-letters" dir="rtl">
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
                      aria-label={`${current.letterReadings[idx]?.text ?? ch} (${stateLabel})`}
                      disabled={solved}
                      onClick={() => {
                        const lr = current.letterReadings[idx];
                        if (lr) reader.speakReading(lr);
                      }}
                      className="spoken-control font-heading"
                      style={{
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
            </div>

            <button
              type="button"
              className="chip-btn"
              disabled={solved}
              onClick={() => {
                if (current.wordReading) {
                  reader.speakReading(current.wordReading, {
                    followUps: current.letterReadings.filter(
                      (r): r is Reading => !!r,
                    ),
                  });
                }
              }}
            >
              🔊 השמעת המילה ואיות
            </button>
          </div>
        )}
      </ExerciseKeyboard>
    </div>
  );
}
