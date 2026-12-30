import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { SacredCurriculumJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import { MountView } from "./MountView";
import styles from "./SanctityTour.module.css";
import { drag } from "./drag";

const tourQuestion = "איזו דרגת קדושה רואים בתמונה?";
const mapQuestion = "איזו דרגת קדושה מסומנת במפה?";

function mapRoute(ranks: number[], level: Level) {
  const [outer, middle, inner] = [
    ranks.slice(0, 3),
    ranks.slice(3, 7),
    ranks.slice(7),
  ].map((group) => shuffleArray(group)[0]);
  const sample = [outer, middle, inner];
  const rest = shuffleArray(ranks.filter((rank) => !sample.includes(rank)));
  return shuffleArray([...sample, ...rest.slice(0, level)]);
}

function choices(ranks: number[], answer: number, count: number) {
  const rest = shuffleArray(ranks.filter((rank) => rank !== answer));
  const nearby = rest.filter((rank) => Math.abs(answer - rank) <= 3);
  const other = rest.filter((rank) => Math.abs(answer - rank) > 3);
  return shuffleArray([answer, ...[...nearby, ...other].slice(0, count - 1)]);
}

export function SanctityTour({
  sacred: { degrees, mount },
  stage,
  level,
  reader,
  configureStage,
  submitAnswer,
  paused,
  solved,
  hintActive,
  dismissHint,
}: GameEngineProps & { sacred: SacredCurriculumJson }) {
  const map = stage === 1;
  const start = map ? 0 : mount.findIndex((station) => station.id === "mount");
  const [route] = useState(() => {
    const ranks = degrees.map((_, index) => index);
    const stops = map ? mapRoute(ranks, level) : ranks;
    return DealHistory.dealFresh(
      `SANCTITY:${stage}:${level}`,
      (deal) => deal[start].choices.join(","),
      () =>
        stops.map((rank) => ({
          rank,
          choices: choices(ranks, rank, map ? 4 : level * 2),
        })),
    );
  });
  const [index, setIndex] = useState(start);
  const [completed, setCompleted] = useState<number[]>([]);
  const [miss, setMiss] = useState<number | null>(null);
  const [enlarged, setEnlarged] = useState(false);
  const { rank, choices: options } = route[index];
  const station = mount[rank];
  const done = completed.includes(index);
  const next = route
    .map((_, offset) => (index + offset + 1) % route.length)
    .find((i) => !completed.includes(i));

  useEffect(() => {
    configureStage({
      total: 3,
      question: map ? mapQuestion : tourQuestion,
      source: "כלים א׳ ו׳–ט׳ · רמב״ם, בית הבחירה ז׳ י״ב–כ״ב",
      hasHint: !done,
      pauseAdvance: enlarged,
      foundation: !map,
    });
  }, [configureStage, done, enlarged, map]);

  function visit(i: number) {
    if (solved || i === index) return;
    dismissHint();
    if (miss !== null) submitAnswer(true, { partial: true });
    setMiss(null);
    setIndex(i);
    reader.speakText(
      completed.includes(i) ? degrees[route[i].rank] : tourQuestion,
    );
  }

  function choose(answer: number) {
    if (solved || done || paused || enlarged) return;
    if (answer !== rank) {
      setMiss(answer);
      submitAnswer(false);
      return;
    }
    setMiss(null);
    setCompleted([...completed, index]);
    if (completed.length + 1 === route.length) {
      submitAnswer(true, { completionSpeech: degrees[rank] });
    } else {
      submitAnswer(true, { partial: true });
      reader.speakText(degrees[rank]);
      if (map) setIndex(index + 1);
    }
  }

  useEffect(() => {
    if (paused || enlarged || solved) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.repeat || event.altKey || event.ctrlKey || event.metaKey)
        return;
      if (
        event.key === "Enter" &&
        done &&
        next !== undefined &&
        (event.target === document.body ||
          (event.target instanceof HTMLElement &&
            event.target.matches('[aria-current="step"]')))
      ) {
        event.preventDefault();
        visit(next);
      }
      const answer = options[Number(event.key) - 1];
      if (!done && answer !== undefined) {
        event.preventDefault();
        choose(answer);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });

  return (
    <div className={styles.board} data-drop-board>
      {!map && (
        <nav
          className={styles.stations}
          aria-label="תחנות הסיור לפי דרגת הקדושה"
        >
          {route.map(({ rank }, i) => {
            const visited = completed.includes(i);
            return (
              <button
                type="button"
                key={mount[rank].id}
                aria-label={`תחנה ${i + 1}${visited ? ` · ${degrees[rank]} ✓` : ""}`}
                aria-current={index === i ? "step" : undefined}
                data-done={visited}
                disabled={solved}
                onClick={() => visit(i)}
              >
                {i + 1}
              </button>
            );
          })}
        </nav>
      )}
      <div className={styles.layout}>
        <MountView
          key={station.id}
          station={station}
          planOnly={map}
          destination={done ? undefined : station.id}
          enlarged={enlarged}
          onEnlarge={setEnlarged}
        />
        <div className={styles.panel}>
          <div aria-live="polite" className={styles.prompt}>
            {map ? (
              <>
                תחנה {index + 1} מתוך {route.length}
                {(level === 1 || hintActive || done) && (
                  <strong>
                    דרגה {rank + 1} מתוך {degrees.length}
                  </strong>
                )}
              </>
            ) : (
              <>
                <span>
                  זיהיתם {completed.length} מתוך {route.length}
                </span>
                <strong>{station.clue}</strong>
              </>
            )}
          </div>
          {done ? (
            <>
              <ChoiceButton
                label={degrees[rank]}
                correct
                highlight={reader.highlightFor(degrees[rank])}
                onSelect={() => reader.speakText(degrees[rank])}
              />
              <span>{station.source}</span>
              {next !== undefined && (
                <button
                  type="button"
                  className={styles.next}
                  onClick={() => visit(next)}
                >
                  לתחנה הבאה
                  <svg viewBox="0 0 24 24" width="22" aria-hidden="true">
                    <path
                      d="M21 12H3L10 5M3 12L10 19"
                      stroke="currentColor"
                      strokeWidth="2.5"
                      fill="none"
                    />
                  </svg>
                </button>
              )}
            </>
          ) : (
            <div className={styles.choices} key={station.id}>
              {options.map((answer, slot) => (
                <ChoiceButton
                  key={answer}
                  label={degrees[answer]}
                  badge={slot + 1}
                  selected={hintActive && answer === rank}
                  wrong={miss === answer}
                  highlight={reader.highlightFor(degrees[answer])}
                  onPreview={() => reader.speakText(degrees[answer])}
                  onSelect={() => choose(answer)}
                  dragPiece={drag((id) => {
                    if (id === station.id) choose(answer);
                  })}
                />
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
