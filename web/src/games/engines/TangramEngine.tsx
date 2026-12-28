"use client";

import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { type PointerEvent, useEffect, useMemo, useRef, useState } from "react";
import styles from "./Tangram.module.css";
import {
  type Point,
  type Puzzle,
  type Shape,
  type TangramData,
  type Tile,
  centroid,
  complete,
  contains,
  dealTangrams,
  offset,
  place,
  polygon,
  transformTile,
} from "./tangram";

const palette = [
  "#fcd462",
  "#e66c4a",
  "#71d3b1",
  "#9483cc",
  "#f090af",
  "#47a9ca",
  "#ffb33b",
];
const names = [
  "משולש גדול",
  "משולש גדול",
  "משולש בינוני",
  "משולש קטן",
  "משולש קטן",
  "ריבוע",
  "מקבילית",
];
const points = (shape: Shape) => shape.map((pt) => pt.join(",")).join(" ");

export default function TangramEngine(p: GameEngineProps) {
  const [data, setData] = useState<TangramData>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<TangramData>("tangram.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const puzzles = useMemo(
    () =>
      data &&
      DealHistory.dealFresh(
        `TANGRAM:${p.level}`,
        (rounds) => rounds.map((r) => r.target.name).join(","),
        () => dealTangrams(data, p.level),
      ),
    [data, p.level, p.dealNonce],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!puzzles) return <p>טוענים את המשחק…</p>;
  return (
    <Assembly
      key={`${p.level}:${p.dealNonce}:${p.stage}`}
      {...p}
      puzzle={puzzles[p.stage]}
      total={puzzles.length}
    />
  );
}

interface Drag {
  pointer: number;
  piece: number;
  start: Point;
  anchor: Point;
  moved: boolean;
}

interface Preview {
  piece: number;
  at?: Point;
  floating?: { left: number; top: number; unit: number };
}

