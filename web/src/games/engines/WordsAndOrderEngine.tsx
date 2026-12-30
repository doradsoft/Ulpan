"use client";

import { ArtImage } from "@/components/ArtImage";
import { FlipBook } from "@/components/FlipBook";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Reading } from "@/core/reading";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import {
  type CSSProperties,
  type ReactNode,
  useEffect,
  useMemo,
  useRef,
  useState,
  useSyncExternalStore,
} from "react";
import styles from "./WordsAndOrder.module.css";
import {
  type Actor,
  type Comic,
  type Magic,
  type Mirror,
  type Pick as PickRound,
  type Place,
  type Reel,
  type Round,
  type Scene,
  type Sky,
  type Tile,
  type Tree,
  type Turn,
  type WordBank,
  canPick,
  creationArt,
  dealWords,
  destinations,
} from "./wordsAndOrder";

export function WordsAndOrderEngine(props: GameEngineProps) {
  const [bank, setBank] = useState<WordBank>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<WordBank>("words.json")
      .then(setBank)
      .catch(() => setFailed(true));
  }, []);
  const {
    level,
    card: { id },
    dealNonce,
    stage,
  } = props;
  const key = `${id}:${level}:${dealNonce}`;
  const rounds = useMemo(
    () =>
      bank
        ? DealHistory.dealFresh(
            `${id}:${level}`,
            (r) => JSON.stringify(r[0]),
            () => dealWords(id, level, bank),
          )
        : [],
    [bank, key],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</p>;
  if (!bank || !rounds[stage]) return <p>טוענים את המשחק…</p>;
  return (
    <div className={styles.board} data-testid="words-board">
      <Board
        key={`${key}:${stage}`}
        {...props}
        total={rounds.length}
        bank={bank}
        round={rounds[stage]}
      />
    </div>
  );
}

interface Session extends GameEngineProps {
  total: number;
  bank: WordBank;
}
function Board({ round, ...p }: Session & { round: Round }) {
  switch (round.kind) {
    case "place":
      return <Places {...p} round={round} />;
    case "pick":
      return <Choose {...p} round={round} />;
    case "turn":
      return <Turning {...p} round={round} />;
    case "mirror":
      return <Pairing {...p} round={round} />;
    case "sky":
      return <Sun {...p} round={round} />;
    case "magic":
      return <MagicWords {...p} round={round} />;
    case "reel":
      return <Machine {...p} round={round} />;
    case "tree":
      return <Growing {...p} round={round} />;
  }
}

function usePrompt(
  { total, configureStage, reader, solved }: Session,
  round: Round,
  question = round.question,
  source = round.source,
  narration: string[] = [],
  hasHint = true,
) {
  const words = narration.join("|");
  const lookup = reader.resolveReading;
  useEffect(() => {
    if (!solved)
      configureStage({
        total,
        question,
        source,
        hasHint,
        narration: words
          ? words
              .split("|")
              .map(lookup)
              .filter((r): r is Reading => !!r)
          : [],
      });
  }, [total, configureStage, question, source, hasHint, lookup, words, solved]);
}

function picture(pic: string) {
  return pic.startsWith("organism_") ? pic : `object_${pic}`;
}
function Pic({
  name,
  size,
  style,
  className,
}: { name: string; size?: number; style?: CSSProperties; className?: string }) {
  return (
    <ArtImage
      stem={picture(name)}
      className={className}
      style={{ height: size, width: size, ...style }}
      eager
    />
  );
}
function face(t: Tile, hideText = false, shadow = false) {
  return (
    <>
      {t.pic && (
        <span className={shadow ? styles.shadow : styles.picture}>
          <Pic name={t.pic} />
        </span>
      )}
      {!hideText && <span>{t.text}</span>}
    </>
  );
}

// Pointer capture keeps a dragged piece attached under a finger. The same controls
// support tap-then-tap and native keyboard activation without drag events.
function Piece({
  children,
  onTap,
  onDrop,
  selected,
  hint,
  disabled,
  label,
  style,
  slot,
  className = "",
}: {
  children: ReactNode;
  onTap: () => void;
  onDrop?: (slot: number) => void;
  selected?: boolean;
  hint?: boolean;
  disabled?: boolean;
  label?: string;
  style?: CSSProperties;
  slot?: number;
  className?: string;
}) {
  const start = useRef<{ x: number; y: number } | null>(null);
  const skip = useRef(false);
  const [drag, setDrag] = useState<{ x: number; y: number } | null>(null);
  return (
    <button
      type="button"
      data-slot={slot}
      className={`${styles.piece} ${className}`}
      disabled={disabled}
      aria-label={label}
      aria-pressed={selected}
      data-hint={hint || undefined}
      style={{ touchAction: onDrop ? "none" : "manipulation", ...style }}
      onPointerDown={(e) => {
        if (!onDrop || !e.isPrimary || e.button !== 0) return;
        skip.current = false;
        start.current = { x: e.clientX, y: e.clientY };
        e.currentTarget.setPointerCapture(e.pointerId);
      }}
      onPointerMove={(e) => {
        if (!start.current || !e.isPrimary) return;
        const x = e.clientX - start.current.x;
        const y = e.clientY - start.current.y;
        if (Math.hypot(x, y) > 7 || drag) setDrag({ x, y });
      }}
      onPointerUp={(e) => {
        if (!start.current || !e.isPrimary) return;
        start.current = null;
        if (!drag || !onDrop) return;
        skip.current = true;
        setDrag(null);
        const el = document
          .elementsFromPoint(e.clientX, e.clientY)
          .map((node) => node.closest<HTMLElement>("[data-slot]"))
          .find((node) => node && node !== e.currentTarget);
        if (el?.dataset.slot !== undefined) onDrop(Number(el.dataset.slot));
      }}
      onPointerCancel={() => {
        start.current = null;
        setDrag(null);
      }}
      onClick={(e) => {
        if (!skip.current || e.detail === 0) onTap();
        skip.current = false;
      }}
    >
      {children}
      {drag && (
        <span
          aria-hidden
          className={styles.ghost}
          style={{ transform: `translate(${drag.x}px,${drag.y}px)` }}
        >
          {children}
        </span>
      )}
    </button>
  );
}

