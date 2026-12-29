"use client";

import type { GameEngineProps } from "@/games/types";
import { type PointerEvent, useEffect, useRef, useState } from "react";
import styles from "./OsehShalom.module.css";
import {
  type Bow,
  type OsehRun,
  type Side,
  bow,
  nextMove,
  osehRounds,
  start,
  step,
  stepsBack,
  target,
  waitMillis,
  waited,
} from "./osehShalom";

const QUESTION = "איך נפרדים בסוף התפילה?";
const words: Record<Bow, string> = {
  left: "עושה שלום במרומיו",
  right: "הוא יעשה שלום עלינו",
  middle: "ועל כל ישראל ואמרו אמן",
};
const names: Record<Bow, string> = {
  left: "שמאל",
  right: "ימין",
  middle: "אמצע",
};
const titles: Record<OsehRun["phase"], string> = {
  back: "שלוש פסיעות לאחור",
  bow: "שלוש קידות",
  wait: "מחכים רגע במקום",
  return: "שלוש פסיעות לפנים",
  done: "עושה שלום",
};
const sides: Side[] = ["left", "right"];
/** From the shoulders of the boy to where the bow goes. */
const arrowWays: Record<Bow, { shaft: string; tip: string }> = {
  left: { shaft: "M-110-150Q-190-130-216-60", tip: "M-250-62L-226-10-186-56Z" },
  right: { shaft: "M110-150Q190-130 216-60", tip: "M250-62L226-10 186-56Z" },
  middle: { shaft: "M0-200v-50", tip: "M-32-250L0-290 32-250Z" },
};
const LEAN = 17;
const STEP = 110;
const art = (name: string) => `/generated/art/object_oseh_${name}.webp`;

type Pose = { left: number; right: number; lean: number };

/** The feet and the body glide to every new place. */
function useGlide(goal: Pose): Pose {
  const [pose, setPose] = useState(goal);
  const now = useRef(goal);
  const { left, right, lean } = goal;
  useEffect(() => {
    const from = now.current;
    const to = { left, right, lean };
    const quiet = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
    const long = quiet ? 0 : 320;
    const began = performance.now();
    let frame = 0;
    const draw = (time: number) => {
      const part = long ? Math.min(1, Math.max(0, (time - began) / long)) : 1;
      const eased = part * (2 - part);
      const mix = (a: number, b: number) => a + (b - a) * eased;
      now.current = {
        left: mix(from.left, to.left),
        right: mix(from.right, to.right),
        lean: mix(from.lean, to.lean),
      };
      setPose(now.current);
      if (part < 1) frame = requestAnimationFrame(draw);
    };
    frame = requestAnimationFrame(draw);
    return () => cancelAnimationFrame(frame);
  }, [left, right, lean]);
  return pose;
}

export default function OsehShalomEngine(props: GameEngineProps) {
  const { level, stage, dealNonce } = props;
  return <OsehBoard key={`${level}:${stage}:${dealNonce}`} {...props} />;
}

type Held = {
  what: Side | "body";
  x: number;
  y: number;
  /** Units of the stage for one pixel. */
  unit: number;
  moved: boolean;
};

