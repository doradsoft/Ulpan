"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { SpokenWords } from "@/components/SpokenWords";
import { DealHistory } from "@/core/dealHistory";
import { languageCards } from "@/core/languages";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useLayoutEffect, useMemo, useRef, useState } from "react";
import { ChoiceButton } from "./ChoiceButton";
import { drag } from "./drag";
import {
  type LanguageExercise,
  type LanguagePack,
  languageDeal,
  reviewExercises,
  sentenceMatches,
  spellingMatches,
  spellingMeaning,
} from "./language";
import "./language.css";

export default function LanguageEngine(props: GameEngineProps) {
  const [pack, setPack] = useState<LanguagePack | null>();
  useEffect(() => {
    loadGeneratedJson<{ languages: LanguagePack[] }>("languages.json")
      .then((data) =>
        setPack(
          data.languages.find(
            (lang) => lang.id === languageCards.get(props.card.id)?.id,
          ) ?? null,
        ),
      )
      .catch(() => setPack(null));
  }, [props.card.id]);
  if (!pack)
    return (
      <p>{pack === null ? "לא הצלחנו לטעון את השיעור" : "מכינים את השיעור…"}</p>
    );
  return (
    <Lesson
      key={`${props.card.id}:${props.level}:${props.dealNonce}`}
      {...props}
      pack={pack}
    />
  );
}

type LessonProps = GameEngineProps & { pack: LanguagePack };

function Lesson(props: LessonProps) {
  const { pack, card, today, stage, level, configureStage, submitAnswer } =
    props;
  const [main] = useState(() =>
    DealHistory.dealFresh(
      `${card.id}:${level}`,
      (deal) => deal[0].target.text,
      () => languageDeal(pack, card.id, level, today.parashot),
    ),
  );
  const [missed, setMissed] = useState<LanguageExercise[]>([]);
  const review = useMemo(() => reviewExercises(pack, missed), [pack, missed]);
  const reviewing = stage >= main.length;
  const exercise = reviewing ? review[stage - main.length] : main[stage];
  const { kind, target } = exercise;
  const total = main.length + review.length;
  const last = stage + 1 === total;
  const meaning = target.source ? `${target.he} · ${target.source}` : target.he;
  const hint = kind === "picture" && props.hintActive;
  const { soundOn, localVoiceUnavailable } = props.reader;
  const guidance = {
    picture: soundOn
      ? "לחיצה ארוכה על תמונה משמיעה את שמה בעברית"
      : "בחרו תמונה לפי המילה הכתובה",
    spell: `הקלידו במקלדת ב${pack.label}`,
    sentence: pack.rtl
      ? "התחילו מימין ובחרו את המילים לפי הסדר"
      : "התחילו משמאל ובחרו את המילים לפי הסדר",
  }[kind];
  const notice =
    soundOn && localVoiceUnavailable
      ? `אין כרגע הקראה ב${pack.label}. אפשר להיעזר ברמז.`
      : guidance;
  const source = hint ? meaning : reviewing ? "חזרה על תרגיל קודם" : notice;

  useLayoutEffect(() => {
    configureStage({
      total,
      question: pack.instructions[kind],
      autoReadQuestion: false,
      source,
      hasHint: true,
      hintDurationMs: 6000,
      advanceLabel: last
        ? "משחק נוסף"
        : kind === "sentence"
          ? "למשפט הבא"
          : "לתרגיל הבא",
    });
  }, [configureStage, kind, total, last, source, pack]);

  function check(correct: boolean) {
    if (!correct && !reviewing && !missed.includes(exercise)) {
      setMissed([...missed, exercise]);
    }
    submitAnswer(correct, {
      explanation: kind === "sentence" ? undefined : meaning,
    });
  }

  return <Exercise key={stage} {...props} exercise={exercise} check={check} />;
}

type ExerciseProps = LessonProps & {
  exercise: LanguageExercise;
  check: (correct: boolean) => void;
};