function Draw({ scene, part }: { scene: Scene; part: number }) {
  const [a, b, c, d, e, f] = scene.colors;
  const color = (x: string, y: string) =>
    `color-mix(in srgb, #${x} ${100 * (1 - part)}%, #${y})`;
  return (
    <span
      className={styles.draw}
      style={{
        background: `linear-gradient(${color(a, d)},${color(b, e)} 82%,${color(c, f)} 82%)`,
      }}
    >
      {scene.layers.map(({ pic, start, end }) => {
        const [x, foot, h, sx, sy, opacity, turn] = start.map(
          (n, i) => n + (end[i] - n) * part,
        );
        return (
          <Pic
            key={pic}
            name={pic}
            style={{
              position: "absolute",
              left: `${x * 100}%`,
              bottom: `${(1 - foot) * 100}%`,
              height: `${h * 100}%`,
              width: "auto",
              maxWidth: "none",
              opacity,
              transformOrigin: "bottom center",
              transform: `translateX(-50%) scale(${sx},${sy}) rotate(${turn}deg)`,
            }}
          />
        );
      })}
    </span>
  );
}

function Turning(p: Session & { round: Turn }) {
  const { round: r, solved, submitAnswer, hintActive } = p;
  const { scene: s, back } = r;
  const [v, set] = useState(0);
  const initial = useRef<{ x: number; y: number; v: number } | null>(null);
  const moved = useRef(false);
  const from = back ? s.b : s.a;
  const to = back ? s.a : s.b;
  usePrompt(p, r, r.question, r.source, [from]);
  function finish() {
    set(1);
    submitAnswer(true, { explanation: to, completionSpeech: to });
  }
  return (
    <button
      type="button"
      disabled={solved}
      className={styles.turn}
      data-hint={hintActive || undefined}
      onPointerDown={(e) => {
        initial.current = { x: e.clientX, y: e.clientY, v };
        moved.current = false;
        e.currentTarget.setPointerCapture(e.pointerId);
      }}
      onPointerMove={(e) => {
        const i = initial.current;
        if (!i) return;
        const step = Math.hypot(e.clientX - i.x, e.clientY - i.y);
        if (step < 6 && !moved.current) return;
        moved.current = true;
        const t = Math.min(1, i.v + step / (e.currentTarget.clientWidth * 0.6));
        set(t);
        if (t >= 0.97) {
          initial.current = null;
          finish();
        }
      }}
      onPointerUp={() => {
        initial.current = null;
      }}
      onPointerCancel={() => {
        initial.current = null;
      }}
      onClick={(e) => {
        if (!moved.current || !e.detail) finish();
      }}
    >
      <Draw scene={s} part={back ? 1 - v : v} />
      <strong key={v >= 0.5 ? to : from}>{v >= 0.5 ? to : from}</strong>
      {hintActive && (
        <Pic
          name="hand"
          size={64}
          style={{ position: "absolute", top: "40%", left: "40%" }}
        />
      )}
    </button>
  );
}

function Pairing(p: Session & { round: Mirror }) {
  const { round: r, reader, hintActive, solved } = p;
  const [picked, select] = useState<number>();
  const [found, set] = useState<number[]>([]);
  usePrompt(p, r);
  function tap(i: number) {
    if (i === picked) {
      select(undefined);
      return;
    }
    if (picked === undefined) {
      select(i);
      reader.speakText(r.cards[i].text);
    } else put(picked, i);
  }
  function put(i: number, j: number) {
    if (solved || i === j || found.includes(r.cards[j].pair)) return;
    select(undefined);
    if (r.cards[i].pair !== r.cards[j].pair) {
      p.submitAnswer(false);
      return;
    }
    p.dismissHint();
    set([...found, r.cards[i].pair]);
    if (found.length + 1 === r.cards.length / 2)
      p.submitAnswer(true, { explanation: r.done, completionSpeech: r.done });
    else reader.speakText(r.cards[j].text);
  }
  const waiting =
    r.cards[picked ?? r.cards.findIndex((c) => !found.includes(c.pair))]?.pair;
  return (
    <>
      <div
        className={styles.mirror}
        data-count={r.cards.length}
        data-scenes={Boolean(r.cards[0].scene)}
      >
        {r.cards.map(({ scene, pair, text }, i) =>
          found.includes(pair) ? (
            <span key={i} />
          ) : (
            <Piece
              key={i}
              slot={i}
              selected={picked === i}
              hint={hintActive && waiting === pair}
              className={scene ? styles.paired : ""}
              onDrop={(j) => put(i, j)}
              onTap={() => tap(i)}
            >
              {scene && <Draw scene={scene} part={scene.a === text ? 0 : 1} />}
              {text}
            </Piece>
          ),
        )}
      </div>
      <div className={styles.pairs}>
        {Array.from({ length: r.cards.length / 2 }, (_, i) => {
          const pair = found[i];
          return (
            <span className={styles.joined} key={i}>
              {r.cards
                .filter((c) => c.pair === pair)
                .map(({ text, scene }) => (
                  <button
                    type="button"
                    key={text}
                    onClick={() => reader.speakText(text)}
                  >
                    {scene && (
                      <Draw scene={scene} part={scene.a === text ? 0 : 1} />
                    )}
                    {text}
                  </button>
                ))}
            </span>
          );
        })}
      </div>
    </>
  );
}

function Frame({
  actors,
  story,
  children,
}: { actors: Actor[]; story: Comic; children?: ReactNode }) {
  return (
    <div className={styles.comic} data-backdrop={story.backdrop}>
      {actors.map(([pic, x, y, h], i) => (
        <Pic
          key={i}
          name={pic}
          style={{
            position: "absolute",
            height: `${h * 100}%`,
            width: "auto",
            maxWidth: "none",
            bottom: `${(1 - y) * 100}%`,
            left: `${x * 100}%`,
            transform: "translateX(-50%)",
          }}
        />
      ))}
      {children}
    </div>
  );
}

const spreadQuery = "(min-width: 600px)";
function observeSpread(notify: () => void) {
  const media = window.matchMedia(spreadQuery);
  media.addEventListener("change", notify);
  return () => media.removeEventListener("change", notify);
}

