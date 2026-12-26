import type { AgeGuidance, Level } from "@/core/types";
import { useEffect, useRef, useState } from "react";

// Same 64-unit canvas, head proportions and age cues as GameControls.kt.
export function AgeIcon({ level }: { level: Level }) {
  const radius = level === 3 ? 21 : 24;
  const top = level === 0 ? 14 : 9;
  return (
    <svg
      className="age-icon"
      aria-hidden="true"
      viewBox="0 0 64 64"
      fill="#ffd19d"
      stroke="#472e29"
      strokeWidth="2.4"
      strokeLinecap="round"
    >
      {[32 - radius, 32 + radius].map((x) => (
        <circle key={x} cx={x} cy="38" r="5.7" />
      ))}
      <ellipse cx="32" cy={(59 + top) / 2} rx={radius} ry={(59 - top) / 2} />
      {level === 0 && (
        <path
          d="M35 5C25 4 22 21 33 22C42 23 43 11 34 14"
          stroke="#57372d"
          strokeWidth="3.6"
          fill="none"
        />
      )}
      {level === 1 && (
        <g fill="#a95029" stroke="none">
          <path d="M7 27A25 21 0 0 1 57 27Z" />
          {[14, 26, 38, 50].map((x) => (
            <circle key={x} cx={x} cy={x === 26 ? 13 : 17} r="9" />
          ))}
        </g>
      )}
      {level === 2 && (
        <>
          <path d="M7 26A25 21 0 0 1 57 26Z" fill="var(--teal)" stroke="none" />
          <circle cx="32" cy="15" r="4" fill="var(--gold)" stroke="none" />
          <path d="M9 25H58" strokeWidth="6" />
        </>
      )}
      {level === 3 && (
        <path
          d="M10 35C4 8 23 2 48 5L44 10C56 10 58 21 53 35L43 19C33 27 24 28 15 27Z"
          fill="#57372d"
          stroke="none"
        />
      )}
      {[22, 42].map((x) => (
        <g key={x}>
          <circle
            cx={x < 32 ? 17 : 47}
            cy="43"
            r="4"
            fill="#f89b7d"
            stroke="none"
          />
          <circle cx={x} cy="36" r="2.8" fill="#472e29" stroke="none" />
          {level === 3 && (
            <circle
              cx={x}
              cy="36"
              r="8.3"
              stroke="var(--teal)"
              strokeWidth="2.8"
              fill="none"
            />
          )}
        </g>
      ))}
      {level === 3 && (
        <path d="M30 35H34" stroke="var(--teal)" strokeWidth="3" />
      )}
      {level === 0 ? (
        <>
          <ellipse
            cx="32"
            cy="49"
            rx="11"
            ry="7"
            fill="var(--teal)"
            stroke="none"
          />
          <circle
            cx="32"
            cy="51"
            r="4.6"
            fill="none"
            stroke="var(--paper)"
            strokeWidth="2.6"
          />
        </>
      ) : (
        <path d="M25 48Q32 55 39 48" fill="none" strokeWidth="2.8" />
      )}
    </svg>
  );
}

export function HomeButton({
  onClick,
  series = false,
  returnToSeries = false,
}: { onClick: () => void; series?: boolean; returnToSeries?: boolean }) {
  return (
    <button
      type="button"
      className="home-button"
      aria-label={returnToSeries ? "חזרה לסדרה" : "לאולפן"}
      data-testid={series ? "series-back" : "game-home"}
      onClick={onClick}
    >
      <svg
        viewBox="0 0 48 48"
        aria-hidden="true"
        stroke="var(--teal)"
        fill="#fff2ce"
        strokeLinecap="round"
        strokeLinejoin="round"
      >
        <path d="M37 8V15" strokeWidth="4" />
        <path d="M6 39V18L24 4 42 18V39" strokeWidth="2.4" />
        <path d="M2.5 20L24 3 45.5 20" strokeWidth="4.5" />
        <image
          href="/generated/art/ulpan.webp"
          x="6"
          y="12"
          width="36"
          height="36"
        />
      </svg>
    </button>
  );
}