function OsehBoard({
  level,
  stage,
  reader,
  solved,
  paused = false,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const rounds = osehRounds(level);
  const { front, guide } = rounds[stage] ?? rounds[0];
  const [run, setRun] = useState(start);
  const [said, setSaid] = useState<string | null>(null);
  const [pull, setPull] = useState({ foot: 0, lean: 0 });
  const [touched, setTouched] = useState(false);
  const held = useRef<Held | null>(null);
  const dragged = useRef(false);
  const latest = useRef<{ side: Side | null; at: number }>({
    side: null,
    at: 0,
  });
  const { phase } = run;
  const active = !solved && !paused;

  const total = rounds.length;
  useEffect(() => {
    configureStage({
      total,
      question: QUESTION,
      source: "שולחן ערוך, אורח חיים קכ״ג",
      hasHint: true,
      hintDurationMs: 6000,
    });
  }, [configureStage, total]);

  useEffect(() => {
    if (phase !== "wait" || paused) return;
    const timer = window.setTimeout(() => {
      setSaid(null);
      setRun(waited);
    }, waitMillis);
    return () => window.clearTimeout(timer);
  }, [phase, paused]);

  function settle(next: OsehRun, speech: string | null) {
    dismissHint();
    setTouched(true);
    setRun(next);
    if (next.mistakes > run.mistakes) {
      setSaid(null);
      latest.current = { side: null, at: 0 };
      submitAnswer(false);
      return;
    }
    if (next.phase === "done") submitAnswer(true);
    else {
      // Clears the retry message of an earlier mistake.
      submitAnswer(true, { partial: true });
      if (speech) reader.speakText(speech);
    }
  }
  function walk(side: Side) {
    if (!active || phase === "wait" || phase === "done") return;
    const now = performance.now();
    // A trembling finger must not count as another step.
    if (latest.current.side === side && now - latest.current.at < 350) return;
    latest.current = { side, at: now };
    settle(step(run, side), phase === "back" && level < 2 ? names[side] : null);
  }
  function bend(to: Bow) {
    if (!active || phase !== "bow") return;
    const next = bow(run, to);
    if (next.mistakes === run.mistakes) setSaid(words[to]);
    settle(next, words[to]);
  }
  /** The side of the boy at this side of the screen. */
  const at = (screen: Side): Side =>
    front ? (screen === "left" ? "right" : "left") : screen;

  const press = (screen: Bow) => {
    if (phase === "bow") bend(screen === "middle" ? "middle" : at(screen));
    else if (screen !== "middle") walk(at(screen));
  };
  const pressed = useRef(press);
  pressed.current = press;
  useEffect(() => {
    if (!active) return;
    const key = (event: KeyboardEvent) => {
      if (event.repeat || event.ctrlKey || event.metaKey || event.altKey)
        return;
      const to = (
        {
          ArrowLeft: "left",
          ArrowRight: "right",
          ArrowUp: "middle",
          ArrowDown: "middle",
          1: "left",
          2: "right",
          3: "middle",
        } as Record<string, Bow>
      )[event.key];
      if (!to) return;
      event.preventDefault();
      pressed.current(to);
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [active]);

  // One unit back goes down the screen when he is seen from behind, and up when he faces us.
  const down = front ? -1 : 1;
  const floor = (back: number) => (front ? 870 : 650) + down * back * STEP;
  const x = (side: Side) => (at("left") === side ? 398 : 502);
  const forward = phase === "return" ? -1 : 1;
  /** How far the finger pulls a foot, in steps. */
  const reach = (side: Side) =>
    Math.abs((target(run, side) ?? run[side] + forward) - run[side]);

  function grab(event: PointerEvent<HTMLElement>, what: Side | "body") {
    if (!active || !event.isPrimary) return;
    const board = event.currentTarget.parentElement as HTMLElement;
    event.currentTarget.setPointerCapture(event.pointerId);
    dragged.current = false;
    held.current = {
      what,
      x: event.clientX,
      y: event.clientY,
      unit: 900 / board.getBoundingClientRect().width,
      moved: false,
    };
  }
  function drag(event: PointerEvent<HTMLElement>) {
    const h = held.current;
    if (!h) return;
    const dx = (event.clientX - h.x) * h.unit;
    const dy = (event.clientY - h.y) * h.unit;
    if (Math.hypot(dx, dy) > 14) {
      h.moved = true;
      dragged.current = true;
      setTouched(true);
    }
    if (!h.moved) return;
    if (h.what === "body") {
      const lean = Math.max(-LEAN, Math.min(LEAN, dx / 6));
      setPull({ foot: 0, lean: Math.abs(dx) > Math.abs(dy) ? lean : 0 });
    } else {
      const way = (dy * down * forward) / STEP;
      setPull({ foot: Math.max(0, Math.min(reach(h.what), way)), lean: 0 });
    }
  }
  function drop(event: PointerEvent<HTMLElement>, cancelled = false) {
    const h = held.current;
    if (!h) return;
    held.current = null;
    setPull({ foot: 0, lean: 0 });
    if (!h.moved || cancelled) return;
    const dx = (event.clientX - h.x) * h.unit;
    const dy = (event.clientY - h.y) * h.unit;
    if (h.what === "body") {
      if (Math.hypot(dx, dy) < 40) return;
      if (Math.abs(dx) < Math.abs(dy)) bend("middle");
      else bend(at(dx < 0 ? "left" : "right"));
    } else if (dy * down * forward > 14) walk(h.what);
  }
  const handlers = (what: Side | "body") => ({
    onPointerDown: (e: PointerEvent<HTMLElement>) => grab(e, what),
    onPointerMove: drag,
    onPointerUp: (e: PointerEvent<HTMLElement>) => drop(e),
    onPointerCancel: (e: PointerEvent<HTMLElement>) => drop(e, true),
  });
  /** A drag also ends with a click, which must not count again. */
  const tap = (act: () => void) => () => {
    if (!dragged.current) act();
    dragged.current = false;
  };

  const bent =
    (phase === "back" && run.count > 0) || phase === "bow" || phase === "wait";
  const leaning =
    phase === "bow" && run.count > 0
      ? (run.count === 1 ? -LEAN : LEAN) * (front ? -1 : 1)
      : 0;
  const pose = useGlide({ left: run.left, right: run.right, lean: leaning });
  const pulled = held.current?.what;
  const feet = {
    left: pose.left + (pulled === "left" ? pull.foot * forward : 0),
    right: pose.right + (pulled === "right" ? pull.foot * forward : 0),
  };
  const lean = pulled === "body" && pull.lean ? pull.lean : pose.lean;
  const hip = (floor(feet.left) + floor(feet.right)) / 2 - 150;
  const view = front ? "front" : "back";

  const glowing =
    active && (hintActive || guide === "glow" || run.mistakes > 1);
  const next = nextMove(run);
  const glow = (kind: "step" | "bow", what: Bow) =>
    glowing &&
    next?.kind === kind &&
    (next.kind === "step" ? next.side : next.to) === what;
  const printed =
    phase === "back"
      ? stepsBack.slice(run.count).map(([side, to], i) => ({
          side,
          to,
          lit: glowing && i === 0,
        }))
      : [];
  if (phase === "return" && next?.kind === "step")
    printed.push({
      side: next.side,
      to: target(run, next.side) ?? 0,
      lit: glowing,
    });
  const prints = printed.filter((p) => p.lit || guide !== "none");
  const arrows = phase === "bow" && (glowing || guide !== "none");

  return (
    <div className={styles.game} data-testid="oseh-board" data-phase={phase}>
      <div className={styles.status} role="status">
        {titles[solved ? "done" : phase]}
      </div>
      <div
        className={styles.stage}
        data-shake={run.mistakes % 2 ? "odd" : run.mistakes ? "even" : "no"}
        data-testid="oseh-stage"
        data-view={view}
      >
        <svg viewBox="0 0 900 1000" aria-hidden="true">
          <image
            href={art(front ? "rear" : "hall")}
            width="900"
            height="1000"
          />
          {prints.map((p) => (
            <g
              key={`${p.side}${p.to}`}
              data-print={p.lit ? "next" : "later"}
              transform={`translate(${x(p.side)} ${floor(p.to)}) scale(${(p.side === "right") !== front ? -1 : 1} ${front ? -1 : 1})`}
              opacity={p.lit ? 1 : 0.75}
            >
              <image
                href={art(p.lit ? "print_next" : "print")}
                x="-46"
                y="-60"
                width="92"
                height="120"
                className={p.lit ? styles.pulse : undefined}
              />
            </g>
          ))}
          {sides.map((side) => (
            <path
              key={side}
              d={`M${450 + (x(side) - 450) * 0.62} ${hip - 12}L${x(side)} ${floor(feet[side]) - 20}`}
              stroke="#33466a"
              strokeWidth="44"
            />
          ))}
          {sides.map((side) => (
            <image
              key={side}
              href={art(`shoe_${view}`)}
              width="99"
              height="90"
              transform={`translate(${x(side)} ${floor(feet[side]) - 55}) scale(${x(side) > 450 ? -1 : 1} 1) translate(-49.5 0)`}
            />
          ))}
          {sides
            .filter((side) => glow("step", side))
            .map((side) => (
              <ellipse
                key={side}
                className={styles.pulse}
                cx={x(side)}
                cy={floor(feet[side]) - 10}
                rx="62"
                ry="58"
                fill="none"
                stroke="#ffc23c"
                strokeWidth="12"
              />
            ))}
          <image
            href={art(bent ? `${view}_bow` : view)}
            width="300"
            height="400"
            transform={`translate(450 ${hip}) rotate(${lean}) scale(1 ${phase === "wait" ? 0.86 : 1}) translate(-150 -385)`}
          />
          {arrows &&
            (["left", "right", "middle"] as Bow[]).map((to) => {
              const screen = to === "middle" ? to : at(to);
              const lit = glow("bow", to);
              return (
                <g
                  key={to}
                  className={lit ? styles.pulse : undefined}
                  opacity={lit ? 1 : 0.55}
                  data-arrow={lit ? "next" : "later"}
                  transform={
                    front && to === "middle"
                      ? `translate(450 ${floor(2) + 70}) scale(1 -1) translate(0 260)`
                      : `translate(450 ${hip - 190})`
                  }
                  fill={lit ? "#ffc23c" : "#16786b"}
                  stroke={lit ? "#ffc23c" : "#16786b"}
                  strokeWidth="16"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                >
                  <path d={arrowWays[screen].shaft} fill="none" />
                  <path d={arrowWays[screen].tip} strokeWidth="6" />
                </g>
              );
            })}
        </svg>
        {phase === "bow" &&
          (["left", "middle", "right"] as Bow[]).map((screen) => {
            const to = screen === "middle" ? screen : at(screen);
            return (
              <button
                key={screen}
                type="button"
                className={styles.side}
                data-testid={`oseh-bow-${to}`}
                data-screen={screen}
                aria-label={
                  to === "middle" ? "קידה לפנים" : `קידה לצד ${names[to]}`
                }
                {...handlers("body")}
                onClick={tap(() => bend(to))}
              />
            );
          })}
        {sides.map((side) => (
          <button
            key={side}
            type="button"
            className={styles.foot}
            data-testid={`oseh-foot-${side}`}
            aria-label={`רגל ${names[side]}`}
            disabled={!active || phase === "wait"}
            style={{
              left: `${((x(side) + (x(side) < 450 ? -16 : 16)) / 900) * 100}%`,
              top: `${(floor(run[side]) - 20) / 10}%`,
            }}
            {...handlers(side)}
            onClick={tap(() => walk(side))}
          />
        ))}
        {said && (
          <div className={styles.words} data-testid="oseh-words">
            {said}
          </div>
        )}
        {active && !touched && phase === "back" && (
          <svg
            className={styles.hand}
            viewBox="0 0 60 80"
            aria-hidden="true"
            data-front={front}
            style={{
              left: `${x("right") / 9}%`,
              top: `${(floor(0) - 10) / 10}%`,
            }}
          >
            <path
              d="M22 6q8 0 8 8v24q8-4 14 2 10-2 12 8v14q0 16-16 16H28Q18 78 12 66L4 50q4-8 12-2V14q0-8 6-8Z"
              fill="#fff"
              stroke="#16423f"
              strokeWidth="3.5"
              strokeLinejoin="round"
            />
          </svg>
        )}
      </div>
    </div>
  );
}
