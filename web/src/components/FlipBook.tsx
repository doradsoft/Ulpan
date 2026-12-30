"use client";

import { FlipBook as PaperBook } from "html-flip-book-vanilla";
import "html-flip-book-vanilla/style.css";
import {
  type PointerEvent,
  type ReactNode,
  useEffect,
  useEffectEvent,
  useLayoutEffect,
  useRef,
  useState,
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
  children: (index: number) => ReactNode;
}

function displayPage(book: PaperBook, page: number) {
  if (window.matchMedia("(prefers-reduced-motion: reduce)").matches)
    book.jumpToPage(page * 2);
  else void book.flipToPage(page * 2);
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
  const host = useRef<HTMLDivElement>(null);
  const sheet = useRef<HTMLDivElement>(null);
  const reader = useRef<PaperBook | null>(null);
  const start = useRef<{
    id: number;
    x: number;
    y: number;
    target?: number;
  } | null>(null);
  const moved = useRef(false);
  const keyboardIndex = useRef<number | null>(null);
  const [leaf, setLeaf] = useState<number | null>(null);
  const [size, setSize] = useState<{ width: number; height: number }>();
  const turnable = pageCount > 1 && !disabled;

  // Fit one face to the actual grid, including wrapped Hebrew and larger fonts.
  useLayoutEffect(() => {
    const content = sheet.current;
    if (!content || !turnable) return;
    function measure() {
      if (!content) return;
      const width = content.offsetWidth;
      const height = content.offsetHeight;
      if (width && height)
        setSize((old) =>
          old?.width === width && old.height === height
            ? old
            : { width, height },
        );
    }
    measure();
    const observer = new ResizeObserver(measure);
    observer.observe(content);
    return () => observer.disconnect();
  }, [page, turnable]);

  // Replacing a face removes its focused control. Let the next arrow key
  // keep turning pages without asking the player to refocus a date or blessing.
  useLayoutEffect(() => {
    const index = keyboardIndex.current;
    if (index === null) return;
    keyboardIndex.current = null;
    const buttons = sheet.current?.querySelectorAll("button");
    buttons?.[Math.min(index, buttons.length - 1)]?.focus({
      preventScroll: true,
    });
  }, [page]);

  const selected = useEffectEvent(() => page);
  const commit = useEffectEvent((index: number) => {
    // Each lesson is the front of a sheet. The library reports the first
    // visible face of a spread (the preceding sheet's reverse after a turn).
    const next = Math.ceil(index / 2);
    if (next !== page && next < pageCount) onTurn(next);
  });
  useLayoutEffect(() => {
    if (!turnable || !host.current || !size) return;
    const book = new PaperBook({
      pagesCount: pageCount * 2,
      flipAxis: axis,
      direction: "rtl",
      bindingSize: 20,
      leafAspectRatio: size,
      coverAspectRatio: size,
      initialTurnedLeaves: Array.from({ length: selected() }, (_, i) => i),
      enableHistory: false,
      enableDownload: false,
      externalGestures: true,
      onLeafFlipActivity(index, active) {
        if (reader.current === book) setLeaf(active ? index : null);
      },
      onPageChanged(index) {
        if (reader.current === book) commit(index);
      },
    });
    reader.current = book;
    book.render(host.current);
    return () => {
      reader.current = null;
      start.current = null;
      keyboardIndex.current = null;
      setLeaf(null);
      book.destroy();
    };
  }, [axis, pageCount, size, turnable]);

  // A lesson can navigate independently, e.g. to a hinted blessing.
  useLayoutEffect(() => {
    const book = reader.current;
    if (!book || leaf !== null || Math.ceil(book.currentPageIndex / 2) === page)
      return;
    displayPage(book, page);
  }, [page, leaf]);

  function turn(target: number) {
    const book = reader.current;
    if (
      !book ||
      leaf !== null ||
      !turnable ||
      target === page ||
      target < 0 ||
      target >= pageCount
    )
      return false;
    displayPage(book, target);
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
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) return;
    if (origin.target === undefined) {
      const target = page + Math.sign(travel);
      if (!travel || target < 0 || target >= pageCount) return;
      origin.target = target;
    }
    // Only one half of the physical spread is on screen. Map a sweep
    // across it to the full travel of the free edge.
    reader.current?.dragPage(origin, {
      x: e.clientX + (vertical ? 0 : dx),
      y: e.clientY + (vertical ? dy : 0),
    });
  }
  function release(e: PointerEvent<HTMLDivElement>, cancelled: boolean) {
    const origin = start.current;
    if (!origin || e.pointerId !== origin.id) return;
    start.current = null;
    const target = cancelled
      ? page
      : pageAfterDrag(
          page,
          pageCount,
          e.clientX - origin.x,
          e.clientY - origin.y,
          axis,
        );
    if (origin.target !== undefined)
      reader.current?.endPageDrag(target === origin.target);
    else if (target !== page) turn(target);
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
        const controls = sheet.current?.querySelectorAll("button");
        const index =
          controls && Array.from(controls).findIndex((b) => b === e.target);
        if (
          turn(page + (e.key === advance ? 1 : -1)) &&
          index !== undefined &&
          index >= 0
        )
          keyboardIndex.current = index;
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
        data-turning={leaf !== null || undefined}
        style={{ height: turnable ? size?.height : undefined }}
        onPointerDown={(e) => {
          if (!e.isPrimary || e.button !== 0 || leaf !== null) return;
          moved.current = false;
          start.current = { id: e.pointerId, x: e.clientX, y: e.clientY };
          if (!turnable) return;
          // Capture on the date or blessing to preserve its ordinary tap.
          const button = (e.target as Element).closest("button");
          (button ?? e.currentTarget).setPointerCapture(e.pointerId);
        }}
        onPointerMove={move}
        onPointerUp={(e) => release(e, false)}
        onPointerCancel={(e) => release(e, true)}
        onLostPointerCapture={(e) => release(e, true)}
        onClickCapture={(e) => {
          // A completed or short drag must never answer a question on release.
          if (leaf !== null || (moved.current && e.detail !== 0)) {
            e.stopPropagation();
            moved.current = false;
          }
        }}
      >
        {!turnable ? (
          <div className={styles.sheet}>{children(page)}</div>
        ) : (
          <div className={styles.reader} ref={host}>
            {Array.from({ length: pageCount * 2 }, (_, face) => {
              const index = Math.floor(face / 2);
              const front = face % 2 === 0;
              const active = front && index === page;
              const showing =
                active ||
                (front &&
                  leaf !== null &&
                  (index === leaf || index === leaf + 1));
              return (
                <div
                  key={face}
                  className="page"
                  data-back={!front || undefined}
                >
                  <div className="flipbook-page-scrollport">
                    <div className="flipbook-page-content" dir="rtl">
                      {showing && (
                        <div
                          className={styles.sheet}
                          ref={active ? sheet : undefined}
                          inert={!active}
                        >
                          {children(index)}
                        </div>
                      )}
                    </div>
                  </div>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