function AmidahBook({
  children,
  hint,
  solved,
}: { children: ReactNode[]; hint?: number; solved: boolean }) {
  const wide = useSyncExternalStore(
    observeSpread,
    () => window.matchMedia(spreadQuery).matches,
    () => false,
  );
  const [single, setSingle] = useState(false);
  const spread = wide && !single;
  const [page, setPage] = useState(0);
  const hintPage = hint === undefined ? undefined : hint < 10 ? 0 : 1;
  const showingHint = useRef(false);
  useEffect(() => {
    // Only a new hint opens a page. Keep manual turns working while it glows.
    if (hintPage !== undefined && !showingHint.current && !spread)
      setPage(hintPage);
    showingHint.current = hintPage !== undefined;
  }, [hintPage, spread]);
  const sheet = (index: number) => (
    <div
      className={styles.slots}
      data-layout="amidah"
      data-single={!spread || undefined}
    >
      {spread ? children : children.slice(index * 10, index * 10 + 10)}
    </div>
  );
  return (
    <>
      {wide && (
        <button
          type="button"
          className={styles.layout}
          data-testid="amidah-layout"
          onClick={() => setSingle(!single)}
        >
          {spread ? "דפדוף" : "שני עמודים"}
        </button>
      )}
      {spread ? (
        sheet(0)
      ) : (
        <FlipBook
          page={page}
          pageCount={2}
          onTurn={setPage}
          previous="העמוד הקודם"
          next="העמוד הבא"
          hintPage={hintPage}
          disabled={solved}
          title={
            <>
              ברכות <bdi dir="ltr">{page === 0 ? "1–10" : "11–19"}</bdi>
            </>
          }
        >
          {sheet}
        </FlipBook>
      )}
    </>
  );
}

function Places(p: Session & { round: Place }) {
  const { round: r, reader, solved, hintActive } = p;
  const { slots, cards, layout, comic } = r;
  const [placed, set] = useState<Map<number, number>>(() => new Map());
  const [picked, select] = useState<number>();
  const [miss, explain] = useState("");
  const target = cards.filter((c) => c.to.length).length;
  const at = (n: number) =>
    [...placed].filter(([, j]) => n === j).map(([i]) => cards[i]);
  const available = (i: number) => destinations(r, placed, i);
  const next =
    layout === "order" || layout === "bridge" || layout === "stairs"
      ? cards.findIndex((_, i) =>
          available(i).includes(slots.findIndex((_, j) => !at(j).length)),
        )
      : cards.findIndex((_, i) => available(i).length > 0);
  const hint = picked !== undefined && available(picked).length ? picked : next;
  const hinted = available(hint)[0];
  const narrative =
    layout === "story"
      ? slots.flatMap((s) => [s.prefix ?? "", s.text])
      : r.caption
        ? [r.caption]
        : [];
  usePrompt(p, r, r.question, r.source, narrative);
  const tap = (i: number) => {
    explain("");
    reader.speakText(cards[i].text);
    if (
      (comic && slots.length === 1) ||
      (layout === "order" && slots.length - placed.size === 1)
    ) {
      put(
        i,
        slots.findIndex((_, j) => !at(j).length),
      );
      return;
    }
    select(i === picked ? undefined : i);
  };
  function put(i: number, j: number) {
    if (solved || placed.has(i)) return;
    select(undefined);
    // Two identical כלי ראשון cards may be placed in either order.
    const chosen = cards.findIndex(
      (c, k) =>
        c.text === cards[i].text &&
        c.pic === cards[i].pic &&
        available(k).includes(j),
    );
    if (chosen < 0) {
      if (
        (layout === "loaves" && at(j).length === 2) ||
        (layout === "kiddush" && at(j).length)
      )
        return;
      explain(
        comic?.miss ??
          (layout === "loaves"
            ? "צריך חלה שלמה"
            : layout === "amidah" && !cards[i].to.length
              ? "לא היום"
              : layout === "table" && cards[i].pic === "challah_cover"
                ? "קודם מניחים את החלות"
                : ""),
      );
      p.submitAnswer(false);
      return;
    }
    p.dismissHint();
    explain("");
    set(new Map(placed).set(chosen, j));
    const speech = cards[chosen].said ?? cards[chosen].text;
    if (placed.size + 1 === target)
      p.submitAnswer(true, {
        explanation: r.done,
        completionSpeech: r.done ?? speech,
      });
    else reader.speakText(speech);
  }
  function choose(j: number) {
    if (picked !== undefined) put(picked, j);
    else if ((comic && cards.length === 1) || layout === "kiddush")
      put(
        cards.findIndex((_, i) => !placed.has(i)),
        j,
      );
    else reader.speakText(slots[j].text);
  }
  const buttons = cards.map((c, i) =>
    placed.has(i) ? null : (
      <Piece
        key={i}
        hint={hintActive && hint === i}
        selected={picked === i}
        onTap={() => tap(i)}
        disabled={solved}
        onDrop={(j) => put(i, j)}
      >
        {face(c)}
      </Piece>
    ),
  );
  if (layout === "amidah")
    return (
      <>
        {r.caption && <strong className={styles.caption}>{r.caption}</strong>}
        <AmidahBook hint={hintActive ? hinted : undefined} solved={solved}>
          {slots.map((slot, j) => {
            const filled = at(j);
            return (
              <Piece
                key={j}
                slot={j}
                disabled={solved}
                onTap={() => choose(j)}
                hint={hintActive && hinted === j}
                className={filled.length ? styles.filled : styles.slot}
              >
                {slot.text}
                {filled.map((t) => (
                  <span key={t.text} className={styles.placed}>
                    {t.said ?? t.text}
                  </span>
                ))}
              </Piece>
            );
          })}
        </AmidahBook>
        <div className={styles.row}>{buttons}</div>
        {miss && <span role="status">{miss}</span>}
      </>
    );
  if (comic)
    return (
      <>
        <div className={styles.strip}>
          <Frame actors={comic.before} story={comic}>
            <span className={styles.thought}>
              <Pic name={comic.thought} />
            </span>
          </Frame>
          <Frame actors={solved ? comic.after : comic.still} story={comic}>
            {!solved &&
              comic.targets.map(([pic, x, y, h], j) => (
                <Piece
                  key={j}
                  slot={j}
                  label={slots[j].text}
                  hint={hintActive && hinted === j}
                  className={styles.actor}
                  onTap={() => choose(j)}
                  style={{
                    left: `${x * 100}%`,
                    bottom: `${(1 - y) * 100}%`,
                    height: `${h * 100}%`,
                  }}
                >
                  {!comic.still.some((a) => a[0] === pic) && (
                    <Pic name={pic} style={{ opacity: 0.35, height: "100%" }} />
                  )}
                </Piece>
              ))}
          </Frame>
          <Frame actors={solved ? comic.end : []} story={comic}>
            {solved ? (
              <strong className={styles.heart}>♥</strong>
            ) : (
              <strong>?</strong>
            )}
          </Frame>
        </div>
        <div className={styles.row}>{buttons}</div>
        {miss && <span role="status">{miss}</span>}
      </>
    );
  const road = layout === "bridge" || layout === "stairs";
  const ladder = layout === "ladder";
  const story = layout === "story";
  const table = layout === "table";
  const stops = slots.map(
    (s, i) =>
      at(i).length > 0 || (ladder && !cards.some((c) => c.to.includes(i))),
  );
  const walked = ladder
    ? stops.slice().reverse().indexOf(false)
    : stops.indexOf(false);
  const steps = walked === -1 ? slots.length : walked;
  return (
    <>
      {r.caption && <strong className={styles.caption}>{r.caption}</strong>}
      <div
        className={styles.slots}
        data-layout={layout}
        data-day={layout === "order" && p.level === 1}
      >
        {road && (
          <Pic
            name="kid_boy"
            style={{
              position: "absolute",
              right: `calc(${(steps * 90) / slots.length}% + 1%)`,
              bottom:
                layout === "stairs"
                  ? `calc(var(--space) + ${48 + Math.max(0, steps - 1) * 22}px)`
                  : "118px",
              objectPosition: "bottom",
              height: "34%",
              width: "9%",
              transition: "all .5s",
              pointerEvents: "none",
            }}
          />
        )}
        {ladder && (
          <Pic
            name="kid_boy"
            size={56}
            style={{
              position: "absolute",
              right: -42,
              bottom: `${Math.max(0, steps - 1) * 12.5}%`,
              transition: "bottom .5s",
            }}
          />
        )}
        {table && (
          <div
            className={styles.window}
            data-night={solved || r.caption === "מוצאי שבת"}
          >
            <Pic
              name={
                r.caption === "מוצאי שבת" ? "stars" : solved ? "moon" : "sun"
              }
            />
          </div>
        )}
        {slots.map((slot, j) => {
          const filled = at(j);
          const replacing = story || ladder || layout === "stairs";
          const busy =
            (road ||
              ladder ||
              story ||
              layout === "order" ||
              layout === "street") &&
            stops[j];
          const shade = table && slot.pic === "challah" && filled.length === 1;
          const figure = shade
            ? { text: "כיסוי חלות", pic: "challah_cover" }
            : slot;
          return (
            <span
              className={styles.entry}
              key={j}
              style={{ marginBottom: layout === "stairs" ? 22 * j : 0 }}
            >
              {slot.prefix && <span>{slot.prefix} </span>}
              <Piece
                slot={j}
                disabled={solved || busy}
                onTap={() => choose(j)}
                hint={hintActive && hinted === j}
                className={
                  filled.length || (ladder && busy)
                    ? styles.filled
                    : styles.slot
                }
                label={table ? figure.text : undefined}
              >
                {table ? (
                  face(
                    {
                      ...figure,
                      pic:
                        solved && figure.pic === "candles"
                          ? "candles_lit"
                          : solved && figure.pic === "havdalah_candle"
                            ? "havdalah_candle_lit"
                            : filled.length === 2
                              ? "challah_cover"
                              : figure.pic,
                    },
                    true,
                    !filled.length || shade,
                  )
                ) : (
                  <>
                    {(!replacing || !filled.length) && face(slot)}
                    {filled.map((t, i) => (
                      <span key={i} className={styles.placed}>
                        {t.pic &&
                        (layout === "loaves" ||
                          layout === "order" ||
                          layout === "kiddush") ? (
                          <Pic name={t.pic} size={34} />
                        ) : null}
                        {layout === "order" ? (
                          <span>
                            {t.text}
                            {t.said && <small>{t.said}…</small>}
                          </span>
                        ) : (
                          (t.said ?? t.text)
                        )}
                      </span>
                    ))}
                  </>
                )}
              </Piece>
            </span>
          );
        })}
      </div>
      <div className={styles.row}>{buttons}</div>
      {miss && <span role="status">{miss}</span>}
    </>
  );
}

