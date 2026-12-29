import { artSrc } from "@/components/ArtImage";
import type { MountStation } from "@/games/clientData";
import { useLayoutEffect, useRef, useState } from "react";
import styles from "./MountView.module.css";

function Viewpoint({
  station,
  plan,
  approach = false,
}: {
  station: MountStation;
  plan: boolean;
  approach?: boolean;
}) {
  const [walking, setWalking] = useState(false);
  return (
    <span className={styles.image}>
      <img
        draggable={false}
        alt={plan ? "מבט מלמעלה עם סימון המקום" : station.clue}
        src={artSrc(plan ? station.plan : station.scene)}
      />
      {approach &&
        !plan &&
        window.matchMedia("(prefers-reduced-motion: no-preference)")
          .matches && (
          <img
            alt=""
            draggable={false}
            src={artSrc(station.walk)}
            className={styles.walk}
            data-playing={walking}
            onLoad={() => setWalking(true)}
          />
        )}
      {plan && (
        <span
          aria-hidden="true"
          className={styles.pin}
          data-testid="mount-pin"
          style={{ left: `${station.x * 100}%`, top: `${station.y * 100}%` }}
        />
      )}
    </span>
  );
}

function Enlargement({
  station,
  plan,
  close,
}: {
  station: MountStation;
  plan: boolean;
  close: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  const viewport = useRef<HTMLDivElement>(null);
  const [zoom, setZoom] = useState(() =>
    window.innerWidth < window.innerHeight ? 2 : 1,
  );

  useLayoutEffect(() => {
    dialog.current?.showModal();
  }, []);

  // Keep the same physical point in view when zooming the plan on a phone.
  useLayoutEffect(() => {
    const frame = viewport.current;
    if (!frame) return;
    frame.scrollLeft =
      (plan ? station.x : 0.5) * frame.scrollWidth - frame.clientWidth / 2;
    frame.scrollTop =
      (plan ? station.y : 0.5) * frame.scrollHeight - frame.clientHeight / 2;
  }, [station, plan, zoom]);

  return (
    <dialog
      className={styles.dialog}
      ref={dialog}
      aria-label={plan ? "מפה מוגדלת" : "תמונה מוגדלת"}
      onClose={close}
      onKeyDown={(event) => event.stopPropagation()}
    >
      <div className={styles.controls}>
        <button type="button" onClick={() => dialog.current?.close()}>
          סגירה
        </button>
        <strong>הדמיית בית שני</strong>
        <span dir="ltr">
          <button
            type="button"
            aria-label="הקטנה"
            disabled={zoom === 1}
            onClick={() => setZoom(zoom - 1)}
          >
            −
          </button>
          {zoom}×
          <button
            type="button"
            aria-label="הגדלה"
            disabled={zoom === 3}
            onClick={() => setZoom(zoom + 1)}
          >
            +
          </button>
        </span>
      </div>
      <div
        dir="ltr"
        ref={viewport}
        className={styles.viewport}
        data-zoomed={zoom > 1}
        onPointerDown={(event) => {
          if (event.pointerType === "mouse" && event.button === 0)
            event.currentTarget.setPointerCapture(event.pointerId);
        }}
        onPointerMove={(event) => {
          const frame = event.currentTarget;
          if (
            event.pointerType !== "mouse" ||
            !frame.hasPointerCapture(event.pointerId)
          )
            return;
          frame.scrollBy(-event.movementX, -event.movementY);
        }}
      >
        <div style={{ width: `calc(min(100cqw, 100cqh * 16 / 9) * ${zoom})` }}>
          <Viewpoint station={station} plan={plan} />
        </div>
      </div>
    </dialog>
  );
}

/** Physical, uncropped views of the same stop, independent of quiz rules. */
export function MountView({
  station,
  planOnly = false,
  destination,
  enlarged,
  onEnlarge,
}: {
  station: MountStation;
  planOnly?: boolean;
  destination?: string;
  enlarged: boolean;
  onEnlarge: (open: boolean) => void;
}) {
  const [view, setView] = useState<"arrival" | "scene" | "plan">(
    planOnly ? "plan" : "arrival",
  );
  const plan = view === "plan";

  return (
    <div className={styles.frame}>
      <button
        type="button"
        className={styles.open}
        data-destination={destination}
        aria-label={plan ? "הגדלת המפה" : "הגדלת התמונה"}
        aria-haspopup="dialog"
        onClick={() => onEnlarge(true)}
      >
        <Viewpoint
          station={station}
          plan={plan}
          approach={view === "arrival"}
        />
        <svg className={styles.expand} viewBox="0 0 24 24" aria-hidden="true">
          <path d="M4 10V4H10M14 4H20V10M20 14V20H14M10 20H4V14" />
        </svg>
      </button>
      <div className={styles.caption}>
        <span>הדמיית בית שני</span>
        {!planOnly && (
          <button
            type="button"
            onClick={() => setView(plan ? "scene" : "plan")}
          >
            <svg viewBox="0 0 24 24" aria-hidden="true">
              {plan ? (
                <path d="M3 5H21V19H3ZM3 16L9 10L14 15L17 12L21 16M16 9H17" />
              ) : (
                <path d="M2 6L9 3L15 6L22 3V18L15 21L9 18L2 21ZM9 3V18M15 6V21" />
              )}
            </svg>
            {plan ? "תמונה" : "מפה"}
          </button>
        )}
      </div>
      {enlarged && (
        <Enlargement
          station={station}
          plan={plan}
          close={() => onEnlarge(false)}
        />
      )}
    </div>
  );
}