function Exercise(props: ExerciseProps) {
  const { exercise, pack, solved, reader, level, hintActive } = props;
  const { kind, target } = exercise;
  const { soundOn, recite } = reader;
  const showModel = kind === "picture" || level === 2 || hintActive || solved;
  const dir = pack.rtl ? "rtl" : "ltr";

  useEffect(() => {
    if (!soundOn || solved) return;
    const read = () => {
      if (document.hidden) return;
      document.removeEventListener("visibilitychange", read);
      recite([target.text], pack);
    };
    if (document.hidden) document.addEventListener("visibilitychange", read);
    else read();
    return () => document.removeEventListener("visibilitychange", read);
  }, [target, pack, soundOn, recite, solved]);

  return (
    <div className="language-exercise" data-kind={kind}>
      <div className="language-prompt">
        {kind !== "picture" && (
          <>
            <ArtImage stem={target.art} className="language-illustration" />
            <strong className="language-cue" data-testid="language-cue">
              {target.he}
            </strong>
          </>
        )}
        <div className="language-replay" data-muted={!soundOn}>
          <button
            type="button"
            className="replay-surface"
            aria-label={`השמעה ב${pack.label}`}
            data-testid="language-replay"
            disabled={!soundOn}
            onClick={() => recite([target.text], pack, true)}
          />
          <svg viewBox="0 0 24 24" aria-hidden="true">
            <circle cx="12" cy="12" r="12" fill="var(--teal)" />
            <path d="M4 10H7L11 6V18L7 14H4Z" fill="white" />
            <path
              d="M14 9Q17 12 14 15 M17 6Q23 12 17 18"
              stroke="white"
              strokeWidth="1.6"
              fill="none"
              strokeLinecap="round"
            />
          </svg>
          {showModel ? (
            <bdi dir={dir} lang={pack.locale} data-testid="language-model">
              <SpokenWords line={target.text} voice={pack} reader={reader} />
            </bdi>
          ) : soundOn ? (
            `השמעה ב${pack.label}`
          ) : (
            "הקול מושתק"
          )}
        </div>
      </div>
      {exercise.kind === "picture" ? (
        <Pictures {...props} exercise={exercise} />
      ) : exercise.kind === "sentence" ? (
        <Sentence {...props} exercise={exercise} />
      ) : (
        <Spelling {...props} />
      )}
    </div>
  );
}

