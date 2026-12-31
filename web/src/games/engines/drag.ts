import type { DragEvent, PointerEvent } from "react";

type DragSource = HTMLButtonElement | SVGGElement;
const boardSelector = ".world, [data-drop-board]";
const active = new WeakMap<DragSource, Gesture>();
// Pointer-up may remove the source, or reuse it for the next item. Block only the
// compatibility click for this gesture, before React dispatches it to a new item.
function consumeDropClick() {
  const events = new AbortController();
  const options = { capture: true, signal: events.signal };
  window.addEventListener(
    "click",
    (event) => {
      if (event.detail === 0) return;
      event.preventDefault();
      event.stopImmediatePropagation();
      events.abort();
    },
    options,
  );
  window.addEventListener("pointerdown", () => events.abort(), options);
  window.setTimeout(() => events.abort(), 450);
}

interface Gesture {
  pointer: number;
  x: number;
  y: number;
  preview?: HTMLElement;
  over?: HTMLElement;
  scrollFrame?: number;
  finish: () => void;
}

// Use the visible object, leaving the label, frame and layout in the tray.
// A fixed preview also clears scroll containers, clipped puzzle pieces and RTL transforms.
function previewOf(button: DragSource, selector?: string) {
  const art = selector ? button.querySelector<HTMLElement>(selector) : null;
  const source = art ?? button;
  const { width, height } = source.getBoundingClientRect();
  const ghost = source.cloneNode(true) as HTMLElement;
  ghost.removeAttribute("id");
  ghost.removeAttribute("data-drag-piece");
  ghost.removeAttribute("data-testid");
  ghost.removeAttribute("aria-pressed");
  ghost.setAttribute("aria-hidden", "true");
  ghost.inert = true;
  ghost.dataset.dragPreview = "";
  for (const image of ghost.querySelectorAll("img")) image.loading = "eager";
  if (ghost instanceof HTMLImageElement) ghost.loading = "eager";
  Object.assign(ghost.style, {
    position: "fixed",
    inset: "0 auto auto 0",
    width: `${width}px`,
    height: `${height}px`,
    maxWidth: "none",
    maxHeight: "none",
    margin: "0",
    zIndex: "9999",
    pointerEvents: "none",
    translate: "-50% -50%",
    transition: "none",
    transformOrigin: "center",
    font: getComputedStyle(source).font,
    opacity: "0.94",
    filter: "drop-shadow(0 4px 4px #173d3938)",
  });
  document.body.append(ghost);
  return ghost;
}

function destination(button: DragSource, x: number, y: number) {
  const board = button.closest(boardSelector);
  if (!board) return;
  const hit = document.elementFromPoint(x, y);
  if (!hit || !board.contains(hit)) return;
  const exact = hit.closest<HTMLElement>("[data-destination]");
  if (exact && !exact.matches(":disabled")) return exact;
  // Only bridge small gaps inside a diagram, never a locked or occupied slot.
  const area = hit.closest<HTMLElement>("[data-drop-tolerance]");
  if (!area || hit.closest("button")) return;
  let nearest: HTMLElement | undefined;
  let best = Number(area.dataset.dropTolerance);
  for (const slot of area.querySelectorAll<HTMLElement>(
    "[data-destination]:not(:disabled)",
  )) {
    const r = slot.getBoundingClientRect();
    const distance = Math.hypot(
      Math.max(0, r.left - x, x - r.right) / r.width,
      Math.max(0, r.top - y, y - r.bottom) / r.height,
    );
    if (distance < best) {
      best = distance;
      nearest = slot;
    }
  }
  return nearest;
}

function movePreview(el: DragSource, gesture: Gesture, x: number, y: number) {
  const over = destination(el, x, y);
  if (gesture.preview)
    gesture.preview.style.transform = `translate3d(${x}px,${y}px,0)`;
  if (gesture.over !== over) {
    gesture.over?.removeAttribute("data-over");
    gesture.over = over;
    if (over) over.dataset.over = "true";
  }
  // On a short phone the tray and the top row of targets can be a screen apart.
  const dy = y < 36 ? -10 : y > window.innerHeight - 36 ? 10 : 0;
  if (gesture.scrollFrame) cancelAnimationFrame(gesture.scrollFrame);
  if (!dy || over || y < 0 || y > window.innerHeight) return;
  gesture.scrollFrame = requestAnimationFrame(() => {
    if (!el.isConnected) return gesture.finish();
    const before = window.scrollY;
    window.scrollBy(0, dy);
    if (window.scrollY !== before) movePreview(el, gesture, x, y);
  });
}

/** `onLift` runs once, when the object starts to move. */
export function drag(
  put: (id: string) => void,
  selector?: string,
  onLift?: () => void,
) {
  return {
    "data-drag-piece": true,
    onDragStart: (e: DragEvent<DragSource>) => e.preventDefault(),
    onPointerDown: (e: PointerEvent<DragSource>) => {
      const button = e.currentTarget;
      if (!e.isPrimary || e.button !== 0 || button.matches(":disabled")) return;
      active.get(button)?.finish();

      const pointer = e.pointerId;
      button.setPointerCapture(pointer);
      const controller = new AbortController();
      const gesture: Gesture = {
        pointer,
        x: e.clientX,
        y: e.clientY,
        finish: () => {
          controller.abort();
          if (gesture.scrollFrame) cancelAnimationFrame(gesture.scrollFrame);
          gesture.over?.removeAttribute("data-over");
          gesture.preview?.remove();
          button.removeAttribute("data-dragging");
          active.delete(button);
        },
      };
      active.set(button, gesture);
      // If a round is unmounted mid-drag the browser fires lost capture on document.
      document.addEventListener(
        "lostpointercapture",
        (event) => {
          if (event.pointerId === pointer) gesture.finish();
        },
        { signal: controller.signal },
      );
      window.addEventListener("blur", gesture.finish, {
        signal: controller.signal,
      });
    },
    onPointerMove: (e: PointerEvent<DragSource>) => {
      const el = e.currentTarget;
      const gesture = active.get(el);
      if (!gesture || gesture.pointer !== e.pointerId) return;
      const { clientX: x, clientY: y } = e;
      if (!gesture.preview) {
        if (Math.hypot(x - gesture.x, y - gesture.y) < 8) return;
        gesture.preview = previewOf(el, selector);
        el.dataset.dragging = "true";
        onLift?.();
      }
      movePreview(el, gesture, x, y);
    },
    onPointerCancel: (e: PointerEvent<DragSource>) => {
      const gesture = active.get(e.currentTarget);
      if (gesture?.pointer === e.pointerId) gesture.finish();
    },
    onPointerUp: (e: PointerEvent<DragSource>) => {
      const el = e.currentTarget;
      const gesture = active.get(el);
      if (!gesture || gesture.pointer !== e.pointerId) return;
      if (gesture.preview) consumeDropClick();
      const target = gesture.preview
        ? destination(el, e.clientX, e.clientY)
        : undefined;
      gesture.finish();
      const id = target?.dataset.destination;
      if (id !== undefined) put(id);
    },
  };
}
