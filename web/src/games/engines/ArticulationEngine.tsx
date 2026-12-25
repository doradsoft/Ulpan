"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import {
  type HebrewCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";

interface ArticulationGroup {
  id: number;
  mnemonic: string;
  name: string;
  x: number;
  y: number;
}

interface ArticulationStage {
  target: ArticulationGroup;
  promptText: string;
  promptReading: Reading;
  buttonOrder: ArticulationGroup[];
}

function normalizeLetters(mnemonic: string): string {
  return mnemonic.replace(/״/g, "").replace(/ץ/g, "צ").replace(/ף/g, "פ");
}

function dealArticulation(heb: HebrewCurriculumJson): ArticulationStage[] {
  return shuffleArray(heb.articulation).map((target) => {
    const buttonOrder = shuffleArray(heb.articulation);
    const chars = Array.from(normalizeLetters(target.mnemonic));
    const roll = Math.floor(Math.random() * 10);

    if (roll < 4) {
      const names = chars.map((c) => {
        const l = heb.letters[c];
        return new Reading(l.name, l.ipa);
      });
      return {
        target,
        promptText: target.mnemonic,
        promptReading: Reading.spelled(target.mnemonic, names),
        buttonOrder,
      };
    }

    if (roll < 7) {
      const ch = chars[Math.floor(Math.random() * chars.length)];
      const l = heb.letters[ch];
      return {
        target,
        promptText: ch,
        promptReading: new Reading(ch, l.ipa),
        buttonOrder,
      };
    }

    const subset = shuffleArray(chars).slice(0, Math.random() < 0.5 ? 2 : 3);
    const text = subset.join(" ");
    const ipa = subset
      .map((c) => heb.letters[c].ipa.replace(/ /g, ","))
      .join(" ");
    return {
      target,
      promptText: text,
      promptReading: new Reading(text, ipa),
      buttonOrder,
    };
  });
}

export default function ArticulationEngine({
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [allGroups, setAllGroups] = useState<ArticulationGroup[]>([]);
  const [rounds, setRounds] = useState<ArticulationStage[]>([]);
  const [wrongId, setWrongId] = useState<number | null>(null);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((heb) => {
        if (!active) return;
        setAllGroups(heb.articulation);
        const dealt = DealHistory.dealFresh(
          "ARTICULATION",
          (rs) => `${rs[0].target.id}:${rs[0].promptText}`,
          () => dealArticulation(heb),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce]);

  const current = rounds[stage];

  useEffect(() => {
    setWrongId(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: "מהיכן הוגים את האותיות?",
      narration: [current.promptReading],
      source: "על פי ספר יצירה (נוסח הגר״א ב׳, ג׳) ורבנו בחיי על שמות ד׳, י׳",
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  const pickGroup = useCallback(
    (group: ArticulationGroup) => {
      if (solved || !current) return;
      const ok = group.id === current.target.id;
      if (!ok) {
        setWrongId(group.id);
        submitAnswer(false);
        return;
      }
      setWrongId(null);
      const place = group.name === "פה (שפתיים)" ? "שפתיים" : group.name;
      submitAnswer(true, {
        explanation: `אותיות ${group.mnemonic} יוצאות מן ה${place}`,
        completionSpeech: group.name,
      });
    },
    [current, solved, submitAnswer],
  );

  // Number keys 1–5 map directly to pins 1–5 (spec.md)
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (solved || allGroups.length === 0) return;
      const n = Number.parseInt(e.key, 10);
      const pin = allGroups.find((g) => g.id === n);
      if (pin) {
        e.preventDefault();
        pickGroup(pin);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [allGroups, pickGroup, solved]);

  if (!current) return null;

  return (
    <div className="dual-pane-board">
      {/* 4:3 Physical Side-Profile Diagram (never mirrored in RTL!) */}
      <div
        className="physical-ltr"
        style={{
          position: "relative",
          width: "100%",
          maxWidth: 460,
          aspectRatio: "4 / 3",
          marginInline: "auto",
          background: "#FFFFFF",
          borderRadius: 22,
          border: "2px solid var(--border-warm)",
          overflow: "hidden",
        }}
      >
        <img
          src="/generated/art/articulation_profile.webp"
          alt="חתך צד של הגרון והפה"
          style={{
            width: "100%",
            height: "100%",
            objectFit: "contain",
            display: "block",
          }}
        />
        {allGroups.map((pin) => {
          const isMatch =
            (solved || hintActive) && pin.id === current.target.id;
          const isWrong = !solved && wrongId === pin.id;
          return (
            <button
              key={pin.id}
              type="button"
              disabled={solved}
              aria-label={`${pin.id}: ${pin.name}`}
              data-testid={`articulation-pin-${pin.id}`}
              onClick={() => pickGroup(pin)}
              style={{
                position: "absolute",
                left: `${pin.x * 100}%`,
                top: `${pin.y * 100}%`,
                transform: "translate(-50%, -50%)",
                width: 40,
                height: 40,
                borderRadius: "50%",
                border: "2.5px solid var(--ink)",
                background: isMatch
                  ? "var(--gold)"
                  : isWrong
                    ? "var(--error-bg)"
                    : "var(--teal)",
                color: isMatch || isWrong ? "var(--ink)" : "#FFFFFF",
                fontWeight: 900,
                fontSize: "1.05rem",
                cursor: solved ? "default" : "pointer",
              }}
            >
              {pin.id}
            </button>
          );
        })}
      </div>

      {/* Prompt Mnemonic + Shuffled Numbered Answer Buttons */}
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          gap: 12,
          width: "100%",
        }}
      >
        <button
          type="button"
          className="spoken-control font-heading"
          onClick={() =>
            reader.speakReading(current.promptReading, { byLetter: true })
          }
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--teal)",
            borderRadius: 18,
            padding: "12px 18px",
            fontSize: "clamp(1.6rem, 5vw, 2.3rem)",
            fontWeight: 800,
            color: "var(--ink)",
            textAlign: "center",
          }}
        >
          {solved ? current.target.mnemonic : current.promptText}
        </button>

        <div style={{ display: "flex", flexDirection: "column", gap: 8 }}>
          {current.buttonOrder.map((grp) => {
            const lit = (solved || hintActive) && grp.id === current.target.id;
            return (
              <ChoiceButton
                key={grp.id}
                label={grp.name}
                badge={grp.id}
                disabled={solved}
                selected={hintActive && grp.id === current.target.id}
                correct={solved && lit}
                wrong={!solved && wrongId === grp.id}
                testId={`articulation-btn-${grp.id}`}
                onSelect={() => pickGroup(grp)}
                onPreview={() => reader.speakText(grp.name)}
              />
            );
          })}
        </div>
      </div>
    </div>
  );
}