function Assembly({
  puzzle,
  total,
  configureStage,
  solved,
  paused,
  hintActive,
  submitAnswer,
}: GameEngineProps & { puzzle: Puzzle; total: number }) {
  const [history, setHistory] = useState<Tile[][]>([puzzle.initial]);
  const tiles = history[history.length - 1];
  const [selected, select] = useState<number>();
  const [preview, show] = useState<Preview>();
  const svg = useRef<SVGSVGElement>(null);
  const drag = useRef<Drag | null>(null);
  const skipClick = useRef(false);
  const { target, shapes } = puzzle;
  const width = Math.max(...target.outline.map(([x]) => x));
  const height = Math.max(...target.outline.map(([, y]) => y));
  const poses = tiles.map((tile, i) => polygon(shapes[i], tile.pose));
  const count = tiles.filter((t) => t.at).length;

  useEffect(() => {
    configureStage({
      total,
      question: "הרכיבו את הצללית",
      hasHint: true,
      source: "גררו חלק לצללית או בחרו חלק וגעו במקום המתאים",
    });
  }, [total, configureStage]);

  function cancel() {
    drag.current = null;
    show(undefined);
  }
  useEffect(() => {
    if (paused) cancel();
    window.addEventListener("blur", cancel);
    document.addEventListener("visibilitychange", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      document.removeEventListener("visibilitychange", cancel);
    };
  }, [paused]);

  function choose(i: number | undefined) {
    show(undefined);
    select(i === selected ? undefined : i);
  }
  function commit(next: Tile[], focus?: number) {
    setHistory([...history, next]);
    select(focus);
    show(undefined);
  }
  function transform(operation: "turn" | "flip" | "lift") {
    if (selected === undefined || solved) return;
    commit(transformTile(tiles, selected, operation), selected);
  }
  function drop(i: number, at: Point) {
    const next = place(puzzle, tiles, i, at);
    if (!next) {
      select(i);
      submitAnswer(false);
      return;
    }
    commit(next);
    submitAnswer(true, { partial: !complete(puzzle, next) });
  }

  function position(clientX: number, clientY: number): Point | undefined {
    const board = svg.current!;
    const box = board.getBoundingClientRect();
    if (
      clientX < box.left ||
      clientY < box.top ||
      clientX > box.right ||
      clientY > box.bottom
    )
      return;
    const matrix = board.getScreenCTM();
    if (!matrix) return;
    const point = new DOMPoint(clientX, clientY).matrixTransform(
      matrix.inverse(),
    );
    return [point.x, point.y];
  }
  function pieceAt([x, y]: Point) {
    return tiles.findIndex(
      (tile, i) =>
        tile.at && contains(poses[i], x - tile.at[0], y - tile.at[1]),
    );
  }
  function snap([x, y]: Point, anchor: Point): Point {
    return [Math.round(x - anchor[0]), Math.round(y - anchor[1])];
  }

  function begin(event: PointerEvent<HTMLButtonElement>, id?: number) {
    skipClick.current = false;
    if (!event.isPrimary || event.button !== 0 || solved || paused) return;
    const { clientX, clientY, pointerId } = event;
    const point = position(clientX, clientY);
    const piece = id ?? (point ? pieceAt(point) : -1);
    if (piece < 0) return;
    const at = tiles[piece].at;
    const anchor: Point =
      point && at && id === undefined
        ? [point[0] - at[0], point[1] - at[1]]
        : centroid(poses[piece]);
    event.currentTarget.setPointerCapture(pointerId);
    drag.current = {
      pointer: pointerId,
      piece,
      start: [clientX, clientY],
      anchor,
      moved: false,
    };
  }
  function move(event: PointerEvent) {
    const grip = drag.current;
    if (!grip || grip.pointer !== event.pointerId) return;
    const { clientX, clientY } = event;
    if (
      !grip.moved &&
      Math.hypot(clientX - grip.start[0], clientY - grip.start[1]) < 7
    )
      return;
    grip.moved = true;
    skipClick.current = true;
    const point = position(clientX, clientY);
    const unit = svg.current!.getBoundingClientRect().width / (width + 2);
    show(
      point
        ? { piece: grip.piece, at: snap(point, grip.anchor) }
        : {
            piece: grip.piece,
            floating: {
              left: clientX - unit * grip.anchor[0],
              top: clientY - unit * grip.anchor[1],
              unit,
            },
          },
    );
  }
  function release(event: PointerEvent) {
    const grip = drag.current;
    if (!grip || grip.pointer !== event.pointerId) return;
    cancel();
    const point = position(event.clientX, event.clientY);
    if (grip.moved && point) drop(grip.piece, snap(point, grip.anchor));
  }
  const valid = preview?.at && place(puzzle, tiles, preview.piece, preview.at);
  const floating = preview?.floating;
  return (
    <div
      className={styles.game}
      data-testid="tangram"
      onPointerMove={move}
      onPointerUp={release}
      onPointerCancel={cancel}
      onLostPointerCapture={() => {
        if (drag.current) cancel();
      }}
      onClickCapture={(event) => {
        if (skipClick.current && event.detail > 0) {
          event.preventDefault();
          event.stopPropagation();
          skipClick.current = false;
        }
      }}
    >
      <div className={styles.work}>
        <strong>
          {target.name} · {count} מתוך 7
        </strong>
        <button
          type="button"
          className={styles.surface}
          disabled={solved}
          aria-label={`לוח הרכבה · ${target.name}`}
          onPointerDown={(e) => begin(e)}
          onKeyDown={(e) => {
            if (selected === undefined || !e.key.startsWith("Arrow")) return;
            e.preventDefault();
            const [x, y] = preview?.at ?? tiles[selected].at ?? [0, 0];
            const dx =
              Number(e.key === "ArrowRight") - Number(e.key === "ArrowLeft");
            const dy =
              Number(e.key === "ArrowDown") - Number(e.key === "ArrowUp");
            show({
              piece: selected,
              at: [
                Math.max(0, Math.min(width - 1, x + dx)),
                Math.max(0, Math.min(height - 1, y + dy)),
              ],
            });
          }}
          onClick={(e) => {
            if (e.detail === 0) {
              if (selected !== undefined) drop(selected, preview?.at ?? [0, 0]);
              return;
            }
            const point = position(e.clientX, e.clientY);
            if (!point) return;
            const hit = pieceAt(point);
            if (selected !== undefined)
              drop(selected, snap(point, centroid(poses[selected])));
            else if (hit >= 0) choose(hit);
          }}
        >
          <svg
            ref={svg}
            viewBox={`-1 -1 ${width + 2} ${height + 2}`}
            aria-hidden="true"
          >
            {Array.from({ length: (width + 1) * (height + 1) }, (_, i) => (
              <circle
                key={i}
                cx={i % (width + 1)}
                cy={Math.floor(i / (width + 1))}
                r=".045"
                fill="#89a7ac"
              />
            ))}
            <polygon
              className={styles.outline}
              points={points(target.outline)}
            />
            {tiles.map(
              (tile, i) =>
                tile.at && (
                  <polygon
                    key={i}
                    data-placed={i}
                    data-selected={selected === i}
                    opacity={preview?.piece === i ? 0.25 : 1}
                    className={styles.piece}
                    points={points(offset(poses[i], tile.at))}
                    fill={palette[i]}
                  />
                ),
            )}
            {hintActive &&
              target.solution.map(([x, y, k], i) => (
                <polygon
                  key={i}
                  data-seam={i}
                  points={points(polygon(shapes[i], k, [x, y]))}
                  className={styles.seam}
                />
              ))}
            {preview?.at && (
              <polygon
                data-preview={valid ? "valid" : "invalid"}
                className={styles.preview}
                fill={valid ? palette[preview.piece] : "#fd776a"}
                points={points(offset(poses[preview.piece], preview.at))}
              />
            )}
          </svg>
        </button>
      </div>
      {preview && floating && (
        <svg
          aria-hidden="true"
          data-drag-preview=""
          className={styles.ghost}
          style={{
            left: floating.left,
            top: floating.top,
            width: floating.unit * 4,
            height: floating.unit * 4,
          }}
          viewBox="0 0 4 4"
        >
          <polygon
            className={styles.piece}
            points={points(poses[preview.piece])}
            fill={palette[preview.piece]}
          />
        </svg>
      )}
      <div className={styles.tools}>
        <div className={styles.tray}>
          {tiles.map((tile, i) => {
            const [cx, cy] = centroid(poses[i]);
            return (
              <button
                key={i}
                type="button"
                data-testid={`tan-${i}`}
                disabled={solved}
                aria-label={`${i + 1} · ${names[i]}${tile.at ? " · הונח" : ""}`}
                aria-pressed={selected === i}
                data-fixed={!!tile.at}
                onClick={() => choose(i)}
                onPointerDown={(event) => begin(event, i)}
              >
                <svg viewBox="-3 -3 6 6" aria-hidden="true">
                  <polygon
                    points={points(offset(poses[i], [-cx, -cy]))}
                    className={styles.piece}
                    fill={palette[i]}
                  />
                </svg>
                <span>{tile.at ? "✓" : i + 1}</span>
              </button>
            );
          })}
        </div>
        <div className={styles.actions}>
          <button
            type="button"
            disabled={solved || selected === undefined}
            onClick={() => transform("turn")}
          >
            סיבוב ↻
          </button>
          <button
            type="button"
            disabled={solved || selected !== 6}
            onClick={() => transform("flip")}
          >
            היפוך ⇆
          </button>
          <button
            type="button"
            disabled={solved || selected === undefined || !tiles[selected].at}
            onClick={() => transform("lift")}
          >
            למגש
          </button>
          <button
            type="button"
            disabled={solved || history.length < 2}
            onClick={() => {
              setHistory(history.slice(0, -1));
              choose(undefined);
            }}
          >
            ביטול מהלך
          </button>
          <button
            type="button"
            disabled={solved || history.length < 2}
            onClick={() => commit(puzzle.initial)}
          >
            איפוס
          </button>
        </div>
      </div>
    </div>
  );
}
