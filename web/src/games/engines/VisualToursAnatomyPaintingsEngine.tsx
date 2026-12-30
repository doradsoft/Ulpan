"use client";

import { ArtImage } from "@/components/ArtImage";
import { KeepPlaces } from "@/components/KeepPlaces";
import { DealHistory } from "@/core/dealHistory";
import { type HebrewDay, shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import {
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import { ChoiceButton } from "@/games/engines/ChoiceButton";
import type { GameEngineProps } from "@/games/types";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";

import { PaintingCaption, PaintingCrop } from "./Painting";
import { drag } from "./drag";
import {
  type SceneData,
  type SceneDetail,
  clueCrop,
  pickSeasonalScenes,
} from "./paintings";

interface AnatomyOrgan {
  art: string;
  name: string;
  position: string;
  x: number;
  y: number;
  width: number;
  height: number;
}

interface AnatomyDiagramData {
  base: string;
  fact: string;
  organs: AnatomyOrgan[];
}

type FullVisualJson = VisualCurriculumJson & {
  anatomy: Record<string, AnatomyDiagramData[]>;
};

/* ============================================================================
 * 1. TOUR (סיבוב שערים) & TEMPLE (שערי המקדש)
 * ========================================================================== */

const WALL_HEBREW: Record<string, string> = {
  NORTH: "צפון",
  SOUTH: "דרום",
  EAST: "מזרח",
  WEST: "מערב",
};

interface GateVisitDeal {
  temple: boolean;
  order: number[];
  clockwise: boolean;
  choices: number[][];
}

function dealGateVisit(
  vis: FullVisualJson,
  temple: boolean,
  level: Level,
): GateVisitDeal {
  const clockwise = Math.random() < 0.5;
  let order: number[];
  if (temple) {
    order = shuffleArray(vis.temple.map((_, idx) => idx));
  } else {
    const n = vis.tour.length;
    const start = Math.floor(Math.random() * n);
    order = Array.from(
      { length: n },
      (_, k) => (start + (clockwise ? k : -k) + n) % n,
    );
  }
  const choiceCount = Math.max(2, level * 2);
  const choices = order.map((answer) => {
    const others = order.filter((x) => x !== answer);
    let distractors: number[];
    if (temple && level === 3) {
      const wall = vis.temple[answer].wall;
      const sameWall = shuffleArray(
        others.filter((x) => vis.temple[x].wall === wall),
      );
      const otherWall = shuffleArray(
        others.filter((x) => vis.temple[x].wall !== wall),
      );
      distractors = [...sameWall, ...otherWall].slice(0, choiceCount - 1);
    } else {
      distractors = shuffleArray(others).slice(0, choiceCount - 1);
    }
    return shuffleArray([answer, ...distractors]);
  });
  return { temple, order, clockwise, choices };
}

function templeGateCoords(
  arches: VisualCurriculumJson["temple"],
  id: number,
): { x: number; y: number } {
  const wall = arches[id].wall;
  const span = arches
    .map((a, idx) => ({ a, idx }))
    .filter((item) => item.a.wall === wall)
    .map((item) => item.idx);
  const pos = span.indexOf(id);
  const f = (pos + 0.5) / Math.max(1, span.length);
  const x = wall === "EAST" ? 614 : wall === "WEST" ? 106 : 106 + 508 * f;
  const y = wall === "NORTH" ? 72 : wall === "SOUTH" ? 378 : 72 + 306 * f;
  return { x, y };
}

function TempleCourtSvg({
  arches,
  activeGateId,
  solvedIds,
  showAllNumbers,
}: {
  arches: VisualCurriculumJson["temple"];
  activeGateId: number;
  solvedIds: Set<number>;
  showAllNumbers?: boolean;
}) {
  return (
    <svg
      viewBox="0 0 720 450"
      style={{
        width: "100%",
        height: "auto",
        maxHeight: 290,
        background: "#FCEFD9",
        borderRadius: 16,
      }}
    >
      {/* Azarah outer court */}
      <rect
        x={106}
        y={72}
        width={508}
        height={306}
        fill="#FFFAF1"
        stroke="#795548"
        strokeWidth={3}
      />
      {Array.from({ length: 17 }, (_, i) => (
        <g key={`ns-${i}`}>
          <rect
            x={95 + 31 * i}
            y={60}
            width={30}
            height={24}
            fill="rgba(255,152,0,0.45)"
            stroke="#795548"
            strokeWidth={2}
          />
          <rect
            x={95 + 31 * i}
            y={366}
            width={30}
            height={24}
            fill="rgba(255,152,0,0.45)"
            stroke="#795548"
            strokeWidth={2}
          />
        </g>
      ))}
      {Array.from({ length: 11 }, (_, i) => (
        <g key={`ew-${i}`}>
          <rect
            x={94}
            y={59 + 30 * i}
            width={24}
            height={29}
            fill="rgba(255,152,0,0.45)"
            stroke="#795548"
            strokeWidth={2}
          />
          <rect
            x={602}
            y={59 + 30 * i}
            width={24}
            height={29}
            fill="rgba(255,152,0,0.45)"
            stroke="#795548"
            strokeWidth={2}
          />
        </g>
      ))}
      {/* Heichal, Ulam & Mizbeach */}
      <rect
        x={169}
        y={148}
        width={182}
        height={154}
        fill="rgba(255,213,79,0.28)"
        stroke="#795548"
        strokeWidth={2.5}
      />
      <rect
        x={185}
        y={165}
        width={149}
        height={120}
        fill="#FFFFFF"
        stroke="#795548"
        strokeWidth={2.5}
      />
      <rect
        x={313}
        y={121}
        width={60}
        height={208}
        fill="#FFFFFF"
        stroke="#795548"
        strokeWidth={2.5}
      />
      <rect
        x={355}
        y={190}
        width={26}
        height={70}
        fill="#FF9800"
        stroke="#795548"
        strokeWidth={2}
      />
      <rect
        x={466}
        y={255}
        width={35}
        height={76}
        fill="#FFFAF1"
        stroke="#795548"
        strokeWidth={2}
      />
      <rect
        x={444}
        y={185}
        width={80}
        height={80}
        fill="#FFFAF1"
        stroke="#795548"
        strokeWidth={2.5}
      />
      <rect
        x={452}
        y={193}
        width={64}
        height={64}
        fill="rgba(255,152,0,0.34)"
        stroke="#795548"
        strokeWidth={2}
      />

      {/* Cardinal Wall Labels */}
      <text
        x={360}
        y={32}
        textAnchor="middle"
        fontSize={22}
        fontWeight={800}
        fill="#133F39"
      >
        צפון
      </text>
      <text
        x={360}
        y={432}
        textAnchor="middle"
        fontSize={22}
        fontWeight={800}
        fill="#133F39"
      >
        דרום
      </text>
      <text
        x={675}
        y={230}
        textAnchor="middle"
        fontSize={22}
        fontWeight={800}
        fill="#133F39"
      >
        מזרח
      </text>
      <text
        x={45}
        y={230}
        textAnchor="middle"
        fontSize={22}
        fontWeight={800}
        fill="#133F39"
      >
        מערב
      </text>

      {/* Gate Markers */}
      {arches.map((_, gid) => {
        const pt = templeGateCoords(arches, gid);
        const focused = gid === activeGateId && !showAllNumbers;
        const done = solvedIds.has(gid);
        return (
          <g key={gid}>
            <circle
              cx={pt.x}
              cy={pt.y}
              r={focused ? 19 : 15}
              fill={focused ? "#FFD54F" : done ? "#126558" : "#FF9800"}
              stroke={focused ? "#D32F2F" : "#FFFFFF"}
              strokeWidth={2.5}
            />
            <text
              x={pt.x}
              y={pt.y}
              textAnchor="middle"
              dominantBaseline="central"
              fontSize={13}
              fontWeight={800}
              fill={done && !focused ? "#FFFFFF" : "#133F39"}
            >
              {showAllNumbers ? gid + 1 : done ? "✓" : focused ? "?" : ""}
            </text>
          </g>
        );
      })}
    </svg>
  );
}

function GateVisitBoard({
  card,
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const isTemple = card.id === "TEMPLE";
  const [vis, setVis] = useState<FullVisualJson | null>(null);
  const [deal, setDeal] = useState<GateVisitDeal | null>(null);
  const [solvedGates, setSolvedGates] = useState<number[]>([]);
  const [wrongGate, setWrongGate] = useState<number | null>(null);
  const [aerialMap, setAerialMap] = useState(true);

  useEffect(() => {
    configureStage({
      total: isTemple ? 13 : 8,
      question: isTemple ? "איזה שער מסומן?" : "איזה שער לפנינו?",
      source: isTemple
        ? "חכמים מונים שבעה שערים בעזרה. בסוגריים ששת הפתחים שמוסיף אבא יוסי בן חנן"
        : "עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם · תהלים קכ״ב, ב׳",
      hasHint: true,
    });
  }, [configureStage, isTemple]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<FullVisualJson>("visual.json")
      .then((data) => {
        if (!active) return;
        setVis(data);
        const fresh = DealHistory.dealFresh(
          `VISIT:${card.id}:${level}`,
          (d) => d.order.join(","),
          () => dealGateVisit(data, isTemple, level),
        );
        setDeal(fresh);
        setSolvedGates([]);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, isTemple, level]);

  const stepIdx = deal ? Math.min(stage, deal.order.length - 1) : 0;
  const answerId = deal ? deal.order[stepIdx] : 0;

  useEffect(() => {
    setWrongGate(null);
    if (!vis || !deal) return;
    const alias = isTemple && solved ? vis.temple[answerId]?.alias : null;
    const qualifier = alias ? ` · נקרא גם ${alias}` : "";
    configureStage({
      total: deal.order.length,
      question: isTemple ? "איזה שער מסומן?" : "איזה שער לפנינו?",
      source: isTemple
        ? `חכמים מונים שבעה שערים בעזרה. בסוגריים ששת הפתחים שמוסיף אבא יוסי בן חנן${qualifier}`
        : "עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם · תהלים קכ״ב, ב׳",
      hasHint: true,
    });
  }, [answerId, configureStage, deal, isTemple, solved, vis]);

  const choose = useCallback(
    (gid: number) => {
      if (!vis || !deal) return;
      const label = isTemple ? vis.temple[gid].name : vis.tour[gid].name;
      if (solved) {
        reader.speakText(label);
        return;
      }
      dismissHint();
      if (gid !== answerId) {
        setWrongGate(gid);
        submitAnswer(false);
        return;
      }
      setWrongGate(null);
      setSolvedGates((prev) => (prev.includes(gid) ? prev : [...prev, gid]));
      submitAnswer(true, { completionSpeech: label });
    },
    [answerId, deal, dismissHint, isTemple, reader, solved, submitAnswer, vis],
  );

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!deal || solved) return;
      const opts = deal.choices[stepIdx] ?? [];
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= opts.length) {
        e.preventDefault();
        choose(opts[n - 1]);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choose, deal, solved, stepIdx]);

  if (!vis || !deal) return null;

  const solvedSet = new Set(solvedGates);
  if (solved) solvedSet.add(answerId);
  const currentChoices = deal.choices[stepIdx] ?? [];

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
      }}
    >
      {/* Step Dots */}
      <div
        style={{
          display: "flex",
          flexWrap: "wrap",
          justifyContent: "center",
          gap: 6,
        }}
      >
        {deal.order.map((gid, idx) => {
          const done = solvedSet.has(gid);
          const active = idx === stepIdx;
          return (
            <span
              key={gid}
              style={{
                width: 28,
                height: 28,
                borderRadius: "50%",
                display: "inline-flex",
                alignItems: "center",
                justifyContent: "center",
                fontSize: "0.8rem",
                fontWeight: 800,
                background: done ? "var(--teal)" : "#FFFFFF",
                color: done ? "#FFFFFF" : "var(--ink)",
                border: active
                  ? "3px solid #FF9800"
                  : "1.5px solid var(--teal)",
              }}
            >
              {done ? "✓" : idx + 1}
            </span>
          );
        })}
      </div>

      {/* Main Visual Split */}
      <div className="dual-pane-board">
        <div
          className="physical-ltr"
          style={{
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 20,
            padding: 10,
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 8,
          }}
        >
          {isTemple ? (
            <>
              <TempleCourtSvg
                arches={vis.temple}
                activeGateId={answerId}
                solvedIds={solvedSet}
              />
              <div
                dir="rtl"
                style={{
                  display: "flex",
                  alignItems: "center",
                  gap: 10,
                  flexWrap: "wrap",
                  justifyContent: "center",
                }}
              >
                <ArtImage
                  stem="temple_mount"
                  style={{
                    width: 96,
                    height: 64,
                    objectFit: "cover",
                    borderRadius: 10,
                  }}
                />
                <div style={{ fontSize: "0.88rem", textAlign: "center" }}>
                  <div>הר הבית כיום · מבט מדרום</div>
                  <div style={{ fontWeight: 700, color: "var(--teal)" }}>
                    מידות א׳, ד׳–ה׳ · ב׳, ו׳
                    {solved && vis.temple[answerId].alias
                      ? ` · נקרא גם ${vis.temple[answerId].alias}`
                      : ""}
                  </div>
                </div>
              </div>
            </>
          ) : (
            <>
              <ArtImage
                stem={vis.tour[answerId].image}
                style={{
                  width: "100%",
                  maxHeight: 220,
                  objectFit: "cover",
                  borderRadius: 14,
                }}
              />
              {/* Old City Map */}
              <div style={{ position: "relative", width: "100%" }}>
                <svg
                  viewBox="0 0 1180 724"
                  style={{
                    width: "100%",
                    height: "auto",
                    maxHeight: 175,
                    borderRadius: 12,
                    background: "#EFE2CC",
                  }}
                >
                  {aerialMap ? (
                    <image
                      href="/generated/art/jerusalem_walls.webp"
                      x={0}
                      y={0}
                      width={1180}
                      height={724}
                    />
                  ) : (
                    <polygon
                      points={vis.tour
                        .flatMap((g) => {
                          const pts: string[] = [];
                          for (let i = 0; i < g.points.length; i += 2) {
                            pts.push(`${g.points[i]},${g.points[i + 1]}`);
                          }
                          return pts;
                        })
                        .join(" ")}
                      fill="rgba(255,152,0,0.22)"
                      stroke="#795548"
                      strokeWidth={14}
                    />
                  )}
                  {vis.tour.map((g, gid) => {
                    const gx = g.points[0];
                    const gy = g.points[1];
                    const focused = gid === answerId;
                    const done = solvedSet.has(gid);
                    return (
                      <circle
                        key={g.name}
                        cx={gx}
                        cy={gy}
                        r={focused ? 26 : 18}
                        fill={
                          focused ? "#D32F2F" : done ? "#126558" : "#FF9800"
                        }
                        stroke="#FFFFFF"
                        strokeWidth={5}
                      />
                    );
                  })}
                </svg>
                <button
                  type="button"
                  className="chip-btn"
                  style={{
                    position: "absolute",
                    top: 6,
                    right: 6,
                    padding: "4px 10px",
                    fontSize: "0.8rem",
                  }}
                  onClick={() => setAerialMap((a) => !a)}
                >
                  {aerialMap ? "מפה סכמטית" : "תצלום אוויר"}
                </button>
              </div>
            </>
          )}
        </div>

        {/* Choices & Hint Reference */}
        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          {hintActive && (
            <div
              style={{
                background: "#FFF8E1",
                border: "2px solid #FFB300",
                borderRadius: 16,
                padding: 10,
                fontSize: "0.9rem",
              }}
            >
              <strong>
                {isTemple ? "שערי העזרה לפי רוחות:" : "שערי ירושלים:"}
              </strong>
              {isTemple ? (
                <div
                  style={{
                    marginTop: 4,
                    display: "flex",
                    flexDirection: "column",
                    gap: 3,
                  }}
                >
                  {(["NORTH", "SOUTH", "EAST", "WEST"] as const).map((w) => {
                    const items = vis.temple
                      .filter((a) => a.wall === w)
                      .map((a) =>
                        a.alias ? `${a.name} (${a.alias})` : a.name,
                      );
                    return (
                      <div key={w}>
                        <strong>{WALL_HEBREW[w]}:</strong> {items.join(", ")}
                      </div>
                    );
                  })}
                </div>
              ) : (
                <div style={{ marginTop: 4 }}>
                  השער המסומן באדום במפה הוא:{" "}
                  <strong>{vis.tour[answerId].name}</strong>
                </div>
              )}
            </div>
          )}

          <div
            style={{
              display: "grid",
              gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
              gap: 8,
            }}
          >
            {currentChoices.map((gid, idx) => {
              const label = isTemple
                ? vis.temple[gid].name
                : vis.tour[gid].name;
              return (
                <ChoiceButton
                  key={gid}
                  label={label}
                  badge={idx + 1}
                  disabled={solved}
                  correct={solved && gid === answerId}
                  selected={hintActive && gid === answerId}
                  wrong={wrongGate === gid}
                  onPreview={() => reader.speakText(label)}
                  onSelect={() => choose(gid)}
                />
              );
            })}
          </div>
        </div>
      </div>
    </div>
  );
}