// Keep the placement coordinates in physical image space, including under RTL.
function World({
  bank,
  items,
  rest,
  seals,
  good,
  sunset = false,
}: {
  bank: WordBank;
  items: string[];
  rest: boolean;
  seals: number;
  good: boolean;
  sunset?: boolean;
}) {
  const has = (k: string) => items.includes(k);
  return (
    <div
      className={styles.world}
      data-slot={0}
      data-light={has("light")}
      data-sky={has("sky")}
      data-sunset={sunset || undefined}
    >
      {has("stars") && (
        <Pic
          name="stars"
          style={{
            position: "absolute",
            top: 0,
            left: "3%",
            width: "38%",
            height: "42%",
          }}
        />
      )}
      {has("land") && <span className={styles.island} />}
      {items.map((k) => {
        const pos = bank.creation.homes[k];
        if (!pos) return null;
        const [x, y, h] = pos;
        const setting = sunset && k === "sun";
        return (
          <Pic
            name={creationArt[k] ?? `organism_${k}`}
            key={k}
            className={setting ? styles.settingSun : undefined}
            style={{
              position: "absolute",
              left: `${x * 100}%`,
              top: setting ? "44%" : `${y * 100}%`,
              height: `${h * 100}%`,
              width: `${h * 76}%`,
              transform: "translate(-50%,-50%)",
            }}
          />
        );
      })}
      {rest && (
        <span className={styles.glow}>
          <Pic name="candles_lit" style={{ height: "50%" }} />
        </span>
      )}
      <div className={styles.seals}>
        {Array.from({ length: seals }, (_, i) => (
          <b key={i}>כי טוב</b>
        ))}
        {good && <b>טוב מאד</b>}
      </div>
    </div>
  );
}

