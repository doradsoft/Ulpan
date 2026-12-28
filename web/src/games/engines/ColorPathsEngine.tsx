"use client";

import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import {
  type KeyboardEvent,
  type PointerEvent,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./ColorPaths.module.css";
import {
  type ColorBoard,
  type ColorPathsData,
  type Drawing,
  blankDrawing,
  dealColorPaths,
  endpoint,
  hintPair,
  progress,
  tap,
  trace,
} from "./colorPaths";

const palette = [
  {
    label: "כוכב צהוב",
    color: "#ffcb45",
    mark: "M20 5 24 15 35 15 26 22 30 33 20 26 10 33 14 22 5 15 16 15Z",
  },
  {
    label: "לב ורוד",
    color: "#ff7a94",
    mark: "M20 33 8 21C-2 10 12 1 20 12 28 1 42 10 32 21Z",
  },
  { label: "מעוין תכול", color: "#62cdfb", mark: "M20 5 34 20 20 35 6 20Z" },
  { label: "משולש ירוק", color: "#75e7a9", mark: "M20 6 35 32H5Z" },
  { label: "ריבוע סגול", color: "#c2a5ff", mark: "M9 9H31V31H9Z" },
];

export default function ColorPathsEngine(props: GameEngineProps) {
  const [data, setData] = useState<ColorPathsData>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<ColorPathsData>("color_paths.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const rounds = useMemo(
    () =>
      data &&
      DealHistory.dealFreshRounds(
        `COLOR_PATHS:${props.level}`,
        (r) => JSON.stringify(r.board.paths),
        () => dealColorPaths(data, props.level),
      ),
    [data, props.level, props.dealNonce],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!rounds) return <p>טוענים את המשחק…</p>;
  return (
    <Paths
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      {...rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Paths({
  board,
  colors,
  total,
  configureStage,
  solved,
  paused,
  submitAnswer,
  hintActive,
  dismissHint,
}: GameEngineProps & { board: ColorBoard; colors: number[]; total: number }) {
  const { size, paths } = board;
  const [history, setHistory] = useState<Drawing[]>(() => [
    blankDrawing(board),
  ]);
  const [draft, setDraft] = useState<Drawing>();
  const stroke = useRef<{ pointer: number; drawing: Drawing } | null>(null);
  const current = history[history.length - 1];
  const visible = draft ?? current;
  const { connected, gaps } = progress(board, visible);
  const hint = hintActive ? hintPair(board, visible) : -1;
  const tip = visible.routes[visible.active]?.at(-1);
  const locked = solved || paused;
  const paint = (id: number) => palette[colors[id]];
  const points = (route: number[]) =>
    route
      .map(
        (at) => `${(at % size) * 100 + 50},${Math.floor(at / size) * 100 + 50}`,
      )
      .join(" ");

  useEffect(() => {
    configureStage({
      total,
      question: "חברו זוגות ומלאו את הלוח",
      source: "חברו סימנים זהים בגרירה או בלחיצה על משבצות סמוכות",
      hasHint: true,
      hintDurationMs: 4200,
    });
  }, [configureStage, total]);

  function cancel() {
    stroke.current = null;
    setDraft(undefined);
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

  function commit(next: Drawing) {
    if (locked || next === current) return;
    dismissHint();
    setHistory([...history, next]);
    if (progress(board, next).solved) submitAnswer(true);
  }

  function cellAt(e: PointerEvent<HTMLDivElement>) {
    const rect = e.currentTarget.getBoundingClientRect();
    const x = Math.floor(((e.clientX - rect.left) * size) / rect.width);
    const y = Math.floor(((e.clientY - rect.top) * size) / rect.height);
    return x < 0 || x >= size || y < 0 || y >= size ? -1 : y * size + x;
  }

  function begin(e: PointerEvent<HTMLDivElement>) {
    if (!e.isPrimary || e.button !== 0 || locked) return;
    const drawing = tap(board, current, cellAt(e));
    if (drawing === current) return;
    dismissHint();
    e.currentTarget.setPointerCapture(e.pointerId);
    stroke.current = { pointer: e.pointerId, drawing };
    setDraft(drawing);
  }

  // Keep the live gesture in a ref so fast moves use the last sample even
  // when several pointer events arrive before React has painted another frame.
  function follow(e: PointerEvent<HTMLDivElement>, finish: boolean) {
    const held = stroke.current;
    if (!held || e.pointerId !== held.pointer) return;
    const to = cellAt(e);
    held.drawing = trace(board, held.drawing, to);
    if (!finish) {
      setDraft(held.drawing);
      return;
    }
    cancel();
    if (to >= 0) commit(held.drawing);
  }

  function rewind(reset: boolean) {
    cancel();
    dismissHint();
    setHistory(reset ? history.slice(0, 1) : history.slice(0, -1));
  }

  function focusNeighbor(e: KeyboardEvent<HTMLButtonElement>, at: number) {
    const dx = Number(e.key === "ArrowRight") - Number(e.key === "ArrowLeft");
    const dy = Number(e.key === "ArrowDown") - Number(e.key === "ArrowUp");
    if (!dx && !dy) return;
    e.preventDefault();
    if ((at % size) + dx < 0 || (at % size) + dx >= size) return;
    e.currentTarget.parentElement
      ?.querySelector<HTMLButtonElement>(`[data-cell="${at + dy * size + dx}"]`)
      ?.focus();
  }

  return (
    <div className={styles.layout} data-testid="color-paths">
      <div className={styles.frame}>
        <div
          role="group"
          aria-label="לוח שבילי צבע"
          className={styles.board}
          dir="ltr"
          style={{ gridTemplateColumns: `repeat(${size},1fr)` }}
          onPointerDown={begin}
          onPointerMove={(e) => follow(e, false)}
          onPointerUp={(e) => follow(e, true)}
          onPointerCancel={cancel}
          onLostPointerCapture={cancel}
        >
          <svg
            aria-hidden="true"
            className={styles.pipes}
            viewBox={`0 0 ${size * 100} ${size * 100}`}
            fill="none"
            strokeLinecap="round"
            strokeLinejoin="round"
          >
            {visible.routes.map(
              (route, i) =>
                route.length > 1 && (
                  <g key={i}>
                    <polyline
                      points={points(route)}
                      stroke="#081e37"
                      strokeWidth="37"
                    />
                    <polyline
                      data-route={i}
                      points={points(route)}
                      stroke={paint(i).color}
                      strokeWidth="31"
                    />
                    <polyline
                      points={points(route)}
                      stroke="#ffffff40"
                      strokeWidth="7"
                      transform="translate(-2 -5)"
                    />
                  </g>
                ),
            )}
            {hint >= 0 && (
              <g>
                <polyline
                  points={points(paths[hint])}
                  stroke="#112438"
                  strokeWidth="28"
                />
                <polyline
                  data-example={hint}
                  points={points(paths[hint])}
                  stroke={paint(hint).color}
                  strokeWidth="17"
                  strokeDasharray="17 22"
                />
              </g>
            )}
          </svg>
          {Array.from({ length: size * size }, (_, at) => {
            const dot = endpoint(board, at);
            const owner =
              dot >= 0 ? dot : visible.routes.findIndex((r) => r.includes(at));
            const name = owner >= 0 ? paint(owner).label : "משבצת ריקה";
            return (
              <button
                key={at}
                type="button"
                className={styles.cell}
                data-cell={at}
                data-dot={dot >= 0 ? dot : undefined}
                data-gap={gaps.includes(at) || undefined}
                data-tip={tip === at || undefined}
                disabled={locked}
                aria-label={`${dot >= 0 ? "נקודה" : owner >= 0 ? "שביל" : ""} ${name}, שורה ${1 + Math.floor(at / size)}, עמודה ${1 + (at % size)}`}
                onKeyDown={(e) => focusNeighbor(e, at)}
                onClick={(e) => {
                  if (e.detail === 0) commit(tap(board, current, at));
                }}
              >
                {dot >= 0 && (
                  <svg
                    className={styles.dot}
                    aria-hidden="true"
                    viewBox="0 0 46 46"
                  >
                    <circle
                      cx="23"
                      cy="23"
                      r="21"
                      fill={paint(dot).color}
                      stroke="#152735"
                      strokeWidth="2"
                    />
                    <circle
                      cx="23"
                      cy="23"
                      r="18"
                      fill="none"
                      stroke="#ffffff85"
                      strokeWidth="1.5"
                    />
                    <path
                      d={paint(dot).mark}
                      transform="translate(3 3)"
                      fill="#152f40"
                    />
                  </svg>
                )}
              </button>
            );
          })}
        </div>
      </div>
      <div className={styles.tools}>
        <strong>
          זוגות מחוברים · {connected} מתוך {paths.length}
        </strong>
        <span role="status">
          {solved
            ? "מילאתם את הלוח!"
            : hint >= 0
              ? `דוגמה למסלול · ${paint(hint).label}`
              : gaps.length
                ? "מלאו גם את המשבצות המסומנות"
                : "גררו בין סימנים זהים או הקישו על משבצות סמוכות"}
        </span>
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
