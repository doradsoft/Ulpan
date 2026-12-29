"use client";

import type { GameEngineProps } from "@/games/types";
import {
  type CSSProperties,
  type PointerEvent,
  useEffect,
  useRef,
  useState,
} from "react";
import styles from "./Lulav.module.css";
import {
  type Custom,
  type LulavRound,
  NAME,
  type Swing,
  type Way,
  directions,
  finished,
  hallelWords,
  lulavRounds,
  nameMillis,
  orders,
  start,
  still,
  swing,
  wanted,
  wave,
  waves,
  ways,
} from "./lulav";

const questions: Record<Custom, string> = {
  ashkenaz: "איך מנענעים במנהג אשכנז?",
  sepharad: "איך מנענעים במנהג ספרד?",
};
const names: Record<Way, string> = {
  east: "מזרח",
  south: "דרום",
  west: "מערב",
  north: "צפון",
  up: "למעלה",
  down: "למטה",
};
const art = (name: string) => `/generated/art/object_lulav_${name}.webp`;
/** The hands at rest, on a stage of 900 by 1000. */
const HANDS = [470, 530] as const;
const MARK = 300;
const REACH = 150;
const TAP_MILLIS = 340;
const turn = (way: Way) =>
  (Math.atan2(directions[way][1], directions[way][0]) * 180) / Math.PI;
const spot = (way: Way) => {
  const far = way === "up" ? 420 : way === "down" ? 360 : MARK;
  return [
    HANDS[0] + directions[way][0] * far,
    HANDS[1] + directions[way][1] * far,
  ];
};
const ARROW = "M-44-13H8V-36L52 0 8 36V13H-44Z";

export default function LulavEngine(props: GameEngineProps) {
  const { level, dealNonce } = props;
  const [deal, setDeal] = useState(() => ({
    key: `${level}:${dealNonce}`,
    rounds: lulavRounds(level),
  }));
  const key = `${level}:${dealNonce}`;
  if (deal.key !== key) setDeal({ key, rounds: lulavRounds(level) });
  const round = deal.rounds[props.stage] ?? deal.rounds[0];
  return (
    <LulavBoard
      key={`${key}:${props.stage}`}
      {...props}
      round={round}
      total={deal.rounds.length}
    />
  );
}

type Held = { x: number; y: number; unit: number; swing: Swing };

