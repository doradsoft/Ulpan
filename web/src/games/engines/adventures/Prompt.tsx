import { SpokenText } from "@/components/SpokenText";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useLayoutEffect, useMemo } from "react";
import type { AdventurePack, Board } from "./deal";

export type Activity<K extends Board["kind"] = Board["kind"]> =
  GameEngineProps & {
    board: Extract<Board, { kind: K }>;
    pack: AdventurePack;
    total: number;
  };

const tasks = {
  room: "הניחו את החפץ במקום המתאים",
  shop: "הכינו את הסל ללקוח",
  story: "בחרו את התמונה המתאימה",
  order: "סדרו את התמונות לפי הסיפור",
};

const help = {
  room: "גררו חפץ אל העיגול או בחרו חפץ ואז עיגול",
  shop: "הוסיפו פריט בלחיצה. לחיצה ארוכה משמיעה את שמו",
  story: "לחיצה ארוכה על תמונה משמיעה את המשפט שלה",
  order: "בחרו תמונות לפי הסדר, מההתחלה ועד הסוף",
};

export function Prompt({
  game,
  step = 0,
  ordering = false,
}: { game: Activity; step?: number; ordering?: boolean }) {
  const {
    board,
    pack,
    total,
    stage,
    configureStage,
    reader,
    solved,
    level,
    hintActive,
  } = game;
  const { speakLanguage, soundOn } = reader;
  const task = ordering ? "order" : board.kind;
  const { lines, meaning } = useMemo(() => {
    if (board.kind === "story") {
      const s = board.story;
      return {
        lines: [...s.scenes.map((scene) => scene.text), s.question],
        meaning: [s.he, s.questionHe].join(" "),
      };
    }
    const current = board.kind === "room" ? [board.lines[step]] : board.lines;
    return {
      lines: current.map((line) => line.text),
      meaning: current.map((line) => line.he).join(" "),
    };
  }, [board, step]);

  useLayoutEffect(() => {
    configureStage({
      total,
      question: tasks[task],
      autoReadQuestion: false,
      source: help[task],
      hasHint: true,
      hintDurationMs: board.kind === "story" ? 10000 : 6000,
      advanceLabel:
        stage + 1 === total
          ? "משחק נוסף"
          : {
              room: "למשימה הבאה",
              shop: "ללקוח הבא",
              story: "לסיפור הבא",
            }[board.kind],
    });
  }, [configureStage, total, stage, task, board.kind]);

  const replay = useCallback(() => {
    speakLanguage(lines[0], pack, lines.slice(1));
  }, [speakLanguage, lines, pack]);

  useEffect(() => {
    if (!soundOn || solved) return;
    const read = () => {
      if (document.hidden) return;
      document.removeEventListener("visibilitychange", read);
      replay();
    };
    if (document.hidden) document.addEventListener("visibilitychange", read);
    else read();
    return () => document.removeEventListener("visibilitychange", read);
  }, [replay, soundOn, solved]);

  const translation = hintActive || solved;
  const hidden =
    board.kind === "story" &&
    level === 3 &&
    !translation &&
    soundOn &&
    !reader.failed;
  return (
    <div className="adventure-prompt">
      <button
        type="button"
        className="adventure-replay"
        data-testid="language-replay"
        disabled={!soundOn}
        onClick={replay}
      >
        <svg viewBox="0 0 32 32" aria-hidden="true">
          <circle cx="16" cy="16" r="16" fill="var(--teal)" />
          <path d="M5 13H9L15 8V24L9 19H5Z" fill="white" />
          <path
            d="M19 12Q23 16 19 20 M22 8Q30 16 22 24"
            stroke="white"
            strokeWidth="2"
            fill="none"
            strokeLinecap="round"
          />
        </svg>
        {hidden ? (
          <bdi lang={pack.locale} dir="ltr" data-testid="adventure-lines">
            <SpokenText
              text={lines[3]}
              highlight={reader.highlightFor(lines[3])}
            />
          </bdi>
        ) : (
          <bdi lang={pack.locale} dir="ltr" data-testid="adventure-lines">
            {lines.map((line, index) => (
              <span
                key={line}
                data-question={board.kind === "story" && index === 3}
              >
                <SpokenText
                  text={line}
                  highlight={reader.highlightFor(line)}
                />{" "}
              </span>
            ))}
          </bdi>
        )}
      </button>
      {translation && (
        <div className="adventure-translation" data-testid="adventure-hint">
          {meaning}
        </div>
      )}
    </div>
  );
}
