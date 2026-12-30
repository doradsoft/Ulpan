"use client";

import { SpokenText } from "@/components/SpokenText";
import type { CharRange } from "@/core/reading";
import { useSpokenControl } from "@/speech/useSpokenControl";
import type React from "react";
import type { drag } from "./drag";

export function ChoiceButton({
  label,
  className,
  pressed,
  badge,
  selected = false,
  correct = false,
  wrong = false,
  disabled = false,
  submitsOnTap = true,
  highlight = null,
  onSelect,
  onPreview,
  children,
  testId,
  dragPiece,
  destination,
  dir,
  style,
}: {
  label: string;
  className?: string;
  pressed?: boolean;
  badge?: string | number;
  selected?: boolean;
  correct?: boolean;
  wrong?: boolean;
  disabled?: boolean;
  submitsOnTap?: boolean;
  highlight?: CharRange | null;
  onSelect: () => void;
  onPreview?: () => void;
  children?: React.ReactNode;
  testId?: string;
  dragPiece?: ReturnType<typeof drag>;
  destination?: string;
  dir?: "ltr" | "rtl";
  style?: React.CSSProperties;
}) {
  const handlers = useSpokenControl({
    submitsOnTap,
    disabled,
    onTap: onSelect,
    onPreview,
  });

  const cls = [
    "choice-tile spoken-control",
    className,
    selected ? "choice-tile--selected" : "",
    correct ? "choice-tile--correct" : "",
    wrong ? "choice-tile--wrong" : "",
  ]
    .filter(Boolean)
    .join(" ");

  return (
    <button
      type="button"
      dir={dir}
      disabled={disabled}
      aria-label={label}
      aria-pressed={pressed}
      data-testid={testId}
      data-destination={disabled ? undefined : destination}
      className={cls}
      style={style}
      {...handlers}
      {...(dragPiece &&
        !disabled && {
          ...dragPiece,
          onPointerDown: (e: React.PointerEvent<HTMLButtonElement>) => {
            handlers.onPointerDown(e);
            dragPiece.onPointerDown(e);
          },
          onPointerMove: (e: React.PointerEvent<HTMLButtonElement>) => {
            const previewed = handlers.onPointerMove(e);
            if (!previewed) dragPiece.onPointerMove(e);
          },
          onPointerUp: (e: React.PointerEvent<HTMLButtonElement>) => {
            handlers.onPointerUp();
            dragPiece.onPointerUp(e);
          },
          onPointerCancel: (e: React.PointerEvent<HTMLButtonElement>) => {
            handlers.onPointerCancel();
            dragPiece.onPointerCancel(e);
          },
        })}
    >
      {badge !== undefined && <span className="key-badge">{badge}</span>}
      {children ?? <SpokenText text={label} highlight={highlight} />}
    </button>
  );
}

export function CountableNumberView({
  value,
  color = "#126558",
}: {
  value: number;
  color?: string;
}) {
  const rows =
    value <= 4 ? [value] : [Math.ceil(value / 2), Math.floor(value / 2)];
  return (
    <div
      className="physical-ltr"
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 4,
        color,
      }}
    >
      <span style={{ fontSize: "2.1rem", fontWeight: 900, lineHeight: 1 }}>
        {value}
      </span>
      <div
        aria-hidden="true"
        style={{ display: "flex", flexDirection: "column", gap: 3 }}
      >
        {rows.map((cnt, rIdx) => (
          <div
            key={rIdx}
            style={{ display: "flex", justifyContent: "center", gap: 4 }}
          >
            {Array.from({ length: cnt }, (_, dIdx) => (
              <span
                key={dIdx}
                style={{
                  width: 11,
                  height: 11,
                  borderRadius: "50%",
                  background: color,
                  display: "inline-block",
                }}
              />
            ))}
          </div>
        ))}
      </div>
    </div>
  );
}
