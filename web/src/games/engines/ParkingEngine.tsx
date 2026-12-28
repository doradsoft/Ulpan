"use client";

import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { type PointerEvent, useEffect, useMemo, useRef, useState } from "react";
import styles from "./Parking.module.css";
import {
  type Car,
  type ParkingData,
  dealParking,
  escaped,
  shortestPath,
  side,
  slideCar,
  travel,
} from "./parking";

const paints = [
  "#ef3637",
  "#ffca45",
  "#3cb7ed",
  "#7bcf55",
  "#a98ced",
  "#ff9147",
  "#27c8b6",
  "#e998bf",
  "#86a7d9",
  "#f2edc9",
  "#69cbd3",
  "#d09a69",
  "#b7d264",
];
const directions = [
  { key: "ArrowLeft", name: "שמאלה", sign: -1, angle: 180 },
  { key: "ArrowRight", name: "ימינה", sign: 1, angle: 0 },
  { key: "ArrowUp", name: "למעלה", sign: -1, angle: -90 },
  { key: "ArrowDown", name: "למטה", sign: 1, angle: 90 },
];

function Arrow({ angle = 0 }: { angle?: number }) {
  return (
    <svg aria-hidden="true" width="26" height="26" viewBox="0 0 32 32">
      <path
        d="M5 16h21M17 6l10 10-10 10"
        transform={`rotate(${angle} 16 16)`}
        stroke="currentColor"
        strokeWidth="5"
        fill="none"
        strokeLinecap="round"
        strokeLinejoin="round"
      />
    </svg>
  );
}

// Draw a right-facing car once, then rotate in physical space for a vertical lane.
function Vehicle({
  car: [, , length, vertical],
  paint,
}: { car: Car; paint: string }) {
  const w = 100 * length;
  return (
    <svg
      className={styles.vehicle}
      aria-hidden="true"
      viewBox={vertical ? `0 0 100 ${w}` : `0 0 ${w} 100`}
    >
      <g transform={vertical ? "translate(100 0) rotate(90)" : undefined}>
        <g fill="#162938">
          <rect x="32" y="6" width="35" height="88" rx="8" />
          <rect x={w - 67} y="6" width="35" height="88" rx="8" />
        </g>
        <rect
          x="7"
          y="11"
          width={w - 14}
          height="78"
          rx="23"
          fill={paint}
          stroke="#192e38"
          strokeWidth="3"
        />
        <path
          d={`M19 24Q21 17 35 17H${w - 31}q10 0 14 9`}
          stroke="#ffffff88"
          strokeWidth="6"
          strokeLinecap="round"
          fill="none"
        />
        <rect
          x="12"
          y="70"
          width={w - 24}
          height="17"
          rx="8"
          fill="#141d312c"
        />
        <rect x="28" y="19" width={w - 81} height="62" rx="14" fill="#18354b" />
        <path d={`M${w - 84} 21l24 8v42l-24 8 6-29Z`} fill="#6fb3ca" />
        <path d={`M${w - 72} 25l11 4v10l-14 20Z`} fill="#bfe9ee" />
        <path d="M34 31q4-7 14-6l-4 25 4 25q-10 1-14-6Z" fill="#5997b0" />
        <rect x="54" y="24" width={w - 139} height="52" rx="10" fill={paint} />
        <rect
          x="60"
          y="29"
          width={w - 151}
          height="38"
          rx="7"
          fill="#ffffff33"
        />
        {length === 3 && (
          <path
            d="M82 36v27m24-27v27m24-27v27m24-27v27"
            stroke="#24314138"
            strokeWidth="6"
            strokeLinecap="round"
          />
        )}
        <path
          d={`M${w - 44} 26l15 6m-15 42 15-6`}
          stroke="#ffffff77"
          strokeWidth="4"
          strokeLinecap="round"
        />
        <rect x={w - 22} y="22" width="10" height="17" rx="5" fill="#fff7af" />
        <rect x={w - 22} y="61" width="10" height="17" rx="5" fill="#fff7af" />
        <path
          d={`M${w - 13} 46v8`}
          stroke="#293948"
          strokeWidth="5"
          strokeLinecap="round"
        />
        <path
          d="M14 28v10m0 24v10"
          stroke="#96263b"
          strokeWidth="7"
          strokeLinecap="round"
        />
      </g>
    </svg>
  );
}

