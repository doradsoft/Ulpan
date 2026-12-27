"use client";

import type React from "react";
import { useCallback, useEffect, useRef } from "react";
import { unlockWebAudio } from "./WebBoardReader";

export interface SpokenControlOptions {
  /** True when a short tap submits an answer that could count as an error (so preview uses long-press). */
  submitsOnTap: boolean;
  disabled?: boolean;
  onTap: () => void;
  onPreview?: () => void;
  holdMs?: number;
}

/**
 * Enforces spec.md's unified narration rule across touch, stylus, mouse, and keyboard:
 * - Non-submitting tap -> triggers onPreview + onTap immediately on click/tap.
 * - Submitting choice -> short tap submits; long-press (450 ms) reads choice aloud
 *   without selecting, submitting, penalizing, or advancing (even when muted).
 */
export function useSpokenControl({
  submitsOnTap,
  disabled = false,
  onTap,
  onPreview,
  holdMs = 450,
}: SpokenControlOptions) {
  const timerRef = useRef<ReturnType<typeof setTimeout> | null>(null);
  const heldRef = useRef(false);
  const startPosRef = useRef<{ x: number; y: number } | null>(null);

  const clearHold = useCallback(() => {
    if (timerRef.current !== null) {
      clearTimeout(timerRef.current);
      timerRef.current = null;
    }
  }, []);

  useEffect(() => clearHold, [clearHold]);

  const onPointerDown = useCallback(
    (e: React.PointerEvent) => {
      if (disabled || !e.isPrimary || e.button !== 0) return;
      unlockWebAudio();
      heldRef.current = false;
      startPosRef.current = { x: e.clientX, y: e.clientY };
      clearHold();
      if (onPreview) {
        timerRef.current = setTimeout(() => {
          heldRef.current = true;
          onPreview();
        }, holdMs);
      }
    },
    [clearHold, disabled, holdMs, onPreview],
  );

  const onPointerMove = useCallback(
    (e: React.PointerEvent) => {
      if (!e.isPrimary || !startPosRef.current) return;
      const dx = e.clientX - startPosRef.current.x;
      const dy = e.clientY - startPosRef.current.y;
      if (dx * dx + dy * dy >= 64) {
        clearHold();
      }
      return heldRef.current;
    },
    [clearHold],
  );

  const onPointerUp = useCallback(() => {
    clearHold();
    startPosRef.current = null;
  }, [clearHold]);

  const onPointerCancel = useCallback(() => {
    clearHold();
    startPosRef.current = null;
  }, [clearHold]);

  const onClick = useCallback(
    (e: React.MouseEvent) => {
      if (disabled) return;
      unlockWebAudio();
      if (heldRef.current) {
        heldRef.current = false;
        e.preventDefault();
        e.stopPropagation();
        return;
      }
      if (!submitsOnTap && onPreview) {
        onPreview();
      }
      onTap();
    },
    [disabled, onPreview, onTap, submitsOnTap],
  );

  const onContextMenu = useCallback(
    (e: React.MouseEvent) => {
      if (onPreview) {
        e.preventDefault();
      }
    },
    [onPreview],
  );

  return {
    onPointerDown,
    onPointerMove,
    onPointerUp,
    onPointerCancel,
    onLostPointerCapture: onPointerCancel,
    onBlur: clearHold,
    onClick,
    onContextMenu,
  };
}
