import type { GameEngineProps } from "@/games/types";
import { type ReactNode, useLayoutEffect, useRef, useState } from "react";
import styles from "./ExerciseKeyboard.module.css";
import { spellingMatches } from "./language";
import {
  type Draft,
  applyPrefixLockedTyping,
  emptyDraft,
  englishRows,
  hebrewRows,
  insertedText,
} from "./writing";

interface Props {
  target: string;
  label: string;
  language: "HEBREW" | "ENGLISH";
  reader: GameEngineProps["reader"];
  solved: boolean;
  onCheck: (draft: string, correct: boolean) => void;
  children?: (state: Draft) => ReactNode;
}

export function ExerciseKeyboard({
  target,
  label,
  language,
  reader,
  solved,
  onCheck,
  children,
}: Props) {
  const hebrew = language === "HEBREW";
  const [native, setNative] = useState(false);
  const [upper, setUpper] = useState(false);
  const [rejected, setRejected] = useState(false);
  const [state, setState] = useState(emptyDraft);
  const [composition, setComposition] = useState<string>();
  const composing = useRef(false);
  const accepted = useRef(emptyDraft);
  const complete = useRef(false);
  const field = useRef<HTMLInputElement>(null);
  const selection = useRef([0, 0]);
  const invalid = state.hasWrongChar || rejected;
  const rows = hebrew ? hebrewRows : englishRows;
  const locale = hebrew ? "he" : "en-US";

  useLayoutEffect(() => {
    field.current?.focus({ preventScroll: true });
  }, [native]);

  useLayoutEffect(() => {
    if (composing.current) return;
    const [start, end] = selection.current;
    field.current?.setSelectionRange(start, end);
  }, [native, state]);

  // The native field stays mounted for physical keyboards, selection, paste and IME.
  // Only committed changes pass through this path, regardless of the input method.
  function commit(raw: string, cursor: number) {
    if (complete.current || solved || composing.current) return;
    const previous = accepted.current;
    const next = hebrew
      ? applyPrefixLockedTyping(target, previous.lockedLen, raw, previous.draft)
      : { ...emptyDraft, draft: raw.slice(0, 80) };
    const end = hebrew
      ? next.draft.length
      : Math.min(cursor, next.draft.length);
    selection.current = [end, end];
    accepted.current = next;
    setState(next);
    if (next.draft === previous.draft) return;
    setRejected(false);
    reader.speakLetters(language, insertedText(previous.draft, next.draft));
    if (hebrew ? next.draft === target : spellingMatches(next.draft, target)) {
      complete.current = true;
      onCheck(next.draft, true);
    }
  }

  function key(text: string) {
    const el = field.current;
    if (!el || solved || composing.current) return;
    const draft = accepted.current.draft;
    const end = el.selectionEnd ?? draft.length;
    let start = el.selectionStart ?? end;
    if (!text && start === end)
      start = Array.from(draft.slice(0, end)).slice(0, -1).join("").length;
    el.focus({ preventScroll: true });
    commit(
      draft.slice(0, start) + text + draft.slice(end),
      start + text.length,
    );
  }

  function check() {
    const { draft } = accepted.current;
    if (!draft.trim() || solved || complete.current || composing.current)
      return;
    setRejected(true);
    onCheck(draft, false);
  }

  return (
    <>
      {children?.(state)}
      <form
        className={styles.keyboard}
        onSubmit={(event) => {
          event.preventDefault();
          check();
        }}
      >
        <div className={styles.entry}>
          <input
            ref={field}
            type="text"
            inputMode={native ? "text" : "none"}
            dir={hebrew ? "rtl" : "ltr"}
            lang={locale}
            autoComplete="off"
            autoCorrect="off"
            autoCapitalize="none"
            spellCheck={false}
            enterKeyHint="done"
            disabled={solved}
            data-testid={hebrew ? "typing-input" : "language-input"}
            aria-label={label}
            aria-invalid={invalid}
            value={composition ?? state.draft}
            onCompositionStart={() => {
              composing.current = true;
            }}
            onCompositionEnd={(event) => {
              composing.current = false;
              setComposition(undefined);
              const el = event.currentTarget;
              commit(el.value, el.selectionEnd ?? el.value.length);
            }}
            onChange={(event) => {
              const el = event.currentTarget;
              if (composing.current) setComposition(el.value);
              else commit(el.value, el.selectionEnd ?? el.value.length);
            }}
            onSelect={(event) => {
              if (composing.current) return;
              const el = event.currentTarget;
              const start = el.selectionStart ?? el.value.length;
              const end = el.selectionEnd ?? el.value.length;
              if (hebrew && start === end && end !== el.value.length) {
                el.setSelectionRange(el.value.length, el.value.length);
                selection.current = [el.value.length, el.value.length];
              } else selection.current = [start, end];
            }}
            onKeyDown={(event) => {
              event.stopPropagation();
              if (
                event.key === "Enter" &&
                !composing.current &&
                !event.nativeEvent.isComposing
              ) {
                event.preventDefault();
                if (!event.repeat) check();
              }
            }}
          />
          <button
            type="submit"
            className="chip-btn chip-btn--active"
            data-testid={hebrew ? "typing-submit" : "language-check"}
            disabled={solved || !state.draft.trim()}
            onPointerDown={(event) => event.preventDefault()}
          >
            בדיקה
          </button>
        </div>
        {hebrew && invalid && (
          <div role="status">
            <strong>המילה שונה מהדוגמה</strong>
          </div>
        )}
        {!native && (
          <div
            className={styles.keys}
            role="group"
            aria-label={hebrew ? "מקלדת עברית" : "מקלדת אנגלית"}
          >
            {rows.map((row) => (
              <div className={styles.row} dir="ltr" key={row}>
                {Array.from(upper ? row.toUpperCase() : row, (ch) => (
                  <button
                    type="button"
                    key={ch}
                    data-key={ch}
                    lang={locale}
                    disabled={solved}
                    onPointerDown={(event) => event.preventDefault()}
                    onClick={() => key(ch)}
                  >
                    {ch}
                  </button>
                ))}
              </div>
            ))}
          </div>
        )}
        <div className={styles.actions}>
          <button
            type="button"
            disabled={solved}
            onClick={() => {
              field.current?.blur();
              setNative(!native);
            }}
          >
            {native ? "מקלדת המשחק" : "מקלדת המכשיר"}
          </button>
          {!native && (
            <>
              {!hebrew && (
                <button
                  type="button"
                  lang={locale}
                  aria-label="אותיות גדולות"
                  aria-pressed={upper}
                  disabled={solved}
                  onPointerDown={(event) => event.preventDefault()}
                  onClick={() => setUpper(!upper)}
                >
                  Aa
                </button>
              )}
              {[" ", ...new Set(target.match(/[^\p{L}\s]/gu))].map((ch) => (
                <button
                  key={ch}
                  type="button"
                  data-key={ch}
                  disabled={solved}
                  onPointerDown={(event) => event.preventDefault()}
                  onClick={() => key(ch)}
                >
                  {ch === " " ? "רווח" : ch}
                </button>
              ))}
              <button
                type="button"
                aria-label="מחיקה"
                disabled={solved}
                onPointerDown={(event) => event.preventDefault()}
                onClick={() => key("")}
              >
                {hebrew ? "⌦" : "⌫"}
              </button>
            </>
          )}
        </div>
      </form>
    </>
  );
}
