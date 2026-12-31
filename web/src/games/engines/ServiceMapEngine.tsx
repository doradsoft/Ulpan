"use client";

import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import {
  type CSSProperties,
  type KeyboardEvent,
  type PointerEvent,
  useEffect,
  useMemo,
  useRef,
  useState,
} from "react";
import styles from "./ServiceMap.module.css";
import {
  type MapRound,
  type Point,
  type RegionPiece,
  type ServiceMap,
  bounds,
  dealMap,
  handSize,
  handSlots,
  inLens,
  landing,
  mapPoint,
  partCount,
  regionAt,
  ringsOf,
  sizeOf,
} from "./serviceMap";

const palette = [
  "#a9d8b8",
  "#f3a6c0",
  "#b0b9d9",
  "#f5a676",
  "#e6c79a",
  "#cdb6ea",
  "#ffd97a",
  "#9cc9ec",
  "#bfdc7a",
  "#f7b7a3",
  "#7fd0ca",
  "#d9a9d0",
];
const pathOf = (rings: number[][]) =>
  rings
    .map(
      (ring) =>
        `M${ring.map((v, i) => (i && i % 2 === 0 ? `L${v}` : ` ${v}`)).join("")}Z`,
    )
    .join("");

export default function ServiceMapEngine(p: GameEngineProps) {
  const [data, setData] = useState<Record<string, ServiceMap>>();
  const [failed, setFailed] = useState(false);
  const file =
    p.card.id === "CONTINENTS" ? "world_regions.json" : "service_regions.json";
  useEffect(() => {
    loadGeneratedJson<Record<string, ServiceMap>>(file)
      .then(setData)
      .catch(() => setFailed(true));
  }, [file]);
  const service = data?.[p.card.id.replace("_MAP", "")];
  const key = `${p.card.id}:${p.level}`;
  const rounds = useMemo(() => {
    if (!service) return;
    const parts = DealHistory.pickSubjects(
      p.card.id,
      service.districts,
      (board) => board.puzzle,
      partCount(p.level),
    );
    return DealHistory.dealFresh(
      key,
      (deal) =>
        deal
          .map((r) => r.board.puzzle + r.cards.map((c) => c.name).join())
          .join(";"),
      () => dealMap(service, p.level, Math.random, parts),
    );
  }, [key, service, p.card.id, p.level, p.dealNonce]);
  if (failed || (data && !service))
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!rounds) return <p role="status">טוענים…</p>;
  return (
    <MapBoard
      {...p}
      key={`${key}:${p.dealNonce}:${p.stage}`}
      round={rounds[p.stage]}
      total={rounds.length}
    />
  );
}

interface Grip {
  pointer: number;
  card: number;
  x: number;
  y: number;
  moved: boolean;
  held: boolean;
  timer: number;
}

