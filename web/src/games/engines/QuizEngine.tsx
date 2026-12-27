"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";
import { answerPictures } from "@/core/wordArt";
import { loadGeneratedText } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useState } from "react";
import { ChoiceButton, CountableNumberView } from "./ChoiceButton";
import { WordPictures } from "./WordPictures";

interface QuizRound {
  group: string;
  key: string;
  text: string;
  voice: Reading | null;
  clue: string;
  answer: string;
  choices: string[];
  counters: number[];
  point: number[];
  mapArt: string | null;
  art: string | null;
  openWorldView: boolean;
}

function questionForKey(key: string, text: string): string {
  switch (key) {
    case "city":
      return `מהי עיר הבירה של ${text}?`;
    case "country":
      return `${text} היא עיר הבירה של איזו מדינה?`;
    case "word":
      return "מה המילה החסרה?";
    case "pair":
      return "באיזה זוג הקשר דומה?";
    case "fill":
      return "אילו מילים חסרות?";
    case "next":
      return "מה ההמשך המתאים?";
    case "read":
      return "ענו לפי הקטע";
    case "count":
      return "כמה נקודות חסרות?";
    case "opposite":
      return "מה ההפך?";
    case "synonym":
      return "איזו מילה נרדפת?";
    case "plural":
      return "מה צורת הריבוי או הזוגי?";
    default:
      return "בחרו את התשובה הנכונה";
  }
}

function revealText(q: QuizRound): string {
  if (q.key === "word") return q.text.replace("?", q.answer);
  if (q.key === "opposite" || q.key === "synonym")
    return `${q.text} ↔ ${q.answer}`;
  if (q.key === "plural") return `${q.text} ← ${q.answer}`;
  if (q.key !== "fill") return q.text;
  return q.answer
    .split(", ")
    .reduce((line, word) => line.replace("___", word), q.text);
}

function quizGroups(rawTsv: string, level: Level): string[][][] {
  const rows = rawTsv
    .split(/\r?\n/)
    .filter((l) => l.trim().length > 0)
    .map((l) => l.split("\t"))
    .filter((cols) => cols.length >= 8 && cols[0].includes(String(level)));

  const byGroup = new Map<string, string[][]>();
  for (const r of rows) {
    const g = r[1];
    if (!byGroup.has(g)) byGroup.set(g, []);
    byGroup.get(g)!.push(r);
  }
  return Array.from(byGroup.values());
}

function dealQuiz(groups: string[][][], level: Level): QuizRound[] {
  const seen = new Set<string>();
  const out: QuizRound[] = [];
  for (const group of shuffleArray(groups)) {
    const picked = shuffleArray(group).find((r) => {
      if (seen.has(r[3])) return false;
      seen.add(r[3]);
      return true;
    });
    if (!picked) continue;

    const text = picked[3].replace(/~/g, "\n");
    const voice =
      picked[4] === "-"
        ? null
        : new Reading(text.replace(/\n/g, " "), picked[4]);
    const wrong = shuffleArray(picked[7].split("|")).slice(
      0,
      Math.min(3, level + 1),
    );
    const col8 = picked[8] ?? "";
    const counters =
      col8 === "dots"
        ? text
            .split(" ")
            .map((x) => Number.parseInt(x, 10))
            .filter((n) => !Number.isNaN(n))
        : [];
    const coords = col8.split(",");
    const mapArt = coords.length === 3 ? `world_${coords[2].trim()}` : null;
    const point =
      coords.length === 3
        ? [Number.parseFloat(coords[0]), Number.parseFloat(coords[1])].filter(
            (n) => !Number.isNaN(n),
          )
        : [];
    const art = col8.startsWith("art:") ? col8.slice(4).trim() : null;

    out.push({
      group: picked[1],
      key: picked[2],
      text,
      voice,
      clue: picked[5],
      answer: picked[6],
      choices: shuffleArray([...wrong, picked[6]]),
      counters,
      point,
      mapArt,
      art,
      openWorldView: level === 3 && Math.random() < 0.5,
    });
    if (out.length === 5) break;
  }
  return out;
}

