"use client";

import { useCallback, useEffect, useRef, useState } from "react";

/**
 * spec.md AdvanceButton contract:
 * - On any non-final completed board, a translucent fill grows from the right over 1.8s by default
 *   (extended when prefers-reduced-motion is set) and advances once when full.
 * - Tapping or pressing Enter advances immediately and cancels the timer.
 * - Pauses when the app loses focus/visibility or a modal covers play.
 * - Never auto-replays a finished final board ("משחק נוסף").
 */
export function AdvanceButton({
  isFinalStage,
  paused = false,
  deferAutoAdvance = false,
  label,
  onAdvance,
}: {
  isFinalStage: boolean;
  paused?: boolean;
  /** Pending narration holds the countdown. An explicit tap or Enter can still advance. */
  deferAutoAdvance?: boolean;
  label?: string;
  onAdvance: () => void;
}) {
  const [progress, setProgress] = useState(0);
  const firedRef = useRef(false);
  const elapsedRef = useRef(0);
  const [windowFocused, setWindowFocused] = useState(true);

  const fire = useCallback(() => {
    if (firedRef.current) return;
    firedRef.current = true;
    onAdvance();
  }, [onAdvance]);

  useEffect(() => {
    const onFocus = () => setWindowFocused(true);
    const onBlur = () => setWindowFocused(false);
    const onVis = () =>
      setWindowFocused(document.visibilityState === "visible");
    window.addEventListener("focus", onFocus);
    window.addEventListener("blur", onBlur);
    document.addEventListener("visibilitychange", onVis);
    return () => {
      window.removeEventListener("focus", onFocus);
      window.removeEventListener("blur", onBlur);
      document.removeEventListener("visibilitychange", onVis);
    };
  }, []);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (paused) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
      if (e.key === "Enter") {
        e.preventDefault();
        fire();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [fire, paused]);

  useEffect(() => {
    if (isFinalStage || deferAutoAdvance || paused) return;
    const reduced =
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    const durationMs = reduced ? 4500 : 1800;

    let last = performance.now();
    let raf = 0;
    const step = (now: number) => {
      const dt = now - last;
      last = now;
      if (!paused && windowFocused && !firedRef.current) {
        elapsedRef.current += dt;
        const pct = Math.min(1, elapsedRef.current / durationMs);
        setProgress(pct);
        if (pct >= 1) {
          fire();
          return;
        }
      }
      raf = requestAnimationFrame(step);
    };
    raf = requestAnimationFrame(step);
    return () => cancelAnimationFrame(raf);
  }, [fire, isFinalStage, deferAutoAdvance, paused, windowFocused]);

  const buttonText = label ?? (isFinalStage ? "משחק נוסף" : "לשלב הבא");

  return (
    <button
      type="button"
      className="advance-btn"
      data-testid="advance-button"
      onClick={fire}
    >
      {!isFinalStage && (
        <span
          className="advance-btn-fill"
          style={{ width: `${Math.round(progress * 100)}%` }}
          aria-hidden="true"
        />
      )}
      <span className="advance-btn-label">{buttonText}</span>
    </button>
  );
}
