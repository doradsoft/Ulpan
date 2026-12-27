"use client";

import { type CharRange, Reading } from "@/core/reading";
import type {
  BoardReaderController,
  LanguageVoice,
} from "@/speech/WebBoardReader";
import { SpokenText } from "./SpokenText";

function overlap(active: CharRange | null, word: CharRange): CharRange | null {
  if (!active) return null;
  const start = Math.max(active.start, word.start);
  const end = Math.min(active.end, word.end);
  return start < end
    ? { start: start - word.start, end: end - word.start }
    : null;
}

/** A line in the language being learned. Tapping a word reads only that word. */
export function SpokenWords({
  line,
  voice,
  reader,
}: { line: string; voice: LanguageVoice; reader: BoardReaderController }) {
  const active = reader.highlightFor(line);
  const { words } = new Reading(line, "");
  // A single word is the whole prompt, which its speaker already reads.
  if (!reader.soundOn || words.length < 2)
    return <SpokenText text={line} highlight={active} />;
  return words.map((word, index) => (
    <span key={word.start}>
      {index > 0 && " "}
      <button
        type="button"
        className="spoken-word"
        onClick={() => reader.speakWord(line, index, voice)}
      >
        <SpokenText
          text={line.slice(word.start, word.end)}
          highlight={overlap(active, word)}
        />
      </button>
    </span>
  ));
}
