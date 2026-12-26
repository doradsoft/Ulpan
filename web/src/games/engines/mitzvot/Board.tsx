import { shuffleArray } from "@/core/hebrewCalendar";
import type { GameEngineProps } from "@/games/types";
import {
  type CSSProperties,
  type PointerEvent,
  type ReactNode,
  createContext,
  useContext,
  useEffect,
  useRef,
  useState,
} from "react";

export type Round = {
  question: string;
  source: string;
  board: ReactNode;
  narration?: string;
  key?: string;
};
export const round = (
  question: string,
  source: string,
  board: ReactNode,
  narration?: string,
  key?: string,
): Round => ({ question, source, board, narration, key });
export const seq = (n: number) => Array.from({ length: n }, (_, i) => i);
export const pick = <T,>(a: T[]) => a[Math.floor(Math.random() * a.length)];
export const mix = shuffleArray;
export const url = (name: string) => `/generated/art/object_${name}.webp`;
export const box = (
  x: number,
  y: number,
  w: number,
  h: number,
): CSSProperties => ({
  position: "absolute",
  left: `${x - w / 2}%`,
  top: `${y - h / 2}%`,
  width: `${w}%`,
  height: `${h}%`,
});
export function Art({
  id,
  size = 62,
  style,
  alt = "",
}: { id: string; size?: number; style?: CSSProperties; alt?: string }) {
  return (
    <img
      src={url(id)}
      alt={alt}
      draggable={false}
      style={{
        width: size,
        height: size,
        objectFit: "contain",
        maxWidth: "100%",
        pointerEvents: "none",
        ...style,
      }}
    />
  );
}
export function Row({
  children,
  style,
}: { children: ReactNode; style?: CSSProperties }) {
  return (
    <div className="mt-row" style={style}>
      {children}
    </div>
  );
}
type Controls = {
  hint: boolean;
  level: number;
  miss: (why?: string) => void;
  correct: (explanation?: string) => void;
  step: (name?: string) => void;
};
const Context = createContext<Controls | null>(null);
export function useBoard() {
  const c = useContext(Context);
  if (!c) throw new Error("Missing stage");
  return c;
}
export function Stage({
  round,
  total,
  game,
}: { round: Round; total: number; game: GameEngineProps }) {
  const [error, setError] = useState("");
  const {
    reader,
    solved,
    hintActive,
    configureStage,
    dismissHint,
    submitAnswer,
  } = game;
  const voice = reader.resolveReading;
  useEffect(() => {
    const line = round.narration ? voice(round.narration) : null;
    configureStage({
      question: round.question,
      total,
      source: round.source,
      hasHint: true,
      narration: line ? [line] : [],
    });
  }, [round, configureStage, total, voice]);
  const controls: Controls = {
    hint: hintActive,
    level: game.level,
    miss(why) {
      setError(why || "");
      submitAnswer(false);
    },
    correct(explanation) {
      setError("");
      submitAnswer(true, { explanation, completionSpeech: explanation });
    },
    step(name) {
      dismissHint();
      setError("");
      if (name) reader.speakText(name);
    },
  };
  return (
    <Context.Provider value={controls}>
      <div className="mt-board" inert={solved} data-testid="mitzvot-board">
        {round.board}
        <div role="status" className="mt-miss">
          {error}
        </div>
      </div>
    </Context.Provider>
  );
}

export function Action({
  children,
  lit,
  used,
  onClick,
  label,
  style,
  drop,
  onDrop,
}: {
  children: ReactNode;
  lit?: boolean;
  used?: boolean;
  onClick: () => void;
  label?: string;
  style?: CSSProperties;
  drop?: string;
  onDrop?: (slot: string) => void;
}) {
  const start = useRef<{ x: number; y: number } | null>(null);
  const over = useRef<HTMLElement | null>(null);
  const stop = useRef(false);
  const clear = () => {
    if (over.current) delete over.current.dataset.over;
    over.current = null;
  };
  function slide(e: PointerEvent<HTMLButtonElement>) {
    if (!start.current) return;
    const { x, y } = start.current;
    if (Math.hypot(e.clientX - x, e.clientY - y) > 7) stop.current = true;
    if (!stop.current) return;
    e.currentTarget.style.translate = `${e.clientX - x}px ${e.clientY - y}px`;
    e.currentTarget.style.zIndex = "3";
    e.currentTarget.style.pointerEvents = "none";
    clear();
    over.current =
      document
        .elementFromPoint(e.clientX, e.clientY)
        ?.closest<HTMLElement>("[data-drop]") ?? null;
    if (over.current) over.current.dataset.over = "1";
  }
  function reset(el: HTMLButtonElement) {
    clear();
    start.current = null;
    el.style.translate = "";
    el.style.zIndex = "";
    el.style.pointerEvents = "";
  }
  return (
    <button
      type="button"
      disabled={used}
      className="mt-card"
      aria-label={label}
      data-lit={lit || undefined}
      data-drop={drop}
      style={{ touchAction: onDrop ? "none" : undefined, ...style }}
      onPointerDown={(e) => {
        if (!onDrop || !e.isPrimary) return;
        stop.current = false;
        start.current = { x: e.clientX, y: e.clientY };
        e.currentTarget.setPointerCapture(e.pointerId);
      }}
      onPointerMove={slide}
      onPointerCancel={(e) => reset(e.currentTarget)}
      onPointerUp={(e) => {
        if (!start.current) return;
        slide(e);
        const target = over.current?.dataset.drop;
        reset(e.currentTarget);
        if (stop.current && target !== undefined) onDrop?.(target);
      }}
      onClick={(e) => {
        if (!stop.current || e.detail === 0) onClick();
        stop.current = false;
      }}
    >
      {children}
    </button>
  );
}