function Twilight({
  p,
  lesson,
  discoveries,
  onDiscover,
  children,
}: {
  p: Session & { round: PickRound };
  lesson: WordBank["twilight"];
  discoveries: number[];
  onDiscover: (indices: number[]) => void;
  children: ReactNode;
}) {
  const { reader, solved, hintActive } = p;
  const { gifts, additions } = lesson;
  const next = gifts.findIndex((_, i) => !discoveries.includes(i));
  const selected = discoveries.at(-1);
  const gift = selected === undefined ? null : gifts[selected];
  function reveal(i: number) {
    p.dismissHint();
    // Keep the last light selected even on replay, without counting it twice.
    onDiscover([...discoveries.filter((n) => n !== i), i]);
    reader.speakText(gifts[i].name, { followUps: [gifts[i].detail] });
  }
  const spoken = (text: string) => (
    <SpokenText text={text} highlight={reader.highlightFor(text)} />
  );
  return (
    <div className={styles.twilight}>
      <div className={styles.sunset}>
        <div
          className={styles.lights}
          role="group"
          aria-label="אורות בין השמשות"
        >
          {gifts.map(({ art, name }, i) => {
            const opened = discoveries.includes(i);
            return (
              <Piece
                key={art}
                label={opened ? name : `אור ${i + 1}`}
                selected={selected === i}
                disabled={solved}
                hint={hintActive && i === next}
                onTap={() => reveal(i)}
              >
                {opened ? (
                  <img src={`/generated/art/${art}.svg`} alt="" />
                ) : (
                  <span aria-hidden="true">✦</span>
                )}
              </Piece>
            );
          })}
        </div>
        {children}
      </div>
      <div className={styles.discovery}>
        <span role="status">
          גיליתם {discoveries.length} מתוך {gifts.length}
        </span>
        {!gift && <span>געו באורות כדי לגלות מה נברא</span>}
        {gift && selected !== undefined && (
          <Piece
            className={styles.gift}
            onTap={() => reveal(selected)}
            disabled={solved}
          >
            <img src={`/generated/art/${gift.art}.svg`} alt="" />
            <strong>
              {spoken(gift.name)} <span aria-hidden="true">🔊</span>
            </strong>
            {spoken(gift.detail)}
          </Piece>
        )}
        {next === -1 && (
          <>
            {additions.map((text) => (
              <Piece
                className={styles.opinion}
                key={text}
                onTap={() => reader.speakText(text)}
                disabled={solved}
              >
                <span aria-hidden="true">🔊</span>
                {spoken(text)}
              </Piece>
            ))}
            <Piece
              className={styles.toShabbat}
              onTap={() => p.submitAnswer(true, { explanation: p.round.done })}
              disabled={solved}
            >
              לקראת שבת
            </Piece>
          </>
        )}
      </div>
    </div>
  );
}

function Rest({ p, verse }: { p: Session; verse?: string }) {
  const submit = useRef(p.submitAnswer);
  submit.current = p.submitAnswer;
  useEffect(() => {
    let ms = 5000;
    let start = 0;
    let timer: ReturnType<typeof setTimeout> | undefined;
    function toggle() {
      if (timer) {
        clearTimeout(timer);
        ms -= performance.now() - start;
        timer = undefined;
      }
      if (!document.hidden) {
        start = performance.now();
        timer = setTimeout(
          () => submit.current(true, { explanation: verse }),
          ms,
        );
      }
    }
    toggle();
    document.addEventListener("visibilitychange", toggle);
    return () => {
      clearTimeout(timer);
      document.removeEventListener("visibilitychange", toggle);
    };
  }, [verse]);
  useEffect(() => {
    if (!p.reader.soundOn) return;
    const audio = new Audio("/generated/audio/shabbat_song.m4a");
    audio.loop = true;
    audio.volume = 0.16;
    const toggle = () => {
      if (document.hidden) audio.pause();
      else void audio.play().catch(() => {});
    };
    document.addEventListener("visibilitychange", toggle);
    toggle();
    return () => {
      audio.pause();
      document.removeEventListener("visibilitychange", toggle);
    };
  }, [p.reader.soundOn]);
  return null;
}

