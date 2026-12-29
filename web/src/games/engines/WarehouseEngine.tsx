"use client";

import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import {
  type PointerEvent,
  useCallback,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./Warehouse.module.css";
import type { Equipment } from "./services";
import {
  type Position,
  type Round,
  type Step,
  type WarehouseData,
  adjacent,
  dealWarehouse,
  delivered,
  directions,
  steps,
  swipe,
  walk,
  warehouseHint,
} from "./warehouse";

function Mover() {
  return (
    <svg className={styles.mover} viewBox="0 0 100 100" aria-hidden="true">
      <ellipse cx="50" cy="83" rx="39" ry="12" fill="#67462e4d" />
      <path
        d="M34 78v9m32-9v9"
        stroke="#493526"
        strokeWidth="19"
        strokeLinecap="round"
      />
      <rect
        x="6"
        y="43"
        width="88"
        height="31"
        rx="15"
        fill="#ffc18b"
        stroke="#80462a"
        strokeWidth="3"
      />
      <rect
        x="17"
        y="39"
        width="66"
        height="43"
        rx="14"
        fill="#218fc9"
        stroke="#154c76"
        strokeWidth="4"
      />
      <path d="M34 58v20m32-20v20" stroke="#beeafa" strokeWidth="6" />
      <circle
        cx="50"
        cy="38"
        r="30"
        fill="#ffce98"
        stroke="#713e22"
        strokeWidth="4"
      />
      <path
        d="M17 36C15-6 85-6 83 36L70 31Q50 21 30 31Z"
        fill="#ffbc32"
        stroke="#9c561d"
        strokeWidth="4"
      />
      <path
        d="M47 6q-4 9-2 17m-14-7-3 6"
        stroke="#fff8ab"
        strokeWidth="6"
        strokeLinecap="round"
      />
      <path
        d="M15 36Q50 22 85 36"
        fill="none"
        stroke="#c37816"
        strokeWidth="8"
        strokeLinecap="round"
      />
      <circle cx="38" cy="45" r="4" fill="#2a2e3e" />
      <circle cx="62" cy="45" r="4" fill="#2a2e3e" />
      <path
        d="M42 55q8 8 16 0"
        fill="none"
        stroke="#803e34"
        strokeWidth="3"
        strokeLinecap="round"
      />
    </svg>
  );
}

function Crate({ word, icon }: { word?: string; icon?: string }) {
  return (
    <span className={styles.crate}>
      <svg viewBox="0 0 100 100" aria-hidden="true">
        <rect
          x="5"
          y="6"
          width="90"
          height="90"
          rx="10"
          fill="#a65c2d"
          stroke="#623719"
          strokeWidth="5"
        />
        <rect
          x="10"
          y="9"
          width="80"
          height="75"
          rx="5"
          fill="#f3a348"
          stroke="#ffdc83"
          strokeWidth="5"
        />
        <path d="M17 33h66M17 57h66" stroke="#ba642b" strokeWidth="5" />
        <path d="M16 14l68 65M84 14 16 79" stroke="#ac5f24" strokeWidth="17" />
        <path d="M16 14l68 65M84 14 16 79" stroke="#ffd486" strokeWidth="10" />
        <path
          d="M16 14h1m66 0h1M16 79h1m66 0h1"
          stroke="#774122"
          strokeLinecap="round"
          strokeWidth="7"
        />
      </svg>
      {word && <b dir="rtl">{word}</b>}
      {icon && (
        <span aria-hidden="true" className={styles.icon}>
          {icon}
        </span>
      )}
    </span>
  );
}

export default function WarehouseEngine({
  equipment,
  ...props
}: GameEngineProps & {
  equipment?: Equipment[];
}) {
  const [data, setData] = useState<WarehouseData>();
  const [failed, setFailed] = useState(false);
  const [wordMode, setWordMode] = useState(false);
  useEffect(() => {
    loadGeneratedJson<WarehouseData>("warehouse.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const rounds = useMemo(
    () =>
      data &&
      DealHistory.dealFreshRounds(
        `${props.card.id}:${props.level}`,
        (r) => JSON.stringify(r.board.rows) + r.board.boxes,
        () => dealWarehouse(data, props.level, equipment),
      ),
    [data, props.card.id, props.level, props.dealNonce, equipment],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את המחסן. נסו לרענן את הדף.</p>;
  if (!rounds) return <p>טוענים את המחסן…</p>;
  return (
    <Warehouse
      key={`${props.level}:${props.stage}:${props.dealNonce}:${wordMode}`}
      {...props}
      wordMode={wordMode}
      toggle={() => {
        props.dismissHint();
        setWordMode(!wordMode);
      }}
      round={rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Warehouse({
  round,
  total,
  wordMode,
  toggle,
  configureStage,
  submitAnswer,
  solved,
  hintActive,
  dismissHint,
  paused,
  reader,
}: GameEngineProps & {
  round: Round;
  total: number;
  wordMode: boolean;
  toggle: () => void;
}) {
  const { board, verse, holes, cargo } = round;
  const words = wordMode ? round.words : undefined;
  const labels = useMemo(
    () => cargo?.map((item) => item.shelf) ?? words,
    [cargo, words],
  );
  const width = board.rows[0].length;
  const [history, setHistory] = useState<Position[]>([board]);
  const state = history[history.length - 1];
  const gesture = useRef<{ x: number; y: number; id: number } | null>(null);
  const swiped = useRef(false);
  const hint = useMemo(
    () => (hintActive ? warehouseHint(board, state, labels) : undefined),
    [hintActive, board, state, labels],
  );
  const locked = solved || paused;

  useEffect(() => {
    configureStage({
      total,
      question: cargo ? "דחפו כל ארגז למדף המתאים" : "דחפו את הארגזים למקום",
      source: wordMode ? verse.source : "הזיזו את הדמות צעד אחד בכל פעם",
      hasHint: true,
      hintDurationMs: 4200,
    });
  }, [configureStage, total, verse.source, wordMode, cargo]);

  const move = useCallback(
    (direction: Step) => {
      if (locked) return;
      const next = walk(board, state, direction);
      if (next === state) return;
      dismissHint();
      setHistory([...history, next]);
      if (delivered(board, next, labels)) submitAnswer(true);
    },
    [locked, board, state, dismissHint, history, labels, submitAnswer],
  );

  useEffect(() => {
    if (locked) return;
    function press(e: KeyboardEvent) {
      if (
        e.altKey ||
        e.ctrlKey ||
        e.metaKey ||
        (e.target instanceof Element && e.target.closest("dialog"))
      )
        return;
      const d = directions.find((k) => steps[k].key === e.key);
      if (!d) return;
      e.preventDefault();
      move(d);
    }
    window.addEventListener("keydown", press);
    return () => window.removeEventListener("keydown", press);
  }, [move, locked]);

  function start(e: PointerEvent<HTMLDivElement>) {
    if (!e.isPrimary || e.button !== 0 || locked) return;
    swiped.current = false;
    gesture.current = { x: e.clientX, y: e.clientY, id: e.pointerId };
    const target = (e.target as Element).closest("button") ?? e.currentTarget;
    target.setPointerCapture(e.pointerId);
  }
  function release(e: PointerEvent<HTMLDivElement>) {
    const held = gesture.current;
    if (!held || held.id !== e.pointerId) return;
    gesture.current = null;
    const dx = e.clientX - held.x;
    const dy = e.clientY - held.y;
    const threshold =
      (e.currentTarget.getBoundingClientRect().width / width) * 0.35;
    swiped.current = Math.hypot(dx, dy) >= threshold;
    const d = swipe(dx, dy, threshold);
    if (d) move(d);
  }

  function rewind(reset: boolean) {
    dismissHint();
    setHistory(reset ? [board] : history.slice(0, -1));
  }

  return (
    <div className={styles.layout} data-testid="warehouse">
      {cargo ? (
        <div className={styles.legend} data-testid="depot-key">
          {cargo.map((item, i) => {
            const actual = state.boxes.indexOf(board.targets[i]);
            return (
              <button
                type="button"
                key={item.shelf}
                data-correct={actual < 0 ? undefined : actual === i}
                onClick={() =>
                  reader.speakText(item.name, { followUps: [item.shelf] })
                }
              >
                <span aria-hidden="true">{item.icon}</span>
                <strong>{item.name}</strong>
                <span>
                  <b>{i + 1}</b> {item.shelf}
                </span>
              </button>
            );
          })}
        </div>
      ) : (
        <button
          type="button"
          role="switch"
          aria-checked={wordMode}
          className={styles.toggle}
          onClick={toggle}
          disabled={locked}
        >
          <span aria-hidden="true" /> השלמת מילים
        </button>
      )}
      <div className={styles.stage}>
        {words && (
          <div className={styles.verse} dir="rtl" data-testid="warehouse-verse">
            <strong>{verse.source}</strong>
            <div>
              {verse.words.map((word, i) => {
                const gap = holes.indexOf(i);
                if (gap < 0) return <span key={i}>{word} </span>;
                const actual = words[state.boxes.indexOf(board.targets[gap])];
                return (
                  <span
                    key={i}
                    data-gap={gap + 1}
                    data-correct={actual ? actual === word : undefined}
                  >
                    <small>{gap + 1}</small>
                    {actual ?? "___"}
                    {actual && <span>{actual === word ? "✓" : "×"}</span>}
                  </span>
                );
              })}
            </div>
          </div>
        )}
        <div
          className={styles.board}
          data-testid="warehouse-grid"
          dir="ltr"
          role="group"
          aria-label="מחסן"
          style={{ gridTemplateColumns: `repeat(${width},1fr)` }}
          onPointerDown={start}
          onPointerUp={release}
          onPointerCancel={() => {
            gesture.current = null;
          }}
        >
          {board.rows
            .join("")
            .split("")
            .map((kind, at) => {
              if (kind === "#") return <div key={at} className={styles.wall} />;
              const box = state.boxes.indexOf(at);
              const target = board.targets.indexOf(at);
              const player = at === state.player;
              const d = adjacent(state.player, at, width);
              const canMove = d && walk(board, state, d) !== state;
              const matched =
                target >= 0 && box >= 0
                  ? !labels || labels[target] === labels[box]
                  : undefined;
              const covered = box >= 0 || player;
              const name = player
                ? "דמות"
                : box >= 0
                  ? `ארגז ${cargo?.[box]?.name ?? words?.[box] ?? ""}`
                  : "משבצת";
              const shelf = cargo?.[target]?.shelf;
              return (
                <button
                  key={at}
                  type="button"
                  className={styles.cell}
                  data-cell={at}
                  data-box={box >= 0 ? box : undefined}
                  data-player={player || undefined}
                  data-correct={matched}
                  data-target={target >= 0 ? target + 1 : undefined}
                  data-hint={(d && d === hint) || undefined}
                  aria-label={`${name}${target >= 0 ? `, מקום ${target + 1}` : ""}${shelf ? `, ${shelf}` : ""}${d ? `, ${steps[d].label}` : ""}`}
                  aria-disabled={locked || !canMove}
                  tabIndex={canMove ? 0 : -1}
                  onClick={(e) => {
                    if (swiped.current && e.detail !== 0) return;
                    const spoken = cargo?.[box]?.name ?? shelf;
                    if (spoken && !locked) reader.speakText(spoken);
                    if (d) move(d);
                  }}
                >
                  {player && <Mover />}
                  {box >= 0 && (
                    <Crate word={words?.[box]} icon={cargo?.[box]?.icon} />
                  )}
                  {target >= 0 && (
                    <span className={covered ? styles.marker : styles.target}>
                      {labels ? target + 1 : matched ? "✓" : "✦"}
                    </span>
                  )}
                </button>
              );
            })}
        </div>
      </div>
      <div className={styles.tools}>
        <span role="status">
          {solved
            ? "כל הכבוד!"
            : hint === "undo"
              ? "חזרו מהלך אחד"
              : hint
                ? `צעד אחד ${steps[hint].label}`
                : cargo
                  ? "התאימו את הציוד למדפים הממוספרים"
                  : words
                    ? "התאימו כל מילה למקום הממוספר"
                    : "הזיזו את הדמות צעד אחד בכל פעם"}
        </span>
        <div className={styles.pad} dir="ltr">
          {directions.map((d) => (
            <button
              key={d}
              type="button"
              aria-label={steps[d].label}
              data-direction={d}
              data-hint={hint === d || undefined}
              style={{
                gridColumn: 2 + steps[d].dx,
                gridRow: d === "U" ? 1 : 2,
              }}
              disabled={locked || walk(board, state, d) === state}
              onClick={() => move(d)}
            >
              <svg
                aria-hidden="true"
                width="26"
                height="26"
                viewBox="0 0 32 32"
              >
                <path
                  d="M5 16h21M17 6l10 10-10 10"
                  transform={`rotate(${directions.indexOf(d) * 90} 16 16)`}
                  stroke="currentColor"
                  strokeWidth="5"
                  fill="none"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              </svg>
            </button>
          ))}
        </div>
        <div className={styles.controls}>
          <button
            className="icon-pill-btn"
            type="button"
            disabled={locked || history.length === 1}
            data-hint={hint === "undo" || undefined}
            onClick={() => rewind(false)}
          >
            ביטול מהלך
          </button>
          <button
            className="icon-pill-btn"
            type="button"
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
