"use client";

import { ArtImage } from "@/components/ArtImage";
import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import styles from "./ArrowCrossword.module.css";
import {
  type CrosswordData,
  type Editor,
  type Layout,
  blankEditor,
  clueComplete,
  dealCrosswords,
  erase,
  hintCell,
  keys,
  selectCell,
  selectClue,
  typeLetters,
} from "./arrowCrossword";

function Arrow({ down }: { down: boolean }) {
  return (
    <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24">
      <path
        d="M20 12H4m7-7-7 7 7 7"
        transform={down ? "rotate(-90 12 12)" : undefined}
        fill="none"
        stroke="currentColor"
        strokeLinecap="round"
        strokeLinejoin="round"
        strokeWidth="3.5"
      />
    </svg>
  );
}

export default function ArrowCrosswordEngine(props: GameEngineProps) {
  const [data, setData] = useState<CrosswordData>();
  const [failed, setFailed] = useState(false);
  useEffect(() => {
    loadGeneratedJson<CrosswordData>("arrow_crossword.json")
      .then(setData)
      .catch(() => setFailed(true));
  }, []);
  const rounds = useMemo(
    () =>
      data &&
      DealHistory.dealFreshRounds(
        `ARROW_CROSSWORD:${props.level}`,
        (r) => r.entries.map((e) => e.word).join(","),
        () => dealCrosswords(data, props.level),
      ),
    [data, props.level, props.dealNonce],
  );
  if (failed)
    return <p role="alert">לא ניתן לטעון את התשחץ. נסו לרענן את הדף.</p>;
  if (!rounds) return <p>טוענים את התשחץ…</p>;
  return (
    <Puzzle
      key={`${props.level}:${props.stage}:${props.dealNonce}`}
      {...props}
      grid={rounds[props.stage]}
      total={rounds.length}
    />
  );
}

