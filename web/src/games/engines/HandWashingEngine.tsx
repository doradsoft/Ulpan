"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import {
  type KeyboardEvent,
  type PointerEvent,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./HandWashing.module.css";
import {
  type Hand,
  type Look,
  POURS,
  dealLooks,
  glowDelay,
  handUnder,
  nextHand,
  pourOn,
  washed,
} from "./handWashing";

const HOME = { x: 200, y: 74 };
const POUR_MS = 700;
const names: Record<Hand, string> = { right: "ימין", left: "שמאל" };
const middle: Record<Hand, number> = { right: 290, left: 110 };
const DROP = "M0-10C3-4 7-1 7 4A7 7 0 0 1-7 4C-7-1-3-4 0-10Z";
// Base x, tip x and tip y of each finger, from the little finger to the index finger.
const FINGERS = [
  [-28, -36, 218],
  [-10, -13, 191],
  [9, 10, 184],
  [27, 33, 199],
];
const WET = [
  [-14, 268],
  [16, 296],
  [-4, 232],
];

export default function HandWashingEngine(props: GameEngineProps) {
  const { level, dealNonce, stage } = props;
  const looks = useMemo(
    () =>
      DealHistory.dealFresh(
        `HAND_WASHING:${level}`,
        (deal) => JSON.stringify(deal),
        () => dealLooks(),
      ),
    [level, dealNonce],
  );
  return (
    <Basin
      key={`${level}:${dealNonce}:${stage}`}
      {...props}
      look={looks[stage]}
      total={looks.length}
    />
  );
}