function Choose(p: Session & { round: PickRound }) {
  const { round: r, reader, hintActive, solved } = p;
  const [used, set] = useState<number[]>([]);
  const [seals, stamp] = useState(0);
  const [discoveries, discover] = useState<number[] | null>(null);
  const twilight = discoveries && r.twilight;
  const [phase, next] = useState(0);
  const [options] = useState(() => shuffleArray([true, false]));
  const { cards, layout, required, caption } = r;
  const ready = used.length === required.length;
  const stamping = r.stampCount !== undefined && ready;
  const rest = layout === "creation" && p.stage === 6;
  const bubbles = layout === "bubbles";
  const talk = layout === "talk";
  const acts = layout === "acts";
  const borer = layout === "borer";
  const eve = layout === "eve";
  const pack = layout === "pack";
  const world = layout === "creation";
  const call = required[Math.min(used.length, required.length - 1)];
  const items = used.map((i) => cards[i]);
  const [day, pic] = caption?.split(":") ?? [];
  const question = bubbles
    ? cards[call].text
    : stamping
      ? "כמה פעמים נאמר ״כי טוב״ ביום הזה?"
      : borer
        ? ["מתי בוררים?", "במה בוררים?", "מה לוקחים?"][phase]
        : r.question;
  usePrompt(
    p,
    r,
    twilight?.question ?? question,
    twilight
      ? "אבות ה׳, ו׳"
      : pack
        ? "מה מוסיפים היום? אין היום מועד נוסף"
        : r.source,
    day ? [day] : [],
    twilight && discoveries
      ? discoveries.length < twilight.gifts.length
      : !rest,
  );
  function choose(i: number) {
    if (solved || used.includes(i)) return;
    if (!canPick(r, used, i)) {
      p.submitAnswer(false);
      return;
    }
    p.dismissHint();
    set([...used, i]);
    if (used.length + 1 === required.length && r.stampCount === undefined)
      p.submitAnswer(true, {
        explanation: r.done,
        completionSpeech: r.done && world ? cards[i].text : r.done,
      });
    else if (!bubbles) reader.speakText(cards[i].text);
  }
  function finishStamps() {
    p.dismissHint();
    if (seals !== r.stampCount) {
      stamp(0);
      p.submitAnswer(false);
      return;
    }
    if (r.twilight) {
      p.submitAnswer(true, { partial: true });
      discover([]);
    } else p.submitAnswer(true, { explanation: r.done });
  }
  const scene = world && (
    <World
      bank={p.bank}
      items={[...(r.world ?? []), ...items.map((t) => t.pic!)]}
      rest={rest}
      seals={seals}
      good={!!twilight || (solved && p.stage === 5 && stamping)}
      sunset={!!twilight}
    />
  );
  if (twilight && discoveries)
    return (
      <Twilight
        p={p}
        lesson={twilight}
        discoveries={discoveries}
        onDiscover={discover}
      >
        {scene}
      </Twilight>
    );
  const actDone = (name: string) => items.some((v) => v.text === name);
  const night = eve
    ? ready
    : actDone("צאת הכוכבים") ||
      caption === "סימן יבנ״ה" ||
      caption === "ליל יום טוב במוצאי שבת";
  const lit =
    actDone("הדלקת נרות") ||
    actDone("הדלקה") ||
    (eve && ready) ||
    caption === "ליל יום טוב במוצאי שבת";
  return (
    <>
      {day && <strong className={styles.caption}>{day}</strong>}
      {scene}
      {rest && <Rest p={p} verse={r.done} />}
      {stamping && !solved && (
        <div className={styles.row}>
          <Piece
            onTap={() => stamp(seals + 1)}
            disabled={seals >= 3}
            hint={hintActive && seals < r.stampCount!}
          >
            כי טוב
          </Piece>
          <Piece
            onTap={() => stamp(0)}
            disabled={seals === 0}
            hint={hintActive && seals > r.stampCount!}
          >
            מחקו
          </Piece>
          <Piece
            onTap={finishStamps}
            hint={hintActive && seals === r.stampCount}
          >
            סיימנו
          </Piece>
        </div>
      )}
      {pack && (
        <div className={styles.book} data-slot={0}>
          <Pic name={pic} size={76} />
          {items.map((t) => (
            <strong key={t.text}>{t.text}</strong>
          ))}
        </div>
      )}
      {(acts || eve) && (
        <div className={styles.room} data-lit={lit} data-slot={0}>
          <div className={styles.window} data-night={night}>
            <Pic
              name={night ? "stars" : "sun"}
              style={{
                height: "65%",
                transform: `translateY(${eve && !ready ? used.length * 20 : 0}%)`,
              }}
            />
          </div>
          {lit && <Pic name="candles_lit" />}
          {actDone("כיסוי עיניים") && <Pic name="cover_eyes" />}
          {(actDone("קידוש") || actDone("יין") || actDone("בורא פרי הגפן")) && (
            <Pic name="kiddush_cup" style={{ transform: "translateY(-15%)" }} />
          )}
          {(actDone("בשמים") || actDone("בורא מיני בשמים")) && (
            <Pic name="spice_box" />
          )}
          {(actDone("נר") || actDone("בורא מאורי האש")) && !lit && (
            <Pic name="havdalah_candle_lit" />
          )}
          {actDone("נטילת ידיים") && (
            <Pic name="natla" style={{ transform: "rotate(-45deg)" }} />
          )}
          {(caption === "ליל שבת" || eve) && (
            <Pic
              name={
                actDone("כיסוי החלות") && !actDone("המוציא")
                  ? "challah_cover"
                  : "challah"
              }
            />
          )}
          {(actDone("ברכה") || actDone("הבדלה")) && <Pic name="siddur" />}
        </div>
      )}
      {acts && (
        <div className={styles.receipts}>
          {items.map((t) => (
            <span key={t.text}>{t.text}</span>
          ))}
        </div>
      )}
      {(talk || bubbles) && (
        <div className={styles.grass} data-slot={0}>
          {talk ? (
            <>
              <Pic name="kid_boy" />
              <Pic name="kid_friend" />
            </>
          ) : (
            items.map((t) => <Pic key={t.text} name={t.pic!} />)
          )}
        </div>
      )}
      {!stamping && !rest && (
        <div className={borer ? styles.bowl : styles.row} data-layout={layout}>
          {cards.map((t, i) => {
            if (used.includes(i)) return null;
            const name = world
              ? (creationArt[t.pic!] ?? `organism_${t.pic}`)
              : t.pic;
            return (
              <Piece
                key={i}
                disabled={solved || (borer && phase < 2)}
                onTap={() => choose(i)}
                onDrop={(j) => {
                  if (j === 0) choose(i);
                }}
                hint={hintActive && i === call && (!borer || phase === 2)}
                className={bubbles || talk ? styles.bubble : ""}
              >
                {bubbles && t.said ? (
                  <>
                    <span className={styles.row}>
                      {[1, 2, 3].map((n) => (
                        <Pic key={n} name={name!} size={26} />
                      ))}
                    </span>
                    {t.text}
                  </>
                ) : (
                  face({ ...t, pic: name })
                )}
              </Piece>
            );
          })}
        </div>
      )}
      {borer &&
        (phase < 2 ? (
          <div className={styles.row}>
            {options.map((correct) => (
              <Piece
                key={String(correct)}
                hint={hintActive && correct}
                onTap={() => {
                  if (!correct) p.submitAnswer(false);
                  else {
                    p.dismissHint();
                    next(phase + 1);
                  }
                }}
              >
                <Pic
                  name={
                    phase === 0
                      ? correct
                        ? "challah"
                        : "moon"
                      : correct
                        ? "hand"
                        : "sieve"
                  }
                  size={60}
                />
                {phase === 0
                  ? correct
                    ? "לפני הסעודה"
                    : "בבוקר, לערב"
                  : correct
                    ? "ביד"
                    : "במסננת"}
              </Piece>
            ))}
          </div>
        ) : (
          <div className={styles.plate} data-slot={0}>
            {items.map((_, i) => (
              <Pic name="strawberry" size={40} key={i} />
            ))}
          </div>
        ))}
    </>
  );
}

