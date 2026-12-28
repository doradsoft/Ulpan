"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { unlockWebAudio } from "@/speech/WebBoardReader";
import { type CSSProperties, useEffect, useReducer, useState } from "react";
import styles from "./LightSequence.module.css";
import {
  type LightRun,
  bestLength,
  idle,
  lightRules,
  lightStep,
  newSequence,
  stepDelay,
} from "./lightSequence";

const lamps = [
  [
    "שמש",
    "#ffc445",
    "#ad5705",
    "M50 4 60 22 79 15 78 35 96 44 81 58 86 78 66 78 54 96 41 81 20 86 20 65 4 53 19 40 14 20 35 21Z",
  ],
  [
    "טיפה",
    "#51b4ff",
    "#124c9f",
    "M50 5C46 21 19 44 19 62a31 31 0 0 0 62 0C81 44 54 21 50 5Z",
  ],
  [
    "עלה",
    "#91db50",
    "#297445",
    "M88 9C86 35 89 95 32 80L65 38 23 72C10 21 59 19 88 9Z",
  ],
  [
    "כוכב",
    "#ba8efa",
    "#6134a4",
    "M50 5 63 34 95 38 72 60 78 92 50 77 22 92 28 60 5 38 37 34Z",
  ],
  ["לב", "#ff747c", "#ae213e", "M50 91C-35 36 25-12 50 30 75-12 135 36 50 91Z"],
  ["יהלום", "#5fe3cc", "#126659", "M50 5 89 50 50 95 11 50Z"],
] as const;

// The shared AudioContext also powers narration. Reuse decoded effects, never
// the one-shot source nodes, and discard failed loads so offline retries work.
const sounds = new Map<number, Promise<AudioBuffer>>();
function effect(ctx: AudioContext, i: number) {
  const cached = sounds.get(i);
  if (cached) return cached;
  const clip = fetch(`/generated/audio/light_${i}.wav`)
    .then((response) => response.arrayBuffer())
    .then((bytes) => ctx.decodeAudioData(bytes));
  sounds.set(i, clip);
  clip.catch(() => sounds.delete(i));
  return clip;
}

function useLampSound(run: LightRun, enabled: boolean) {
  useEffect(() => {
    const { lit } = run;
    if (!enabled || lit === null || document.hidden) return;
    let cancelled = false;
    let source: AudioBufferSourceNode | undefined;
    async function play(light: number) {
      const ctx = await unlockWebAudio();
      if (!ctx || cancelled) return;
      const buffer = await effect(ctx, light);
      if (cancelled || document.hidden || ctx.state !== "running") return;
      source = ctx.createBufferSource();
      source.buffer = buffer;
      source.connect(ctx.destination);
      source.start();
    }
    void play(lit).catch(() => {}); // The visual game works without an audio device.
    return () => {
      cancelled = true;
      source?.stop();
      source?.disconnect();
    };
  }, [run, enabled]);
}

export default function LightSequenceEngine(props: GameEngineProps) {
  return <LightBoard key={`${props.level}:${props.dealNonce}`} {...props} />;
}