function Puzzle({
  grid,
  total,
  configureStage,
  submitAnswer,
  reader,
  paused,
  solved,
  hintActive,
  dismissHint,
}: GameEngineProps & { grid: Layout; total: number }) {
  const [state, setState] = useState(() => blankEditor(grid));
  const [draft, setDraft] = useState<string>();
  const composing = useRef(false);
  const native = useRef<HTMLInputElement>(null);
  const { entries, routes, size } = grid;
  const { entry, cell, letters } = state;
  const selected = entries[entry];
  const done = entries.map((_, i) => clueComplete(grid, state, i));
  const hint = hintActive ? hintCell(grid, state) : undefined;
  const locked = solved || paused;
  const pictures = size === 6;

  useEffect(() => {
    configureStage({
      total,
      question: "השלימו את התשחץ",
      source: "בחרו הגדרה ומלאו את האותיות לפי החץ",
      hasHint: true,
      hintDurationMs: 3500,
    });
  }, [configureStage, total]);

  const edit = useCallback(
    (next: Editor) => {
      if (locked || next === state) return;
      dismissHint();
      setState(next);
      if (next.letters === state.letters) return;
      const inserted = grid.routes[state.entry]
        .filter((at) => next.letters[at] !== state.letters[at])
        .map((at) => next.letters[at])
        .join("");
      reader.speakLetters("HEBREW", inserted);
      if (grid.entries.every((_, i) => clueComplete(grid, next, i)))
        submitAnswer(true);
    },
    [grid, state, locked, dismissHint, submitAnswer, reader],
  );

  useEffect(() => {
    if (locked) return;
    function keydown(e: KeyboardEvent) {
      if (
        e.ctrlKey ||
        e.metaKey ||
        e.altKey ||
        e.isComposing ||
        composing.current ||
        (e.target instanceof Element && e.target.closest("dialog"))
      )
        return;
      if (e.key === "Backspace" || e.key === "Delete") {
        e.preventDefault();
        edit(erase(grid, state, e.key === "Backspace"));
      } else if (
        e.target !== native.current &&
        e.key.length === 1 &&
        keys.includes(e.key)
      ) {
        e.preventDefault();
        edit(typeLetters(grid, state, e.key));
      }
    }
    window.addEventListener("keydown", keydown);
    return () => window.removeEventListener("keydown", keydown);
  }, [edit, grid, state, locked]);

  useEffect(() => {
    if (!composing.current && document.activeElement === native.current)
      native.current?.select();
  }, [state]);

  return (
    <div className={styles.layout} data-testid="arrow-crossword">
      <div className={styles.stage}>
        <div
          className={styles.heading}
          data-testid="active-clue"
          aria-live="polite"
        >
          {pictures && <ArtImage stem={selected.art} eager />}
          <strong>{selected.clue}</strong>
          <span>{selected.word.length} אותיות</span>
          <Arrow down={selected.down} />
        </div>
        <div
          className={styles.board}
          dir="ltr"
          role="group"
          aria-label="לוח תשחץ"
          data-testid="crossword-grid"
          style={{ gridTemplateColumns: `repeat(${size},1fr)` }}
        >
          {grid.answers.map((answer, at) => {
            const clue = entries.findIndex((e) => e.at === at);
            if (clue >= 0) {
              const item = entries[clue];
              return (
                <button
                  key={at}
                  type="button"
                  dir="rtl"
                  className={styles.clue}
                  data-clue={at}
                  data-down={item.down}
                  data-done={done[clue] || undefined}
                  aria-label={`${item.clue}, ${item.down ? "למטה" : "שמאלה"}`}
                  aria-pressed={clue === entry}
                  disabled={locked}
                  onClick={() => edit(selectClue(grid, state, clue))}
                >
                  {pictures ? (
                    <ArtImage stem={item.art} eager />
                  ) : (
                    <span>{item.clue}</span>
                  )}
                  <Arrow down={item.down} />
                </button>
              );
            }
            if (!answer) return <div key={at} className={styles.wall} />;
            const current = letters[at];
            const crossing = grid.members[at].length > 1;
            return (
              <button
                key={at}
                type="button"
                className={styles.letter}
                data-cell={at}
                data-selected={at === cell || undefined}
                data-crossing={crossing || undefined}
                data-word={routes[entry].includes(at) || undefined}
                data-hint={hint === at || undefined}
                data-correct={current ? current === answer : undefined}
                aria-label={`שורה ${Math.floor(at / size) + 1}, עמודה ${1 + (at % size)}, ${current || "משבצת ריקה"}${crossing ? ", לחיצה נוספת להחלפת כיוון" : ""}`}
                aria-pressed={at === cell}
                disabled={locked}
                onClick={() => edit(selectCell(grid, state, at))}
              >
                {hint === at ? answer : current}
              </button>
            );
          })}
        </div>
      </div>
      <div className={styles.controls}>
        <span role="status">
          הושלמו {done.filter(Boolean).length} מתוך {entries.length}
        </span>
        <div
          className={styles.keys}
          dir="rtl"
          role="group"
          aria-label="מקלדת עברית"
        >
          {Array.from(keys, (ch) => (
            <button
              key={ch}
              type="button"
              disabled={locked}
              data-key={ch}
              data-final={"ךםןףץ".includes(ch) || undefined}
              onClick={() => edit(typeLetters(grid, state, ch))}
            >
              {ch}
            </button>
          ))}
          <button
            type="button"
            aria-label="מחיקה"
            disabled={locked}
            onClick={() => edit(erase(grid, state))}
          >
            <svg
              width="25"
              height="24"
              viewBox="0 0 26 24"
              aria-hidden="true"
              fill="none"
              stroke="currentColor"
              strokeWidth="2"
              strokeLinejoin="round"
            >
              <path d="M3 4h14l8 8-8 8H3Z M8 8l8 8m0-8-8 8" />
            </svg>
          </button>
        </div>
        <label className={styles.native}>
          הקלדה במקלדת המכשיר
          <input
            ref={native}
            data-testid="crossword-input"
            type="text"
            lang="he"
            dir="rtl"
            autoComplete="off"
            spellCheck={false}
            autoCapitalize="off"
            autoCorrect="off"
            disabled={locked}
            value={draft ?? letters[cell]}
            onFocus={(e) => e.currentTarget.select()}
            onClick={(e) => e.currentTarget.select()}
            onCompositionStart={() => {
              composing.current = true;
            }}
            onCompositionEnd={(e) => {
              composing.current = false;
              setDraft(undefined);
              edit(typeLetters(grid, state, e.data));
            }}
            onChange={(e) => {
              if (composing.current) {
                setDraft(e.currentTarget.value);
                return;
              }
              const input = e.nativeEvent as InputEvent;
              if (input.inputType?.startsWith("delete"))
                edit(
                  erase(
                    grid,
                    state,
                    input.inputType !== "deleteContentForward",
                  ),
                );
              else if (input.inputType !== "insertCompositionText")
                edit(
                  typeLetters(grid, state, input.data ?? e.currentTarget.value),
                );
            }}
          />
        </label>
        <small>לחצו שוב על משבצת משותפת כדי להחליף כיוון</small>
      </div>
    </div>
  );
}
