"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { unlockWebAudio } from "@/speech/WebBoardReader";
import {
  type CSSProperties,
  type PointerEvent,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./Shofar.module.css";
import {
  type BlowResult,
  type ShofarRound,
  ShofarRun,
  blasts,
  shofarQuestion,
  shofarRounds,
} from "./shofar";

const seconds = () => performance.now() / 1000;
/** Room after the line, for a תקיעה that is longer than it has to be. */
const AXIS = 1.28;

let clip: Promise<AudioBuffer> | null = null;
function loadClip(ctx: AudioContext) {
  clip ??= fetch("/generated/audio/shofar.wav")
    .then((response) => response.arrayBuffer())
    .then((bytes) => ctx.decodeAudioData(bytes));
  clip.catch(() => {
    clip = null; // Offline now. The next blast tries again.
  });
  return clip;
}

/** One breath. It fades quickly instead of being cut when the finger lifts. */
function blow() {
  let over = false;
  let end: (() => void) | undefined;
  void unlockWebAudio()
    .then(async (ctx) => {
      if (!ctx) return;
      const buffer = await loadClip(ctx);
      const source = ctx.createBufferSource();
      const gain = ctx.createGain();
      source.buffer = buffer;
      source.connect(gain).connect(ctx.destination);
      source.start();
      end = () => {
        gain.gain.setTargetAtTime(0, ctx.currentTime, 0.025);
        source.stop(ctx.currentTime + 0.2);
      };
      // The first tap may end before the sound is ready. It is still heard.
      if (over) window.setTimeout(end, 80);
    })
    .catch(() => {}); // The ribbons tell the same without an audio device.
  return () => {
    if (over) return;
    over = true;
    end?.();
  };
}

export default function ShofarEngine(props: GameEngineProps) {
  const rounds = useMemo(
    () =>
      DealHistory.dealFreshRounds(
        `SHOFAR:${props.level}`,
        (round) => `${round.name}:${round.mode}`,
        () => shofarRounds(props.level),
      ),
    [props.level, props.dealNonce],
  );
  return (
    <Board
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      round={rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Board({
  round,
  total,
  level,
  stage,
  reader,
  solved,
  paused = false,
  configureStage,
  submitAnswer,
}: GameEngineProps & { round: ShofarRound; total: number }) {
  const [run] = useState(() => new ShofarRun(round.name, level));
  const [, redraw] = useState(0);
  const [last, setLast] = useState<BlowResult | null>(null);
  const [fallen, setFallen] = useState<{ id: number; notes: number[][] }>();
  const [example, setExample] = useState<number | null>(null);
  const [heard, setHeard] = useState(round.mode !== "echo");
  const [touched, setTouched] = useState(false);
  const silence = useRef<(() => void) | null>(null);
  const finger = useRef<number | null>(null);

  useEffect(() => {
    configureStage({
      total,
      question: shofarQuestion(round),
      source: "שולחן ערוך, אורח חיים תק״צ",
      hasHint: false,
    });
  }, [configureStage, total, round]);

  const quiet = useCallback(() => {
    silence.current?.();
    silence.current = null;
  }, []);
  const sound = useCallback(() => {
    quiet();
    if (reader.soundOn) silence.current = blow();
  }, [quiet, reader.soundOn]);
  useEffect(() => {
    if (!reader.soundOn) quiet();
  }, [reader.soundOn, quiet]);
  useEffect(() => quiet, [quiet]);

  const settle = useCallback(
    (result: BlowResult | null, before: number[][]) => {
      if (!result) return;
      quiet();
      if (result !== "extra") setLast(result);
      if (result === "long") {
        setFallen({ id: seconds(), notes: before });
        submitAnswer(false);
      } else if (result === "done") {
        const parts = run.parts.map((kind) => blasts[kind].name);
        submitAnswer(true, {
          explanation:
            parts.length > 1
              ? `${round.name} · ${parts.join(", ")}`
              : undefined,
          completionSpeech: round.mode === "echo" ? round.name : null,
        });
      }
    },
    [quiet, round, run, submitAnswer],
  );

  const press = useCallback(() => {
    if (solved || paused || example !== null || !heard || document.hidden)
      return;
    if (!run.press(seconds())) return;
    reader.stop();
    setTouched(true);
    setLast(null);
    sound();
    redraw((n) => n + 1);
  }, [solved, paused, example, heard, run, reader, sound]);
  const release = useCallback(() => {
    const before = run.notes;
    const result = run.release(seconds());
    quiet();
    settle(result, before);
    redraw((n) => n + 1);
  }, [run, quiet, settle]);

  const listen = useCallback(() => {
    if (solved || paused || document.hidden) return;
    run.cancel();
    quiet();
    reader.stop();
    setLast(null);
    setExample(seconds());
  }, [solved, paused, run, quiet, reader]);

  // An echo begins by itself once its question was read.
  useEffect(() => {
    if (heard || example !== null || solved || paused) return;
    const timer = window.setTimeout(listen, 2400);
    return () => window.clearTimeout(timer);
  }, [heard, example, solved, paused, listen]);

  const blowing = run.started !== null;
  useEffect(() => {
    if (!blowing && example === null) return;
    let frame = 0;
    let sounding = false;
    const draw = () => {
      if (example !== null) {
        const shown = run.example(seconds() - example);
        if (shown.sounding !== sounding) {
          sounding = shown.sounding;
          if (sounding) sound();
          else quiet();
        }
        if (shown.ended) {
          setExample(null);
          setHeard(true);
          return;
        }
      } else {
        const before = run.notes;
        settle(run.tick(seconds()), before);
      }
      redraw((n) => n + 1);
      frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(frame);
  }, [blowing, example, run, sound, quiet, settle]);

  // Leaving the board is not a mistake. The interrupted sound does not count.
  useEffect(() => {
    const leave = () => {
      run.cancel();
      finger.current = null;
      setExample(null);
      quiet();
      redraw((n) => n + 1);
    };
    const hidden = () => {
      if (document.hidden) leave();
    };
    if (paused) leave();
    window.addEventListener("blur", leave);
    document.addEventListener("visibilitychange", hidden);
    return () => {
      window.removeEventListener("blur", leave);
      document.removeEventListener("visibilitychange", hidden);
    };
  }, [paused, run, quiet]);

  useEffect(() => {
    const down = (event: KeyboardEvent) => {
      if (event.key !== " " || event.ctrlKey || event.metaKey || event.altKey)
        return;
      const control = (event.target as Element | null)?.closest?.("button");
      if (control && !event.repeat && !blowing) return;
      event.preventDefault();
      if (!event.repeat) press();
    };
    const up = (event: KeyboardEvent) => {
      if (event.key === " " && run.started !== null) {
        event.preventDefault();
        release();
      }
    };
    window.addEventListener("keydown", down);
    window.addEventListener("keyup", up);
    return () => {
      window.removeEventListener("keydown", down);
      window.removeEventListener("keyup", up);
    };
  }, [press, release, blowing, run]);

  const showing = example === null ? null : run.example(seconds() - example);
  const notes = showing?.notes ?? run.notes;
  const now = blowing ? run.held(seconds()) : 0;
  const middle = run.parts.flatMap((kind, i) => (kind === "tekiah" ? [] : [i]));
  const rows =
    run.parts.length === 1 ? [[0]] : [[0], middle, [run.parts.length - 1]];
  const guided = round.mode === "guided";
  const scale = 100 / (run.targetUnits * AXIS);
  const current = run.parts[run.part];
  const reached = current === "tekiah" && now >= run.target;
  const between = middle.map((i) => blasts[run.parts[i]].name).join(" ותרועה ");
  const middleName =
    middle.length > 1 ? "השברים־תרועה" : between && `ה${between}`;

  const message = () => {
    if (solved) return round.name;
    if (showing || !heard) return "מקשיבים";
    if (last === "long") return `ארוך מדי! ${middleName} מההתחלה`;
    if (last === "short")
      return current === "tekiah" ? "קצרה מדי. תוקעים עד הקו" : "קצר מדי לשבר";
    if (reached) return "הגעתם לקו, אפשר לעצור";
    if (!guided && run.notes[run.part].length === 0 && current !== "tekiah")
      return "ומה עכשיו?";
    if (current === "tekiah") return "תקיעה ארוכה, עד הקו";
    const { count } = blasts[current];
    const n = run.notes[run.part].length;
    return current === "shevarim"
      ? `שברים · ${n} מתוך ${count}`
      : `תרועה, נגיעות קצרות · ${n} מתוך ${count}`;
  };

  return (
    <div
      className={styles.game}
      data-testid="shofar-board"
      data-part={run.part}
      data-mode={round.mode}
      data-set={round.name}
      data-listening={showing !== null || !heard}
    >
      <div className={styles.rows} data-single={rows.length === 1}>
        <i
          className={styles.line}
          data-reached={reached}
          style={{ "--reach": 1 / AXIS } as CSSProperties}
        />
        {rows.map((row, r) => (
          <div className={styles.row} key={row[0]}>
            <div className={styles.names}>
              {row.map((i) => {
                const { name } = blasts[run.parts[i]];
                const known =
                  solved || guided || i < run.part || notes[i].length > 0;
                return known && (guided || !showing) ? (
                  <button
                    type="button"
                    key={i}
                    data-current={!solved && !showing && i === run.part}
                    onClick={() => {
                      if (!showing && !blowing) reader.speakText(name);
                    }}
                  >
                    {name}
                  </button>
                ) : (
                  i === row[0] && <span key={i}>?</span>
                );
              })}
            </div>
            <div
              className={styles.track}
              data-testid={`shofar-row-${r}`}
              data-shake={last === "short" && row.includes(run.part)}
            >
              {row.map((i, k) => {
                const kind = run.parts[i];
                const { count, units } = blasts[kind];
                const width = kind === "tekiah" ? run.targetUnits : units;
                const live = !showing && blowing && i === run.part;
                const lengths = live ? [...notes[i], now] : notes[i];
                const spot = (n: number, long: number): CSSProperties => ({
                  right: `${(k * 9 + n * width) * scale}%`,
                  width: `${Math.min(long, run.targetUnits * AXIS) * scale}%`,
                });
                return (
                  <div key={i} data-kind={kind} className={styles.part}>
                    {guided &&
                      Array.from({ length: count }, (_, n) => (
                        <i
                          key={n}
                          className={styles.slot}
                          style={spot(n, width)}
                        />
                      ))}
                    {lengths.map((length, n) => (
                      <b
                        key={n}
                        className={styles.note}
                        data-live={live && n === lengths.length - 1}
                        style={spot(n, length / run.unit)}
                      />
                    ))}
                    {last === "long" &&
                      kind !== "tekiah" &&
                      fallen?.notes[i].map((length, n) => (
                        <b
                          key={`${fallen.id}:${n}`}
                          className={`${styles.note} ${styles.fallen}`}
                          style={spot(n, length / run.unit)}
                        />
                      ))}
                  </div>
                );
              })}
            </div>
          </div>
        ))}
      </div>
      <div
        className={styles.status}
        role="status"
        data-testid="shofar-status"
        data-tone={last === "long" || last === "short" ? "retry" : "calm"}
      >
        {message()}
      </div>
      <div className={styles.stand}>
        <button
          type="button"
          tabIndex={-1}
          className={styles.horn}
          data-testid="shofar"
          data-sounding={blowing || !!showing?.sounding}
          disabled={solved || showing !== null || !heard}
          aria-label="השופר. לוחצים ומחזיקים כדי לתקוע, ומרימים כדי להפסיק"
          aria-keyshortcuts="Space"
          onContextMenu={(event) => event.preventDefault()}
          onPointerDown={(event: PointerEvent<HTMLButtonElement>) => {
            if (event.button !== 0 || finger.current !== null) return;
            event.preventDefault();
            event.currentTarget.setPointerCapture(event.pointerId);
            finger.current = event.pointerId;
            press();
          }}
          onPointerUp={(event) => {
            if (finger.current !== event.pointerId) return;
            finger.current = null;
            release();
          }}
          onLostPointerCapture={(event) => {
            if (finger.current !== event.pointerId) return;
            finger.current = null;
            release();
          }}
        >
          <img src="/generated/art/logo_shofar.svg" alt="" draggable={false} />
          <svg
            viewBox="0 0 100 100"
            aria-hidden="true"
            className={styles.waves}
          >
            <path d="M58 12Q76 2 94 12 M50 3Q76 -12 102 3 M42 -6Q76 -26 110 -6" />
          </svg>
          {stage === 0 && !touched && !solved && !showing && (
            <svg
              viewBox="-30 -30 80 110"
              aria-hidden="true"
              className={styles.hand}
            >
              <circle r="19" />
              <path d="M-7 2a7 7 0 0 1 14 0V26q5-6 12-1 6-4 12 2 9-2 9 8V52q0 18-16 18H8Q-2 70-8 58L-20 38q-3-9 6-9 4 1 7 7Z" />
            </svg>
          )}
        </button>
        {!solved && (
          <button
            type="button"
            className={styles.listen}
            data-testid="shofar-listen"
            disabled={showing !== null}
            onClick={listen}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              <path d="M7 4 20 12 7 20Z" fill="currentColor" />
            </svg>
            {round.mode === "echo" && heard ? "שוב" : "השמעה"}
          </button>
        )}
      </div>
    </div>
  );
}
