"use client";

import type { StudyCardItem, StudyUnitEntry } from "@/core/types";
import { useEffect } from "react";
import { ArtImage } from "./ArtImage";

const SANCTITY_DEGREES = [
  "עיירות מוקפות חומה",
  "ירושלים",
  "הר הבית",
  "החיל",
  "עזרת נשים",
  "עזרת ישראל",
  "עזרת כהנים",
  "בין האולם ולמזבח",
  "ההיכל",
  "קודש הקודשים",
];

const CAMPS_LABELS = ["מחנה ישראל", "מחנה לויה", "מחנה שכינה"];

const RING_COLORS = [
  "#FFEDC1",
  "#FFD997",
  "#FFBC86",
  "#F8D9B4",
  "#E5EDB6",
  "#C2E7B2",
  "#9ADCC8",
  "#76C4B0",
  "#16786B",
  "#0D514B",
];

function NestedRegions({
  labels,
  details,
}: { labels: string[]; details?: string[] }) {
  const renderLevel = (index: number): React.ReactNode => {
    const shadeIdx = Math.round(
      (index * (RING_COLORS.length - 1)) / Math.max(1, labels.length - 1),
    );
    const dark = shadeIdx >= 8;
    return (
      <div
        style={{
          background: RING_COLORS[shadeIdx],
          color: dark ? "#FFFFFF" : "var(--ink)",
          borderRadius: 14,
          padding: "6px 8px",
          display: "flex",
          flexDirection: "column",
          gap: 5,
          alignItems: "center",
        }}
      >
        <div
          style={{
            display: "flex",
            alignItems: "center",
            gap: 8,
            fontWeight: 800,
          }}
        >
          <span
            style={{
              background: "#FFFFFF",
              color: "var(--ink)",
              borderRadius: 999,
              padding: "1px 8px",
              fontSize: "0.85rem",
            }}
          >
            {index + 1}
          </span>
          <span>{labels[index]}</span>
        </div>
        {details?.[index] && (
          <div
            style={{
              fontSize: "0.92rem",
              textAlign: "center",
              lineHeight: 1.35,
            }}
          >
            {details[index]}
          </div>
        )}
        {index < labels.length - 1 && (
          <div style={{ width: "100%" }}>{renderLevel(index + 1)}</div>
        )}
      </div>
    );
  };
  return <div style={{ width: "100%" }}>{renderLevel(0)}</div>;
}

const PICTURE = /^[a-z][a-z0-9]*(_[a-z0-9]+)+$/;

/** Pictures by name, joined by text such as + or 12. Arithmetic and time run from left to right. */
function StudyArt({ card }: { card: StudyCardItem }) {
  const pieces = card.art ?? [];
  if (!pieces.length) return null;
  const pictures = pieces.filter((piece) => PICTURE.test(piece)).length;
  const height =
    pieces.length === 1 && !pieces[0].startsWith("object_")
      ? 136
      : ([80, 80, 80, 62, 50][pictures] ?? 38);
  return (
    <div
      aria-hidden="true"
      dir={card.ltr ? "ltr" : "rtl"}
      style={{
        display: "flex",
        flexWrap: "wrap",
        alignItems: "center",
        justifyContent: "center",
        gap: "4px 6px",
        paddingBlock: 4,
      }}
    >
      {pieces.map((piece, i) =>
        PICTURE.test(piece) ? (
          <ArtImage
            key={`${piece}-${i}`}
            stem={piece}
            style={{
              height,
              maxWidth: pieces.length === 1 ? "100%" : 116,
              objectFit: "contain",
            }}
          />
        ) : (
          <strong
            key={`${piece}-${i}`}
            style={{ fontSize: "1.4rem", color: "var(--ink)" }}
          >
            {piece}
          </strong>
        ),
      )}
    </div>
  );
}

export function StudyUnitModal({
  gameId,
  unit,
  onClose,
}: {
  gameId: string;
  unit: StudyUnitEntry;
  onClose: () => void;
}) {
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener("keydown", onKey, true);
    return () => window.removeEventListener("keydown", onKey, true);
  }, [onClose]);

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={unit.title}
      data-testid="study-unit"
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-card selectable-prose">
        <div className="modal-header">
          <h2 style={{ margin: 0, fontSize: "1.45rem" }}>{unit.title}</h2>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            data-testid="study-close"
            onClick={onClose}
          >
            חזרה למשחק
          </button>
        </div>
        <div className="modal-body">
          {/* In RTL grid: column 1 sits on the right (sources & explanation), column 2 sits on the left (diagram/cards) */}
          <div className="study-columns">
            <div
              data-testid="study-source"
              style={{ display: "flex", flexDirection: "column", gap: 12 }}
            >
              {unit.passages.map((p, i) => (
                <div
                  key={`${p.source}-${i}`}
                  style={{
                    background: "#FFFFFF",
                    border: "1.5px solid var(--border-warm)",
                    borderRadius: 16,
                    padding: 14,
                  }}
                >
                  <div
                    style={{
                      color: "var(--teal)",
                      fontWeight: 800,
                      fontSize: "1rem",
                    }}
                  >
                    {p.source}
                  </div>
                  <div
                    className="font-heading"
                    style={{
                      marginTop: 6,
                      fontSize: "1.22rem",
                      lineHeight: 1.5,
                    }}
                  >
                    ״{p.text}״
                  </div>
                </div>
              ))}
              <p style={{ margin: 0, fontSize: "1.06rem", lineHeight: 1.55 }}>
                {unit.explanation}
              </p>
            </div>

            <div
              data-testid="study-diagram"
              style={{ display: "flex", flexDirection: "column", gap: 10 }}
            >
              <h3
                style={{
                  margin: 0,
                  color: "var(--teal)",
                  textAlign: "center",
                  fontSize: "1.2rem",
                }}
              >
                {unit.diagram}
              </h3>

              {gameId === "SANCTITY" ? (
                <NestedRegions labels={SANCTITY_DEGREES} />
              ) : gameId === "CAMPS" ? (
                <NestedRegions labels={CAMPS_LABELS} details={unit.details} />
              ) : (
                <div
                  style={{ display: "flex", flexDirection: "column", gap: 8 }}
                >
                  {(unit.cards ?? []).map((card, i) => (
                    <div
                      key={`${card.title}-${i}`}
                      style={{
                        background: "#FFFFFF",
                        border: "1.5px solid var(--border-warm)",
                        borderRadius: 16,
                        padding: 12,
                      }}
                    >
                      <div
                        style={{
                          display: "flex",
                          alignItems: "center",
                          justifyContent: "space-between",
                          gap: 8,
                          flexWrap: "wrap",
                        }}
                      >
                        <strong
                          style={{ color: "var(--teal)", fontSize: "1.05rem" }}
                        >
                          {card.title}
                        </strong>
                        {card.subtitle && (
                          <span
                            style={{
                              background: "var(--teal-soft)",
                              borderRadius: 10,
                              padding: "2px 8px",
                              fontSize: "0.85rem",
                              fontWeight: 700,
                            }}
                          >
                            {card.subtitle}
                          </span>
                        )}
                      </div>
                      <StudyArt card={card} />
                      <div
                        style={{
                          marginTop: 4,
                          fontSize: "0.96rem",
                          lineHeight: 1.42,
                        }}
                      >
                        {card.detail}
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {unit.caption && (
                <p
                  style={{
                    margin: "4px 0 0",
                    textAlign: "center",
                    fontSize: "0.93rem",
                    opacity: 0.9,
                  }}
                >
                  {unit.caption}
                </p>
              )}
            </div>
          </div>
        </div>
      </div>
    </div>
  );
}
