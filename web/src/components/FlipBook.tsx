"use client";

import { type PointerEvent, type ReactNode, useRef } from "react";
import styles from "./FlipBook.module.css";
import { pageAfterDrag } from "./pageTurn";

interface Props {
  page: number;
  pageCount: number;
  onTurn: (page: number) => void;
  title: ReactNode;
  previous: string;
  next: string;
  hintPage?: number;
  disabled: boolean;
  children: ReactNode;
}

export function FlipBook({
  page,
  pageCount,
  onTurn,
  title,
  previous,
  next,
  hintPage,
  disabled,
  children,
}: Props) {
  const start = useRef<{ id: number; x: number; y: number } | null>(null);
  const moved = useRef(false);
  const turnable = pageCount > 1 && !disabled;
  function turn(target: number) {
    if (turnable && target !== page && target >= 0 && target < pageCount)
      onTurn(target);
  }
  function move(e: PointerEvent<HTMLDivElement>) {
    const origin = start.current;
    if (!origin || e.pointerId !== origin.id) return;
    const dx = e.clientX - origin.x;
    const dy = e.clientY - origin.y;
    if (Math.hypot(dx, dy) > 7) moved.current = true;
    if (moved.current && Math.abs(dx) > Math.abs(dy)) {
      const target = page + Math.sign(dx);
      if (target >= 0 && target < pageCount) {
        e.currentTarget.dataset.moving = "true";
        e.currentTarget.style.setProperty(
          "--turn",
          `${Math.max(-12, Math.min(12, dx / 5))}deg`,
        );
      }
    }
  }
  function cancel(e: PointerEvent<HTMLDivElement>) {
    if (e.pointerId !== start.current?.id) return;
    start.current = null;
    delete e.currentTarget.dataset.moving;
    e.currentTarget.style.removeProperty("--turn");
  }
  function button(direction: -1 | 1) {
    const forward = direction === 1;
    const target = page + direction;
    const hinted =
      hintPage !== undefined && Math.sign(hintPage - page) === direction;
    return (
      <button
        type="button"
        data-testid={forward ? "flip-next" : "flip-prev"}
        data-hint={hinted || undefined}
        disabled={disabled || target < 0 || target >= pageCount}
        onClick={() => turn(target)}
      >
        {!forward && <span aria-hidden>→</span>}
        {forward ? next : previous}
        {forward && <span aria-hidden>←</span>}
      </button>
    );
  }
  return (
    <div
      dir="rtl"
      className={styles.book}
      data-testid="flip-book"
      data-page={page}
      onKeyDown={(e) => {
        if (!turnable || e.altKey || e.ctrlKey || e.metaKey || e.shiftKey)
          return;
        if (e.key !== "ArrowLeft" && e.key !== "ArrowRight") return;
        e.preventDefault();
        turn(page + (e.key === "ArrowLeft" ? 1 : -1));
      }}
    >
      <div className={styles.header}>
        {pageCount > 1 && button(-1)}
        <div aria-live="polite" aria-atomic="true">
          {title}
        </div>
        {pageCount > 1 && button(1)}
      </div>
      <div
        data-testid="flip-page"
        className={styles.surface}
        data-turnable={turnable || undefined}
        onPointerDown={(e) => {
          if (!e.isPrimary || e.button !== 0) return;
          moved.current = false;
          if (!turnable) return;
          start.current = { id: e.pointerId, x: e.clientX, y: e.clientY };
          // Capture on the date or blessing to preserve its ordinary tap.
          const button = (e.target as Element).closest("button");
          (button ?? e.currentTarget).setPointerCapture(e.pointerId);
        }}
        onPointerMove={move}
        onPointerUp={(e) => {
          const origin = start.current;
          if (!origin || e.pointerId !== origin.id) return;
          move(e);
          cancel(e);
          turn(
            pageAfterDrag(
              page,
              pageCount,
              e.clientX - origin.x,
              e.clientY - origin.y,
            ),
          );
        }}
        onPointerCancel={cancel}
        onLostPointerCapture={cancel}
        onClickCapture={(e) => {
          // A completed or short drag must never answer a question on release.
          if (moved.current && e.detail !== 0) {
            e.stopPropagation();
            moved.current = false;
          }
        }}
      >
        {children}
      </div>
    </div>
  );
}