/* ============================================================================
 * 2. DIFFERENCE (מראות התורה) & HIDDEN (אוצרות הפרשה)
 * ========================================================================== */

const DYE_MULTIPLIERS: Record<string, [number, number, number]> = {
  RED: [1.42, 0.53, 0.4],
  GREEN: [0.56, 1.02, 0.48],
  BLUE: [0.43, 0.82, 1.26],
  GOLD: [1.48, 1.05, 0.34],
  VIOLET: [0.99, 0.6, 1.14],
};

interface SearchRound {
  scene: SceneData;
  targets: SceneDetail[];
  changedPanel: number | null;
}

function makeSearchRound(
  scene: SceneData,
  level: Level,
  comparing: boolean,
): SearchRound {
  const pool = scene.details.filter((d) => !comparing || Boolean(d.edit));
  const maxPool = level === 3 ? pool.length : 4 + 2 * level;
  const targets = shuffleArray(pool.slice(0, maxPool)).slice(0, level + 2);
  return {
    scene,
    targets,
    changedPanel: comparing ? (Math.random() < 0.5 ? 0 : 1) : null,
  };
}

function applyDetailPatchToCanvas(
  ctx: CanvasRenderingContext2D,
  img: HTMLImageElement,
  scene: SceneData,
  detail: SceneDetail,
) {
  const scaleX = img.naturalWidth / scene.width;
  const scaleY = img.naturalHeight / scene.height;
  const params = detail.args ?? [];
  const w = Math.max(2, Math.round(2 * detail.rx * scaleX));
  const h = Math.max(2, Math.round(2 * detail.ry * scaleY));
  const srcCx =
    detail.edit === "copyFrom" && params.length >= 2 ? params[0] : detail.x;
  const srcCy =
    detail.edit === "copyFrom" && params.length >= 2 ? params[1] : detail.y;
  const srcLeft = Math.max(
    0,
    Math.min(img.naturalWidth - w, Math.round((srcCx - detail.rx) * scaleX)),
  );
  const srcTop = Math.max(
    0,
    Math.min(img.naturalHeight - h, Math.round((srcCy - detail.ry) * scaleY)),
  );
  const dstLeft = Math.max(
    0,
    Math.min(img.naturalWidth - w, Math.round((detail.x - detail.rx) * scaleX)),
  );
  const dstTop = Math.max(
    0,
    Math.min(
      img.naturalHeight - h,
      Math.round((detail.y - detail.ry) * scaleY),
    ),
  );

  const off = document.createElement("canvas");
  off.width = w;
  off.height = h;
  const octx = off.getContext("2d");
  if (!octx) return;

  octx.drawImage(img, srcLeft, srcTop, w, h, 0, 0, w, h);
  const srcData = octx.getImageData(0, 0, w, h);
  const input = new Uint8ClampedArray(srcData.data);
  const outImg = octx.createImageData(w, h);
  const out = outImg.data;

  // Optional polygon mask for tint
  let maskData: Uint8ClampedArray | null = null;
  const hasPolygon = detail.edit === "tint" && params.length >= 6;
  if (hasPolygon) {
    const maskCanvas = document.createElement("canvas");
    maskCanvas.width = w;
    maskCanvas.height = h;
    const mctx = maskCanvas.getContext("2d");
    if (mctx) {
      mctx.fillStyle = "#FFFFFF";
      mctx.beginPath();
      for (let n = 0; n < params.length; n += 2) {
        const px = (params[n] - detail.x + detail.rx) * scaleX;
        const py = (params[n + 1] - detail.y + detail.ry) * scaleY;
        if (n === 0) mctx.moveTo(px, py);
        else mctx.lineTo(px, py);
      }
      mctx.closePath();
      mctx.fill();
      maskData = mctx.getImageData(0, 0, w, h).data;
    }
  }

  const dye = detail.hue ? DYE_MULTIPLIERS[detail.hue] : undefined;

  for (let j = 0; j < h; j += 1) {
    for (let i = 0; i < w; i += 1) {
      const idx = (j * w + i) * 4;
      const dx = (2 * i + 1) / w - 1;
      const dy = (2 * j + 1) / h - 1;
      const radius = Math.hypot(dx, dy);
      const alpha = maskData
        ? maskData[idx + 3] / 255
        : Math.min(1, Math.max(0, 5 * (1 - radius)));

      let srcIdx = idx;
      if (detail.edit === "mirror") {
        srcIdx = (j * w + (w - 1 - i)) * 4;
      } else if (
        detail.edit === "scaleBy" &&
        params.length >= 1 &&
        params[0] !== 0
      ) {
        const factor = radius + (1 - radius) / params[0];
        const u = Math.max(
          0,
          Math.min(w - 1, Math.floor(((dx * factor + 1) * w) / 2)),
        );
        const v = Math.max(
          0,
          Math.min(h - 1, Math.floor(((dy * factor + 1) * h) / 2)),
        );
        srcIdx = (v * w + u) * 4;
      }

      const r = input[srcIdx];
      const g = input[srcIdx + 1];
      const b = input[srcIdx + 2];
      const light = 0.3 * r + 0.59 * g + 0.11 * b;
      const strength = 0.83 * Math.min(1, Math.max(0, (255 - light) / 78));

      const origIdx = idx;
      const origR = input[origIdx];
      const origG = input[origIdx + 1];
      const origB = input[origIdx + 2];

      const channels = [r, g, b];
      const origChannels = [origR, origG, origB];
      for (let c = 0; c < 3; c += 1) {
        let val = channels[c];
        if (dye && (detail.hue !== "VIOLET" || (r >= g + 45 && r >= b + 40))) {
          val += (light * dye[c] - val) * strength;
        }
        const blended =
          origChannels[c] * (1 - alpha) +
          Math.min(255, Math.max(0, val)) * alpha;
        out[idx + c] = Math.round(blended);
      }
      out[idx + 3] = 255;
    }
  }

  // Paint onto main canvas using a temporary copy of destination pixels when copyFrom is used
  if (detail.edit === "copyFrom") {
    const destOrig = ctx.getImageData(dstLeft, dstTop, w, h).data;
    for (let j = 0; j < h; j += 1) {
      for (let i = 0; i < w; i += 1) {
        const idx = (j * w + i) * 4;
        const dx = (2 * i + 1) / w - 1;
        const dy = (2 * j + 1) / h - 1;
        const alpha = Math.min(1, Math.max(0, 5 * (1 - Math.hypot(dx, dy))));
        out[idx] = Math.round(destOrig[idx] * (1 - alpha) + input[idx] * alpha);
        out[idx + 1] = Math.round(
          destOrig[idx + 1] * (1 - alpha) + input[idx + 1] * alpha,
        );
        out[idx + 2] = Math.round(
          destOrig[idx + 2] * (1 - alpha) + input[idx + 2] * alpha,
        );
        out[idx + 3] = 255;
      }
    }
  }

  octx.putImageData(outImg, 0, 0);
  ctx.drawImage(off, dstLeft, dstTop);
}

