import {
  type MouseEvent,
  type PointerEvent,
  useCallback,
  useEffect,
  useRef,
  useState,
} from "react";

export type Endpoint = { side: "right" | "left"; slot: number };
type Wire = { from: Endpoint; x: number; y: number; to?: Endpoint };
type Press = {
  id: number;
  source: HTMLButtonElement;
  x: number;
  y: number;
  held: boolean;
  moving: boolean;
  hover?: HTMLButtonElement;
  timer?: ReturnType<typeof setTimeout>;
};

function endpoint(button: HTMLButtonElement): Endpoint {
  return {
    side: button.dataset.lineSide as Endpoint["side"],
    slot: Number(button.dataset.lineSlot),
  };
}

// Capturing the pointer keeps the original card's spoken-control handlers in
// charge of taps and holds. Only movement beyond their hold slop draws a wire.
export function useLineDrag(
  board: unknown,
  speak: (end: Endpoint) => void,
  pair: (from: Endpoint, to: Endpoint) => void,
) {
  const [wire, setWire] = useState<Wire>();
  const press = useRef<Press | undefined>(undefined);
  const suppressClick = useRef(false);

  const cancel = useCallback(() => {
    if (!press.current) return;
    clearTimeout(press.current.timer);
    press.current = undefined;
    suppressClick.current = true;
    setWire(undefined);
  }, []);

  useEffect(() => {
    window.addEventListener("blur", cancel);
    document.addEventListener("visibilitychange", cancel);
    return () => {
      window.removeEventListener("blur", cancel);
      document.removeEventListener("visibilitychange", cancel);
      cancel();
    };
  }, [cancel, board]);

  function destination(event: PointerEvent<HTMLDivElement>, p: Press) {
    const target = document
      .elementFromPoint(event.clientX, event.clientY)
      ?.closest<HTMLButtonElement>("button[data-line-side]");
    if (
      target &&
      event.currentTarget.contains(target) &&
      target.dataset.lineSide !== p.source.dataset.lineSide &&
      !target.dataset.locked
    ) {
      return target;
    }
  }

  function down(event: PointerEvent<HTMLDivElement>) {
    const source = (event.target as Element).closest<HTMLButtonElement>(
      "button[data-line-side]",
    );
    if (!source || event.button !== 0) return;
    if (!event.isPrimary || press.current) {
      event.preventDefault();
      event.stopPropagation();
      return;
    }
    suppressClick.current = false;
    press.current = {
      source,
      id: event.pointerId,
      x: event.clientX,
      y: event.clientY,
      moving: false,
      held: false,
    };
    source.setPointerCapture(event.pointerId);
  }

  function move(event: PointerEvent<HTMLDivElement>) {
    const p = press.current;
    if (!p || event.pointerId !== p.id || p.held) return;
    if (!p.moving) {
      if (Math.hypot(event.clientX - p.x, event.clientY - p.y) <= 10) return;
      p.moving = true;
      suppressClick.current = true;
      if (!p.source.dataset.locked) speak(endpoint(p.source));
    }
    if (p.source.dataset.locked) return;
    const rect = event.currentTarget.getBoundingClientRect();
    const target = destination(event, p);
    if (target !== p.hover) {
      clearTimeout(p.timer);
      p.hover = target;
      if (target) p.timer = setTimeout(() => speak(endpoint(target)), 450);
    }
    setWire({
      from: endpoint(p.source),
      x: event.clientX - rect.left,
      y: event.clientY - rect.top,
      to: target && endpoint(target),
    });
  }

  function finish(event: PointerEvent<HTMLDivElement>) {
    const p = press.current;
    if (!p || p.id !== event.pointerId) return;
    if (event.type === "lostpointercapture" && event.target !== p.source)
      return;
    if (event.type !== "pointerup") return cancel();
    if (!p.moving) {
      press.current = undefined;
      return;
    }
    const target = destination(event, p);
    cancel();
    if (target && !p.source.dataset.locked)
      pair(endpoint(p.source), endpoint(target));
  }

  return {
    wire,
    cancel,
    hold: (end: Endpoint) => {
      const p = press.current;
      if (!p || p.moving) return;
      const origin = endpoint(p.source);
      if (origin.side !== end.side || origin.slot !== end.slot) return;
      p.held = true;
      speak(end);
    },
    handlers: {
      onPointerDownCapture: down,
      onPointerMove: move,
      onPointerUp: finish,
      onPointerCancel: finish,
      onLostPointerCapture: finish,
      onDragStart: (event: React.DragEvent) => event.preventDefault(),
      onClickCapture: (event: MouseEvent<HTMLDivElement>) => {
        // Pointer capture can deliver a synthetic click back to the origin even
        // after an invalid drop. Keyboard and accessibility clicks have detail 0.
        if (suppressClick.current && event.detail !== 0) {
          event.preventDefault();
          event.stopPropagation();
        }
      },
    },
  };
}
