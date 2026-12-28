"use client";

import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import {
  type CSSProperties,
  type PointerEvent,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./BlockModels.module.css";
import {
  type Block,
  type Model,
  blockColors,
  dealModels,
  fits,
  footprint,
  oriented,
  turn,
} from "./blockModels";
import { drag } from "./drag";

export default function BlockModelsEngine(p: GameEngineProps) {
  const models = useMemo(
    () =>
      DealHistory.dealFresh(
        `BLOCK_MODELS:${p.level}`,
        (deal) => deal[0].colors.join(),
        () => dealModels(p.level),
      ),
    [p.level, p.dealNonce],
  );
  return (
    <Build
      key={`${p.level}:${p.dealNonce}:${p.stage}`}
      {...p}
      model={models[p.stage]}
    />
  );
}

// All three representations use the same exposed-edge rule. Adjacent squares
// in a single block have a fine grid line, with a dark edge around the block.
function paint(
  size: number,
  at: number,
  color: number,
  member: (cell: number) => boolean,
): CSSProperties {
  const edge = (inside: boolean) =>
    inside ? "1px solid #ffffff62" : "2px solid #253e4a";
  return {
    backgroundColor: blockColors[color][1],
    borderTop: edge(member(at - size)),
    borderRight: edge((at + 1) % size !== 0 && member(at + 1)),
    borderBottom: edge(member(at + size)),
    borderLeft: edge(at % size !== 0 && member(at - 1)),
  };
}

function Shape({ piece, size }: { piece: Block; size: number }) {
  const w = 1 + Math.max(...piece.cells.map((c) => c % size));
  const h = 1 + Math.floor(Math.max(...piece.cells) / size);
  return (
    <span
      className={styles.shape}
      data-block-shape=""
      aria-hidden="true"
      style={{
        gridTemplateColumns: `repeat(${w}, 1fr)`,
        gridTemplateRows: `repeat(${h},1fr)`,
        width: `${(w / Math.max(w, h)) * 100}%`,
        height: `${(h / Math.max(w, h)) * 100}%`,
      }}
    >
      {piece.cells.map((at) => (
        <span
          key={at}
          data-square={at}
          style={{
            ...paint(size, at, piece.color, (c) => piece.cells.includes(c)),
            gridColumn: (at % size) + 1,
            gridRow: Math.floor(at / size) + 1,
          }}
        />
      ))}
    </span>
  );
}

// Preserve the grabbed square even when a finger first lands on a gap in an L.
function grab(event: PointerEvent<HTMLButtonElement>) {
  const art =
    event.currentTarget.querySelector<HTMLElement>("[data-block-shape]")!;
  const box = art.getBoundingClientRect();
  let closest = Number.POSITIVE_INFINITY;
  for (const square of art.querySelectorAll<HTMLElement>("[data-square]")) {
    const rect = square.getBoundingClientRect();
    const x = rect.left + rect.width / 2;
    const y = rect.top + rect.height / 2;
    const distance = Math.hypot(event.clientX - x, event.clientY - y);
    if (distance >= closest) continue;
    closest = distance;
    event.currentTarget.dataset.handle = square.dataset.square;
    art.style.setProperty("--dx", `${box.left + box.width / 2 - x}px`);
    art.style.setProperty("--dy", `${box.top + box.height / 2 - y}px`);
  }
}

function Build(p: GameEngineProps & { model: Model }) {
  const { model, solved, hintActive, configureStage } = p;
  const { size, colors } = model;
  const root = useRef<HTMLDivElement>(null);
  const [pieces, setPieces] = useState(model.pieces);
  const [placed, setPlaced] = useState<Set<number>>(() => new Set());
  const [selected, select] = useState<number>();
  const [miss, setMiss] = useState<{ at: number }>();
  const [hover, setHover] = useState<{
    color: number;
    at: number;
    handle: number;
  }>();
  const chosen = pieces.find((piece) => piece.color === selected);
  const hint = hintActive
    ? (chosen ?? pieces.find((piece) => !placed.has(piece.color)))
    : undefined;
  const mustTurn = !!hint && !oriented(model, hint);
  const moving = pieces.find((piece) => piece.color === hover?.color);
  const preview =
    hover && moving ? footprint(model, moving, hover.at, hover.handle) : [];

  useEffect(() => {
    if (!solved)
      configureStage({
        total: 4,
        question: "בנו כמו בדגם",
        hasHint: true,
        source: mustTurn
          ? "סובבו את החלק המסומן עד שיתאים לדגם"
          : chosen
            ? "געו במקום המתאים בלוח"
            : "גררו חלק אל הלוח או בחרו חלק ואז מקום",
      });
  }, [configureStage, solved, mustTurn, chosen]);

  // The shared drag helper also moves its hover marker during auto-scroll and
  // clears it on cancellation. Observe that marker rather than re-hit-testing.
  useEffect(() => {
    const board = root.current!;
    const observer = new MutationObserver(() => {
      const slot = board.querySelector<HTMLElement>("[data-over]");
      const from = board.querySelector<HTMLElement>("[data-dragging]");
      setHover(
        slot && from
          ? {
              color: Number(from.dataset.color),
              at: Number(slot.dataset.destination),
              handle: Number(from.dataset.handle),
            }
          : undefined,
      );
    });
    observer.observe(board, {
      subtree: true,
      attributes: true,
      attributeFilter: ["data-over", "data-dragging"],
    });
    return () => observer.disconnect();
  }, []);

  useEffect(() => {
    if (!miss) return;
    const timer = window.setTimeout(() => setMiss(undefined), 750);
    return () => window.clearTimeout(timer);
  }, [miss]);

  function choose(piece: Block) {
    if (solved || placed.has(piece.color)) return;
    setMiss(undefined);
    select(selected === piece.color ? undefined : piece.color);
  }
  function rotate() {
    if (!chosen || solved || size === 3) return;
    setMiss(undefined);
    setPieces(
      pieces.map((piece) =>
        piece === chosen ? { ...piece, cells: turn(piece.cells, size) } : piece,
      ),
    );
  }
  function place(piece: Block | undefined, at: number) {
    if (!piece || solved || placed.has(piece.color) || placed.has(colors[at]))
      return;
    if (!fits(model, piece, at, placed)) {
      select(piece.color);
      setMiss({ at });
      p.submitAnswer(false);
      return;
    }
    setMiss(undefined);
    select(undefined);
    const next = new Set(placed).add(piece.color);
    setPlaced(next);
    p.submitAnswer(true, { partial: next.size !== pieces.length });
  }
  useEffect(() => {
    if (solved || p.paused) return;
    function key(event: KeyboardEvent) {
      if (event.altKey || event.metaKey || event.ctrlKey || event.repeat)
        return;
      const piece = pieces[Number(event.key) - 1];
      if (piece) choose(piece);
    }
    window.addEventListener("keydown", key);
    return () => window.removeEventListener("keydown", key);
  }, [pieces, placed, selected, solved, p.paused]);

  const border = (at: number) =>
    paint(size, at, colors[at], (i) => colors[i] === colors[at]);
  const position = (at: number) =>
    `שורה ${Math.floor(at / size) + 1}, עמודה ${(at % size) + 1}`;
  return (
    <div
      data-drop-board=""
      data-testid="block-models"
      ref={root}
      className={styles.board}
      style={{ "--size": size, "--count": pieces.length } as CSSProperties}
    >
      <div className={styles.reference}>
        <strong>הדגם</strong>
        <div className={styles.grid} role="group" aria-label="הדגם">
          {colors.map((color, at) => (
            <span
              key={at}
              data-model-cell={at}
              data-color={color}
              style={border(at)}
              role="img"
              aria-label={`${position(at)} · ${blockColors[color][0]}`}
            />
          ))}
        </div>
        {size > 3 && (
          <button
            type="button"
            className={styles.rotate}
            disabled={!chosen || solved}
            onClick={rotate}
            data-hint={mustTurn || undefined}
          >
            <span aria-hidden="true">↻</span> סיבוב
          </button>
        )}
      </div>
      <div className={styles.work}>
        <strong>
          הלוח שלי · {placed.size} מתוך {pieces.length}
        </strong>
        <div className={styles.grid} role="group" aria-label="לוח הרכבה">
          {colors.map((color, at) => {
            const filled = placed.has(color);
            const accent = preview.includes(at)
              ? moving
              : hint?.color === color
                ? hint
                : undefined;
            return (
              <button
                key={at}
                type="button"
                data-destination={filled ? undefined : at}
                data-placed={filled ? color : undefined}
                data-miss={miss?.at === at || undefined}
                data-hint={hint?.color === color || undefined}
                data-preview={preview.includes(at) || undefined}
                aria-label={
                  filled
                    ? `${position(at)} · ${blockColors[color][0]}`
                    : position(at)
                }
                disabled={filled || solved}
                style={
                  filled
                    ? border(at)
                    : accent
                      ? { backgroundColor: blockColors[accent.color][1] }
                      : undefined
                }
                onClick={() => place(chosen, at)}
              />
            );
          })}
        </div>
      </div>
      <div className={styles.tray} data-size={size}>
        {pieces.map((piece, i) => {
          const fixed = placed.has(piece.color);
          return fixed ? (
            <span key={piece.color} aria-hidden="true" className={styles.slot}>
              ✓
            </span>
          ) : (
            <button
              key={piece.color}
              type="button"
              data-color={piece.color}
              aria-label={`${i + 1} · חלק ${blockColors[piece.color][0]}`}
              aria-pressed={selected === piece.color}
              data-hint={hint === piece || undefined}
              disabled={solved}
              onClick={() => choose(piece)}
              onPointerDownCapture={grab}
              {...drag((id) => place(piece, Number(id)), "[data-block-shape]")}
            >
              <Shape piece={piece} size={size} />
              <b>{i + 1}</b>
            </button>
          );
        })}
      </div>
    </div>
  );
}