function EditedPaintingCanvas({
  scene,
  edits,
}: {
  scene: SceneData;
  edits: SceneDetail[];
}) {
  const canvasRef = useRef<HTMLCanvasElement | null>(null);

  useEffect(() => {
    let cancelled = false;
    const img = new Image();
    img.onload = () => {
      if (cancelled || !canvasRef.current) return;
      const canvas = canvasRef.current;
      canvas.width = img.naturalWidth;
      canvas.height = img.naturalHeight;
      const ctx = canvas.getContext("2d");
      if (!ctx) return;
      ctx.drawImage(img, 0, 0);
      for (const d of edits) {
        applyDetailPatchToCanvas(ctx, img, scene, d);
      }
    };
    img.src = `/generated/art/${scene.image}.webp`;
    return () => {
      cancelled = true;
    };
  }, [edits, scene]);

  return (
    <canvas
      ref={canvasRef}
      style={{
        width: "100%",
        height: "auto",
        aspectRatio: `${scene.width} / ${scene.height}`,
        display: "block",
        borderRadius: 14,
      }}
    />
  );
}

function PictureSearchBoard({
  card,
  level,
  today,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const comparing = card.id === "DIFFERENCE";
  const [rounds, setRounds] = useState<SearchRound[]>([]);
  const [found, setFound] = useState<number[]>([]);

  useEffect(() => {
    configureStage({
      total: 3,
      question: comparing ? "מצאו את ההבדלים" : "מצאו את הפרטים",
      hasHint: true,
    });
  }, [comparing, configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<FullVisualJson>("visual.json")
      .then((vis) => {
        if (!active) return;
        const dealt = DealHistory.dealFresh(
          `SEARCH:${card.id}:${level}`,
          (rs) =>
            `${rs[0]?.scene.image ?? ""}:${(rs[0]?.targets ?? [])
              .map((t) => t.name)
              .sort()
              .join(",")}`,
          () =>
            pickSeasonalScenes(vis.scenes, today).map((sc) =>
              makeSearchRound(sc, level, comparing),
            ),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, comparing, dealNonce, level, today]);

  const current = rounds[stage];

  useEffect(() => {
    setFound([]);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: comparing ? "מצאו את ההבדלים" : "מצאו את הפרטים",
      source: current.scene.story,
      hasHint: true,
    });
  }, [comparing, configureStage, current, rounds.length]);

  if (!current) return null;

  const firstUnfoundIdx = current.targets.findIndex(
    (_, idx) => !found.includes(idx),
  );

  const handlePanelClick = (e: React.MouseEvent<HTMLDivElement>) => {
    if (solved) return;
    const rect = e.currentTarget.getBoundingClientRect();
    const normX = (e.clientX - rect.left) / Math.max(1, rect.width);
    const normY = (e.clientY - rect.top) / Math.max(1, rect.height);
    const tolerance = Math.min(
      45,
      Math.max(10, (14 * current.scene.width) / Math.max(1, rect.width)),
    );

    let hitIdx: number | null = null;
    let nearest = Number.POSITIVE_INFINITY;
    current.targets.forEach((d, idx) => {
      const dx = Math.abs(normX * current.scene.width - d.x);
      const dy = Math.abs(normY * current.scene.height - d.y);
      const edge = Math.hypot(Math.max(0, dx - d.rx), Math.max(0, dy - d.ry));
      const score = edge + 0.01 * Math.hypot(dx, dy);
      if (edge <= tolerance && score < nearest) {
        hitIdx = idx;
        nearest = score;
      }
    });

    if (hitIdx === null) {
      submitAnswer(false);
      return;
    }
    if (found.includes(hitIdx)) return;
    dismissHint();
    const next = [...found, hitIdx];
    setFound(next);
    const hitName = current.targets[hitIdx].name;
    if (next.length >= current.targets.length) {
      submitAnswer(true, { completionSpeech: hitName });
    } else {
      reader.speakText(hitName);
    }
  };

  const renderPanel = (panelIdx: number) => {
    const isEdited = current.changedPanel === panelIdx;
    return (
      <div
        key={panelIdx}
        className="physical-ltr"
        onClick={handlePanelClick}
        style={{
          position: "relative",
          width: "100%",
          cursor: solved ? "default" : "crosshair",
          borderRadius: 14,
          overflow: "hidden",
          border: "2px solid var(--border-warm)",
          background: "#FFFFFF",
        }}
      >
        {isEdited ? (
          <EditedPaintingCanvas scene={current.scene} edits={current.targets} />
        ) : (
          <img
            src={`/generated/art/${current.scene.image}.webp`}
            alt={current.scene.alt}
            width={current.scene.width}
            height={current.scene.height}
            style={{ width: "100%", height: "auto", display: "block" }}
          />
        )}
        {/* Overlay markers for found & hinted details */}
        <svg
          viewBox={`0 0 ${current.scene.width} ${current.scene.height}`}
          style={{
            position: "absolute",
            inset: 0,
            width: "100%",
            height: "100%",
            pointerEvents: "none",
          }}
        >
          {current.targets.map((d, idx) => {
            const isFound = found.includes(idx) || solved;
            const isHint = hintActive && idx === firstUnfoundIdx;
            if (!isFound && !isHint) return null;
            return (
              <ellipse
                key={d.name}
                cx={d.x}
                cy={d.y}
                rx={d.rx + 8}
                ry={d.ry + 8}
                fill="none"
                stroke={isFound ? "#26A69A" : "#FFD54F"}
                strokeWidth={6}
              />
            );
          })}
        </svg>
      </div>
    );
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 10,
        width: "100%",
      }}
    >
      <div
        style={{
          display: "grid",
          gridTemplateColumns: comparing
            ? "repeat(auto-fit, minmax(min(100%, 280px), 1fr))"
            : "minmax(0, 1fr)",
          gap: 10,
          maxWidth: comparing ? "100%" : 680,
          margin: "0 auto",
          width: "100%",
        }}
      >
        {renderPanel(0)}
        {comparing && renderPanel(1)}
      </div>

      {/* HIDDEN clues strip */}
      {!comparing && (
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 8,
          }}
        >
          {current.targets.map((d, idx) => {
            const done = found.includes(idx) || solved;
            return (
              <button
                key={d.name}
                type="button"
                className="chip-btn"
                onClick={() => reader.speakText(d.name)}
                style={{
                  borderRadius: 13,
                  padding: 6,
                  minWidth: 62,
                  flexDirection: "column",
                  background: done ? "#CCF0DB" : "#FFEDC1",
                  borderColor: done ? "var(--teal)" : "#E0B86B",
                }}
              >
                <PaintingCrop
                  scene={current.scene}
                  crop={clueCrop(current.scene, d)}
                  height={50}
                />
                <span>
                  {done ? "✓ " : ""}
                  {d.name}
                </span>
              </button>
            );
          })}
        </div>
      )}

      <div
        style={{
          textAlign: "center",
          fontSize: "0.92rem",
          fontWeight: 700,
          color: "var(--teal)",
        }}
      >
        מצאתם {solved ? current.targets.length : found.length} מתוך{" "}
        {current.targets.length}
      </div>
      <PaintingCaption key={current.scene.image} scene={current.scene} />
    </div>
  );
}

