"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import { Reading } from "@/core/reading";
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
import styles from "./WordSearch.module.css";
import {
  type Mark,
  type SearchBoard,
  type WordSearchData,
  dealWordSearch,
  line,
  match,
} from "./wordSearch";

const colors = ["#66dcb4", "#ffc762", "#a8b4ff", "#ff95ae", "#6bcafa"];

export default function WordSearchEngine(props: GameEngineProps) {
  const [data, setData] = useState<WordSearchData>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<WordSearchData>("word_search.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const boards = useMemo(
    () =>
      data &&
      DealHistory.dealFreshRounds(
        `WORD_SEARCH:${props.level}`,
        (board) => board.theme,
        () => dealWordSearch(data, props.level),
      ),
    [data, props.level, props.dealNonce],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את התפזורת. נסו לרענן את הדף.</p>;
  if (!boards) return <p>טוענים את התפזורת…</p>;
  return (
    <Search
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      board={boards[props.stage]}
      total={boards.length}
    />
  );
}

function Search({
  board,
  total,
  configureStage,
  reader,
  hintActive,
  dismissHint,
  submitAnswer,
  solved,
  paused,
}: GameEngineProps & { board: SearchBoard; total: number }) {
  const { size, words, letters, theme, placements } = board;
  const readings = useMemo(
    () => words.map((w) => new Reading(w.spelling, w.ipa)),
    [words],
  );
  const [marks, setMarks] = useState<Mark[]>([]);
  const [start, setStart] = useState<number>();
  const [drag, setDrag] = useState<number[]>();
  const grip = useRef<{ pointer: number; from: number } | null>(null);
  const locked = solved || paused;
  const found = (index: number) => marks.some((m) => m.index === index);
  const hint = hintActive ? words.findIndex((_, i) => !found(i)) : -1;
  const preview = drag ?? (start === undefined ? [] : [start]);

  useEffect(() => {
    configureStage({
      total,
      question: "מצאו את המילים",
      source: theme,
      hasHint: true,
      hintDurationMs: 3900,
    });
  }, [configureStage, theme, total]);

  function cancel() {
    grip.current = null;
    setDrag(undefined);
  }
  useEffect(() => {
    if (locked || hintActive) {
      cancel();
      setStart(undefined);
    }
    window.addEventListener("blur", cancel);
    document.addEventListener("visibilitychange", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      document.removeEventListener("visibilitychange", cancel);
    };
  }, [locked, hintActive]);

  function check(from: number, to: number) {
    setStart(undefined);
    const mark = match(board, from, to);
    if (!mark) {
      submitAnswer(false);
      return;
    }
    if (found(mark.index)) return;
    const next = [...marks, mark];
    setMarks(next);
    const reading = readings[mark.index];
    if (next.length === words.length)
      submitAnswer(true, { completionSpeech: reading });
    else {
      submitAnswer(true, { partial: true });
      reader.speakReading(reading);
    }
  }

  function tap(at: number) {
    if (locked) return;
    dismissHint();
    if (start === undefined) setStart(at);
    else if (start === at) setStart(undefined);
    else check(start, at);
  }

  function cellAt(e: PointerEvent<HTMLDivElement>) {
    const rect = e.currentTarget.getBoundingClientRect();
    const x = Math.floor(((e.clientX - rect.left) * size) / rect.width);
    const y = Math.floor(((e.clientY - rect.top) * size) / rect.height);
    return x < 0 || x >= size || y < 0 || y >= size ? -1 : y * size + x;
  }
  function begin(e: PointerEvent<HTMLDivElement>) {
    if (locked || !e.isPrimary || e.button !== 0) return;
    const from = cellAt(e);
    if (from < 0) return;
    dismissHint();
    e.currentTarget.setPointerCapture(e.pointerId);
    grip.current = { pointer: e.pointerId, from };
    setDrag(start === undefined ? [from] : line(size, start, from));
  }
  function follow(e: PointerEvent<HTMLDivElement>, finish: boolean) {
    const held = grip.current;
    if (!held || held.pointer !== e.pointerId || locked) return;
    const to = cellAt(e);
    if (!finish) {
      setDrag(line(size, held.from, to));
      return;
    }
    cancel();
    if (to < 0) return;
    if (to === held.from) tap(to);
    else check(held.from, to);
  }
  function focusCell(e: KeyboardEvent<HTMLButtonElement>, at: number) {
    const x = Number(e.key === "ArrowRight") - Number(e.key === "ArrowLeft");
    const y = Number(e.key === "ArrowDown") - Number(e.key === "ArrowUp");
    if (!x && !y) return;
    e.preventDefault();
    if ((at % size) + x < 0 || (at % size) + x >= size) return;
    e.currentTarget.parentElement
      ?.querySelector<HTMLButtonElement>(`[data-cell="${at + x + y * size}"]`)
      ?.focus();
  }
  function segment(cells: number[]) {
    const first = cells[0];
    const last = cells[cells.length - 1];
    return {
      x1: (first % size) * 100 + 50,
      y1: Math.floor(first / size) * 100 + 50,
      x2: (last % size) * 100 + 50,
      y2: Math.floor(last / size) * 100 + 50,
    };
  }

  return (
    <div className={styles.layout} data-testid="word-search">
      <div className={styles.frame}>
        <div
          className={styles.grid}
          dir="ltr"
          role="group"
          aria-label="לוח האותיות"
          data-testid="letter-grid"
          style={{ gridTemplateColumns: `repeat(${size},1fr)` }}
          onPointerDown={begin}
          onPointerMove={(e) => follow(e, false)}
          onPointerUp={(e) => follow(e, true)}
          onPointerCancel={cancel}
          onLostPointerCapture={cancel}
        >
          <svg
            aria-hidden="true"
            className={styles.lines}
            viewBox={`0 0 ${size * 100} ${size * 100}`}
            strokeLinecap="round"
          >
            {marks.map(({ index, cells }) => (
              <line
                key={index}
                data-mark={index}
                {...segment(cells)}
                stroke={colors[index]}
                strokeWidth="78"
                strokeOpacity=".68"
              />
            ))}
            {hint >= 0 && (
              <line
                data-clue={hint}
                {...segment(placements[hint])}
                stroke="#ffba35"
                strokeWidth="79"
                strokeOpacity=".72"
              />
            )}
            {preview.length > 0 && (
              <line
                data-preview=""
                {...segment(preview)}
                stroke="#52d2d6"
                strokeWidth="84"
                strokeOpacity=".57"
              />
            )}
          </svg>
          {letters.map((ch, at) => (
            <button
              key={at}
              type="button"
              disabled={locked}
              className={styles.letter}
              data-cell={at}
              aria-label={`${ch}, שורה ${Math.floor(at / size) + 1}, עמודה ${(at % size) + 1}`}
              style={{ fontSize: `clamp(16px,${56 / size}cqi,40px)` }}
              onKeyDown={(e) => focusCell(e, at)}
              onClick={(e) => {
                if (e.detail === 0) tap(at);
              }}
            >
              {ch}
            </button>
          ))}
        </div>
      </div>
      <div className={styles.sidebar}>
        <div className={styles.heading}>
          <strong>{theme}</strong>
          <span role="status">
            נמצאו {marks.length} מתוך {words.length}
          </span>
        </div>
        <div className={styles.list} data-count={words.length}>
          {words.map(({ word, art }, index) => (
            <button
              key={word}
              type="button"
              className={styles.word}
              aria-label={`השמעת המילה ${word}${found(index) ? ", נמצאה" : ""}`}
              data-word={index}
              data-found={found(index) || undefined}
              data-hint={hint === index || undefined}
              style={
                found(index)
                  ? {
                      borderColor: colors[index],
                      backgroundColor: `${colors[index]}38`,
                    }
                  : undefined
              }
              onClick={() => reader.speakReading(readings[index])}
            >
              <ArtImage stem={art} eager />
              <SpokenText text={word} highlight={reader.highlightFor(word)} />
              {found(index) && <b>✓</b>}
            </button>
          ))}
        </div>
        <span className={styles.help}>סמנו מהאות הראשונה עד האות האחרונה</span>
      </div>
    </div>
  );
}