function Growing(p: Session & { round: Tree }) {
  const { round: r, reader, solved, hintActive } = p;
  const [fallen, set] = useState<number[]>([]);
  const [leaves, hang] = useState<string[]>([]);
  const { root, words } = r;
  const [word, pattern] =
    root.openings.find(([, v]) =>
      [...v].some((n) => n !== "-" && !fallen.includes(+n)),
    ) ?? root.openings.at(-1)!;
  const grown = fallen.length === root.letters.length;
  usePrompt(
    p,
    r,
    grown ? "מי מהמשפחה?" : r.question,
    grown
      ? "גוררים אל העץ מילים מאותו שורש"
      : word === root.openings[0][0]
        ? r.source
        : "האות שנעלמה חוזרת במילה הזאת",
    grown ? [] : [word],
  );
  function tap(i: number) {
    if (pattern[i] === "-") {
      p.submitAnswer(false);
      return;
    }
    p.dismissHint();
    if (!fallen.includes(+pattern[i])) set([...fallen, +pattern[i]]);
  }
  function add(w: string) {
    if (solved || leaves.includes(w)) return;
    if (!root.family.includes(w)) {
      p.submitAnswer(false);
      return;
    }
    hang([...leaves, w]);
    p.dismissHint();
    if (leaves.length + 1 === root.family.length)
      p.submitAnswer(true, { explanation: r.done, completionSpeech: r.done });
    else reader.speakText(w);
  }
  const first = words.find(
    (w) => root.family.includes(w) && !leaves.includes(w),
  );
  return (
    <>
      <div className={styles.tree} data-slot={0}>
        <Pic
          name="tree_bare"
          style={{
            position: "absolute",
            inset: 0,
            height: "100%",
            width: "100%",
          }}
        />
        <Pic
          name="tree_green"
          style={{
            position: "absolute",
            inset: 0,
            height: "100%",
            width: "100%",
            opacity: fallen.length / root.letters.length,
            transition: "opacity .5s",
          }}
        />
        <div className={styles.row}>
          {grown
            ? leaves.map((w) => (
                <strong className={styles.leaf} key={w}>
                  {w}
                </strong>
              ))
            : [...word].map((ch, i) => (
                <Piece
                  key={i}
                  className={styles.letter}
                  disabled={fallen.includes(+pattern[i])}
                  onTap={() => tap(i)}
                  hint={
                    hintActive &&
                    pattern[i] !== "-" &&
                    !fallen.includes(+pattern[i])
                  }
                >
                  {ch}
                </Piece>
              ))}
        </div>
        {solved && <Pic name="sparkles" size={62} />}
        <div className={styles.stones}>
          {[...root.letters].map((ch, i) => (
            <b key={i}>
              {fallen.includes(i)
                ? i === root.letters.length - 1
                  ? ch === "נ"
                    ? "ן"
                    : ch === "מ"
                      ? "ם"
                      : ch
                  : ch
                : "?"}
            </b>
          ))}
        </div>
      </div>
      {grown && (
        <div className={styles.row}>
          {words.map((w) =>
            leaves.includes(w) ? null : (
              <Piece
                key={w}
                hint={hintActive && w === first}
                onDrop={() => add(w)}
                onTap={() => add(w)}
                disabled={solved}
              >
                {w}
              </Piece>
            ),
          )}
        </div>
      )}
    </>
  );
}

const endings = { im: "ים", ot: "ות", ayim: "יים" };
function MagicWords(p: Session & { round: Magic }) {
  const { round: r, hintActive, reader, solved } = p;
  const [index, advance] = useState(0);
  const [found, set] = useState<number[]>([]);
  const [miss, explain] = useState("");
  const [picked, select] = useState<number>();
  const spell = r.spells[index];
  const ready = found.length === spell.parts.length;
  const next = spell.parts.findIndex((_, i) => !found.includes(i));
  usePrompt(p, r, r.question, r.source, [
    ...spell.parts.map((t) => t[0]),
    spell.two ? "שניים" : "הרבה",
  ]);
  useEffect(() => {
    if (index > 0)
      reader.speakText(spell.parts[0][0], {
        followUps: [
          ...spell.parts.slice(1).map((t) => t[0]),
          spell.two ? "שניים" : "הרבה",
        ],
      });
  }, [index]);
  useEffect(() => {
    if (!ready || solved || index + 1 >= r.spells.length) return;
    const id = setTimeout(() => {
      advance(index + 1);
      set([]);
    }, 1100);
    return () => clearTimeout(id);
  }, [ready, index, solved]);
  function put(i: number, j: number) {
    if (ready || found.includes(j)) return;
    const ending = r.endings[i];
    select(undefined);
    if (spell.parts[j][2] !== ending) {
      explain(
        spell.two
          ? "כאן יש שניים"
          : ending === "ayim"
            ? "כאן יש הרבה"
            : "סיומת אחרת",
      );
      p.submitAnswer(false);
      return;
    }
    explain("");
    p.dismissHint();
    set([...found, j]);
    if (
      found.length + 1 === spell.parts.length &&
      index + 1 === r.spells.length
    )
      p.submitAnswer(true, {
        explanation: spell.parts.map((t) => t[1]).join(" "),
        completionSpeech: r.done,
      });
    else reader.speakText(spell.parts[j][1]);
  }
  return (
    <>
      <div className={styles.plate} data-slot={next}>
        {Array.from({ length: ready ? (spell.two ? 2 : 4) : 1 }, (_, i) => (
          <Pic name={spell.pic} key={i} />
        ))}
        <span className={styles.tag}>{spell.two ? "×2" : "הרבה"}</span>
      </div>
      <div className={styles.row}>
        {spell.parts.map(([a, b], j) => (
          <Piece
            key={j}
            slot={j}
            disabled={found.includes(j)}
            onTap={() =>
              picked === undefined ? reader.speakText(a) : put(picked, j)
            }
            hint={hintActive && j === next}
          >
            {found.includes(j) ? b : a}
          </Piece>
        ))}
      </div>
      <div className={styles.row}>
        {r.endings.map((e, i) => (
          <Piece
            key={i}
            selected={picked === i}
            disabled={ready}
            hint={hintActive && spell.parts[next]?.[2] === e}
            onTap={() =>
              spell.parts.length - found.length === 1 ? put(i, next) : select(i)
            }
            onDrop={(j) => put(i, j)}
          >
            ־{endings[e]}
          </Piece>
        ))}
      </div>
      <span role="status">
        {miss || (
          <bdi dir="ltr">
            {index + 1} / {r.spells.length}
          </bdi>
        )}
      </span>
    </>
  );
}

