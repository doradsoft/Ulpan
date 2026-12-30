"use client";

import { AdvanceButton } from "@/components/AdvanceButton";
import {
  AgeIcon,
  DifficultyPicker,
  HomeButton,
} from "@/components/NativeControls";
import { SpokenText } from "@/components/SpokenText";
import { StudyUnitModal } from "@/components/StudyUnitModal";
import { visit } from "@/core/analytics";
import { pickSupportedLevel } from "@/core/catalog";
import { Reading } from "@/core/reading";
import { useUlpanSession } from "@/core/sessionContext";
import type {
  AgeGuidance,
  CardMeta,
  Level,
  StudyUnitEntry,
} from "@/core/types";
import {
  type HebrewCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import { type EngineFamily, GAME_ENGINE_REGISTRY } from "@/games/registry";
import type { GameEngineProps, StageConfig } from "@/games/types";
import { unlockWebAudio, useBoardReader } from "@/speech/WebBoardReader";
import dynamic from "next/dynamic";
import { useRouter } from "next/navigation";
import type React from "react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";

const Siddur = dynamic(() => import("@/components/Siddur"), { ssr: false });

const LoadingBoard = () => (
  <div
    style={{
      minHeight: 260,
      display: "flex",
      alignItems: "center",
      justifyContent: "center",
      fontWeight: 700,
      color: "var(--teal)",
    }}
  >
    מכין את הלוח...
  </div>
);

const ENGINE_COMPONENTS: Record<
  EngineFamily,
  React.ComponentType<GameEngineProps>
> = {
  adventure: dynamic(
    () => import("@/games/engines/adventures/AdventureEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  language: dynamic(() => import("@/games/engines/LanguageEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  world: dynamic(
    () => import("@/games/engines/WorldEngine").then((m) => m.WorldEngine),
    { ssr: false, loading: LoadingBoard },
  ),
  mitzvot: dynamic(
    () => import("@/games/engines/MitzvotEngine").then((m) => m.MitzvotEngine),
    { ssr: false, loading: LoadingBoard },
  ),
  wordsAndOrder: dynamic(
    () =>
      import("@/games/engines/WordsAndOrderEngine").then(
        (m) => m.WordsAndOrderEngine,
      ),
    { ssr: false, loading: LoadingBoard },
  ),
  quiz: dynamic(() => import("@/games/engines/QuizEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  lineMatching: dynamic(() => import("@/games/engines/LineMatchingEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  sequences: dynamic(() => import("@/games/engines/SequencesEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  dropClassification: dynamic(
    () => import("@/games/engines/DropClassificationEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  continents: dynamic(() => import("@/games/engines/ContinentsEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  patterns: dynamic(() => import("@/games/engines/PatternsEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  numberLogic: dynamic(() => import("@/games/engines/NumberLogicEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  storyProblems: dynamic(() => import("@/games/engines/StoryProblemsEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  additionFractions: dynamic(
    () => import("@/games/engines/AdditionFractionsEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  articulation: dynamic(() => import("@/games/engines/ArticulationEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  paintSizeTemp: dynamic(() => import("@/games/engines/PaintSizeTempEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  sacredTimelines: dynamic(
    () => import("@/games/engines/SacredTimelinesEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  placementElements: dynamic(
    () => import("@/games/engines/PlacementElementsEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  memory: dynamic(() => import("@/games/engines/MemoryEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  typing: dynamic(() => import("@/games/engines/TypingEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  logicGates: dynamic(() => import("@/games/engines/LogicGatesEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  shelvesCircuitSanctity: dynamic(
    () => import("@/games/engines/ShelvesCircuitSanctityEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  visualToursAnatomyPaintings: dynamic(
    () => import("@/games/engines/VisualToursAnatomyPaintingsEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  hebrewSuite: dynamic(() => import("@/games/engines/HebrewSuiteEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  clocksMeasuresMoney: dynamic(
    () => import("@/games/engines/ClocksMeasuresMoneyEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  shofar: dynamic(() => import("@/games/engines/ShofarEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  lightSequence: dynamic(() => import("@/games/engines/LightSequenceEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  lulav: dynamic(() => import("@/games/engines/LulavEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  osehShalom: dynamic(() => import("@/games/engines/OsehShalomEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  blockModels: dynamic(() => import("@/games/engines/BlockModelsEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  tangram: dynamic(() => import("@/games/engines/TangramEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  slidingPicture: dynamic(
    () => import("@/games/engines/SlidingPictureEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  parking: dynamic(() => import("@/games/engines/ParkingEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  warehouse: dynamic(() => import("@/games/engines/WarehouseEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  serviceMap: dynamic(() => import("@/games/engines/ServiceMapEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  services: dynamic(() => import("@/games/engines/ServicesEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  colorPaths: dynamic(() => import("@/games/engines/ColorPathsEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  wordSearch: dynamic(() => import("@/games/engines/WordSearchEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  arrowCrossword: dynamic(
    () => import("@/games/engines/ArrowCrosswordEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
  sumPyramid: dynamic(() => import("@/games/engines/SumPyramidEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  magicTriangle: dynamic(() => import("@/games/engines/MagicTriangleEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  listening: dynamic(() => import("@/games/engines/ListeningEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  handWashing: dynamic(() => import("@/games/engines/HandWashingEngine"), {
    ssr: false,
    loading: LoadingBoard,
  }),
  puzzlesMazesBoards: dynamic(
    () => import("@/games/engines/PuzzlesMazesBoardsEngine"),
    {
      ssr: false,
      loading: LoadingBoard,
    },
  ),
};

// Warm core Hebrew reading dictionary on client module evaluation (bible-on-site #3972 pattern)
if (typeof window !== "undefined") {
  loadGeneratedJson<HebrewCurriculumJson>("hebrew.json").catch(() => {});
}

export function GameShellClient({
  card,
  ages,
  studyUnit,
}: {
  card: CardMeta;
  ages: AgeGuidance[];
  studyUnit: StudyUnitEntry | null;
}) {
  const router = useRouter();
  const {
    filter,
    level: sessionLevel,
    setLevel: setSessionLevel,
    soundOn,
    setSoundOn,
    today: liveToday,
    markPlayed,
    returnSeriesId,
    searchReturn,
  } = useUlpanSession();

  // Freeze Hebrew date on game entry across replays & level changes (spec.md)
  const [frozenToday] = useState(() => liveToday);
  const [activeLevel, setActiveLevel] = useState<Level>(() =>
    pickSupportedLevel(card, sessionLevel, filter.age),
  );
  const [stage, setStage] = useState(0);
  const [dealNonce, setDealNonce] = useState(0);
  const [solved, setSolved] = useState(false);
  // Whether a foundation was completed. It lives with the screen, so opening the game again forgets it.
  const [built, setBuilt] = useState(false);
  const [explanation, setExplanation] = useState<string | null>(null);
  const [retryNotice, setRetryNotice] = useState(false);
  const [hintActive, setHintActive] = useState(false);
  const [difficultyOpen, setDifficultyOpen] = useState(false);
  const [studyOpen, setStudyOpen] = useState(false);
  const [siddurOpen, setSiddurOpen] = useState(false);
  const modalOpen = studyOpen || difficultyOpen || siddurOpen;
  const [stageCfg, setStageCfg] = useState<StageConfig>({
    total: 1,
    question: "",
    hasHint: false,
  });
  const [vocab, setVocab] = useState<{
    readings?: Record<string, [string, string]>;
    answers?: Record<string, [string, string]>;
  }>({});

  const retryTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const hintTimerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const autoReadKeyRef = useRef<string>("");

  useEffect(() => {
    markPlayed(card.id);
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((heb) => setVocab({ readings: heb.readings, answers: heb.answers }))
      .catch(() => {});
  }, [card.id, markPlayed]);

  useEffect(() => {
    visit().start(card.id, activeLevel);
    visit().level(activeLevel);
  }, [card.id, activeLevel]);

  const warmPrompts = useMemo(() => {
    const list: Reading[] = [];
    if (stageCfg.questionReading) list.push(stageCfg.questionReading);
    if (stageCfg.narration) list.push(...stageCfg.narration);
    return list;
  }, [stageCfg.narration, stageCfg.questionReading]);

  const reader = useBoardReader(soundOn, activeLevel, vocab, warmPrompts);

  const goBack = useCallback(() => {
    reader.stop();
    if (searchReturn?.game === card.id) {
      router.back();
    } else if (returnSeriesId) {
      router.push(`/series/${returnSeriesId.toLowerCase()}/`);
    } else {
      // Home restores both scroll axes after rendering the filtered library.
      router.push("/", { scroll: false });
    }
  }, [reader, returnSeriesId, router, searchReturn, card.id]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (modalOpen) return;
      if (e.key === "Escape") {
        e.preventDefault();
        goBack();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [goBack, modalOpen]);

  // Engines listen for game shortcuts on window. Modal keystrokes belong to the dialog.
  useEffect(() => {
    if (!modalOpen) return;
    const guard = (event: KeyboardEvent) => {
      if (event.key !== "Escape") event.stopPropagation();
    };
    document.addEventListener("keydown", guard);
    return () => document.removeEventListener("keydown", guard);
  }, [modalOpen]);

  const dismissHint = useCallback(() => {
    if (hintTimerRef.current !== null) {
      clearTimeout(hintTimerRef.current);
      hintTimerRef.current = null;
    }
    setHintActive(false);
  }, []);

  const clearTimers = useCallback(() => {
    if (retryTimerRef.current !== null) {
      clearTimeout(retryTimerRef.current);
      retryTimerRef.current = null;
    }
    dismissHint();
  }, [dismissHint]);

  useEffect(() => () => clearTimers(), [clearTimers]);

  const restartGame = () => {
    unlockWebAudio();
    clearTimers();
    reader.stop();
    setStage(0);
    setSolved(false);
    setExplanation(null);
    setRetryNotice(false);
    setDealNonce((n) => n + 1);
  };

  const changeLevel = (next: Level) => {
    if (!card.levels.includes(next) || next === activeLevel) return;
    setActiveLevel(next);
    setSessionLevel(next);
    restartGame();
  };

  const configureStage = useCallback((cfg: StageConfig) => {
    setStageCfg(cfg);
  }, []);

  // Auto-read each new playable question once when foregrounded (never on resize or solved revisit)
  useEffect(() => {
    if (
      solved ||
      modalOpen ||
      !soundOn ||
      !stageCfg.question ||
      stageCfg.autoReadQuestion === false
    )
      return;
    const hasVocab =
      Boolean(vocab.readings) || Boolean(stageCfg.questionReading);
    if (!hasVocab) return;

    const readKey = `${card.id}:${activeLevel}:${dealNonce}:${stage}:${stageCfg.question}`;
    if (autoReadKeyRef.current === readKey) return;
    autoReadKeyRef.current = readKey;

    const qReading =
      stageCfg.questionReading ?? reader.resolveReading(stageCfg.question);
    const followUps = stageCfg.narration ?? [];
    if (qReading) {
      reader.speakReading(qReading, { followUps });
    } else if (followUps.length > 0) {
      reader.speakReading(followUps[0], { followUps: followUps.slice(1) });
    }
  }, [
    activeLevel,
    card.id,
    dealNonce,
    modalOpen,
    reader,
    solved,
    soundOn,
    stage,
    stageCfg.narration,
    stageCfg.question,
    stageCfg.questionReading,
    stageCfg.autoReadQuestion,
    vocab.readings,
  ]);

  const replayPrompt = () => {
    unlockWebAudio();
    if (stageCfg.followUpQuestion) {
      reader.speakText(stageCfg.followUpQuestion);
      return;
    }
    const qReading =
      stageCfg.questionReading ?? reader.resolveReading(stageCfg.question);
    const followUps = stageCfg.narration ?? [];
    if (qReading) {
      reader.speakReading(qReading, { followUps });
    } else if (followUps.length > 0) {
      reader.speakReading(followUps[0], { followUps: followUps.slice(1) });
    }
  };

  const triggerHint = () => {
    if (solved || !stageCfg.hasHint) return;
    visit().hint();
    dismissHint();
    setHintActive(true);
    hintTimerRef.current = setTimeout(() => {
      setHintActive(false);
    }, stageCfg.hintDurationMs ?? 4200);
  };

  const submitAnswer = useCallback(
    (
      correct: boolean,
      options?: {
        explanation?: string;
        retryWord?: string | Reading;
        completionSpeech?: Reading | string | null;
        partial?: boolean;
      },
    ) => {
      unlockWebAudio();
      dismissHint();
      if (!correct) {
        if (retryTimerRef.current !== null) clearTimeout(retryTimerRef.current);
        setRetryNotice(true);
        visit().mistake();
        reader.playRetry(options?.retryWord);
        retryTimerRef.current = setTimeout(() => {
          setRetryNotice(false);
        }, 3500);
        return;
      }
      if (solved) return;
      if (retryTimerRef.current !== null) clearTimeout(retryTimerRef.current);
      setRetryNotice(false);
      if (options?.partial) {
        reader.stop({ preserveSelections: true });
        return;
      }
      setSolved(true);
      if (stageCfg.foundation) setBuilt(true);
      setExplanation(options?.explanation ?? null);

      const isFinal = stage + 1 >= stageCfg.total;
      visit().board(isFinal);
      const applauseKind: "STAGE" | "GAME" = isFinal ? "GAME" : "STAGE";
      const speech = options?.completionSpeech;
      if (speech instanceof Reading) {
        reader.speakReading(speech, { applause: applauseKind });
      } else if (typeof speech === "string" && speech.length > 0) {
        reader.speakText(speech, { applause: applauseKind });
      } else {
        reader.playApplauseOnly(applauseKind);
      }
    },
    [dismissHint, reader, solved, stage, stageCfg.foundation, stageCfg.total],
  );

  const handleAdvance = useCallback(() => {
    unlockWebAudio();
    clearTimers();
    reader.stop();
    setSolved(false);
    setExplanation(null);
    setRetryNotice(false);
    if (stage + 1 < stageCfg.total) {
      setStage((s) => s + 1);
    } else {
      setStage(0);
      setDealNonce((n) => n + 1);
    }
  }, [clearTimers, reader, stage, stageCfg.total]);

  const family = GAME_ENGINE_REGISTRY[card.id];
  const EngineComponent = ENGINE_COMPONENTS[family];
  const isFinalStage = stage + 1 >= stageCfg.total;
  const shownQuestion = stageCfg.followUpQuestion ?? stageCfg.question;

  return (
    <main className="game-shell" data-testid={`game-screen-${card.id}`}>
      <header className="game-toolbar">
        <HomeButton onClick={goBack} returnToSeries={!!returnSeriesId} />
        <div className="game-progress" data-testid="game-progress">
          {card.progress} {stage + 1} מתוך {Math.max(1, stageCfg.total)}
          <span className="stage-segments" aria-hidden="true">
            {Array.from({ length: stageCfg.total }, (_, i) => (
              <span key={i} data-active={i <= stage} />
            ))}
          </span>
        </div>
        <h1>{card.title}</h1>
        <div className="toolbar-group">
          {card.id === "PRAYER_ORDER" && activeLevel >= 2 && (
            <button
              type="button"
              className="game-icon game-icon--siddur"
              data-testid="siddur-open"
              aria-haspopup="dialog"
              aria-expanded={siddurOpen}
              onKeyDown={(event) => {
                if (event.key === "Enter") event.stopPropagation();
              }}
              onClick={() => {
                reader.stop({ preserveSelections: true });
                setSiddurOpen(true);
              }}
            >
              <svg viewBox="0 0 22 20" aria-hidden="true">
                <rect
                  x="3"
                  y="1"
                  width="16"
                  height="18"
                  rx="2"
                  fill="var(--teal)"
                />
                <path d="M16 1V19M6 5H13M6 8H13" stroke="var(--gold)" />
                <path d="M7 13H11V20L9 18L7 20Z" fill="var(--gold)" />
              </svg>
              סידור
            </button>
          )}
          {studyUnit && (
            <button
              type="button"
              className="game-icon"
              data-testid="study-button"
              onClick={() => {
                reader.stop();
                visit().study();
                setStudyOpen(true);
              }}
            >
              <svg viewBox="0 0 22 20" aria-hidden="true">
                <path
                  d="M11 5Q6 2 1 3V16Q6 15 11 18Q16 15 21 16V3Q16 2 11 5V18"
                  fill="white"
                  stroke="var(--teal)"
                  strokeWidth="1.7"
                />
              </svg>
              לימוד
            </button>
          )}
          {stageCfg.hasHint && (
            <button
              type="button"
              className="game-icon game-icon--hint"
              data-testid="hint-button"
              aria-pressed={hintActive}
              disabled={solved}
              onClick={triggerHint}
            >
              <svg
                viewBox="0 0 20 20"
                fill="none"
                stroke="currentColor"
                strokeWidth="2"
                strokeLinecap="round"
                aria-hidden="true"
              >
                <circle cx="10" cy="7.5" r="6.2" />
                <path d="M8 16H12 M8 19H12" />
              </svg>
              רמז
            </button>
          )}
          <button
            type="button"
            className="game-icon game-icon--level"
            data-testid="difficulty-button"
            aria-label={`רמת קושי, ${ages[activeLevel].label}`}
            aria-haspopup="dialog"
            aria-expanded={difficultyOpen}
            onClick={() => setDifficultyOpen(true)}
          >
            <AgeIcon level={activeLevel} />
            <svg
              viewBox="0 0 16 16"
              aria-hidden="true"
              className="settings-overlay"
            >
              <circle cx="8" cy="8" r="8" fill="var(--teal)" />
              <path d="M3 6H13M3 10H13" stroke="white" />
              <circle cx="6" cy="6" r="1.6" fill="white" />
              <circle cx="10" cy="10" r="1.6" fill="white" />
            </svg>
          </button>
          <button
            type="button"
            className="game-icon game-icon--sound"
            data-testid="sound-toggle"
            aria-pressed={soundOn}
            aria-label={soundOn ? "השתקת קול" : "הפעלת קול"}
            onClick={() => {
              if (!soundOn) unlockWebAudio();
              else reader.stop();
              setSoundOn(!soundOn);
            }}
          >
            <svg viewBox="0 0 24 24" width="24" height="24" aria-hidden="true">
              <path d="M1 8H6L12 3V21L6 16H1Z" fill="currentColor" />
              <path
                d={
                  soundOn
                    ? "M16 8Q20 12 16 16 M19 5Q26 12 19 19"
                    : "M16 9L22 15M16 15L22 9"
                }
                stroke="currentColor"
                strokeWidth="2.3"
                strokeLinecap="round"
                fill="none"
              />
            </svg>
          </button>
        </div>
      </header>
      {difficultyOpen && (
        <DifficultyPicker
          ages={ages}
          level={activeLevel}
          levels={card.levels}
          choose={changeLevel}
          close={() => setDifficultyOpen(false)}
        />
      )}
      {stageCfg.question && (
        <button
          type="button"
          className="question-text spoken-control"
          data-testid="replay-question"
          onClick={replayPrompt}
          title="השמעת השאלה מחדש"
        >
          <span data-testid="game-question">
            <SpokenText
              text={shownQuestion}
              highlight={reader.highlightFor(shownQuestion)}
            />
          </span>
        </button>
      )}

      {/* Interactive Game Board */}
      <section className="game-board-area">
        <EngineComponent
          card={card}
          level={activeLevel}
          today={frozenToday}
          stage={stage}
          dealNonce={dealNonce}
          solved={solved}
          paused={modalOpen}
          hintActive={hintActive}
          reader={reader}
          configureStage={configureStage}
          submitAnswer={submitAnswer}
          restartGame={restartGame}
          dismissHint={dismissHint}
        />
      </section>

      {/* Reserved Fixed-Height Feedback Footer (zero vertical board shift!) */}
      <footer
        className={`feedback-footer ${
          solved
            ? "feedback-footer--solved"
            : retryNotice
              ? "feedback-footer--retry"
              : ""
        }`}
        aria-live="polite"
        data-testid="feedback-footer"
      >
        <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
          {solved ? (
            <strong style={{ color: "var(--teal)", fontSize: "1.08rem" }}>
              {explanation ??
                (isFinalStage
                  ? "יישר כוח! השלמתם את כל השלבים"
                  : "כל הכבוד! תשובה נכונה")}
            </strong>
          ) : retryNotice ? (
            <strong style={{ color: "var(--error-edge)", fontSize: "1.08rem" }}>
              נסו שוב
            </strong>
          ) : (
            <span style={{ fontSize: "0.95rem", color: "var(--ink)" }}>
              {stageCfg.source ?? card.subtitle}
            </span>
          )}
          {soundOn && reader.failed && (
            <span
              style={{
                fontSize: "0.84rem",
                color: "var(--ink)",
                opacity: 0.85,
              }}
            >
              ההקראה אינה זמינה
            </span>
          )}
        </div>

        {solved && (
          <AdvanceButton
            key={`${card.id}-${activeLevel}-${dealNonce}-${stage}`}
            isFinalStage={isFinalStage}
            paused={modalOpen || stageCfg.pauseAdvance}
            deferAutoAdvance={reader.selectionPending}
            label={stageCfg.advanceLabel}
            onAdvance={handleAdvance}
          />
        )}
        {!solved && built && stageCfg.foundation && !isFinalStage && (
          <button
            type="button"
            className="skip-btn"
            data-testid="skip-button"
            onClick={() => {
              dismissHint();
              handleAdvance();
            }}
          >
            דילוג לשלב הבא
          </button>
        )}
      </footer>

      {siddurOpen && (
        <Siddur
          amidah={activeLevel === 3}
          onClose={() => setSiddurOpen(false)}
        />
      )}
      {studyOpen && studyUnit && (
        <StudyUnitModal
          gameId={card.id}
          unit={studyUnit}
          onClose={() => setStudyOpen(false)}
        />
      )}
    </main>
  );
}