export type Tile = [name: string, art?: string];
export function Face({ tile, size = 62 }: { tile: Tile; size?: number }) {
  return (
    <>
      {tile[1] && <Art id={tile[1]} size={size} />}
      <span>{tile[0]}</span>
    </>
  );
}
// Two visibly identical tiles (e.g. כזית on different plates) must be
// interchangeable. Swap their assignments while preserving past placements.
export function placeTile(
  items: [Tile, number][],
  targets: number[],
  done: number[],
  i: number,
  b: number,
) {
  if (done.includes(i)) return null;
  const [name, image] = items[i][0];
  const match = items.findIndex(
    ([[n, a]], k) =>
      !done.includes(k) && targets[k] === b && n === name && a === image,
  );
  if (match < 0) return null;
  const changed = [...targets];
  changed[match] = targets[i];
  changed[i] = b;
  return changed;
}
export function Sort({
  bins,
  items,
  ordered = false,
  cabinet = false,
}: {
  bins: Tile[];
  items: [Tile, number][];
  ordered?: boolean;
  cabinet?: boolean;
}) {
  const { step, hint, correct, miss } = useBoard();
  const [done, setDone] = useState<number[]>([]);
  const [hand, setHand] = useState<number | null>(null);
  const [targets, setTargets] = useState(() => items.map(([, t]) => t));
  const [cards] = useState(() => mix(seq(items.length)));
  const next = items.findIndex(
    ([, target], i) => target >= 0 && !done.includes(i),
  );
  function put(i: number, b: number) {
    if (done.includes(i)) return;
    if (ordered && i !== next) return miss("לפי הסדר");
    const placed = placeTile(items, targets, done, i, b);
    if (!placed) return miss();
    setTargets(placed);
    setDone([...done, i]);
    setHand(null);
    if (done.length + 1 === items.filter(([, t]) => t >= 0).length)
      correct("הכול במקום!");
    else step(items[i][0][0]);
  }
  const suggested =
    !ordered && hand !== null && items[hand][1] >= 0 ? hand : next;
  return (
    <>
      <Row>
        {bins.map((bin, b) => (
          <Action
            key={bin[0]}
            drop={String(b)}
            onClick={() => (hand !== null ? put(hand, b) : step(bin[0]))}
            lit={hint && targets[suggested] === b}
            style={{
              flex: "1 1 60px",
              background: cabinet
                ? ["#ffe1d7", "#d6e9ff", "#def2da"][b]
                : "#fff1d2",
              maxWidth: 230,
              minHeight: 110,
              ...(cabinet
                ? {
                    borderRadius: 8,
                    border: "5px ridge #c99560",
                    marginBottom: 5,
                    paddingInline: 8,
                    overflow: "hidden",
                  }
                : {}),
            }}
          >
            {cabinet && (
              <span className="mt-hinges" aria-hidden="true">
                <i />
                <i />
              </span>
            )}
            <Face tile={bin} size={46} />
            <Row style={{ gap: 2 }}>
              {done
                .filter((i) => targets[i] === b)
                .map((i) =>
                  items[i][0][1] ? (
                    <Art id={items[i][0][1]!} key={i} size={30} />
                  ) : (
                    <small key={i}>✓ {items[i][0][0]}</small>
                  ),
                )}
            </Row>
          </Action>
        ))}
      </Row>
      <Row>
        {cards.map((i) => (
          <Action
            key={i}
            onDrop={(b) => put(i, Number(b))}
            onClick={() => {
              setHand(i);
              step(items[i][0][0]);
            }}
            used={done.includes(i)}
            lit={hand === i || (hint && suggested === i)}
          >
            <Face tile={items[i][0]} />
          </Action>
        ))}
      </Row>
    </>
  );
}

// Each group is ordered relative to the others. Within a group all orders are accepted.
export function Collect({
  groups,
  extras = [],
  picture,
  why,
  heading,
  finish,
}: {
  groups: Tile[][];
  extras?: Tile[];
  picture?: string;
  why?: string;
  heading?: string;
  finish?: () => void;
}) {
  const { step, hint, correct, miss } = useBoard();
  const [done, setDone] = useState<Tile[]>([]);
  const [stages] = useState(groups);
  const [cards] = useState(() => mix([...stages.flat(), ...extras]));
  const allowed = stages.find((g) => g.some((t) => !done.includes(t))) ?? [];
  function act(t: Tile) {
    if (!allowed.includes(t)) return miss(why);
    setDone([...done, t]);
    if (done.length + 1 === stages.flat().length) {
      if (finish) {
        step();
        finish();
      } else correct();
    } else step(t[0]);
  }
  return (
    <>
      {heading && <strong>{heading}</strong>}
      <div
        className="mt-row"
        data-drop="collection"
        style={{
          background: "#fff2ce",
          padding: 8,
          minHeight: 88,
          borderRadius: 18,
        }}
      >
        {picture && (
          <Art
            id={
              picture === "milk_boy" && done.length >= 2 ? "clean_boy" : picture
            }
            size={88}
          />
        )}
        {done.map((t, i) => (
          <span key={i} className="mt-face">
            <Face tile={t} size={45} />
          </span>
        ))}
      </div>
      <Row>
        {cards.map((t, i) => (
          <Action
            key={i}
            used={done.includes(t)}
            lit={hint && allowed.includes(t)}
            onClick={() => act(t)}
            onDrop={() => act(t)}
          >
            <Face tile={t} />
          </Action>
        ))}
      </Row>
    </>
  );
}