export default function ParkingEngine(props: GameEngineProps) {
  const [data, setData] = useState<ParkingData>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<ParkingData>("parking.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const lots = useMemo(
    () =>
      data &&
      DealHistory.dealFreshRounds(
        `PARKING:${props.level}`,
        (lot) => JSON.stringify(lot.cars),
        () => dealParking(data, props.level),
      ),
    [data, props.level, props.dealNonce],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!lots) return <p>טוענים את המשחק…</p>;
  return (
    <Lot
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      start={lots[props.stage].cars}
      total={lots.length}
    />
  );
}

interface Drag {
  id: number;
  index: number;
  origin: number;
  unit: number;
  min: number;
  max: number;
}

function Lot({
  start,
  total,
  configureStage,
  submitAnswer,
  solved,
  paused,
  hintActive,
  dismissHint,
}: GameEngineProps & { start: Car[]; total: number }) {
  const [history, setHistory] = useState([start]);
  const [selected, setSelected] = useState(0);
  const [shift, setShift] = useState(0);
  const drag = useRef<Drag | null>(null);
  const cars = history[history.length - 1];
  const hint = useMemo(
    () => (hintActive ? shortestPath(cars)?.[0] : undefined),
    [cars, hintActive],
  );
  const current = hint?.[0] ?? selected;
  const axes = cars[current][3] ? directions.slice(2) : directions.slice(0, 2);
  const guide = hint && axes.find((d) => d.sign === Math.sign(hint[1]));
  const { min, max } = travel(cars, current);
  const locked = solved || paused;

  useEffect(() => {
    configureStage({
      total,
      question: "פנו דרך למכונית האדומה",
      hasHint: true,
      hintDurationMs: 4200,
      source: "בחרו מכונית והזיזו אותה בגרירה או בחצים",
    });
  }, [configureStage, total]);

  function cancel() {
    drag.current = null;
    setShift(0);
  }
  useEffect(() => {
    if (locked || hintActive) cancel();
    window.addEventListener("blur", cancel);
    document.addEventListener("visibilitychange", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      document.removeEventListener("visibilitychange", cancel);
    };
  }, [locked, hintActive]);

  function move(index: number, distance: number) {
    if (locked) return;
    const next = slideCar(cars, index, distance);
    cancel();
    setSelected(index);
    if (next === cars) return;
    dismissHint();
    setHistory([...history, next]);
    if (escaped(next)) submitAnswer(true);
  }
  function select(index: number) {
    if (hint && hint[0] !== index) dismissHint();
    setSelected(index);
  }
  function grab(e: PointerEvent<HTMLButtonElement>, index: number) {
    if (locked || !e.isPrimary || e.button !== 0) return;
    select(index);
    const rect = e.currentTarget.getBoundingClientRect();
    const vertical = cars[index][3];
    e.currentTarget.setPointerCapture(e.pointerId);
    drag.current = {
      index,
      id: e.pointerId,
      origin: vertical ? e.clientY : e.clientX,
      unit: vertical ? rect.width : rect.height,
      ...travel(cars, index),
    };
  }
  function pull(e: PointerEvent<HTMLButtonElement>, release: boolean) {
    const held = drag.current;
    if (!held || held.id !== e.pointerId) return;
    const axis = cars[held.index][3] ? e.clientY : e.clientX;
    const amount = Math.max(
      held.min,
      Math.min(held.max, (axis - held.origin) / held.unit),
    );
    if (release) move(held.index, amount);
    else setShift(amount);
  }
  function rewind(all: boolean) {
    cancel();
    dismissHint();
    setHistory(all ? [start] : history.slice(0, -1));
    if (all) setSelected(0);
  }
  const percent = (value: number) => `${(100 * value) / side}%`;
  return (
    <div className={styles.layout} data-testid="parking">
      <div className={styles.road} dir="ltr">
        <div className={styles.lot} role="group" aria-label="חניון">
          <svg
            className={styles.markings}
            viewBox="0 0 600 600"
            aria-hidden="true"
          >
            <rect y="200" width="600" height="100" fill="#56bea942" />
            <path
              d="M100 0V600M200 0V600M300 0V600M400 0V600M500 0V600M0 100H600M0 200H600M0 300H600M0 400H600M0 500H600"
              fill="none"
              stroke="#ffffff80"
              strokeWidth="3"
              strokeDasharray="13 9"
            />
            {[50, 150, 250, 350, 450, 550].map((x) => (
              <path
                key={x}
                d={`M${x - 9} 229l22 21-22 21`}
                stroke="#94dfca"
                fill="none"
                strokeWidth="9"
                strokeLinecap="round"
                strokeLinejoin="round"
              />
            ))}
          </svg>
          {cars.map((car, i) => {
            const [x, y, length, vertical] = car;
            const offset = drag.current?.index === i ? shift : 0;
            return (
              <button
                key={i}
                type="button"
                data-car={i}
                data-x={x}
                data-y={y}
                data-vertical={vertical}
                data-hint={hint?.[0] === i || undefined}
                data-moving={!!offset || undefined}
                className={styles.car}
                disabled={locked}
                aria-pressed={i === current}
                aria-label={`${i === 0 ? "המכונית האדומה" : `מכונית ${i + 1}`}, שורה ${y + 1}, עמודה ${x + 1}, ${vertical ? "אנכית" : "אופקית"}`}
                style={{
                  left: percent(x + (vertical ? 0 : offset)),
                  top: percent(y + (vertical ? offset : 0)),
                  width: percent(vertical ? 1 : length),
                  height: percent(vertical ? length : 1),
                }}
                onClick={() => select(i)}
                onPointerDown={(e) => grab(e, i)}
                onPointerMove={(e) => pull(e, false)}
                onPointerUp={(e) => pull(e, true)}
                onPointerCancel={cancel}
                onLostPointerCapture={cancel}
                onKeyDown={(e) => {
                  if (!e.key.startsWith("Arrow")) return;
                  e.preventDefault();
                  const direction = (
                    vertical ? directions.slice(2) : directions.slice(0, 2)
                  ).find((d) => d.key === e.key);
                  if (direction) move(i, direction.sign);
                }}
              >
                <Vehicle car={car} paint={paints[i]} />
                {hint?.[0] === i && guide && (
                  <span className={styles.badge}>
                    <Arrow angle={guide.angle} />
                  </span>
                )}
              </button>
            );
          })}
        </div>
        <div className={styles.exit} role="img" aria-label="יציאה">
          <Arrow />
        </div>
      </div>
      <div className={styles.tools}>
        <span role="status" data-distance={hint?.[1]}>
          {solved
            ? "יצאתם מהחניון!"
            : hint && guide
              ? `${guide.name} · ${Math.abs(hint[1]) === 1 ? "משבצת אחת" : `${Math.abs(hint[1])} משבצות`}`
              : min === max
                ? "הדרך חסומה. בחרו מכונית אחרת"
                : "הזיזו מכונית בגרירה או בחצים"}
        </span>
        <div className={styles.controls} dir="ltr">
          {axes.map((d) => (
            <button
              key={d.key}
              type="button"
              dir="rtl"
              className={styles.direction}
              data-direction={d.key}
              data-guide={d === guide || undefined}
              disabled={locked || (d.sign < 0 ? min === 0 : max === 0)}
              onClick={() => move(current, d.sign)}
            >
              <Arrow angle={d.angle} />
              {d.name}
            </button>
          ))}
        </div>
        <span>מהלכים · {history.length - 1}</span>
        <div className={styles.controls}>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={locked || history.length === 1}
            onClick={() => rewind(false)}
          >
            ביטול מהלך
          </button>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={locked || history.length === 1}
            onClick={() => rewind(true)}
          >
            התחלה מחדש
          </button>
        </div>
      </div>
    </div>
  );
}