/* ============================================================================
 * 3. JIGSAW (סיפורי התורה), ANIMAL_SILHOUETTES (חיות ובהמות),
 *    & ANATOMY CUTOUTS (CIRCULATION, DIGESTION, NERVES, RESPIRATION, SKELETON)
 * ========================================================================== */

function JigsawBoard({
  level,
  today,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const cols = level + 2;
  const rows = Math.max(2, cols - 1);
  const pieceCount = cols * rows;
  const [scenes, setScenes] = useState<SceneData[]>([]);
  const [tray, setTray] = useState<number[]>([]);
  const [placed, setPlaced] = useState<number[]>([]);
  const [selectedPiece, setSelectedPiece] = useState<number | null>(null);
  const [wrongSlot, setWrongSlot] = useState<number | null>(null);

  useEffect(() => {
    configureStage({
      total: 3,
      question: "הרכיבו את התמונה",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<FullVisualJson>("visual.json")
      .then((vis) => {
        if (!active) return;
        const picked = DealHistory.dealFresh(
          `JIGSAW:${level}`,
          (sc) => sc.map((s) => s.image).join(","),
          () => pickSeasonalScenes(vis.scenes, today),
        );
        setScenes(picked);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level, today]);

  const scene = scenes[stage];

  useEffect(() => {
    setPlaced([]);
    setSelectedPiece(null);
    setWrongSlot(null);
    setTray(shuffleArray(Array.from({ length: pieceCount }, (_, k) => k)));
    if (!scene) return;
    configureStage({
      total: scenes.length,
      question: "הרכיבו את התמונה",
      source: scene.story,
      hasHint: true,
    });
  }, [configureStage, pieceCount, scene, scenes.length]);

  if (!scene) return null;

  const baseOpacity = solved || hintActive ? 1 : [0.5, 0.32, 0.15, 0][level];
  const activeCandidate =
    selectedPiece ?? tray.find((id) => !placed.includes(id)) ?? null;

  const placeAt = (slotIdx: number, candidate = selectedPiece) => {
    if (solved || placed.includes(slotIdx)) return;
    if (candidate === null) return;
    dismissHint();
    if (candidate !== slotIdx) {
      setSelectedPiece(candidate);
      setWrongSlot(slotIdx);
      submitAnswer(false);
      return;
    }
    setWrongSlot(null);
    const next = [...placed, slotIdx];
    setPlaced(next);
    setSelectedPiece(null);
    if (next.length >= pieceCount) {
      submitAnswer(true);
    }
  };

  const renderPieceCrop = (id: number) => {
    const col = id % cols;
    const row = Math.floor(id / cols);
    return (
      <div
        style={{
          width: "100%",
          height: "100%",
          backgroundImage: `url(/generated/art/${scene.image}.webp)`,
          backgroundSize: `${cols * 100}% ${rows * 100}%`,
          backgroundPosition: `${cols > 1 ? (col / (cols - 1)) * 100 : 0}% ${
            rows > 1 ? (row / (rows - 1)) * 100 : 0
          }%`,
        }}
      />
    );
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
        alignItems: "center",
      }}
    >
      <div style={{ fontWeight: 700, fontSize: "0.92rem" }}>
        {placed.length} / {pieceCount} ·{" "}
        {selectedPiece === null
          ? "גררו חלק לתמונה או לחצו עליו ואז על מקומו"
          : "בחרו את המשבצת המתאימה בתמונה"}
      </div>

      {/* Puzzle Target Frame */}
      <div
        className="physical-ltr"
        style={{
          position: "relative",
          width: "100%",
          maxWidth: 520,
          aspectRatio: `${scene.width} / ${scene.height}`,
          borderRadius: 16,
          overflow: "hidden",
          border: "2px solid var(--teal)",
          background: "#EFE6D5",
        }}
      >
        <img
          src={`/generated/art/${scene.image}.webp`}
          alt={solved ? scene.alt : ""}
          style={{
            position: "absolute",
            inset: 0,
            width: "100%",
            height: "100%",
            opacity: baseOpacity,
            pointerEvents: "none",
          }}
        />
        <div
          style={{
            position: "relative",
            width: "100%",
            height: "100%",
            display: "grid",
            gridTemplateColumns: `repeat(${cols}, 1fr)`,
            gridTemplateRows: `repeat(${rows}, 1fr)`,
          }}
        >
          {Array.from({ length: pieceCount }, (_, slotIdx) => {
            const isPlaced = placed.includes(slotIdx) || solved;
            const isHint =
              hintActive && activeCandidate === slotIdx && !isPlaced;
            const isWrong = wrongSlot === slotIdx;
            return (
              <button
                key={slotIdx}
                type="button"
                data-destination={isPlaced ? undefined : slotIdx}
                aria-label={`שורה ${Math.floor(slotIdx / cols) + 1}, עמודה ${(slotIdx % cols) + 1}`}
                onClick={() => placeAt(slotIdx)}
                style={{
                  padding: 0,
                  margin: 0,
                  background: isWrong
                    ? "rgba(211,47,47,0.35)"
                    : isHint
                      ? "rgba(255,193,7,0.38)"
                      : "transparent",
                  border: solved
                    ? "none"
                    : isHint
                      ? "3px solid #FF9800"
                      : "1px dashed rgba(19,63,57,0.35)",
                  cursor: isPlaced ? "default" : "pointer",
                  overflow: "hidden",
                }}
              >
                {isPlaced && renderPieceCrop(slotIdx)}
              </button>
            );
          })}
        </div>
      </div>

      {/* Unplaced Pieces Tray */}
      {!solved && (
        <div
          className="physical-ltr"
          style={{
            display: "grid",
            gridTemplateColumns: `repeat(${Math.min(cols + 1, 5)}, minmax(0, 96px))`,
            gap: 8,
            justifyContent: "center",
            width: "100%",
          }}
        >
          <KeepPlaces>
            {tray
              .filter((id) => !placed.includes(id))
              .map((id) => (
                <button
                  key={id}
                  type="button"
                  aria-label={`חלק ${id + 1}`}
                  {...drag((slot) => placeAt(Number(slot), id), "div")}
                  onClick={() =>
                    setSelectedPiece((prev) => (prev === id ? null : id))
                  }
                  style={{
                    padding: 0,
                    aspectRatio: `${scene.width / cols} / ${scene.height / rows}`,
                    borderRadius: 10,
                    overflow: "hidden",
                    cursor: "pointer",
                    border:
                      selectedPiece === id
                        ? "3px solid #FF9800"
                        : "2px solid var(--teal)",
                    boxShadow:
                      selectedPiece === id
                        ? "0 0 0 3px rgba(255,152,0,0.28)"
                        : "none",
                  }}
                >
                  {renderPieceCrop(id)}
                </button>
              ))}
          </KeepPlaces>
        </div>
      )}
      <PaintingCaption key={scene.image} scene={scene} />
    </div>
  );
}

interface SilhouetteDealRound {
  slots: number[];
  tray: number[];
  turns: Record<number, number>;
}

function dealSilhouetteRounds(
  animals: VisualCurriculumJson["animals"],
  level: Level,
  day: HebrewDay,
): SilhouetteDealRound[] {
  const n = (level + 1) * 2;
  const allIds = animals.map((_, idx) => idx);
  const matching = shuffleArray(
    allIds.filter((i) => day.matches(animals[i].dates, animals[i].portions)),
  );
  const rest = shuffleArray(
    allIds.filter((i) => !day.matches(animals[i].dates, animals[i].portions)),
  );
  const queue = [...matching, ...rest];
  let cursor = 0;

  return Array.from({ length: 5 }, () => {
    const chosen: number[] = [];
    while (chosen.length < n) {
      const cand = queue[cursor % queue.length];
      cursor += 1;
      if (!chosen.includes(cand)) chosen.push(cand);
    }
    const slots = shuffleArray(chosen);
    let tray = shuffleArray(slots);
    if (tray.every((v, i) => v === slots[i]) && tray.length > 1) {
      tray = [...tray.slice(1), tray[0]];
    }
    const angles = [-150, -120, -60, -40, -25, 25, 40, 60, 120, 150, 180];
    const turns: Record<number, number> = {};
    for (const id of slots) {
      turns[id] =
        level === 2 ? angles[Math.floor(Math.random() * angles.length)] : 0;
    }
    return { slots, tray, turns };
  });
}

function SilhouettesBoard({
  level,
  today,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [animals, setAnimals] = useState<VisualCurriculumJson["animals"]>([]);
  const [rounds, setRounds] = useState<SilhouetteDealRound[]>([]);
  const [found, setFound] = useState<number[]>([]);
  const [selected, setSelected] = useState<number | null>(null);
  const [wrongId, setWrongId] = useState<number | null>(null);

  useEffect(() => {
    configureStage({
      total: 5,
      question: "למי שייך הצל?",
      source: "גררו כל חיה לצללית שלה או לחצו על החיה ואז על הצללית",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<FullVisualJson>("visual.json")
      .then((vis) => {
        if (!active) return;
        setAnimals(vis.animals);
        const dealt = DealHistory.dealFresh(
          `SILHOUETTE:${level}`,
          (rs) => rs[0].slots.join(","),
          () => dealSilhouetteRounds(vis.animals, level, today),
        );
        setRounds(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level, today]);

  const current = rounds[stage];

  useEffect(() => {
    setFound([]);
    setSelected(null);
    setWrongId(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: "למי שייך הצל?",
      source: "גררו כל חיה לצללית שלה או לחצו על החיה ואז על הצללית",
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  if (!current || animals.length === 0) return null;

  const placeAnimal = (targetId: number, candidate = selected) => {
    if (solved || found.includes(targetId) || candidate === null) return;
    dismissHint();
    if (candidate !== targetId) {
      setSelected(candidate);
      setWrongId(targetId);
      submitAnswer(false);
      return;
    }
    setWrongId(null);
    const next = [...found, targetId];
    setFound(next);
    setSelected(null);
    if (next.length >= current.slots.length) {
      submitAnswer(true, { completionSpeech: animals[targetId].name });
    } else {
      reader.speakText(animals[targetId].name);
    }
  };

  return (
    <div className="dual-pane-board" data-drop-board>
      {/* Silhouette Targets */}
      <div
        data-drop-tolerance={0.18}
        style={{
          display: "grid",
          gridTemplateColumns: `repeat(${current.slots.length >= 6 ? 3 : 2}, minmax(0, 1fr))`,
          gap: 10,
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 20,
          padding: 12,
        }}
      >
        {current.slots.map((id, k) => {
          const revealed = found.includes(id) || solved || hintActive;
          const isWrong = wrongId === id;
          return (
            <button
              key={id}
              type="button"
              aria-label={revealed ? animals[id].name : `צללית ${k + 1}`}
              data-destination={found.includes(id) || solved ? undefined : id}
              onClick={() => placeAnimal(id)}
              style={{
                minHeight: 105,
                borderRadius: 14,
                background: isWrong ? "#FFE1DC" : "var(--paper)",
                border: `2px solid ${
                  isWrong
                    ? "#C62828"
                    : found.includes(id)
                      ? "var(--teal)"
                      : "var(--border-warm)"
                }`,
                padding: 8,
                cursor: revealed ? "default" : "pointer",
                display: "flex",
                alignItems: "center",
                justifyContent: "center",
              }}
            >
              <ArtImage
                stem={animals[id].image}
                style={{
                  width: "100%",
                  maxHeight: 84,
                  objectFit: "contain",
                  filter: revealed ? "none" : "brightness(0)",
                  transform: `rotate(${revealed ? 0 : current.turns[id]}deg) scale(${
                    !revealed && level === 2 ? 0.76 : 1
                  })`,
                  transition: "transform 0.25s ease",
                }}
              />
            </button>
          );
        })}
      </div>

      {/* Animal Cards Tray */}
      <div
        style={{
          display: "grid",
          gridTemplateColumns: `repeat(${current.tray.length >= 6 ? 3 : 2}, minmax(0, 1fr))`,
          gap: 10,
        }}
      >
        <KeepPlaces>
          {current.tray
            .filter((id) => !found.includes(id) && !solved)
            .map((id) => (
              <button
                key={id}
                type="button"
                aria-label={animals[id].name}
                {...drag((slot) => placeAnimal(Number(slot), id), "img")}
                onClick={() => {
                  setSelected((prev) => (prev === id ? null : id));
                  reader.speakText(animals[id].name);
                }}
                style={{
                  minHeight: 105,
                  borderRadius: 14,
                  background: selected === id ? "#FFF3CD" : "#FFFFFF",
                  border: `2.5px solid ${
                    selected === id ? "#FF9800" : "var(--teal)"
                  }`,
                  padding: 8,
                  cursor: "pointer",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  justifyContent: "center",
                  gap: 4,
                }}
              >
                <ArtImage
                  stem={animals[id].image}
                  style={{ width: "100%", maxHeight: 72, objectFit: "contain" }}
                />
                <span style={{ fontWeight: 800, fontSize: "0.9rem" }}>
                  {animals[id].name}
                </span>
              </button>
            ))}
        </KeepPlaces>
      </div>
    </div>
  );
}

interface AnatomyDealPage {
  diagram: AnatomyDiagramData;
  missing: number[];
  tray: number[];
}

function AnatomyCutoutsBoard({
  card,
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [pages, setPages] = useState<AnatomyDealPage[]>([]);
  const [found, setFound] = useState<number[]>([]);
  const [selected, setSelected] = useState<number | null>(null);
  const [wrongOrgan, setWrongOrgan] = useState<number | null>(null);

  useEffect(() => {
    configureStage({
      total: 2,
      question: "איפה כל חלק באיור?",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<FullVisualJson>("visual.json")
      .then((vis) => {
        if (!active) return;
        const list = vis.anatomy?.[card.id] ?? [];
        const dealt = DealHistory.dealFresh(
          `ANATOMY:${card.id}:${level}`,
          (ps) =>
            `${ps[0]?.diagram.base ?? ""}:${(ps[0]?.missing ?? []).join(",")}`,
          () =>
            shuffleArray(list).map((diag) => {
              const cnt = Math.min(diag.organs.length, level + 1);
              const missing = shuffleArray(
                diag.organs.map((_, idx) => idx),
              ).slice(0, cnt);
              let tray = shuffleArray(missing);
              if (
                tray.length > 1 &&
                tray.every((v, idx) => v === missing[idx])
              ) {
                tray = [...tray.slice(1), tray[0]];
              }
              return { diagram: diag, missing, tray };
            }),
        );
        setPages(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level]);

  const current = pages[stage];

  useEffect(() => {
    setFound([]);
    setSelected(null);
    setWrongOrgan(null);
    if (!current) return;
    configureStage({
      total: pages.length,
      question: "איפה כל חלק באיור?",
      source: current.diagram.fact,
      hasHint: true,
    });
  }, [configureStage, current, pages.length]);

  if (!current) return null;

  const placeOrgan = (targetIdx: number, candidate = selected) => {
    if (solved || found.includes(targetIdx) || candidate === null) return;
    dismissHint();
    if (candidate !== targetIdx) {
      setSelected(candidate);
      setWrongOrgan(targetIdx);
      submitAnswer(false);
      return;
    }
    setWrongOrgan(null);
    const next = [...found, targetIdx];
    setFound(next);
    setSelected(null);
    const organName = current.diagram.organs[targetIdx].name;
    if (next.length >= current.missing.length) {
      submitAnswer(true, { completionSpeech: organName });
    } else {
      reader.speakText(organName);
    }
  };

  return (
    <div className="dual-pane-board" data-drop-board>
      {/* Unmirrored 480x620 Anatomy Body Diagram */}
      <div
        data-drop-tolerance={0.18}
        className="physical-ltr"
        style={{
          position: "relative",
          width: "100%",
          maxWidth: 320,
          margin: "0 auto",
          aspectRatio: "480 / 620",
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          overflow: "hidden",
        }}
      >
        <img
          src={`/generated/art/${current.diagram.base}.webp`}
          alt=""
          aria-hidden="true"
          style={{ width: "100%", height: "100%", display: "block" }}
        />
        {current.diagram.organs.map((org, idx) => {
          const isMissing = current.missing.includes(idx);
          const isPlaced = !isMissing || found.includes(idx) || solved;
          const isHint = hintActive && isMissing && !isPlaced;
          const isWrong = wrongOrgan === idx;

          if (!isMissing) {
            return (
              <img
                key={org.art}
                src={`/generated/art/${org.art}.webp`}
                alt=""
                aria-hidden="true"
                style={{
                  position: "absolute",
                  left: `${(org.x / 480) * 100}%`,
                  top: `${(org.y / 620) * 100}%`,
                  width: `${(org.width / 480) * 100}%`,
                  height: `${(org.height / 620) * 100}%`,
                  pointerEvents: "none",
                }}
              />
            );
          }

          return (
            <button
              key={org.art}
              type="button"
              aria-label={isPlaced ? org.name : org.position}
              data-destination={isPlaced ? undefined : idx}
              onClick={() => placeOrgan(idx)}
              style={{
                position: "absolute",
                left: `${(org.x / 480) * 100}%`,
                top: `${(org.y / 620) * 100}%`,
                width: `${(org.width / 480) * 100}%`,
                height: `${(org.height / 620) * 100}%`,
                padding: 0,
                background: "transparent",
                border: isHint
                  ? "2.5px dashed #FF9800"
                  : isWrong
                    ? "2.5px solid #C62828"
                    : "none",
                borderRadius: 8,
                cursor: isPlaced ? "default" : "pointer",
              }}
            >
              <img
                src={`/generated/art/${org.art}.webp`}
                alt=""
                style={{
                  width: "100%",
                  height: "100%",
                  display: "block",
                  filter:
                    isPlaced || isHint
                      ? "none"
                      : isWrong
                        ? "brightness(0.35) sepia(1) saturate(6) hue-rotate(-35deg)"
                        : "brightness(0) opacity(0.52)",
                }}
              />
            </button>
          );
        })}
      </div>

      {/* Organ Pieces Tray */}
      <div
        style={{
          display: "flex",
          flexDirection: "column",
          justifyContent: "center",
          gap: 10,
        }}
      >
        <div style={{ fontWeight: 700, textAlign: "center" }}>
          {selected === null
            ? "גררו איבר למקומו או לחצו על האיבר ואז על מקומו"
            : "לחצו על המקום המתאים באיור הגוף"}
        </div>
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(125px, 1fr))",
            gap: 10,
          }}
        >
          <KeepPlaces>
            {current.tray
              .filter((idx) => !found.includes(idx) && !solved)
              .map((idx) => {
                const org = current.diagram.organs[idx];
                return (
                  <button
                    key={org.art}
                    type="button"
                    {...drag((slot) => placeOrgan(Number(slot), idx), "img")}
                    onClick={() => {
                      setSelected((prev) => (prev === idx ? null : idx));
                      reader.speakText(org.name);
                    }}
                    style={{
                      minHeight: 112,
                      borderRadius: 16,
                      background: selected === idx ? "#FFE6A3" : "#FFFFFF",
                      border: `2.5px solid ${
                        selected === idx ? "var(--teal)" : "#B3CFCB"
                      }`,
                      padding: 10,
                      cursor: "pointer",
                      display: "flex",
                      flexDirection: "column",
                      alignItems: "center",
                      justifyContent: "center",
                      gap: 6,
                    }}
                  >
                    <ArtImage
                      stem={org.art}
                      style={{ width: 68, height: 68, objectFit: "contain" }}
                    />
                    <span style={{ fontWeight: 800, fontSize: "0.96rem" }}>
                      {org.name}
                    </span>
                  </button>
                );
              })}
          </KeepPlaces>
        </div>
      </div>
    </div>
  );
}

/* ============================================================================
 * DISPATCHER
 * ========================================================================== */

export default function VisualToursAnatomyPaintingsEngine(
  props: GameEngineProps,
) {
  switch (props.card.id) {
    case "TOUR":
    case "TEMPLE":
      return <GateVisitBoard {...props} />;
    case "DIFFERENCE":
    case "HIDDEN":
      return <PictureSearchBoard {...props} />;
    case "JIGSAW":
      return <JigsawBoard {...props} />;
    case "ANIMAL_SILHOUETTES":
      return <SilhouettesBoard {...props} />;
    default:
      return <AnatomyCutoutsBoard {...props} />;
  }
}