function LulavBoard({
  round,
  total,
  reader,
  solved,
  paused = false,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps & { round: LulavRound; total: number }) {
  const { custom, guide, hallel } = round;
  const [run, setRun] = useState(start);
  const latest = useRef(run);
  const [pull, setPull] = useState<[number, number]>([0, 0]);
  const [touched, setTouched] = useState(false);
  const held = useRef<Held | null>(null);
  const frame = useRef(0);
  const active = !solved && !paused;
  const { resting } = run;

  useEffect(() => {
    configureStage({
      total,
      question: questions[custom],
      source:
        custom === "ashkenaz"
          ? "שולחן ערוך, אורח חיים תרנ״א"
          : "האר״י, שער הכוונות",
      hasHint: true,
      hintDurationMs: 6000,
    });
  }, [configureStage, total, custom]);

  useEffect(() => {
    if (!resting || paused) return;
    const timer = window.setTimeout(() => {
      latest.current = { ...latest.current, resting: false };
      setRun(latest.current);
    }, nameMillis);
    return () => window.clearTimeout(timer);
  }, [resting, paused]);
  useEffect(() => () => cancelAnimationFrame(frame.current), []);

  /** True for a right wave. */
  function waveTo(way: Way): boolean {
    const now = latest.current;
    if (!active) return false;
    const next = wave(now, round, way);
    if (next === now) return false;
    latest.current = next;
    setRun(next);
    dismissHint();
    setTouched(true);
    if (next.mistakes > now.mistakes) {
      submitAnswer(false);
      return false;
    }
    if (finished(next)) submitAnswer(true);
    else {
      // Clears the retry message of an earlier mistake.
      submitAnswer(true, { partial: true });
      if (now.waved === 0)
        reader.speakText(hallel ? hallelWords[now.step] : names[way]);
    }
    return true;
  }

  /** A tap waves once by itself. */
  function tap(way: Way) {
    if (held.current || !waveTo(way)) return;
    cancelAnimationFrame(frame.current);
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    const began = performance.now();
    const draw = (time: number) => {
      const part = Math.min(1, Math.max(0, (time - began) / TAP_MILLIS));
      const far = Math.sin(part * Math.PI) * REACH;
      setPull([directions[way][0] * far, directions[way][1] * far]);
      if (part < 1) frame.current = requestAnimationFrame(draw);
    };
    frame.current = requestAnimationFrame(draw);
  }

  const pressed = useRef(tap);
  pressed.current = tap;
  useEffect(() => {
    if (!active) return;
    const key = (event: KeyboardEvent) => {
      if (event.repeat || event.ctrlKey || event.metaKey || event.altKey)
        return;
      const way =
        event.key === "ArrowUp"
          ? "up"
          : event.key === "ArrowDown"
            ? "down"
            : /^[1-6]$/.test(event.key)
              ? ways[Number(event.key) - 1]
              : null;
      if (!way) return;
      event.preventDefault();
      pressed.current(way);
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [active]);

  function grab(event: PointerEvent<HTMLElement>) {
    if (!active || !event.isPrimary) return;
    const board = event.currentTarget.parentElement as HTMLElement;
    event.currentTarget.setPointerCapture(event.pointerId);
    cancelAnimationFrame(frame.current);
    setPull([0, 0]);
    held.current = {
      x: event.clientX,
      y: event.clientY,
      unit: 900 / board.getBoundingClientRect().width,
      swing: still,
    };
  }
  function drag(event: PointerEvent<HTMLElement>) {
    const h = held.current;
    if (!h) return;
    const x = (event.clientX - h.x) * h.unit;
    const y = (event.clientY - h.y) * h.unit;
    const [next, waved] = swing(h.swing, x, y, wanted(latest.current, round));
    h.swing = next;
    const far = Math.max(1, Math.hypot(x, y) / REACH);
    setPull([x / far, y / far]);
    if (Math.hypot(x, y) > 14) setTouched(true);
    if (waved) waveTo(waved);
  }
  function drop(cancelled = false) {
    const h = held.current;
    if (!h) return;
    held.current = null;
    setPull([0, 0]);
    // The hands come back by themselves.
    if (!cancelled && h.swing.out && !h.swing.idle) waveTo(h.swing.out);
  }

  const [dx, dy] = pull;
  const next = wanted(run, round);
  const glowing =
    active && (hintActive || guide === "glow" || run.misses > 1) ? next : null;
  const order = orders[custom];
  const hands = [HANDS[0] + dx, HANDS[1] + dy];
  // North is on the far side of the boy.
  const behind = dx < -8 && dy < -8;
  const bundle = (
    <g>
      <path
        d={`M396 516Q${(396 + hands[0]) / 2 + 8} ${Math.max(516, hands[1]) + 26} ${hands[0] + 2} ${hands[1] + 14}`}
        stroke="#cfdbe4"
        strokeWidth="42"
        strokeLinecap="round"
        fill="none"
      />
      <path
        d={`M396 516Q${(396 + hands[0]) / 2 + 8} ${Math.max(516, hands[1]) + 26} ${hands[0] + 2} ${hands[1] + 14}`}
        stroke="#fdfdfb"
        strokeWidth="35"
        strokeLinecap="round"
        fill="none"
      />
      <image
        href={art("bundle")}
        width="240"
        height="420"
        transform={`translate(${hands[0]} ${hands[1]}) rotate(${dx / 22}) translate(-120 -330)`}
      />
    </g>
  );

  const slots = order.map((way, i) => ({
    way,
    word: hallel ? hallelWords[i] : names[way],
    state: i < run.step ? "done" : i === run.step ? "now" : "later",
    shown: i < run.step || guide !== "none" || way === glowing,
  }));

  return (
    <div
      className={styles.game}
      data-testid="lulav-board"
      data-step={run.step}
      data-waved={run.waved}
      data-custom={custom}
    >
      <ol className={styles.order} data-hallel={hallel}>
        {slots.flatMap(({ way, word, state, shown }, i) => {
          const slot = (
            <li
              key={way}
              data-testid={`lulav-slot-${i}`}
              data-state={state}
              data-shown={shown}
              data-lit={way === glowing}
              aria-current={state === "now" ? "step" : undefined}
            >
              <svg viewBox="-60 -60 120 120" aria-hidden="true">
                {shown ? (
                  <path d={ARROW} transform={`rotate(${turn(way)})`} />
                ) : (
                  <circle r="13" />
                )}
              </svg>
              <span>{shown || hallel ? word : "\u00a0"}</span>
              <i>
                {Array.from({ length: waves }, (_, n) => (
                  <b
                    key={n}
                    data-on={
                      state === "done" || (state === "now" && n < run.waved)
                    }
                  />
                ))}
              </i>
            </li>
          );
          return hallel && i === 0
            ? [
                slot,
                <li
                  key="name"
                  className={styles.name}
                  data-testid="lulav-name"
                  data-state={resting ? "now" : run.step > 0 ? "done" : "later"}
                >
                  <span>{NAME}</span>
                </li>,
              ]
            : [slot];
        })}
      </ol>
      <div
        className={styles.stage}
        data-testid="lulav-stage"
        data-shake={run.mistakes % 2 ? "odd" : run.mistakes ? "even" : "no"}
      >
        <svg viewBox="0 0 900 1000" aria-hidden="true">
          <image
            href={art(hallel ? "shul" : "sukkah")}
            width="900"
            height="1000"
          />
          {ways.map((way) => (
            <path
              key={way}
              d={ARROW}
              className={way === glowing ? styles.pulse : undefined}
              transform={`translate(${spot(way).join(" ")}) rotate(${turn(way)}) scale(1.15)`}
              fill={way === glowing ? "#ffc23c" : "#16786b"}
              stroke={way === glowing ? "#a86a00" : "#fffaf1"}
              strokeWidth="7"
              strokeLinejoin="round"
              paintOrder="stroke"
            />
          ))}
          {behind && bundle}
          <image href={art("boy")} x="225" y="330" width="300" height="460" />
          {!behind && bundle}
        </svg>
        <div
          className={styles.bundle}
          data-testid="lulav-bundle"
          onPointerDown={grab}
          onPointerMove={drag}
          onPointerUp={() => drop()}
          onPointerCancel={() => drop(true)}
        />
        {ways.map((way) => {
          const [x, y] = spot(way);
          return (
            <button
              key={way}
              type="button"
              className={styles.way}
              data-testid={`lulav-way-${way}`}
              data-lit={way === glowing}
              disabled={!active || resting}
              style={{ left: `${x / 9}%`, top: `${y / 10}%` }}
              onClick={() => tap(way)}
            >
              <span>{names[way]}</span>
            </button>
          );
        })}
        {active && !touched && (
          <svg
            className={styles.hand}
            viewBox="0 0 60 80"
            aria-hidden="true"
            style={
              {
                "--x": `${directions[order[0]][0] * 100}%`,
                "--y": `${directions[order[0]][1] * 75}%`,
              } as CSSProperties
            }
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
