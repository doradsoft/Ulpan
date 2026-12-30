"use client";

import {
  type PointerEvent,
  type ReactNode,
  useEffect,
  useEffectEvent,
  useRef,
} from "react";
import styles from "./FlipBook.module.css";
import { type FlipAxis, pageAfterDrag, turnDistance } from "./pageTurn";

interface Props {
  axis?: FlipAxis;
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
  axis = "horizontal",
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
  const vertical = axis === "vertical";
  const surface = useRef<HTMLDivElement>(null);
  const start = useRef<{ id: number; x: number; y: number } | null>(null);
  const moved = useRef(false);
  const turnable = pageCount > 1 && !disabled;
  function turn(target: number) {
    if (!turnable || target === page || target < 0 || target >= pageCount)
      return false;
    if (
      vertical &&
      !window.matchMedia("(prefers-reduced-motion: reduce)").matches
    ) {
      const from = target > page ? 1 : -1;
      surface.current?.animate(
        [
          {
            transform: `translateY(${from * 24}px) rotateX(${from * 8}deg)`,
            opacity: 0.65,
          },
          { transform: "none", opacity: 1 },
        ],
        { duration: 190, easing: "ease-out" },
      );
    }
    onTurn(target);
    return true;
  }
  const wheelTurn = useEffectEvent((step: number) => turn(page + step));
  useEffect(() => {
    const sheet = surface.current;
    if (!vertical || !turnable || !sheet) return;
    // A browser fling can swallow the first date tap after a fast swipe.
    // Consume single-finger motion here, leaving pinch zoom available.
    function touchMove(event: TouchEvent) {
      if (event.touches.length === 1 && event.cancelable)
        event.preventDefault();
    }
    // Treat a trackpad's momentum as part of the same turn. At a boundary
    // or when the grid doesn't fit, let the surrounding lesson scroll.
    let last = 0;
    let travel = 0;
    let turned = false;
    const wheel = (event: WheelEvent) => {
      if (
        event.ctrlKey ||
        event.metaKey ||
        event.shiftKey ||
        event.altKey ||
        Math.abs(event.deltaY) <= Math.abs(event.deltaX)
      )
        return;
      const bounds = sheet.getBoundingClientRect();
      if (bounds.top < 0 || bounds.bottom > window.innerHeight) return;
      if (event.timeStamp - last > 180 || travel * event.deltaY < 0) {
        travel = 0;
        turned = false;
      }
      last = event.timeStamp;
      travel += event.deltaY;
      if (!turned && (event.deltaMode !== 0 || Math.abs(travel) >= 36)) {
        turned = wheelTurn(Math.sign(travel));
        if (!turned) return;
      }
      event.preventDefault();
    };
    sheet.addEventListener("touchmove", touchMove, { passive: false });
    sheet.addEventListener("wheel", wheel, { passive: false });
    return () => {
      sheet.removeEventListener("touchmove", touchMove);
      sheet.removeEventListener("wheel", wheel);
    };
  }, [vertical, turnable]);
  function move(e: PointerEvent<HTMLDivElement>) {
    const origin = start.current;
    if (!origin || e.pointerId !== origin.id) return;
    const dx = e.clientX - origin.x;
    const dy = e.clientY - origin.y;
    if (Math.hypot(dx, dy) > 7) moved.current = true;
    if (!moved.current || !turnable) return;
    const travel = turnDistance(axis, dx, dy);
    const target = page + Math.sign(travel);
    if (!travel || target < 0 || target >= pageCount) {
      resetMotion(e.currentTarget);
      return;
    }
    e.currentTarget.dataset.moving = "true";
    e.currentTarget.style.setProperty(
      "--turn",
      `${Math.max(-12, Math.min(12, travel / 5))}deg`,
    );
    if (vertical)
      e.currentTarget.style.setProperty(
        "--lift",
        `${Math.max(-48, Math.min(48, -travel / 2))}px`,
      );
  }
  function resetMotion(sheet: HTMLDivElement) {
    delete sheet.dataset.moving;
    sheet.style.removeProperty("--turn");
    sheet.style.removeProperty("--lift");
  }
  function cancel(e: PointerEvent<HTMLDivElement>) {
    if (e.pointerId !== start.current?.id) return;
    start.current = null;
    resetMotion(e.currentTarget);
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
        {!forward && <span aria-hidden>{vertical ? "↓" : "→"}</span>}
        {forward ? next : previous}
        {forward && <span aria-hidden>{vertical ? "↑" : "←"}</span>}
      </button>
    );
  }
  return (
    <div
      dir="rtl"
      className={styles.book}
      data-testid="flip-book"
      data-axis={axis}
      data-page={page}
      onKeyDown={(e) => {
        if (!turnable || e.altKey || e.ctrlKey || e.metaKey || e.shiftKey)
          return;
        const advance = vertical ? "ArrowUp" : "ArrowLeft";
        const back = vertical ? "ArrowDown" : "ArrowRight";
        if (e.key !== advance && e.key !== back) return;
        e.preventDefault();
        turn(page + (e.key === advance ? 1 : -1));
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
        ref={surface}
        data-testid="flip-page"
        className={styles.surface}
        data-turnable={turnable || undefined}
        onPointerDown={(e) => {
          if (!e.isPrimary || e.button !== 0) return;
          moved.current = false;
          start.current = { id: e.pointerId, x: e.clientX, y: e.clientY };
          if (!turnable) return;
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
              axis,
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