export default function QuizEngine({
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
  const [rounds, setRounds] = useState<QuizRound[]>([]);
  const [wrongIndex, setWrongIndex] = useState<number | null>(null);
  const [showWorldMap, setShowWorldMap] = useState(false);

  useEffect(() => {
    let active = true;
    const file = `quiz_${card.id.toLowerCase()}.tsv`;
    loadGeneratedText(file)
      .then((tsv) => {
        if (!active) return;
        const groups = quizGroups(tsv, level);
        const dealt = DealHistory.dealFreshRounds(
          `QUIZ:${card.id}:${level}`,
          (r) => r.text,
          () => dealQuiz(groups, level),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setWrongIndex(null);
    if (!current) return;
    setShowWorldMap(current.openWorldView);
    const qText = questionForKey(current.key, current.text);
    const followUps =
      current.voice && current.key !== "city" && current.key !== "country"
        ? [current.voice]
        : [];
    configureStage({
      total: rounds.length,
      question: qText,
      narration: followUps,
      source: current.clue,
      hasHint: Boolean(current.clue),
    });
  }, [configureStage, current, rounds.length]);

  const handlePick = useCallback(
    (idx: number) => {
      if (solved || !current || idx < 0 || idx >= current.choices.length)
        return;
      const choice = current.choices[idx];
      const ok = choice === current.answer;
      if (!ok) {
        setWrongIndex(idx);
        submitAnswer(false);
        return;
      }
      setWrongIndex(null);
      submitAnswer(true, {
        explanation: current.clue || undefined,
        completionSpeech: choice,
      });
    },
    [current, solved, submitAnswer],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (solved || !current) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
      const num = Number.parseInt(e.key, 10);
      if (num >= 1 && num <= current.choices.length) {
        e.preventDefault();
        handlePick(num - 1);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [current, handlePick, solved]);

  if (!current) return null;

  const displayedPrompt = solved ? revealText(current) : current.text;
  const verbal =
    !current.art &&
    !current.mapArt &&
    !current.counters.length &&
    [
      "WORD_RELATIONS",
      "COMPLETE_SENTENCE",
      "NEXT_SENTENCE",
      "PASSAGES",
    ].includes(card.id);
  const pictures = verbal ? answerPictures(current.choices) : [];

  return (
    <div
      className={verbal ? "dual-pane-board verbal-board" : "dual-pane-board"}
    >
      {/* Stimulus Column */}
      <div
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 16,
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          justifyContent: "center",
          gap: 12,
          minHeight: 190,
        }}
      >
        {current.mapArt && (
          <div
            style={{
              width: "100%",
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              gap: 8,
            }}
          >
            <div
              className="physical-ltr"
              style={{
                position: "relative",
                width: "100%",
                maxWidth: 460,
                borderRadius: 16,
                overflow: "hidden",
                border: "1.5px solid var(--border-warm)",
              }}
            >
              <ArtImage
                stem={showWorldMap ? "world_map" : current.mapArt}
                className="quiz-map-img"
              />
              {!showWorldMap && current.point.length === 2 && (
                <span
                  aria-hidden="true"
                  style={{
                    position: "absolute",
                    left: `${current.point[0] * 100}%`,
                    top: `${current.point[1] * 100}%`,
                    transform: "translate(-50%, -50%)",
                    width: 18,
                    height: 18,
                    borderRadius: "50%",
                    border: "3px solid #B52F1E",
                    background: "rgba(255, 215, 124, 0.85)",
                    pointerEvents: "none",
                  }}
                />
              )}
              <style>
                {".quiz-map-img { width: 100%; height: auto; display: block; }"}
              </style>
            </div>
            <button
              type="button"
              className="chip-btn"
              data-testid="toggle-map-view"
              onClick={() => setShowWorldMap((v) => !v)}
            >
              {showWorldMap ? "מפה אזורית" : "מפת העולם"}
            </button>
          </div>
        )}

        {current.art && (
          <ArtImage stem={current.art} className="library-card-art" />
        )}
        {verbal && <WordPictures text={displayedPrompt} />}

        {current.counters.length >= 2 ? (
          <div
            className="physical-ltr"
            style={{
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              flexWrap: "wrap",
              gap: 16,
            }}
          >
            <div
              style={{
                background: "var(--paper)",
                border: "2px solid var(--teal)",
                borderRadius: 16,
                padding: "10px 16px",
              }}
            >
              <CountableNumberView value={current.counters[1]} />
            </div>
            <span style={{ fontSize: "2rem", fontWeight: 900 }}>+</span>
            <div
              style={{
                background: "#FFEDC1",
                border: "2px dashed var(--ink)",
                borderRadius: 16,
                padding: "14px 22px",
                fontSize: "2rem",
                fontWeight: 900,
              }}
            >
              {solved ? current.answer : "?"}
            </div>
            <span style={{ fontSize: "2rem", fontWeight: 900 }}>=</span>
            <div
              style={{
                background: "var(--teal-soft)",
                border: "2px solid var(--ink)",
                borderRadius: 16,
                padding: "10px 16px",
              }}
            >
              <CountableNumberView value={current.counters[0]} />
            </div>
          </div>
        ) : (
          current.key !== "city" &&
          current.key !== "country" && (
            <div
              className="spoken-control"
              onClick={() => {
                if (current.voice) reader.speakReading(current.voice);
              }}
              style={{
                fontSize:
                  current.key === "read"
                    ? "1.12rem"
                    : "clamp(1.2rem, 3.6vw, 1.6rem)",
                fontWeight: current.key === "read" ? 600 : 800,
                lineHeight: 1.65,
                whiteSpace: "pre-line",
                textAlign: current.key === "read" ? "right" : "center",
                width: "100%",
              }}
            >
              <SpokenText
                text={displayedPrompt}
                highlight={
                  current.voice ? reader.highlightFor(current.voice.text) : null
                }
              />
            </div>
          )
        )}

        {hintActive && current.clue && (
          <div
            data-testid="quiz-hint-banner"
            style={{
              background: "var(--amber-highlight)",
              borderRadius: 12,
              padding: "8px 14px",
              fontWeight: 800,
              textAlign: "center",
            }}
          >
            💡 {current.clue}
          </div>
        )}
      </div>

      {/* Choices Column */}
      <div
        className={
          pictures.length ? "choice-grid pictured-answers" : "choice-grid"
        }
      >
        {current.choices.map((choice, idx) => {
          const isAnswer = choice === current.answer;
          return (
            <ChoiceButton
              key={`${choice}-${idx}`}
              label={choice}
              badge={idx + 1}
              disabled={solved}
              correct={solved && isAnswer}
              wrong={!solved && wrongIndex === idx}
              selected={hintActive && isAnswer}
              highlight={reader.highlightFor(choice)}
              testId={`quiz-choice-${idx}`}
              onSelect={() => handlePick(idx)}
              onPreview={() => reader.speakText(choice)}
            >
              {pictures[idx] && (
                <ArtImage
                  stem={pictures[idx]}
                  className="answer-picture"
                  eager
                />
              )}
              {card.id === "DOT_PUZZLES" &&
              level === 0 &&
              !Number.isNaN(Number(choice)) ? (
                <CountableNumberView value={Number(choice)} />
              ) : (
                <SpokenText
                  text={choice}
                  highlight={reader.highlightFor(choice)}
                />
              )}
            </ChoiceButton>
          );
        })}
      </div>
    </div>
  );
}