function useLanguageKeys(
  solved: boolean,
  select: (index: number) => void,
  check?: () => void,
) {
  useEffect(() => {
    if (solved) return;
    const onKey = (event: KeyboardEvent) => {
      if (event.repeat || event.altKey || event.ctrlKey || event.metaKey)
        return;
      if (/^[1-9]$/.test(event.key)) select(Number(event.key) - 1);
      if (event.key === "Enter" && check && event.target === document.body) {
        event.preventDefault();
        check();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  });
}

function Pictures({
  exercise: { target, choices },
  pack,
  reader,
  hintActive,
  solved,
  check,
}: ExerciseProps & {
  exercise: Extract<LanguageExercise, { kind: "picture" }>;
}) {
  const [wrong, setWrong] = useState<number>();
  const select = (index: number) => {
    if (!choices[index]) return;
    reader.speakSelection(pack, choices[index].he);
    const correct = choices[index] === target;
    setWrong(correct ? undefined : index);
    check(correct);
  };
  useLanguageKeys(solved, select);
  return (
    <div
      className="language-picture-grid"
      data-count={choices.length}
      data-scene={!!target.source}
    >
      {choices.map((item, i) => (
        <ChoiceButton
          key={item.art}
          testId={`language-picture-${i}`}
          badge={i + 1}
          label={item.he}
          selected={hintActive && item === target}
          correct={solved && item === target}
          wrong={i === wrong}
          disabled={solved}
          onPreview={() => reader.speakText(item.he)}
          onSelect={() => select(i)}
        >
          <ArtImage stem={item.art} />
          {item.source && (
            <SpokenText
              text={item.he}
              highlight={reader.highlightFor(item.he)}
            />
          )}
        </ChoiceButton>
      ))}
    </div>
  );
}

function Spelling({
  pack,
  reader,
  solved,
  check,
  exercise: { target },
}: ExerciseProps) {
  const [draft, setDraft] = useState("");
  const [wrong, setWrong] = useState(false);
  const field = useRef<HTMLInputElement>(null);
  useEffect(() => field.current?.focus(), []);
  return (
    <form
      className="language-response"
      onSubmit={(event) => {
        event.preventDefault();
        if (solved || !draft.trim()) return;
        const correct = spellingMatches(draft, target.text);
        reader.speakSelection(pack, spellingMeaning(pack, draft));
        setWrong(!correct);
        check(correct);
      }}
    >
      <input
        ref={field}
        data-testid="language-input"
        aria-label={pack.instructions.spell}
        lang={pack.locale}
        dir={pack.rtl ? "rtl" : "ltr"}
        autoComplete="off"
        autoCorrect="off"
        autoCapitalize="none"
        spellCheck={false}
        enterKeyHint="done"
        maxLength={80}
        value={draft}
        aria-invalid={wrong}
        placeholder="…"
        disabled={solved}
        onChange={(event) => {
          setDraft(event.target.value);
          setWrong(false);
        }}
      />
      <button
        type="submit"
        className="chip-btn chip-btn--active"
        data-testid="language-check"
        disabled={solved || !draft.trim()}
      >
        בדיקה
      </button>
    </form>
  );
}

function Sentence({
  pack,
  solved,
  check,
  exercise,
  reader,
  hintActive,
}: ExerciseProps & {
  exercise: Extract<LanguageExercise, { kind: "sentence" }>;
}) {
  const [order, setOrder] = useState<number[]>([]);
  const [wrong, setWrong] = useState(false);
  const { tiles } = exercise;
  const words = exercise.target.text.split(" ");
  const firstError = order.findIndex((i, index) => tiles[i] !== words[index]);
  const next = hintActive && firstError < 0 ? words[order.length] : undefined;
  const dir = pack.rtl ? "rtl" : "ltr";
  const pick = (index: number) => {
    const word = tiles[index];
    if (!word || order.includes(index)) return;
    reader.speakSelection(pack, exercise.target.meanings?.[word], word);
    setOrder([...order, index]);
  };
  const submit = () => {
    if (order.length !== tiles.length) return;
    const correct = sentenceMatches(exercise, order);
    setWrong(!correct);
    check(correct);
  };
  useLanguageKeys(solved, pick, submit);
  const undo = () => {
    setOrder(order.slice(0, -1));
    setWrong(false);
  };
  return (
    <div className="language-response" data-drop-board>
      <div
        className="language-answer"
        data-testid="language-answer"
        data-destination={solved ? undefined : "sentence"}
        dir={dir}
        lang={pack.locale}
        data-wrong={wrong}
        data-solved={solved}
        aria-live="polite"
      >
        {order.map((i, position) => (
          <button
            key={i}
            type="button"
            disabled={!reader.soundOn}
            data-error={hintActive && position === firstError}
            onClick={() => reader.speakLanguage(tiles[i], pack)}
          >
            {tiles[i]}{" "}
          </button>
        ))}
      </div>
      <div dir={dir} lang={pack.locale} className="language-tiles">
        {tiles.map((word, i) => (
          <ChoiceButton
            key={i}
            label={word}
            testId={`language-tile-${i}`}
            selected={word === next}
            disabled={solved || order.includes(i)}
            dragPiece={drag(() => pick(i))}
            onSelect={() => pick(i)}
            onPreview={() => reader.speakLanguage(word, pack)}
          >
            {word}
          </ChoiceButton>
        ))}
      </div>
      <div className="language-actions">
        <button
          type="button"
          className="chip-btn"
          disabled={solved || !order.length}
          data-testid="language-undo"
          onClick={undo}
        >
          ביטול מילה
        </button>
        <button
          type="button"
          className="chip-btn chip-btn--active"
          disabled={solved || order.length < tiles.length}
          data-testid="language-check"
          onClick={submit}
        >
          בדיקה
        </button>
      </div>
    </div>
  );
}