function MapBoard({
  round,
  total,
  configureStage,
  submitAnswer,
  solved,
  paused,
  hintActive,
  dismissHint,
  reader,
}: GameEngineProps & { round: MapRound; total: number }) {
  const { board, cards, question } = round;
  const puzzle = round.kind === "puzzle";
  const foundation = puzzle && !!board.stations;
  const size = sizeOf(board);
  const [placed, setPlaced] = useState<number[]>([]);
  const [selected, select] = useState<number>();
  const [missed, setMissed] = useState<number>();
  const [floating, float] = useState<{ card: number; x: number; y: number }>();
  const svg = useRef<SVGSVGElement>(null);
  const grip = useRef<Grip | null>(null);
  const skipClick = useRef(false);

  useEffect(() => {
    configureStage({
      total,
      question,
      source: puzzle
        ? "גררו כל חלק למקומו במפה, או געו בחלק ואז במקום"
        : cards[0].shape
          ? "גררו כל מדינה ליבשת שלה, או געו במדינה ואז ביבשת"
          : "גררו כל שם לאזור שלו, או געו בשם ואז באזור",
      hasHint: true,
      hintDurationMs: 4000,
      foundation,
    });
  }, [configureStage, question, puzzle, foundation, cards, total]);

  const shown = new Set([
    ...round.ready,
    ...(puzzle ? placed.map((i) => cards[i].region) : []),
  ]);
  const waiting = cards.map((_, i) => i).filter((i) => !placed.includes(i));
  const slots = handSlots(cards.length, placed);
  const hand = slots.filter((i) => i !== undefined);
  const hinted = hintActive && !solved ? (selected ?? hand[0]) : undefined;

  function cancel() {
    if (grip.current) window.clearTimeout(grip.current.timer);
    grip.current = null;
    float(undefined);
  }
  useEffect(() => {
    if (paused) cancel();
    window.addEventListener("blur", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      cancel();
    };
  }, [paused]);

  function boardPoint(x: number, y: number): Point | undefined {
    const matrix = svg.current?.getScreenCTM();
    if (!matrix) return;
    const at = new DOMPoint(x, y).matrixTransform(matrix.inverse());
    if (at.x < 0 || at.y < 0 || at.x > size.width) return;
    return at.y > size.height ? undefined : [at.x, at.y];
  }

  function put(card: number, region: number | undefined) {
    if (solved || paused || region === undefined || placed.includes(card))
      return;
    const { name, region: home } = cards[card];
    if (region !== home) {
      select(card);
      setMissed(card);
      submitAnswer(false);
      return;
    }
    dismissHint();
    select(undefined);
    setMissed(undefined);
    const next = [...placed, card];
    setPlaced(next);
    if (next.length === cards.length)
      submitAnswer(true, { completionSpeech: name });
    else {
      submitAnswer(true, { partial: true });
      reader.speakText(name);
    }
  }

  /** The names of the empty places stay a riddle. */
  function read(region: number | undefined) {
    if (region !== undefined && shown.has(region))
      reader.speakText(board.pieces[region].name);
  }
  function choose(card: number) {
    select(card === selected ? undefined : card);
    setMissed(undefined);
    reader.speakText(cards[card].name);
  }

  function begin(event: PointerEvent<HTMLElement>, card: number) {
    skipClick.current = false;
    if (!event.isPrimary || event.button !== 0 || solved || paused) return;
    cancel();
    event.currentTarget.setPointerCapture(event.pointerId);
    const next: Grip = {
      pointer: event.pointerId,
      card,
      x: event.clientX,
      y: event.clientY,
      moved: false,
      held: false,
      timer: window.setTimeout(() => {
        next.held = true;
        skipClick.current = true;
        reader.speakText(cards[card].name);
      }, 450),
    };
    grip.current = next;
  }
  function move(event: PointerEvent) {
    const held = grip.current;
    if (!held || held.held || held.pointer !== event.pointerId) return;
    const { clientX: x, clientY: y } = event;
    if (!held.moved) {
      if (Math.hypot(x - held.x, y - held.y) < 8) return;
      window.clearTimeout(held.timer);
      held.moved = true;
      skipClick.current = true;
      setMissed(undefined);
      reader.lift(cards[held.card].name);
    }
    float({ card: held.card, x, y });
  }
  function release(event: PointerEvent) {
    const held = grip.current;
    if (!held || held.pointer !== event.pointerId) return;
    cancel();
    const at = held.moved && boardPoint(event.clientX, event.clientY);
    if (at)
      reader.drop(() => put(held.card, landing(round, placed, held.card, at)));
  }

  // A short tap on the map answers with the chosen card. A hold only reads.
  const press = useRef({ timer: 0, held: false });
  useEffect(() => () => window.clearTimeout(press.current.timer), []);
  function pressMap(event: PointerEvent) {
    const at = boardPoint(event.clientX, event.clientY);
    window.clearTimeout(press.current.timer);
    press.current.held = false;
    press.current.timer = window.setTimeout(() => {
      press.current.held = true;
      if (at) read(regionAt(board, at));
    }, 450);
  }
  function tapMap(x: number, y: number) {
    window.clearTimeout(press.current.timer);
    if (press.current.held) return;
    const at = boardPoint(x, y);
    if (!at) return;
    if (selected === undefined || solved) read(regionAt(board, at));
    else put(selected, landing(round, placed, selected, at));
  }
  function typeOn(event: KeyboardEvent, region: number) {
    if (event.key !== "Enter" && event.key !== " ") return;
    event.preventDefault();
    if (selected === undefined || solved) read(region);
    else if (!puzzle || !shown.has(region)) put(selected, region);
  }

  const paths = useMemo(
    () => board.pieces.map((p) => pathOf(ringsOf(p))),
    [board],
  );
  const { lens } = board;
  // A piece grows to the size of the map, or of the lens, under the finger.
  const over = floating && boardPoint(floating.x, floating.y);
  const unit =
    (svg.current?.getScreenCTM()?.a ?? 1) *
    (over ? mapPoint(board, over).zoom : 1);

  function layer(zoomed: boolean) {
    const world = !!board.size;
    const line = zoomed ? 0.5 : world ? 0.7 : 1.1;
    // A map of one district has room for large names.
    const big = lens || (world && board.stations) ? 1 : 1.45;
    const dots = cards
      .map((card, i) => ({ ...card, i }))
      .filter(({ at, i }) => at && (round.dots || placed.includes(i)));
    return (
      <>
        {board.sea && <path d={pathOf(board.sea)} fill="#c5e5f2" />}
        {board.land && (
          <path d={pathOf(board.land)} fill="#e8e0cb" fillRule="evenodd" />
        )}
        {board.pieces.map((piece, i) => (
          <path
            key={piece.name}
            fillRule="evenodd"
            d={paths[i]}
            fill={
              shown.has(i)
                ? palette[i % palette.length]
                : round.outlined
                  ? "#f7f2e4"
                  : "#e8e0cb"
            }
            stroke={shown.has(i) || round.outlined ? "#3f5663" : "#e8e0cb"}
            strokeWidth={line}
            strokeDasharray={
              shown.has(i) || !round.outlined ? undefined : `${3 * line}`
            }
            strokeLinejoin="round"
            data-region={zoomed ? undefined : piece.name}
            data-placed={shown.has(i)}
            {...(!zoomed &&
              !solved && {
                role: "button",
                tabIndex: 0,
                "aria-label": shown.has(i) ? piece.name : `מקום ${i + 1}`,
                onKeyDown: (e: KeyboardEvent) => typeOn(e, i),
              })}
          />
        ))}
        {/* The hidden places must not cover the border of a piece beside them. */}
        {!round.outlined && (
          <path
            d={[...shown].map((i) => paths[i]).join("")}
            className={styles.border}
            strokeWidth={line}
          />
        )}
        {hinted !== undefined && (
          <path
            d={paths[cards[hinted].region]}
            className={styles.hint}
            strokeWidth={line * 3}
            data-hint={zoomed ? undefined : ""}
          />
        )}
        {board.pieces.map((piece, i) => {
          const { w } = bounds(piece);
          // The sea and the plain land leave room for the name of a small country, and every word gets a line.
          const lines = world ? piece.name.split(" ") : [piece.name];
          const fit = (w * 1.5) / Math.max(...lines.map((l) => l.length));
          const font = Math.min(11 * big, world ? Math.max(7.5, fit) : fit);
          if (
            !shown.has(i) ||
            inLens(board, piece.name, piece.label) !== zoomed
          )
            return null;
          return (
            <text
              key={piece.name}
              x={piece.label[0]}
              y={piece.label[1]}
              className={styles.region}
              fontSize={zoomed ? Math.min(4.2, font) : font}
              strokeWidth={zoomed ? 0.8 : 2}
              data-quiet={!puzzle || undefined}
            >
              {lines.length === 1
                ? piece.name
                : lines.map((word, k) => (
                    <tspan
                      key={word}
                      x={piece.label[0]}
                      y={piece.label[1] + (k - (lines.length - 1) / 2) * font}
                    >
                      {word}
                    </tspan>
                  ))}
            </text>
          );
        })}
        {dots.map(({ at, name, i }) => (
          <g
            key={name}
            transform={`translate(${at!.join(" ")}) scale(${zoomed ? 0.42 : world ? 0.85 : big})`}
            data-station={zoomed ? undefined : name}
          >
            <path
              d="M0 0L-4 -6A4.6 4.6 0 1 1 4 -6Z"
              fill={placed.includes(i) ? "#c4372f" : "#fff"}
              stroke="#5b2320"
              strokeWidth={0.8}
            />
            {inLens(board, name, at!) === zoomed && (
              <text y={6.5} className={styles.town} fontSize={world ? 7.6 : 7}>
                {name}
              </text>
            )}
          </g>
        ))}
      </>
    );
  }

  return (
    <div
      className={styles.game}
      data-testid="service-map"
      data-kind={round.kind}
      onPointerMove={move}
      onPointerUp={release}
      onPointerCancel={cancel}
      onClickCapture={(event) => {
        if (skipClick.current && event.detail > 0) {
          event.preventDefault();
          event.stopPropagation();
        }
        skipClick.current = false;
      }}
    >
      <div
        className={styles.map}
        data-inland={(!board.lens && !board.size) || undefined}
        style={{ "--ratio": size.width / size.height } as CSSProperties}
      >
        <svg
          ref={svg}
          viewBox={`0 0 ${size.width} ${size.height}`}
          onPointerDown={pressMap}
          onClick={(e) => tapMap(e.clientX, e.clientY)}
          onContextMenu={(e) => e.preventDefault()}
        >
          <title>{board.puzzle}</title>
          {layer(false)}
          {lens && (
            // biome-ignore lint/a11y/noAriaHiddenOnFocusable: only the full map takes the focus.
            <g aria-hidden="true">
              <clipPath id="service-lens">
                <rect
                  x={lens.x}
                  y={lens.y}
                  width={lens.w}
                  height={lens.h}
                  rx={16}
                />
              </clipPath>
              <rect
                x={(lens.x - lens.dx) / lens.zoom}
                y={(lens.y - lens.dy) / lens.zoom}
                width={lens.w / lens.zoom}
                height={lens.h / lens.zoom}
                rx={5}
                className={styles.frame}
              />
              <g clipPath="url(#service-lens)">
                <rect
                  x={lens.x}
                  y={lens.y}
                  width={lens.w}
                  height={lens.h}
                  fill="#c5e5f2"
                />
                <g
                  transform={`translate(${lens.dx} ${lens.dy}) scale(${lens.zoom})`}
                >
                  {layer(true)}
                </g>
              </g>
              <rect
                x={lens.x}
                y={lens.y}
                width={lens.w}
                height={lens.h}
                rx={16}
                className={styles.frame}
              />
            </g>
          )}
        </svg>
      </div>
      {!solved && (
        <div className={styles.hand}>
          {slots.map((i, slot) => {
            if (i === undefined) return <i key={`empty-${slot}`} />;
            const card = cards[i];
            const { x, y, w, h } = bounds(board.pieces[card.region]);
            const pad = Math.max(w, h) * 0.05;
            return (
              <button
                key={card.name}
                type="button"
                data-testid="map-card"
                data-missed={missed === i || undefined}
                data-hint={hinted === i || undefined}
                data-dragging={floating?.card === i || undefined}
                aria-label={card.name}
                aria-pressed={selected === i}
                onPointerDown={(e) => begin(e, i)}
                onContextMenu={(e) => e.preventDefault()}
                onClick={() => choose(i)}
              >
                {puzzle ? (
                  <svg
                    viewBox={`${x - pad} ${y - pad} ${w + 2 * pad} ${h + 2 * pad}`}
                    aria-hidden="true"
                  >
                    <path
                      d={paths[card.region]}
                      fillRule="evenodd"
                      fill={palette[card.region % palette.length]}
                      stroke="#3f5663"
                      strokeWidth={Math.max(w, h) / 45}
                      strokeLinejoin="round"
                    />
                  </svg>
                ) : card.shape ? (
                  <Shape rings={card.shape} />
                ) : (
                  <Pin />
                )}
                <span>{card.name}</span>
              </button>
            );
          })}
          {cards.length > handSize && (
            <small aria-live="polite">
              {waiting.length > handSize &&
                `ועוד ${waiting.length - handSize} בהמתנה`}
            </small>
          )}
        </div>
      )}
      {floating && (
        <div
          className={styles.ghost}
          data-drag-preview=""
          aria-hidden="true"
          style={{ left: floating.x, top: floating.y }}
        >
          {puzzle ? (
            <Loose
              piece={board.pieces[cards[floating.card].region]}
              color={palette[cards[floating.card].region % palette.length]}
              unit={unit}
            />
          ) : cards[floating.card].shape ? (
            <Shape rings={cards[floating.card].shape!} />
          ) : (
            <Pin />
          )}
        </div>
      )}
    </div>
  );
}