function Machine(p: Session & { round: Reel }) {
  const { round: r, reader, hintActive, solved } = p;
  const [done, print] = useState<string[]>([]);
  const [v, set] = useState(0);
  const [miss, explain] = useState("");
  const start = useRef(0);
  const order = r.orders[Math.min(done.length, r.orders.length - 1)];
  const word = order.words[v];
  usePrompt(p, r);
  function turn(n: number) {
    const k = (v + n + 4) % 4;
    set(k);
    explain("");
    reader.speakText(order.words[k]);
  }
  function stamp() {
    if (word !== order.answer) {
      explain(
        order.forms.includes(word)
          ? order.male
            ? "זה בזכר"
            : "זה בנקבה"
          : order.group === "plain"
            ? "מספר אחר"
            : "סופרים שוב",
      );
      p.submitAnswer(false);
      return;
    }
    const phrase = order.before ? [order.word, word] : [word, order.word];
    print([...done, phrase.join(" ")]);
    p.dismissHint();
    explain("");
    if (done.length + 1 === r.orders.length)
      p.submitAnswer(true, {
        explanation: phrase.join(" "),
        completionSpeech: word,
      });
    else {
      reader.speakText(phrase[0], { followUps: [phrase[1]] });
      set(0);
    }
  }
  return (
    <>
      <div className={styles.machine}>
        <div className={styles.count}>
          {order.group === "plain" ? (
            <>
              <Pic name={order.pic} />
              <b>{order.amount}</b>
            </>
          ) : (
            Array.from({ length: order.amount }, (_, i) => (
              <Pic key={i} name={order.pic} />
            ))
          )}
        </div>
        <div className={styles.row}>
          {order.before && <b>{order.word}</b>}
          <div className={styles.reel}>
            <Piece
              disabled={solved}
              label="המילה הקודמת"
              onTap={() => turn(-1)}
            >
              ▲
            </Piece>
            <button
              type="button"
              disabled={solved}
              data-hint={(hintActive && word === order.answer) || undefined}
              onPointerDown={(e) => {
                start.current = e.clientY;
                e.currentTarget.setPointerCapture(e.pointerId);
              }}
              onPointerUp={(e) => {
                if (Math.abs(start.current - e.clientY) > 12)
                  turn(Math.sign(start.current - e.clientY));
              }}
              onKeyDown={(e) => {
                if (["ArrowDown", "ArrowUp"].includes(e.key)) {
                  e.preventDefault();
                  turn(e.key === "ArrowUp" ? -1 : 1);
                }
              }}
              onClick={(e) => {
                if (!e.detail) turn(1);
                else reader.speakText(word);
              }}
            >
              <b key={word}>{word}</b>
            </button>
            <Piece disabled={solved} label="המילה הבאה" onTap={() => turn(1)}>
              ▼
            </Piece>
          </div>
          {!order.before && <b>{order.word}</b>}
        </div>
        <Piece
          disabled={solved}
          onTap={stamp}
          hint={hintActive && word === order.answer}
        >
          הדפסה
        </Piece>
      </div>
      <div role="status">{hintActive ? order.answer : miss}</div>
      <div className={styles.receipts}>
        {done.map((t) => (
          <span key={t}>{t}</span>
        ))}
      </div>
    </>
  );
}

function Sun(p: Session & { round: Sky }) {
  const { round: r, reader, solved, hintActive } = p;
  const [i, advance] = useState(0);
  const [hour, set] = useState(0.36);
  const at = [0.16, 0.55, 0.86];
  const deed = r.deeds[i];
  const dark = hour > 0.75;
  usePrompt(p, r, r.question, "גררו את השמש לשעה הנכונה", [deed.text]);
  function stop(k: number) {
    set(at[k]);
    if (deed.at !== k) {
      p.submitAnswer(false);
      return;
    }
    p.dismissHint();
    if (i + 1 === r.deeds.length)
      p.submitAnswer(true, { explanation: r.done, completionSpeech: r.done });
    else {
      advance(i + 1);
      reader.speakText(r.deeds[i + 1].text);
    }
  }
  function pos(e: React.PointerEvent<HTMLButtonElement>) {
    const rect = e.currentTarget.getBoundingClientRect();
    return Math.max(
      0.02,
      Math.min(0.98, (rect.right - e.clientX) / rect.width),
    );
  }
  return (
    <>
      <div className={styles.row}>
        <Pic name={deed.pic!} size={60} />
        <strong>{deed.text}</strong>
      </div>
      <button
        type="button"
        className={styles.sky}
        disabled={solved}
        aria-label="הזיזו את השמש"
        style={{
          background: `linear-gradient(${dark ? "#1b2550" : hour > 0.44 ? "#faa566" : "#85d7ff"},${dark ? "#475393" : "#ffedd1"} 80%,${dark ? "#477154" : "#96c96e"} 80%)`,
        }}
        onPointerDown={(e) => {
          e.currentTarget.setPointerCapture(e.pointerId);
          set(pos(e));
        }}
        onPointerMove={(e) => {
          if (e.currentTarget.hasPointerCapture(e.pointerId)) set(pos(e));
        }}
        onPointerUp={(e) => {
          const h = pos(e);
          stop(
            r.times.reduce((best, k) =>
              Math.abs(at[k] - h) < Math.abs(at[best] - h) ? k : best,
            ),
          );
        }}
        onClick={(e) => {
          if (!e.detail)
            stop(
              r.times.reduce((best, k) =>
                Math.abs(at[k] - hour) < Math.abs(at[best] - hour) ? k : best,
              ),
            );
        }}
      >
        {dark && (
          <Pic
            name="stars"
            style={{
              position: "absolute",
              top: 0,
              width: "90%",
              height: "70%",
            }}
          />
        )}
        <Pic
          name={dark ? "moon" : "sun"}
          style={{
            position: "absolute",
            right: `${5 + hour * 90}%`,
            top: `${32 - 26 * Math.sin(Math.PI * hour)}%`,
            transform: "translateX(50%)",
            height: "28%",
            width: "14%",
          }}
        />
        <Pic
          name="house"
          style={{
            width: "50%",
            height: "64%",
            filter: dark ? "brightness(.72)" : "none",
          }}
        />
      </button>
      <div className={styles.row}>
        {r.times.map((k) => (
          <Piece
            key={k}
            disabled={solved}
            hint={hintActive && k === deed.at}
            onTap={() => stop(k)}
          >
            {["בוקר", "אחר הצהריים", "לילה"][k]}
          </Piece>
        ))}
      </div>
    </>
  );
}