function Basin({
  stage,
  total,
  look,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps & { look: Look; total: number }) {
  const [poured, setPoured] = useState(0);
  const [stream, setStream] = useState<{ hand: Hand; id: number }>();
  const [spilled, setSpilled] = useState<{ count: number; id: number }>();
  const [drag, setDrag] = useState<{ x: number; y: number } | null>(null);
  const [glowing, setGlowing] = useState(true);
  const [touched, setTouched] = useState(false);
  const svg = useRef<SVGSVGElement>(null);
  const cup = useRef<{ x: number; used: Hand | null } | null>(null);
  const id = useRef(0);

  useEffect(() => {
    configureStage({
      total,
      question: "פעם ימין, פעם שמאל, שלוש פעמים",
      source: "מתחילים ביד ימין. אותה יד פעמיים? חוזרים להתחלה",
      hasHint: true,
    });
  }, [configureStage, total]);

  useEffect(() => {
    setGlowing(false);
    if (stream || solved) return;
    const timer = setTimeout(() => setGlowing(true), glowDelay(stage, poured));
    return () => clearTimeout(timer);
  }, [stream, poured, stage, solved]);

  const pour = (hand: Hand) => {
    if (solved || stream || poured === POURS) return;
    setTouched(true);
    dismissHint();
    setStream({ hand, id: ++id.current });
    const next = pourOn(poured, hand);
    setPoured(next);
    if (next === 0) {
      setSpilled({ count: poured, id: id.current });
      submitAnswer(false);
      return;
    }
    setSpilled(undefined);
    if (next === POURS) return; // The last water runs down before the applause.
    submitAnswer(true, { partial: true });
    reader.speakText(names[hand]);
  };

  /** Pours when a dragged cup comes over a hand, also right after an earlier pour. */
  const check = () => {
    const held = cup.current;
    if (!held) return;
    const under = handUnder(held.x, held.used);
    if (under !== held.used) held.used = null;
    if (stream || !under || held.used) return;
    held.used = under;
    pour(under);
  };

  const latest = useRef({ submitAnswer, check, pour });
  latest.current = { submitAnswer, check, pour };

  useEffect(() => {
    if (!stream) return;
    const timer = setTimeout(() => {
      setStream(undefined);
      if (poured === POURS)
        latest.current.submitAnswer(true, {
          completionSpeech: names.left,
          explanation: "ימין ושמאל, שלוש פעמים כל יד!",
        });
    }, POUR_MS);
    return () => clearTimeout(timer);
  }, [stream]);

  useEffect(() => {
    if (!stream) latest.current.check();
  }, [stream]);

  useEffect(() => {
    if (solved) return;
    const key = (event: globalThis.KeyboardEvent) => {
      if (event.repeat || event.ctrlKey || event.metaKey || event.altKey)
        return;
      if (event.key === "1") latest.current.pour("right");
      if (event.key === "2") latest.current.pour("left");
    };
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [solved]);

  const at = useCallback((event: PointerEvent) => {
    const box = svg.current!.getBoundingClientRect();
    const scale = 400 / box.width;
    return {
      x: (event.clientX - box.left) * scale,
      y: (event.clientY - box.top) * scale,
    };
  }, []);

  const lift = (event: PointerEvent<SVGGElement>) => {
    if (solved || cup.current) return;
    event.currentTarget.setPointerCapture(event.pointerId);
    setTouched(true);
    cup.current = { x: HOME.x, used: null };
    setDrag(at(event));
  };
  const move = (event: PointerEvent) => {
    if (!cup.current || solved) return;
    const point = at(event);
    cup.current.x = point.x;
    setDrag(point);
    check();
  };
  const release = () => {
    cup.current = null;
    setDrag(null);
  };

  const side = stream?.hand === "left" ? -1 : 1;
  const place = stream
    ? { x: middle[stream.hand] - side * 44, y: 104, turn: side * 62 }
    : { ...(!solved && drag ? drag : HOME), turn: 0 };
  const lit = !solved && !stream && (glowing || hintActive);

  return (
    <div className={styles.game} data-testid="washing-board">
      {/* The hands belong to the child who looks at the board, so right is on the right. */}
      <svg ref={svg} viewBox="0 0 400 440" className={styles.board}>
        <title>כלי, שתי ידיים וכיור</title>
        <rect width="400" height="440" fill={look.wall} />
        <path
          d="M0 60H400M0 120H400M0 180H400M50 0V240M125 0V240M200 0V240M275 0V240M350 0V240"
          stroke="#fff"
          strokeWidth="3"
          opacity=".6"
        />
        <g>
          <rect x="18" y="16" width="86" height="88" rx="10" fill="#fff" />
          <rect x="25" y="23" width="72" height="74" rx="5" fill="#bfe5fa" />
          <circle cx="61" cy="78" r="17" fill="#ffc94a" />
          <path d="M25 80Q61 66 97 80V97H25Z" fill="#8cc06b" />
          <path d="M61 23V97M25 58H97" stroke="#fff" strokeWidth="4" />
        </g>
        <g>
          <path
            d="M296 26H388"
            stroke="#9b7a52"
            strokeWidth="7"
            strokeLinecap="round"
          />
          <rect x="310" y="22" width="64" height="86" rx="6" fill="#fff" />
          <path
            d="M310 82H374M310 92H374"
            stroke={look.sleeve}
            strokeWidth="5"
          />
        </g>
        <rect y="236" width="400" height="204" fill="#d9b98c" />
        <rect y="236" width="400" height="8" fill="#c39f6e" />
        <ellipse cx="200" cy="306" rx="194" ry="112" fill="#a9bfc6" />
        <ellipse cx="200" cy="300" rx="194" ry="112" fill="#fff" />
        <ellipse cx="200" cy="304" rx="172" ry="93" fill="#d5ecf5" />
        <ellipse cx="200" cy="322" rx="140" ry="62" fill="#bfe2f1" />
        <circle cx="200" cy="318" r="11" fill="#8fa9b3" />
        <circle cx="200" cy="318" r="6" fill="#5f7a85" />

        {(["right", "left"] as const).map((hand) => {
          const count = washed(poured, hand);
          const next = lit && nextHand(poured) === hand;
          const missed = spilled?.id === stream?.id && stream?.hand === hand;
          const spill = spilled ? washed(spilled.count, hand) : 0;
          return (
            <g
              key={hand}
              role="button"
              tabIndex={solved ? -1 : 0}
              aria-label={`יד ${names[hand]}, ${count} מתוך 3`}
              aria-disabled={solved}
              data-testid={`hand-${hand}`}
              data-count={count}
              data-next={next}
              className={styles.hand}
              transform={`translate(${middle[hand]} 0)`}
              onClick={() => pour(hand)}
              onKeyDown={(event: KeyboardEvent) => {
                if (event.key !== "Enter" && event.key !== " ") return;
                event.preventDefault();
                pour(hand);
              }}
            >
              <rect x="-88" y="165" width="176" height="275" fill="#0000" />
              <g className={spilled && missed ? styles.shake : undefined}>
                <g transform={hand === "right" ? "scale(-1 1)" : undefined}>
                  <HandShape look={look} glow={next} />
                </g>
                {!solved &&
                  WET.slice(0, count).map(([x, y]) => (
                    <path
                      key={y}
                      d={DROP}
                      transform={`translate(${x} ${y})`}
                      fill="#5fb9e6"
                      stroke="#fff"
                      strokeWidth="1.5"
                    />
                  ))}
                {solved && <path className={styles.shine} d={SPARKLES} />}
                <rect
                  x="-46"
                  y="396"
                  width="92"
                  height="36"
                  rx="18"
                  fill="#fff"
                />
                {[0, 1, 2].map((i) => (
                  <path
                    key={i}
                    d={DROP}
                    transform={`translate(${(i - 1) * 27} 415) scale(1.25)`}
                    fill={i < count ? "#2f9fdb" : "#e8eff1"}
                    stroke={i < count ? "#17719f" : "#b5c6cc"}
                    strokeWidth="1.6"
                  />
                ))}
                {spilled &&
                  Array.from({ length: spill }, (_, i) => (
                    <g
                      key={`${spilled.id}-${i}`}
                      transform={`translate(${(i - 1) * 27} 415)`}
                    >
                      <path d={DROP} className={styles.spill} fill="#2f9fdb" />
                    </g>
                  ))}
              </g>
            </g>
          );
        })}

        {stream && (
          <g
            key={stream.id}
            className={styles.stream}
            transform={`translate(${middle[stream.hand]} 0)`}
          >
            <path pathLength="1" d="M0 112V214" strokeWidth="17" />
            <path pathLength="1" d="M0 200Q-24 214-25 352" strokeWidth="13" />
            <path pathLength="1" d="M0 200V358" strokeWidth="13" />
            <path pathLength="1" d="M0 200Q24 214 25 352" strokeWidth="13" />
          </g>
        )}
        <g
          data-testid="washing-cup"
          className={styles.cup}
          data-held={!!drag && !stream && !solved}
          style={{
            transform: `translate(${place.x}px, ${place.y}px) rotate(${place.turn}deg)`,
          }}
          onPointerDown={lift}
          onPointerMove={move}
          onPointerUp={release}
          onPointerCancel={release}
          onLostPointerCapture={release}
        >
          <circle r="60" fill="#0000" />
          <image
            href="/generated/art/object_natla.webp"
            x="-47"
            y="-43"
            width="94"
            height="86"
          />
        </g>
        {!touched && !solved && stage === 0 && (
          <g className={styles.finger}>
            <circle r="17" fill="#ffc23c" opacity=".5" />
            <path
              d="M-7 0a7 7 0 0 1 14 0V22q6-5 11 0q6-3 10 2q8-1 8 7V52q0 14-14 14H4Q-6 66-11 56L-22 38q0-9 9-6l6 6Z"
              fill="#fff"
              stroke="#16423f"
              strokeWidth="3"
              strokeLinejoin="round"
            />
          </g>
        )}
      </svg>
    </div>
  );
}

const SPARKLES =
  "M-52 200l4 10 10 4-10 4-4 10-4-10-10-4 10-4ZM50 176l5 12 12 5-12 5-5 12-5-12-12-5 12-5ZM44 330l4 9 9 4-9 4-4 9-4-9-9-4 9-4Z";

/** The back of a left hand, with its thumb on the right. A right hand is its mirror image. */
function HandShape({ look, glow }: { look: Look; glow: boolean }) {
  const shape = (color: string, extra: number) => (
    <g stroke={color} strokeLinecap="round" fill={color}>
      {FINGERS.map(([base, x, y]) => (
        <path key={x} d={`M${base} 268L${x} ${y}`} strokeWidth={18 + extra} />
      ))}
      <path d="M22 322L60 272" strokeWidth={20 + extra} />
      <rect
        x="-37"
        y="254"
        width="74"
        height="82"
        rx="24"
        strokeWidth={extra}
      />
      <path d="M0 320V390" strokeWidth={50 + extra} />
    </g>
  );
  return (
    <>
      {glow && <g className={styles.glow}>{shape("#ffb52e", 20)}</g>}
      {shape(look.edge, 5)}
      {shape(look.skin, 0)}
      <g fill="#fff" opacity=".6">
        {FINGERS.map(([, x, y]) => (
          <ellipse key={x} cx={x} cy={y} rx="5" ry="6" />
        ))}
        <ellipse
          cx="59"
          cy="273"
          rx="5"
          ry="6.5"
          transform="rotate(38 59 273)"
        />
      </g>
      <rect
        x="-52"
        y="376"
        width="104"
        height="80"
        rx="14"
        fill={look.sleeve}
      />
      <rect
        x="-52"
        y="376"
        width="104"
        height="13"
        rx="6.5"
        fill="#fff"
        opacity=".45"
      />
    </>
  );
}
