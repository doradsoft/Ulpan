import type { PointerEvent } from "react";

export function drag(put: (id: string) => void) {
  return {
    style: { touchAction: "none" },
    onPointerDown: (e: PointerEvent<HTMLButtonElement>) => {
      e.currentTarget.dataset.startX = String(e.clientX);
      e.currentTarget.dataset.startY = String(e.clientY);
      e.currentTarget.setPointerCapture(e.pointerId);
    },
    onPointerMove: (e: PointerEvent<HTMLButtonElement>) => {
      if (!e.currentTarget.hasPointerCapture(e.pointerId)) return;
      const el = e.currentTarget;
      const x = Number(el.dataset.startX);
      const y = Number(el.dataset.startY);
      el.style.translate = `${e.clientX - x}px ${e.clientY - y}px`;
      el.style.zIndex = "5";
      el.style.pointerEvents = "none";
      const over = document
        .elementFromPoint(e.clientX, e.clientY)
        ?.closest<HTMLElement>("[data-destination]");
      el.closest(".world, [data-drop-board]")
        ?.querySelector("[data-over]")
        ?.removeAttribute("data-over");
      if (over) over.dataset.over = "true";
    },
    onLostPointerCapture: (e: PointerEvent<HTMLButtonElement>) => {
      e.currentTarget
        .closest(".world, [data-drop-board]")
        ?.querySelector("[data-over]")
        ?.removeAttribute("data-over");
      e.currentTarget.style.translate = "";
      e.currentTarget.style.zIndex = "";
      e.currentTarget.style.pointerEvents = "";
    },
    onPointerUp: (e: PointerEvent<HTMLButtonElement>) => {
      const target = document
        .elementFromPoint(e.clientX, e.clientY)
        ?.closest<HTMLElement>("[data-destination]");
      if (target?.dataset.destination) {
        target.removeAttribute("data-over");
        put(target.dataset.destination);
      }
    },
  };
}
