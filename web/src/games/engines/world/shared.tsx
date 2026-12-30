import { KeepPlaces } from "@/components/KeepPlaces";
import { shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { GameEngineProps } from "@/games/types";
import { type ReactNode, useEffect, useState } from "react";
import { drag } from "../drag";

export { drag };

type Bank<T> = Record<string, T>;
interface Icon {
  name: string;
  picture: string;
}
export interface Mood {
  label: string;
  question: string;
  choices: string[][];
  story: string;
  picture: string;
}
export interface Junction {
  users: { user: string; arm: number; way: string }[];
  before: string[][];
  signs: Bank<string>;
  circle: boolean;
}
export interface World {
  homes: Bank<Icon & { x: number; y: number; size: number }>;
  guests: Bank<Icon & { place: string; inside: string }>;
  habitats: (Icon & { animals: [string, string][] })[];
  diets: (Icon & { place: string; foods: string[]; teeth: boolean })[];
  bins: Bank<Icon & { rule: string }>;
  trash: Bank<Icon & { place: string }>;
  moods: Bank<Mood>;
  troubles: { mood: string; story: string; help: string; also: string }[];
  helpNames: Bank<string>;
  lines: Bank<{ name: string; vehicle: string }>;
  calls: Bank<{ story: string; picture: string; numbers: string[] }>;
  rooms: Bank<string>;
  shelters: Bank<{ story: string; rooms: string[] }>;
  signs: Bank<Icon & { street: string; place: string }>;
  shapes: Bank<Icon>;
  symbols: Bank<{ word: string; picture: string }>;
  orders: Bank<{
    text: string;
    picture: string;
    shape: string;
    symbol: string;
  }>;
  junctions: Junction[];
  drivers: Bank<Icon>;
  wear: Bank<{ name: string }>;
  skies: Bank<{ name: string; complaint: string; fits: string[] }>;
  plans: Bank<Icon & { sky: string }>;
}
export type Board = GameEngineProps & { data: World; total: number };
export const shuffle = shuffleArray;
export function pick<T>(a: T[]) {
  return a[Math.floor(Math.random() * a.length)];
}
export function Art({
  pic,
  size = 68,
}: { pic: string; size?: number | string }) {
  const file = /^(object|organism)_/.test(pic) ? pic : `object_${pic}`;
  return (
    <img
      draggable="false"
      alt=""
      src={`/generated/art/${file}.webp`}
      style={{
        width: size,
        maxWidth: "100%",
        aspectRatio: 1,
        objectFit: "contain",
      }}
    />
  );
}
export function useQuestion(
  p: Board,
  question: string,
  source?: string,
  narration: (string | Reading)[] = [],
  parts: (string | Reading)[] = [],
  foundation = false,
) {
  const { resolveReading } = p.reader;
  useEffect(() => {
    const read = (words: (string | Reading)[]) =>
      words
        .map((v) => (typeof v === "string" ? resolveReading(v) : v))
        .filter((r): r is Reading => !!r);
    const pieces = read(parts);
    const questionReading =
      pieces.length && pieces.length === parts.length
        ? new Reading(
            pieces.map((r) => r.spelling).join(" "),
            pieces.map((r) => r.pronunciation).join(" "),
          )
        : undefined;
    p.configureStage({
      total: p.total,
      question,
      source,
      questionReading,
      narration: read(narration),
      hasHint: true,
      foundation,
    });
  }, [
    question,
    source,
    narration.map((v) => (typeof v === "string" ? v : v.key)).join("/"),
    parts.map((v) => (typeof v === "string" ? v : v.key)).join("/"),
    resolveReading,
  ]);
}
export function useFeedback(p: Board) {
  const [msg, set] = useState("");
  return {
    msg: msg ? (
      <strong aria-live="polite" className="world-error">
        {msg}
      </strong>
    ) : null,
    fail: (text: string | Reading) => {
      if (text instanceof Reading) {
        set(text.text);
        p.submitAnswer(false, { retryWord: text });
        return;
      }
      set(text);
      p.submitAnswer(false);
      if (p.reader.resolveReading(text)) p.reader.speakText(text);
    },
    ok: (done: boolean, text?: string | Reading) => {
      set("");
      p.dismissHint();
      if (done)
        p.submitAnswer(true, {
          explanation: text instanceof Reading ? text.text : text,
          completionSpeech: text,
        });
    },
  };
}
export interface Tile {
  id: string;
  name: string;
  pic?: string;
  to: string;
  display?: ReactNode;
  parts?: Tile[];
}
export interface Place {
  id: string;
  name: string;
  rule?: string;
  aside?: boolean;
  view?: (here: Tile[]) => ReactNode;
}
export type Sorting = {
  question: string;
  source?: string;
  tiles: Tile[];
  places: Place[];
  done?: string;
  miss?: string;
};
export function Sort({ p, round }: { p: Board; round: Sorting }) {
  useQuestion(p, round.question, round.source);
  const [tray, setTray] = useState(round.tiles);
  const [placed, setPlaced] = useState<Tile[]>([]);
  const [selected, select] = useState("");
  const { msg, ok, fail } = useFeedback(p);
  const current = tray.find((t) => t.id === selected);
  function put(t: Tile, dest: string) {
    if (p.solved || !tray.includes(t)) return;
    select("");
    if (t.to !== dest)
      return fail(
        t.parts
          ? "קודם מפרקים"
          : (round.places.find((b) => b.id === dest)?.rule ??
              round.miss ??
              "נסו שוב"),
      );
    const next = tray.flatMap((a) => (a === t ? (t.parts ?? []) : [a]));
    setTray(next);
    setPlaced([...placed, t]);
    ok(!next.length, round.done);
  }
  function targets(aside: boolean) {
    return round.places
      .filter((b) => !!b.aside === aside)
      .map((b) => {
        const here = placed.filter((t) => t.to === b.id);
        return (
          <button
            key={b.id}
            type="button"
            data-destination={b.id}
            data-lit={p.hintActive && (current ?? tray[0])?.to === b.id}
            data-right={!!here.length}
            onClick={() =>
              current ? put(current, b.id) : p.reader.speakText(b.name)
            }
          >
            {b.view
              ? b.view(here)
              : here.map((t) => (
                  <Art key={t.id} pic={t.pic ?? t.id} size={44} />
                ))}
            {b.name}
          </button>
        );
      });
  }
  return (
    <>
      <div
        className="world-yard"
        style={
          {
            "--places": round.places.filter((b) => !b.aside).length,
          } as React.CSSProperties
        }
      >
        {targets(false)}
      </div>
      <div className="world-row">{targets(true)}</div>
      <div className="world-row">
        <KeepPlaces>
          {tray.map((t) => (
            <button
              key={t.id}
              type="button"
              {...drag((id) => put(t, id))}
              aria-pressed={current === t}
              data-lit={p.hintActive && !current && tray[0] === t}
              onClick={() => {
                if (!tray.includes(t)) return;
                select(t.id);
                if (t.name) p.reader.speakText(t.name);
              }}
            >
              {t.display ?? <Art pic={t.pic ?? t.id} />}
              {t.name}
            </button>
          ))}
        </KeepPlaces>
      </div>
      {msg}
    </>
  );
}
