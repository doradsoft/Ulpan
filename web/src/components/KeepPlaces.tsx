"use client";

import { Children, type ReactElement, cloneElement, useRef } from "react";

type Piece = ReactElement<Record<string, unknown>>;
export interface Slot<T> {
  piece: T;
  used: boolean;
}

/**
 * The slots of a tray after its pieces became `now`. A piece that left keeps
 * its slot as used. A new one takes the first used slot, or comes at the end.
 */
export function keepPlaces<T extends { key: unknown }>(
  before: Slot<T>[],
  now: T[],
): Slot<T>[] {
  const fresh = now.map((piece) => ({ piece, used: false }));
  const rest = new Map(now.map((piece) => [piece.key, piece]));
  // Nothing stayed, so this is another deal.
  if (!before.some((s) => !s.used && rest.has(s.piece.key))) return fresh;
  const slots = before.map((s) => {
    const piece = rest.get(s.piece.key);
    rest.delete(s.piece.key);
    return piece ? { piece, used: false } : { ...s, used: true };
  });
  for (const piece of rest.values()) {
    const free = slots.find((s) => s.used);
    if (free) Object.assign(free, { piece, used: false });
    else slots.push({ piece, used: false });
  }
  return slots;
}

/**
 * The pieces of a tray. A piece that was put on the board leaves its place
 * empty, so the pieces that still wait do not move. Each needs its own key.
 */
export function KeepPlaces({ children }: { children: React.ReactNode }) {
  const slots = useRef<Slot<Piece>[]>([]);
  const now = Children.toArray(children) as Piece[];
  // After the last piece there is nothing left to hold in place.
  slots.current = now.length ? keepPlaces(slots.current, now) : [];
  return slots.current.map(({ piece, used }) =>
    used
      ? cloneElement(piece, {
          disabled: true,
          "data-drag-piece": undefined,
          "aria-pressed": undefined,
          "data-testid": undefined,
          style: {
            ...(piece.props.style as React.CSSProperties),
            visibility: "hidden",
            transition: "none",
          },
        })
      : piece,
  );
}
