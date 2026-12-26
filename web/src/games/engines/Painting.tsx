import { useEffect, useRef, useState } from "react";
import type { SceneData } from "./paintings";

export function PaintingCrop({
  scene,
  crop,
  height,
}: {
  scene: SceneData;
  crop: SceneData["memory"];
  height: number;
}) {
  const { x, y, rx, ry } = crop;
  return (
    <svg
      aria-hidden="true"
      className="physical-ltr"
      viewBox={`${x - rx} ${y - ry} ${2 * rx} ${2 * ry}`}
      width={(height * rx) / ry}
      height={height}
      style={{
        display: "block",
        maxWidth: "100%",
        height: "auto",
        borderRadius: 9,
        overflow: "hidden",
      }}
    >
      <image
        href={`/generated/art/${scene.image}.webp`}
        width={scene.width}
        height={scene.height}
      />
    </svg>
  );
}

export function PaintingDialog({
  scene,
  showImage = false,
  close,
}: {
  scene: SceneData;
  showImage?: boolean;
  close: () => void;
}) {
  const dialog = useRef<HTMLDialogElement>(null);
  useEffect(() => {
    dialog.current?.showModal();
  }, []);
  return (
    <dialog
      ref={dialog}
      className="modal-card selectable-prose"
      style={{
        maxWidth: "min(680px, 95vw)",
        margin: "auto",
        padding: 0,
        color: "var(--ink)",
      }}
      aria-label={scene.story}
      onClose={close}
    >
      <div className="modal-header">
        <h2 style={{ margin: 0, fontSize: "1.2rem" }}>{scene.story}</h2>
        <button
          type="button"
          className="chip-btn chip-btn--active"
          onClick={() => dialog.current?.close()}
        >
          סגירה
        </button>
      </div>
      <div className="modal-body">
        {showImage && (
          <img
            src={`/generated/art/${scene.image}.webp`}
            alt={scene.alt}
            style={{ width: "100%", borderRadius: 14 }}
          />
        )}
        {scene.caption && (
          <p
            style={{
              margin: 0,
              lineHeight: 1.75,
              fontSize: "1.2rem",
              whiteSpace: "pre-line",
            }}
          >
            {scene.caption}
          </p>
        )}
      </div>
    </dialog>
  );
}

export function PaintingCaption({ scene }: { scene: SceneData }) {
  const [open, setOpen] = useState(false);
  if (!scene.caption) return null;
  return (
    <>
      <button
        type="button"
        className="chip-btn"
        aria-haspopup="dialog"
        aria-label={`לקריאת הכיתוב המלא של ${scene.story}`}
        style={{ maxWidth: "100%", alignSelf: "center" }}
        onClick={() => setOpen(true)}
      >
        <span
          style={{
            overflow: "hidden",
            textOverflow: "ellipsis",
            whiteSpace: "nowrap",
          }}
        >
          {scene.caption}
        </span>
        <span aria-hidden="true">⤢</span>
      </button>
      {open && <PaintingDialog scene={scene} close={() => setOpen(false)} />}
    </>
  );
}
