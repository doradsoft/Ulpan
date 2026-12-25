"use client";

import type { CharRange } from "@/core/reading";

/**
 * Renders Hebrew text with active syllable/word amber 1.3x emphasis
 * while keeping neighboring layout geometry 100% immobile (0 px CLS).
 */
export function SpokenText({
  text,
  highlight,
  className,
}: {
  text: string;
  highlight: CharRange | null;
  className?: string;
}) {
  const clean = text.replace(/\|/g, "");
  if (
    !highlight ||
    highlight.start < 0 ||
    highlight.end > clean.length ||
    highlight.start >= highlight.end
  ) {
    return (
      <span className={`spoken-word-wrap ${className ?? ""}`}>{clean}</span>
    );
  }

  const before = clean.slice(0, highlight.start);
  const active = clean.slice(highlight.start, highlight.end);
  const after = clean.slice(highlight.end);

  return (
    <span className={`spoken-word-wrap ${className ?? ""}`}>
      {before}
      <span className="spoken-active-span">{active}</span>
      {after}
    </span>
  );
}
