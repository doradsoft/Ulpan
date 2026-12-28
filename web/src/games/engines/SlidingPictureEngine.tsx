"use client";

import { DealHistory } from "@/core/dealHistory";
import {
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { type PointerEvent, useEffect, useRef, useState } from "react";
import { PaintingCaption } from "./Painting";
import styles from "./SlidingPicture.module.css";
import { type SceneData, pickSeasonalScenes } from "./paintings";
import {
  dragDistance,
  neighbors,
  restored,
  scramble,
  slide,
  tileCrop,
} from "./slidingPicture";

interface Deal {
  scene: SceneData;
  tiles: number[];
  size: number;
}

export default function SlidingPictureEngine(props: GameEngineProps) {
  return <Session key={`${props.level}:${props.dealNonce}`} {...props} />;
}

function Session(props: GameEngineProps) {
  const { today, level, stage } = props;
  const [rounds, setRounds] = useState<Deal[]>([]);
  const [failed, setFailed] = useState(false);

  useEffect(() => {
    let current = true;
    loadGeneratedJson<VisualCurriculumJson>("visual.json")
      .then((library) => {
        if (!current) return;
        const scenes = DealHistory.dealFreshRounds(
          `SLIDING_PICTURE:${level}`,
          (s) => s.image,
          () => pickSeasonalScenes(library.scenes, today),
        );
        setRounds(
          scenes.map((scene) => {
            const { tiles, size } = scramble(level);
            return { scene, tiles, size };
          }),
        );
      })
      .catch(() => {
        if (current) setFailed(true);
      });
    return () => {
      current = false;
    };
  }, [today, level]);

  if (failed)
    return <p role="alert">לא ניתן לטעון את התמונות. נסו לרענן את הדף.</p>;
  if (!rounds[stage]) return <p>טוענים את התמונה…</p>;
  return <Picture key={stage} {...props} deal={rounds[stage]} />;
}

interface Grip {
  id: number;
  x: number;
  y: number;
  at: number;
  unit: number;
}

function Picture({
  deal,
  configureStage,
  hintActive,
  dismissHint,
  submitAnswer,
  solved,
  paused,
}: GameEngineProps & { deal: Deal }) {
  const { scene, size } = deal;
  const src = `/generated/art/${scene.image}.webp`;
  const [history, setHistory] = useState([deal.tiles]);
  const tiles = history[history.length - 1];
  const blank = tiles.indexOf(tiles.length - 1);
  const available = neighbors(size, blank);
  const grip = useRef<Grip | null>(null);
  const dragged = useRef(false);
  const [pull, setPull] = useState<{ at: number; fraction: number }>();
  const board = useRef<HTMLDivElement>(null);
  const locked = solved || paused || hintActive;

  useEffect(() => {
    configureStage({
      total: 3,
      question: "השלימו את התמונה",
      source: "הזיזו אריח סמוך אל המשבצת הריקה",
      hasHint: true,
      hintDurationMs: 3200,
    });
  }, [configureStage]);

  function cancel() {
    grip.current = null;
    setPull(undefined);
  }
  useEffect(() => {
    if (locked) cancel();
    window.addEventListener("blur", cancel);
    document.addEventListener("visibilitychange", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      document.removeEventListener("visibilitychange", cancel);
    };
  }, [locked]);

  function move(at: number) {
    if (locked) return;
    const next = slide(tiles, size, at);
    if (next === tiles) return;
    setHistory([...history, next]);
    if (restored(next)) submitAnswer(true, { explanation: scene.story });
  }

  function start(event: PointerEvent<HTMLButtonElement>, at: number) {
    if (
      locked ||
      !event.isPrimary ||
      event.button !== 0 ||
      !available.includes(at)
    )
      return;
    dragged.current = false;
    event.currentTarget.setPointerCapture(event.pointerId);
    grip.current = {
      id: event.pointerId,
      x: event.clientX,
      y: event.clientY,
      at,
      unit: event.currentTarget.getBoundingClientRect().width,
    };
  }
  function progress(event: PointerEvent<HTMLButtonElement>, held: Grip) {
    const dx = event.clientX - held.x;
    const dy = event.clientY - held.y;
    if (Math.hypot(dx, dy) >= 7) dragged.current = true;
    return Math.min(1, dragDistance(size, held.at, blank, dx, dy) / held.unit);
  }
  function follow(event: PointerEvent<HTMLButtonElement>) {
    const held = grip.current;
    if (!held || held.id !== event.pointerId) return;
    const fraction = progress(event, held);
    if (dragged.current) setPull({ at: held.at, fraction });
  }
  function release(event: PointerEvent<HTMLButtonElement>) {
    const held = grip.current;
    if (!held || held.id !== event.pointerId) return;
    const fraction = progress(event, held);
    const bounds = board.current!.getBoundingClientRect();
    cancel();
    if (
      dragged.current &&
      fraction >= 0.35 &&
      event.clientX >= bounds.left &&
      event.clientX <= bounds.right &&
      event.clientY >= bounds.top &&
      event.clientY <= bounds.bottom
    )
      move(held.at);
  }

  function tilePosition(at: number) {
    const t = pull?.at === at ? pull.fraction : 0;
    const x = (at % size) * (1 - t) + (blank % size) * t;
    const y = Math.floor(at / size) * (1 - t) + Math.floor(blank / size) * t;
    return { transform: `translate(${100 * x}%,${100 * y}%)` };
  }

  return (
    <div className={styles.layout} data-testid="sliding-picture">
      <div className={styles.frame}>
        <div
          ref={board}
          className={styles.grid}
          role="group"
          aria-label="לוח התמונה"
          dir="ltr"
        >
          {!solved && (
            <span
              data-blank={blank}
              className={styles.blank}
              style={{ width: `${100 / size}%`, ...tilePosition(blank) }}
            />
          )}
          {Array.from({ length: tiles.length }, (_, id) => {
            const at = tiles.indexOf(id);
            if (id === tiles.length - 1 && !solved) return null;
            return (
              <button
                key={id}
                type="button"
                data-tile={id}
                data-position={at}
                className={styles.tile}
                aria-label={`אריח ${id + 1}, שורה ${Math.floor(at / size) + 1}, עמודה ${(at % size) + 1}`}
                disabled={locked || !available.includes(at)}
                data-moving={pull?.at === at || undefined}
                style={{ width: `${100 / size}%`, ...tilePosition(at) }}
                onPointerDown={(e) => start(e, at)}
                onPointerMove={follow}
                onPointerUp={release}
                onPointerCancel={cancel}
                onLostPointerCapture={cancel}
                onClick={(event) => {
                  if (!dragged.current || event.detail === 0) move(at);
                }}
              >
                <svg
                  aria-hidden="true"
                  viewBox={tileCrop(scene, size, id).join(" ")}
                  preserveAspectRatio="none"
                >
                  <image href={src} width={scene.width} height={scene.height} />
                </svg>
              </button>
            );
          })}
          {(hintActive || solved) && (
            <img
              className={solved ? styles.full : styles.hint}
              data-testid={solved ? "sliding-complete" : "sliding-reference"}
              src={src}
              alt={scene.alt}
              draggable={false}
            />
          )}
        </div>
      </div>
      <div className={styles.tools}>
        <strong>{scene.story}</strong>
        <PaintingCaption scene={scene} />
        <span role="status">מהלכים · {history.length - 1}</span>
        <div className={styles.actions}>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={solved || history.length === 1}
            onClick={() => {
              cancel();
              dismissHint();
              setHistory(history.slice(0, -1));
            }}
          >
            ביטול מהלך
          </button>
          <button
            type="button"
            className="icon-pill-btn"
            disabled={solved || history.length === 1}
            onClick={() => {
              cancel();
              dismissHint();
              setHistory([deal.tiles]);
            }}
          >
            התחלה מחדש
          </button>
        </div>
      </div>
    </div>
  );
}