export function AgeOptions({
  ages,
  level,
  levels,
  choose,
}: {
  ages: AgeGuidance[];
  level: Level | null;
  levels?: Level[];
  choose: (level: Level | null) => void;
}) {
  const drag = useRef<{
    startX: number;
    pointerId: number;
    active: boolean;
  } | null>(null);
  const [preview, setPreview] = useState<Level | null>(null);
  const options: (Level | null)[] = levels ? [0, 1, 2, 3] : [null, 0, 1, 2, 3];
  const disabled = (idx: Level | null) =>
    idx !== null && !!levels && !levels.includes(idx);
  return (
    <div
      className="age-radio-row"
      onPointerDown={(e) => {
        if (
          !levels ||
          !e.isPrimary ||
          e.button !== 0 ||
          !(e.target as Element).closest("button:enabled")
        )
          return;
        drag.current = {
          startX: e.clientX,
          pointerId: e.pointerId,
          active: false,
        };
      }}
      onPointerMove={(e) => {
        const gesture = drag.current;
        if (!levels || gesture?.pointerId !== e.pointerId) return;
        if (!gesture.active) {
          if (Math.abs(e.clientX - gesture.startX) < 7) return;
          gesture.active = true;
          e.currentTarget.setPointerCapture(e.pointerId);
        }
        const { right, width } = e.currentTarget.getBoundingClientRect();
        const target = Math.max(
          0,
          Math.min(3, Math.floor(((right - e.clientX) * 4) / width)),
        ) as Level;
        setPreview(levels.includes(target) ? target : null);
      }}
      onPointerUp={(e) => {
        if (drag.current?.pointerId !== e.pointerId) return;
        if (drag.current.active && preview !== null) choose(preview);
        drag.current = null;
        setPreview(null);
      }}
      onPointerCancel={() => {
        drag.current = null;
        setPreview(null);
      }}
      role="radiogroup"
      aria-label={levels ? "רמת קושי" : "קבוצת גיל מומלצת"}
    >
      {options.map((idx) => {
        const age = idx === null ? null : ages[idx];
        return (
          <button
            key={idx ?? "all"}
            type="button"
            role="radio"
            aria-checked={idx === (preview ?? level)}
            aria-label={age ? `${age.label} (${age.description})` : "כל הגילים"}
            className="age-choice"
            data-testid={levels ? `level-stop-${idx}` : `age-${idx ?? "all"}`}
            disabled={disabled(idx)}
            aria-disabled={disabled(idx)}
            tabIndex={idx === level ? 0 : -1}
            onKeyDown={(e) => {
              const step = ["ArrowRight", "ArrowUp"].includes(e.key)
                ? -1
                : ["ArrowLeft", "ArrowDown"].includes(e.key)
                  ? 1
                  : 0;
              if (!step) return;
              e.preventDefault();
              const buttons = Array.from(
                e.currentTarget.parentElement!.querySelectorAll(
                  "button:not(:disabled)",
                ),
              ) as HTMLButtonElement[];
              const target =
                buttons[
                  (buttons.indexOf(e.currentTarget) + step + buttons.length) %
                    buttons.length
                ];
              target.focus();
              if (!levels) target.click();
            }}
            onClick={() => choose(idx)}
          >
            <span className="age-symbol" aria-hidden="true">
              <span className="age-radio" />
              {idx !== null && <AgeIcon level={idx} />}
            </span>
            <span>{age?.label ?? "הכל"}</span>
            <span className="age-range" dir="ltr">
              {age?.range ?? " "}
            </span>
          </button>
        );
      })}
    </div>
  );
}

export function DifficultyPicker({
  ages,
  level,
  levels,
  choose,
  close,
}: {
  ages: AgeGuidance[];
  level: Level;
  levels: Level[];
  choose: (level: Level) => void;
  close: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    const panel = dialog.current!;
    panel.showModal();
    panel.querySelector<HTMLButtonElement>('[aria-checked="true"]')?.focus();
    return () => panel.close();
  }, []);
  return (
    <dialog
      ref={dialog}
      className="difficulty-picker"
      aria-label="רמת קושי"
      onCancel={close}
      onClick={(e) => {
        if (e.target === e.currentTarget) close();
      }}
    >
      <div>
        <header>
          <h2>רמת קושי</h2>
          <button type="button" onClick={close}>
            סגירה
          </button>
        </header>
        <AgeOptions
          ages={ages}
          level={level}
          levels={levels}
          choose={(idx) => {
            if (idx !== null) choose(idx);
            close();
          }}
        />
        {levels.length < 4 && <p>הרמות באפור אינן זמינות במשחק הזה</p>}
      </div>
    </dialog>
  );
}