function LightBoard({
  level,
  reader,
  solved,
  paused = false,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const { count } = lightRules(level);
  const [run, dispatch] = useReducer(lightStep, idle);
  const [best, setBest] = useState(() => bestLength(level));
  const { phase, index, sequence, lit, score } = run;
  const accepting = phase === "input" && !solved && !paused;
  const active = phase !== "miss" && phase !== "idle" && !solved;
  useLampSound(run, reader.soundOn && !solved && !paused);
  const ready = phase === "idle";

  useEffect(() => {
    configureStage({
      total: 1,
      question: "זכרו את סדר האורות",
      autoReadQuestion: ready,
      hasHint: false,
    });
  }, [configureStage, ready]);

  useEffect(() => {
    if (solved || paused) return;
    const delay = stepDelay(run, level);
    if (delay === null) return;
    const timer = window.setTimeout(() => dispatch({ type: "tick" }), delay);
    return () => window.clearTimeout(timer);
  }, [run, level, solved, paused]);

  useEffect(() => {
    const toggle = () =>
      dispatch({ type: paused || document.hidden ? "pause" : "resume" });
    toggle();
    document.addEventListener("visibilitychange", toggle);
    return () => document.removeEventListener("visibilitychange", toggle);
  }, [paused]);

  useEffect(() => {
    if (score > best) setBest(bestLength(level, score));
  }, [score, best, level]);

  const tap = (light: number) => {
    if (!accepting || document.hidden) return;
    dispatch({ type: "tap", light, next: Math.floor(Math.random() * count) });
    if (sequence[index] !== light) submitAnswer(false);
    else if (index + 1 === sequence.length) reader.playApplauseOnly("STAGE");
  };

  useEffect(() => {
    if (!accepting) return;
    const key = (event: KeyboardEvent) => {
      if (event.repeat || event.ctrlKey || event.metaKey || event.altKey)
        return;
      const n = Number(event.key);
      if (n >= 1 && n <= count) {
        event.preventDefault();
        tap(n - 1);
      }
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [accepting, tap, count]);

  function start() {
    submitAnswer(true, { partial: true });
    if (reader.soundOn) {
      void unlockWebAudio().then((ctx) => {
        if (ctx) for (let i = 0; i < count; i++) effect(ctx, i);
      });
    }
    const sequence = DealHistory.dealFresh(
      `LIGHT_SEQUENCE:${level}`,
      (lights) => lights.join(","),
      () => newSequence(level),
    );
    dispatch({ type: "start", sequence });
  }

  const message =
    solved || phase === "miss"
      ? `זכרתם ${score} אורות`
      : phase === "idle"
        ? "מוכנים?"
        : phase === "won"
          ? "כל הכבוד!"
          : accepting
            ? `עכשיו תורכם · ${index} מתוך ${sequence.length}`
            : "שימו לב לאורות";

  return (
    <div
      className={styles.game}
      data-testid="light-board"
      data-phase={solved ? "end" : phase}
    >
      <div className={styles.scores}>
        <span data-testid="light-score">
          זכרתם <b>{score}</b>
        </span>
        <span data-testid="light-best">
          שיא אישי <b>{best}</b>
        </span>
      </div>
      <div className={styles.status} role="status">
        {message}
      </div>
      <div className={styles.panel} data-count={count}>
        {lamps.slice(0, count).map(([name, color, edge, path], i) => (
          <button
            key={name}
            type="button"
            className={styles.lamp}
            style={{ "--lamp": color, "--edge": edge } as CSSProperties}
            disabled={!accepting}
            aria-label={`${i + 1} · ${name}`}
            data-testid={`light-${i}`}
            aria-keyshortcuts={String(i + 1)}
            data-lit={!solved && lit === i}
            onClick={() => tap(i)}
          >
            <svg viewBox="0 0 100 100" aria-hidden="true">
              <path d={path} fill="currentColor" />
              {i === 0 && <circle cx="50" cy="50" r="19" fill="var(--lamp)" />}
            </svg>
            <span>{i + 1}</span>
          </button>
        ))}
      </div>
      {!solved && (
        <div className={styles.actions}>
          {active ? (
            <button
              type="button"
              disabled={!accepting}
              onClick={() => dispatch({ type: "replay" })}
            >
              שוב מהתחלה
            </button>
          ) : (
            <button type="button" onClick={start}>
              {phase === "miss" ? "משחק חדש" : "מתחילים"}
            </button>
          )}
          {!ready && (
            <button
              type="button"
              onClick={() =>
                submitAnswer(true, {
                  explanation: `זכרתם רצף באורך ${score}`,
                })
              }
            >
              סיום המשחק
            </button>
          )}
        </div>
      )}
    </div>
  );
}