const Shape = ({ rings }: { rings: number[][] }) => (
  <svg className={styles.shape} viewBox="0 0 100 100" aria-hidden="true">
    <path
      d={pathOf(rings)}
      fill="#8fc58a"
      fillRule="evenodd"
      stroke="#3f5663"
      strokeWidth={1.2}
      strokeLinejoin="round"
    />
  </svg>
);

const Pin = () => (
  <svg className={styles.pin} viewBox="-7 -15 14 16" aria-hidden="true">
    <path
      d="M0 0L-4 -6A4.6 4.6 0 1 1 4 -6Z"
      fill="#c4372f"
      stroke="#5b2320"
      strokeWidth={0.8}
    />
  </svg>
);

/** The finger holds the middle of the piece, which is also what snaps into place. */
function Loose({
  piece,
  color,
  unit,
}: { piece: RegionPiece; color: string; unit: number }) {
  const { x, y, w, h } = bounds(piece);
  return (
    <svg
      viewBox={`${x} ${y} ${w} ${h}`}
      width={w * unit}
      height={h * unit}
      style={{
        position: "absolute",
        overflow: "visible",
        left: (x - piece.label[0]) * unit,
        top: (y - piece.label[1]) * unit,
      }}
    >
      <path
        d={pathOf(ringsOf(piece))}
        fillRule="evenodd"
        fill={color}
        stroke="#2f4450"
        strokeWidth={1.5 / unit}
        strokeLinejoin="round"
      />
    </svg>
  );
}
