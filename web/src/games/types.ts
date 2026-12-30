import type { HebrewDay } from "@/core/hebrewCalendar";
import type { Reading } from "@/core/reading";
import type { CardMeta, Level } from "@/core/types";
import type { BoardReaderController } from "@/speech/WebBoardReader";

export interface StageConfig {
  total: number;
  question: string;
  /** A selected card can ask for its partner after its own narration finishes. */
  followUpQuestion?: string;
  /** Language exercises narrate their target instead, leaving the instruction tappable. */
  autoReadQuestion?: boolean;
  questionReading?: Reading | null;
  narration?: Reading[];
  source?: string;
  hasHint?: boolean;
  hintDurationMs?: number;
  advanceLabel?: string;
  /** Keep the next button explicit, e.g. for typing or an open dialog. */
  pauseAdvance?: boolean;
  /** Later stages build on this one. After it was completed once, it can be skipped until the player leaves the game. */
  foundation?: boolean;
}

export interface GameEngineProps {
  card: CardMeta;
  level: Level;
  today: HebrewDay;
  stage: number;
  dealNonce: number;
  solved: boolean;
  /** The board is covered by the lesson or difficulty picker. */
  paused?: boolean;
  hintActive: boolean;
  reader: BoardReaderController;
  configureStage: (config: StageConfig) => void;
  submitAnswer: (
    correct: boolean,
    options?: {
      explanation?: string;
      retryWord?: string | Reading;
      completionSpeech?: Reading | string | null;
      /** A subtask succeeded. Clear retry feedback without advancing the board. */
      partial?: boolean;
    },
  ) => void;
  restartGame: () => void;
  dismissHint: () => void;
}
