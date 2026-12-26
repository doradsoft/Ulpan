import { useRef } from "react";
export function Wind({
  lit,
  label,
  number,
  total,
  turn,
}: {
  lit: boolean;
  label: string;
  number: number;
  total: number;
  turn: () => void;
}) {
  const side = useRef(0);
  const dragged = useRef(false);
  return (
    <button
      type="button"
      className="mt-card"
      data-lit={lit || undefined}
      style={{
        alignSelf: "center",
        width: "min(100%,350px)",
        touchAction: "none",
        background: "#deedf5",
      }}
      onPointerDown={(e) => {
        dragged.current = false;
        const r = e.currentTarget.getBoundingClientRect();
        side.current = Math.sign(e.clientX - r.left - r.width / 2);
        e.currentTarget.setPointerCapture(e.pointerId);
      }}
      onPointerMove={(e) => {
        if (!e.currentTarget.hasPointerCapture(e.pointerId)) return;
        const r = e.currentTarget.getBoundingClientRect();
        const v = e.clientX - r.left - r.width / 2;
        if (Math.abs(v) > 10 && Math.sign(v) !== side.current) {
          dragged.current = true;
          side.current = Math.sign(v);
          turn();
        }
      }}
      onClick={(e) => {
        if (e.detail === 0 || !dragged.current) turn();
      }}
    >
      <span>
        {label}{" "}
        <bdi dir="ltr">
          {number} / {total}
        </bdi>
      </span>
      <span aria-hidden="true">⟵　●　⟶</span>
    </button>
  );
}
