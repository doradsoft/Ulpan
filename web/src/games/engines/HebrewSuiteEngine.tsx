"use client";

import { ArtImage } from "@/components/ArtImage";
import { KeepPlaces } from "@/components/KeepPlaces";
import { DealHistory } from "@/core/dealHistory";
import { type HebrewDay, shuffleArray } from "@/core/hebrewCalendar";
import { Reading } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type HebrewCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import { ChoiceButton } from "@/games/engines/ChoiceButton";
import type { GameEngineProps } from "@/games/types";
import type React from "react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { WordPictures } from "./WordPictures";
import { drag } from "./drag";

/* ============================================================================
 * SHARED PEN STROKE & PICTURE-WORD HELPERS
 * ========================================================================== */

interface Pt {
  x: number;
  y: number;
}
type PenStroke = Pt[];

function ptDist(a: Pt, b: Pt): number {
  return Math.hypot(a.x - b.x, a.y - b.y);
}

function strokeLen(pts: PenStroke): number {
  let sum = 0;
  for (let i = 1; i < pts.length; i += 1) sum += ptDist(pts[i - 1], pts[i]);
  return sum;
}

function resampleStroke65(pts: PenStroke): PenStroke {
  if (pts.length < 2) return pts;
  const total = strokeLen(pts);
  let next = 1;
  let start = 0;
  let seg = ptDist(pts[0], pts[1]);
  return Array.from({ length: 65 }, (_, i) => {
    const d = (total * i) / 64;
    while (start + seg < d && next + 1 < pts.length) {
      start += seg;
      next += 1;
      seg = ptDist(pts[next - 1], pts[next]);
    }
    const t = seg === 0 ? 0 : Math.min(1, Math.max(0, (d - start) / seg));
    const a = pts[next - 1];
    const b = pts[next];
    return { x: a.x + (b.x - a.x) * t, y: a.y + (b.y - a.y) * t };
  });
}

function acceptsTraceStroke(model: PenStroke, ink: PenStroke): boolean {
  if (model.length < 2 || ink.length < 2) return false;
  const mLen = strokeLen(model);
  const iLen = strokeLen(ink);
  if (iLen < mLen * 0.52 || iLen > mLen * 1.75) return false;
  if (ptDist(model[0], ink[0]) > 14) return false;
  if (ptDist(model[model.length - 1], ink[ink.length - 1]) > 14) return false;
  const ms = resampleStroke65(model);
  const is = resampleStroke65(ink);
  let errSum = 0;
  for (let i = 0; i < ms.length; i += 1) {
    const d = ptDist(ms[i], is[i]);
    if (d > 19) return false;
    errSum += d;
  }
  return errSum <= ms.length * 10;
}

interface PicWord {
  id: string;
  name: string;
  picture: string;
}

const RAW_PICTURE_WORDS: Array<[string, string, string?]> = [
  ["apple", "תפוח"],
  ["balloon", "בלון"],
  ["banana", "בננה"],
  ["beach", "חוף"],
  ["bed", "מיטה"],
  ["bee", "דבורה", "organism_bee"],
  ["bell", "פעמון"],
  ["bicycle", "אופניים"],
  ["boat", "סירה"],
  ["book", "ספר"],
  ["bouquet", "זר"],
  ["bread", "לחם"],
  ["camel", "גמל"],
  ["candle", "נר"],
  ["candy", "סוכרייה"],
  ["car", "מכונית"],
  ["carrot", "גזר"],
  ["castle", "טירה"],
  ["cat", "חתול"],
  ["chicken", "עוף"],
  ["clock", "שעון"],
  ["coat", "מעיל"],
  ["cookie", "עוגייה"],
  ["crocodile", "תנין"],
  ["crown", "כתר"],
  ["diaper", "חיתול"],
  ["dolphin", "דולפין", "organism_dolphin"],
  ["door", "דלת"],
  ["dove", "יונה", "organism_dove"],
  ["drum", "תוף"],
  ["duck", "ברווז"],
  ["egg", "ביצה"],
  ["elephant", "פיל"],
  ["eye", "עין"],
  ["fish", "דג"],
  ["flag", "דגל"],
  ["flower", "פרח"],
  ["glasses", "משקפיים"],
  ["hammer", "פטיש"],
  ["hand", "יד"],
  ["horse", "סוס", "organism_horse"],
  ["house", "בית"],
  ["ice", "קרח"],
  ["jug", "כד"],
  ["key", "מפתח"],
  ["ladder", "סולם"],
  ["leg", "רגל"],
  ["lemon", "לימון"],
  ["monkey", "קוף", "organism_monkey"],
  ["moon", "ירח"],
  ["mushroom", "פטרייה"],
  ["nest", "קן"],
  ["nose", "אף"],
  ["olive", "זית"],
  ["pants", "מכנסיים"],
  ["pencil", "עיפרון"],
  ["ring", "טבעת"],
  ["rocket", "חללית"],
  ["scissors", "מספריים"],
  ["snake", "נחש"],
  ["socks", "גרביים"],
  ["spoon", "כף"],
  ["strawberry", "תות"],
  ["sun", "שמש"],
  ["taxi", "מונית"],
  ["tiger", "נמר"],
  ["tooth", "שן"],
  ["train", "רכבת"],
  ["turtle", "צב", "organism_turtle"],
  ["umbrella", "מטרייה"],
  ["wheat", "חיטה", "organism_wheat"],
  ["window", "חלון"],
  ["wine", "יין"],
  ["wolf", "זאב"],
];

const PICTURE_WORDS: Record<string, PicWord> = Object.fromEntries(
  RAW_PICTURE_WORDS.map(([id, name, pic]) => [
    id,
    { id, name, picture: pic ?? `object_${id}` },
  ]),
);

/* ============================================================================
 * 1. TRACE (אותיות ומילים)
 * ========================================================================== */

interface TraceDealItem {
  text: string;
  source: string;
  models: PenStroke[];
  boundaries: number[];
  letterNames: string[];
}

function dealTraceItems(
  heb: HebrewCurriculumJson,
  level: Level,
  today: HebrewDay,
  lettersOnly: boolean,
): TraceDealItem[] {
  if (lettersOnly) {
    const keys = Object.keys(heb.letters).filter(
      (ch) => level > 1 || !"ךםןףץ".includes(ch),
    );
    return shuffleArray(keys)
      .slice(0, 5)
      .map((ch) => {
        const info = heb.letters[ch];
        const strokes = info.strokes.map((arr) => {
          const pts: PenStroke = [];
          for (let i = 0; i < arr.length; i += 2) {
            pts.push({ x: arr[i], y: arr[i + 1] });
          }
          return pts;
        });
        return {
          text: ch,
          source: "התחילו בנקודה הכתומה והמשיכו בכיוון החץ",
          models: strokes,
          boundaries: [0, strokes.length],
          letterNames: [info.name.replace(/\|/g, "")],
        };
      });
  }

  const topicKeys = [
    ...heb.occasions.filter((o) => today.occasions.has(o)),
    ...today.parashot,
    "FALLBACK",
  ];
  const seen = new Set<string>();
  const words: Array<{ word: string; source: string }> = [];
  for (const k of topicKeys) {
    const t = heb.topics[k];
    if (!t) continue;
    const pool = shuffleArray(
      t.words.filter((w) =>
        level <= 1 ? w.length <= 4 : level === 3 ? w.length >= 5 : true,
      ),
    );
    for (const w of pool) {
      if (
        !seen.has(w) &&
        Array.from(w).every((ch) => Boolean(heb.letters[ch]))
      ) {
        seen.add(w);
        words.push({ word: w, source: t.source });
        if (words.length >= 5) break;
      }
    }
    if (words.length >= 5) break;
  }

  return words.map(({ word, source }) => {
    const chars = Array.from(word);
    const boundaries = [0];
    const models: PenStroke[] = [];
    const letterNames: string[] = [];
    for (const ch of chars) {
      const info = heb.letters[ch];
      letterNames.push(info.name.replace(/\|/g, ""));
      for (const arr of info.strokes) {
        const pts: PenStroke = [];
        for (let i = 0; i < arr.length; i += 2) {
          pts.push({ x: arr[i], y: arr[i + 1] });
        }
        models.push(pts);
      }
      boundaries.push(models.length);
    }
    return { text: word, source, models, boundaries, letterNames };
  });
}

function TraceBoard({
  level,
  today,
  stage,
  dealNonce,
  solved,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [heb, setHeb] = useState<HebrewCurriculumJson | null>(null);
  const [lettersMode, setLettersMode] = useState(false);
  const [items, setItems] = useState<TraceDealItem[]>([]);
  const [ink, setInk] = useState<PenStroke[]>([]);
  const [live, setLive] = useState<PenStroke>([]);
  const [rejected, setRejected] = useState<PenStroke>([]);
  const [demoStroke, setDemoStroke] = useState<PenStroke>([]);
  const drawingRef = useRef(false);

  useEffect(() => {
    configureStage({
      total: 5,
      question: "כתבו את המילה",
      source: "התחילו בנקודה הכתומה והמשיכו בכיוון החץ",
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((data) => {
        if (!active) return;
        setHeb(data);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, []);

  useEffect(() => {
    if (!heb) return;
    const dealt = DealHistory.dealFreshRounds(
      `TRACE:${lettersMode ? "L" : "W"}:${level}`,
      (x) => x.text,
      () => dealTraceItems(heb, level, today, lettersMode),
    );
    setItems(dealt);
  }, [dealNonce, heb, lettersMode, level, today]);

  const current = items[stage];

  useEffect(() => {
    setInk([]);
    setLive([]);
    setRejected([]);
    setDemoStroke([]);
    if (!current) return;
    configureStage({
      total: items.length,
      question: lettersMode
        ? `כתבו את האות ${current.letterNames[0]}`
        : "כתבו את המילה",
      source: current.source,
    });
  }, [configureStage, current, items.length, lettersMode]);

  if (!current) return null;

  const chars = Array.from(current.text);
  let focusIdx = 0;
  for (let i = 0; i < current.boundaries.length - 1; i += 1) {
    if (ink.length >= current.boundaries[i]) focusIdx = i;
  }
  focusIdx = Math.min(chars.length - 1, focusIdx);
  const strokeStart = current.boundaries[focusIdx];
  const strokeEnd = current.boundaries[focusIdx + 1];
  const activeModel = current.models[ink.length];

  const getCoord = (e: React.PointerEvent<SVGSVGElement>): Pt => {
    const rect = e.currentTarget.getBoundingClientRect();
    return {
      x: ((e.clientX - rect.left) / Math.max(1, rect.width)) * 100,
      y: ((e.clientY - rect.top) / Math.max(1, rect.height)) * 100,
    };
  };

  const finishStroke = (finalStroke: PenStroke) => {
    if (solved || !activeModel || finalStroke.length < 2) {
      setLive([]);
      return;
    }
    if (acceptsTraceStroke(activeModel, finalStroke)) {
      const nextInk = [...ink, finalStroke];
      setInk(nextInk);
      setRejected([]);
      if (nextInk.length >= current.models.length) {
        submitAnswer(true, { completionSpeech: current.text });
      }
    } else {
      setRejected(finalStroke);
      submitAnswer(false);
    }
    setLive([]);
  };

  const toPoly = (pts: PenStroke) =>
    pts.map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`).join(" ");

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 10,
        width: "100%",
      }}
    >
      {/* Mode Switch + Word Strip */}
      <div
        style={{
          display: "flex",
          flexWrap: "wrap",
          gap: 8,
          alignItems: "center",
          justifyContent: "center",
        }}
      >
        <button
          type="button"
          className={`chip-btn ${!lettersMode ? "chip-btn--active" : ""}`}
          onClick={() => setLettersMode(false)}
        >
          מילים
        </button>
        <button
          type="button"
          className={`chip-btn ${lettersMode ? "chip-btn--active" : ""}`}
          onClick={() => setLettersMode(true)}
        >
          אותיות
        </button>

        {chars.length > 1 && (
          <div className="word-model trace-model">
            {!lettersMode && <WordPictures text={current.text} />}
            <div className="trace-letters">
              {chars.map((ch, idx) => (
                <button
                  key={`${ch}-${idx}`}
                  type="button"
                  onClick={() => reader.speakText(current.letterNames[idx])}
                  style={{
                    width: 40,
                    height: 44,
                    borderRadius: 10,
                    fontSize: "1.45rem",
                    fontWeight: 800,
                    background:
                      idx < focusIdx || solved ? "#D8F6EA" : "#FFFFFF",
                    border:
                      idx === focusIdx && !solved
                        ? "2.5px solid var(--teal)"
                        : "1.5px solid var(--border-warm)",
                    cursor: "pointer",
                  }}
                >
                  {ch}
                </button>
              ))}
            </div>
          </div>
        )}
      </div>

      <div style={{ fontWeight: 700, fontSize: "0.92rem" }}>
        {solved || ink.length >= current.models.length
          ? "הושלם!"
          : `אות ${current.letterNames[focusIdx]} · קו ${
              ink.length - strokeStart + 1
            } מתוך ${strokeEnd - strokeStart}`}
      </div>

      {/* Drawing Pad */}
      <div
        className="physical-ltr"
        style={{
          width: "100%",
          maxWidth: 340,
          aspectRatio: "1",
          background: "#FFFFFF",
          borderRadius: 18,
          border: "2.5px solid var(--teal)",
          touchAction: "none",
          overflow: "hidden",
        }}
      >
        <svg
          viewBox="0 0 100 100"
          style={{
            width: "100%",
            height: "100%",
            display: "block",
            touchAction: "none",
          }}
          onPointerDown={(e) => {
            if (solved || !activeModel) return;
            e.currentTarget.setPointerCapture(e.pointerId);
            drawingRef.current = true;
            setRejected([]);
            setDemoStroke([]);
            setLive([getCoord(e)]);
          }}
          onPointerMove={(e) => {
            if (!drawingRef.current || solved) return;
            const pt = getCoord(e);
            setLive((prev) => {
              if (
                prev.length === 0 ||
                ptDist(prev[prev.length - 1], pt) > 0.7
              ) {
                return [...prev, pt];
              }
              return prev;
            });
          }}
          onPointerUp={(e) => {
            if (!drawingRef.current) return;
            drawingRef.current = false;
            const pt = getCoord(e);
            const finalPts = live.length > 0 ? [...live, pt] : [pt];
            finishStroke(finalPts);
          }}
        >
          {[5, 20, 50, 80, 95].map((y) => (
            <line
              key={y}
              x1={0}
              y1={y}
              x2={100}
              y2={y}
              stroke={
                y === 20 || y === 80
                  ? "rgba(33,150,243,0.35)"
                  : "rgba(33,150,243,0.16)"
              }
              strokeWidth={y === 20 || y === 80 ? 0.8 : 0.45}
            />
          ))}

          {/* Model guides & completed strokes for current letter */}
          {Array.from({ length: strokeEnd - strokeStart }, (_, offset) => {
            const mIdx = strokeStart + offset;
            if (mIdx < ink.length) {
              return (
                <polyline
                  key={mIdx}
                  points={toPoly(ink[mIdx])}
                  fill="none"
                  stroke="#126558"
                  strokeWidth={4.5}
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              );
            }
            if (level !== 3) {
              return (
                <polyline
                  key={mIdx}
                  points={toPoly(current.models[mIdx])}
                  fill="none"
                  stroke="rgba(18,101,88,0.36)"
                  strokeWidth={2.4}
                  strokeDasharray="2.5 5"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                />
              );
            }
            return null;
          })}

          {/* Start dot & arrow for active stroke */}
          {!solved && activeModel && activeModel.length >= 2 && (
            <g>
              <circle
                cx={activeModel[0].x}
                cy={activeModel[0].y}
                r={3.6}
                fill="#FF9800"
              />
              <line
                x1={activeModel[0].x}
                y1={activeModel[0].y}
                x2={
                  activeModel[0].x +
                  Math.cos(
                    Math.atan2(
                      activeModel[1].y - activeModel[0].y,
                      activeModel[1].x - activeModel[0].x,
                    ),
                  ) *
                    11
                }
                y2={
                  activeModel[0].y +
                  Math.sin(
                    Math.atan2(
                      activeModel[1].y - activeModel[0].y,
                      activeModel[1].x - activeModel[0].x,
                    ),
                  ) *
                    11
                }
                stroke="#FF9800"
                strokeWidth={2}
                strokeLinecap="round"
              />
            </g>
          )}

          {demoStroke.length >= 2 && (
            <polyline
              points={toPoly(demoStroke)}
              fill="none"
              stroke="#FF9800"
              strokeWidth={4}
              strokeLinecap="round"
            />
          )}
          {rejected.length >= 2 && (
            <polyline
              points={toPoly(rejected)}
              fill="none"
              stroke="rgba(211,47,47,0.65)"
              strokeWidth={3.5}
              strokeLinecap="round"
            />
          )}
          {live.length >= 2 && (
            <polyline
              points={toPoly(live)}
              fill="none"
              stroke="#133F39"
              strokeWidth={4}
              strokeLinecap="round"
            />
          )}
        </svg>
      </div>

      {/* Controls */}
      {!solved && (
        <div
          style={{
            display: "flex",
            gap: 8,
            flexWrap: "wrap",
            justifyContent: "center",
          }}
        >
          <button
            type="button"
            className="chip-btn"
            onClick={() => {
              if (activeModel) {
                setDemoStroke(activeModel);
                reader.speakText(current.letterNames[focusIdx]);
              }
            }}
          >
            הדגמה
          </button>
          <button
            type="button"
            className="chip-btn"
            disabled={ink.length === 0}
            onClick={() => setInk((prev) => prev.slice(0, -1))}
          >
            ביטול קו
          </button>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 2. NIQQUD_DRAW (כותבים ניקוד) & 3. NIQQUD_WORDS (מנקדים מילים)
 * ========================================================================== */

const NIQQUD_ORDER = [
  "PATAH",
  "QAMATS",
  "HIRIQ",
  "TSERE",
  "SEGOL",
  "HOLAM",
  "SHEVA",
  "QUBUTS",
  "SHURUK",
  "HATAF_PATAH",
  "HATAF_SEGOL",
  "HATAF_QAMATS",
] as const;

type NiqqudKey = (typeof NIQQUD_ORDER)[number];

function niqqudPool(level: Level): NiqqudKey[] {
  return NIQQUD_ORDER.slice(0, (level + 1) * 3);
}

function niqqudModelStrokes(sign: NiqqudKey): PenStroke[] {
  const dot = (x: number, y: number): PenStroke => [{ x, y }];
  const bar = (l: number, r: number, y: number): PenStroke => [
    { x: l, y },
    { x: r, y },
  ];
  const stem = (x: number): PenStroke => [
    { x, y: 69 },
    { x, y: 85 },
  ];
  const pair = (x: number): PenStroke[] => [dot(x, 69), dot(x, 85)];
  const tri = (x: number): PenStroke[] => [
    dot(x - 10, 69),
    dot(x + 10, 69),
    dot(x, 85),
  ];
  switch (sign) {
    case "PATAH":
      return [bar(33, 67, 73)];
    case "QAMATS":
      return [bar(33, 67, 69), stem(50)];
    case "HIRIQ":
      return [dot(50, 73)];
    case "TSERE":
      return [dot(40, 73), dot(60, 73)];
    case "SEGOL":
      return tri(50);
    case "HOLAM":
      return [dot(32, 10)];
    case "SHEVA":
      return pair(50);
    case "QUBUTS":
      return [dot(36, 64), dot(50, 76), dot(64, 88)];
    case "SHURUK":
      return [dot(41, 38)];
    case "HATAF_PATAH":
      return [bar(22, 54, 73), ...pair(70)];
    case "HATAF_SEGOL":
      return [...tri(36), ...pair(70)];
    case "HATAF_QAMATS":
      return [bar(22, 54, 69), stem(38), ...pair(70)];
  }
}

function acceptsNiqqudInk(sign: NiqqudKey, ink: PenStroke[]): boolean {
  if (ink.length < 1 || ink.length > 5 || ink.some((s) => s.length === 0)) {
    return false;
  }
  const parts = ink
    .map((pts) => {
      const xs = pts.map((p) => p.x);
      const ys = pts.map((p) => p.y);
      const left = Math.min(...xs);
      const right = Math.max(...xs);
      const top = Math.min(...ys);
      const bottom = Math.max(...ys);
      const w = right - left;
      const h = bottom - top;
      const len = strokeLen(pts);
      return {
        pts,
        left,
        right,
        top,
        bottom,
        w,
        h,
        len,
        x: (left + right) / 2,
        y: (top + bottom) / 2,
        dot: w <= 11 && h <= 11 && len <= 36,
        bar: w >= 14 && w <= 62 && h <= 10 && len <= w * 1.65,
      };
    })
    .sort((a, b) => a.x - b.x);

  const vert = (a: (typeof parts)[0], b: (typeof parts)[0]) =>
    a.dot &&
    b.dot &&
    Math.abs(a.y - b.y) >= 8 &&
    Math.abs(a.x - b.x) <= Math.min(10, Math.abs(a.y - b.y) * 0.6);
  const horiz = (a: (typeof parts)[0], b: (typeof parts)[0]) =>
    a.dot &&
    b.dot &&
    Math.abs(a.x - b.x) >= 9 &&
    Math.abs(a.y - b.y) <= Math.min(10, Math.abs(a.x - b.x) * 0.6);
  const isSegol = (ps: typeof parts) =>
    ps.length === 3 &&
    ps.every((p) => p.dot) &&
    horiz(ps[0], ps[2]) &&
    ps[1].y >= Math.max(ps[0].y, ps[2].y) + 6;
  const isQamats = (ps: typeof parts) => {
    if (ps.length === 2) {
      const line = ps.find((p) => p.bar);
      const foot = ps.find((p) => !p.bar);
      if (!line || !foot) return false;
      return (
        Math.abs(foot.x - line.x) <= line.w * 0.35 &&
        foot.w <= 12 &&
        foot.bottom - line.y >= 8
      );
    }
    return ps.length === 1 && ps[0].w >= 14 && ps[0].h >= 10 && ps[0].h <= 34;
  };

  const a = parts[0];
  if (sign === "HOLAM") {
    return parts.length === 1 && a.dot && a.x >= 10 && a.x <= 52 && a.y <= 24;
  }
  if (sign === "SHURUK") {
    return (
      parts.length === 1 &&
      a.dot &&
      a.x >= 22 &&
      a.x <= 56 &&
      a.y >= 20 &&
      a.y <= 56
    );
  }
  if (
    !parts.every(
      (p) => p.top >= 50 && p.bottom <= 100 && p.left >= 4 && p.right <= 96,
    )
  ) {
    return false;
  }
  switch (sign) {
    case "PATAH":
      return parts.length === 1 && a.bar;
    case "QAMATS":
      return isQamats(parts);
    case "HIRIQ":
      return parts.length === 1 && a.dot;
    case "TSERE":
      return parts.length === 2 && horiz(a, parts[1]);
    case "SEGOL":
      return isSegol(parts);
    case "SHEVA":
      return parts.length === 2 && vert(a, parts[1]);
    case "QUBUTS":
      return (
        parts.length === 3 &&
        parts.every((p) => p.dot) &&
        parts[1].x > parts[0].x + 4 &&
        parts[1].y > parts[0].y + 4 &&
        parts[2].x > parts[1].x + 4 &&
        parts[2].y > parts[1].y + 4
      );
    case "HATAF_PATAH":
    case "HATAF_SEGOL":
    case "HATAF_QAMATS": {
      if (
        parts.length < 3 ||
        !vert(parts[parts.length - 2], parts[parts.length - 1])
      ) {
        return false;
      }
      const vowel = parts.slice(0, -2);
      if (sign === "HATAF_PATAH") return vowel.length === 1 && vowel[0].bar;
      return sign === "HATAF_SEGOL" ? isSegol(vowel) : isQamats(vowel);
    }
  }
}

function NiqqudSignSvg({
  sign,
  mode,
  userStrokes = [],
  wrong = false,
}: {
  sign: NiqqudKey;
  mode: "card" | "trace" | "faint" | "blank" | "hint";
  userStrokes?: PenStroke[];
  wrong?: boolean;
}) {
  const model = niqqudModelStrokes(sign);
  return (
    <svg
      viewBox="0 0 100 100"
      style={{ width: "100%", height: "100%", display: "block" }}
    >
      {sign === "SHURUK" ? (
        <polyline
          points="51,24 60,24 60,53"
          fill="none"
          stroke="#7A9BA3"
          strokeWidth={7}
          strokeLinecap="round"
          strokeLinejoin="round"
        />
      ) : (
        <rect
          x={32}
          y={21}
          width={36}
          height={34}
          rx={7}
          fill="rgba(122,155,163,0.14)"
          stroke="#7A9BA3"
          strokeWidth={mode === "card" ? 2 : 1.3}
          strokeDasharray={mode === "card" ? "5 4" : undefined}
        />
      )}

      {mode !== "blank" &&
        model.map((line, idx) => {
          const strokeColor =
            mode === "hint"
              ? "#FFCA65"
              : mode === "card"
                ? "#133F39"
                : mode === "trace"
                  ? "rgba(18,101,88,0.68)"
                  : "rgba(18,101,88,0.38)";
          if (line.length === 1) {
            return (
              <circle
                key={idx}
                cx={line[0].x}
                cy={line[0].y}
                r={mode === "card" || mode === "hint" ? 4.5 : 3.4}
                fill={mode === "card" || mode === "hint" ? strokeColor : "none"}
                stroke={strokeColor}
                strokeWidth={1.8}
              />
            );
          }
          return (
            <polyline
              key={idx}
              points={line.map((p) => `${p.x},${p.y}`).join(" ")}
              fill="none"
              stroke={strokeColor}
              strokeWidth={mode === "card" || mode === "hint" ? 7.5 : 2.5}
              strokeDasharray={
                mode === "trace" || mode === "faint" ? "3 4.5" : undefined
              }
              strokeLinecap="round"
            />
          );
        })}

      {userStrokes.map((st, idx) => {
        if (st.length === 0) return null;
        const col = wrong ? "#D32F2F" : "#126558";
        if (st.length === 1 || strokeLen(st) < 2.2) {
          return (
            <circle
              key={`u-${idx}`}
              cx={st[0].x}
              cy={st[0].y}
              r={3.6}
              fill={col}
            />
          );
        }
        return (
          <polyline
            key={`u-${idx}`}
            points={st
              .map((p) => `${p.x.toFixed(1)},${p.y.toFixed(1)}`)
              .join(" ")}
            fill="none"
            stroke={col}
            strokeWidth={5.2}
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        );
      })}
    </svg>
  );
}

function NiqqudDrawBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [heb, setHeb] = useState<HebrewCurriculumJson | null>(null);
  const [signs, setSigns] = useState<NiqqudKey[]>(() =>
    DealHistory.dealFresh(
      `NIQQUD_DRAW:${level}`,
      (xs) => xs[0],
      () => shuffleArray(niqqudPool(level)).slice(0, 5),
    ),
  );
  const [ink, setInk] = useState<PenStroke[]>([]);
  const [live, setLive] = useState<PenStroke>([]);
  const [wrong, setWrong] = useState(false);
  const drawingRef = useRef(false);

  useEffect(() => {
    configureStage({
      total: 5,
      question: "ציירו את סימן הניקוד",
      source: "געו פעם אחת לנקודה, והחליקו כדי לצייר קו",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then(setHeb)
      .catch(() => {});
  }, []);

  useEffect(() => {
    setSigns(
      DealHistory.dealFresh(
        `NIQQUD_DRAW:${level}`,
        (xs) => xs[0],
        () => shuffleArray(niqqudPool(level)).slice(0, 5),
      ),
    );
  }, [dealNonce, level]);

  const currentSign = signs[stage];

  useEffect(() => {
    setInk([]);
    setLive([]);
    setWrong(false);
    if (!currentSign || !heb) return;
    const row = heb.signs[currentSign];
    const reading = row ? new Reading(row[1], row[2]) : null;
    configureStage({
      total: signs.length,
      question: "ציירו את סימן הניקוד",
      source: "געו פעם אחת לנקודה, והחליקו כדי לצייר קו",
      hasHint: true,
      narration: reading ? [reading] : undefined,
    });
  }, [configureStage, currentSign, heb, signs.length]);

  if (!currentSign || !heb) return null;
  const row = heb.signs[currentSign];
  const labelReading = new Reading(row[1], row[2]);
  const displayMode = solved
    ? "card"
    : hintActive
      ? "hint"
      : level <= 1
        ? "trace"
        : level === 2
          ? "faint"
          : "blank";

  const getCoord = (e: React.PointerEvent<HTMLDivElement>): Pt => {
    const rect = e.currentTarget.getBoundingClientRect();
    return {
      x: ((e.clientX - rect.left) / Math.max(1, rect.width)) * 100,
      y: ((e.clientY - rect.top) / Math.max(1, rect.height)) * 100,
    };
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 10,
        width: "100%",
      }}
    >
      <button
        type="button"
        className="chip-btn"
        style={{ fontSize: "1.3rem", fontWeight: 900, background: "#FFF3E0" }}
        onClick={() => reader.speakReading(labelReading)}
      >
        🔊 {labelReading.text}
      </button>

      <div
        className="physical-ltr"
        style={{
          width: "100%",
          maxWidth: 300,
          aspectRatio: "1",
          background: "#FFFFFF",
          borderRadius: 20,
          border: `2.5px solid ${wrong ? "#D32F2F" : "var(--teal)"}`,
          touchAction: "none",
          cursor: solved ? "default" : "crosshair",
        }}
        onPointerDown={(e) => {
          if (solved || ink.length >= 6) return;
          e.currentTarget.setPointerCapture(e.pointerId);
          drawingRef.current = true;
          setWrong(false);
          setLive([getCoord(e)]);
        }}
        onPointerMove={(e) => {
          if (!drawingRef.current || solved) return;
          const pt = getCoord(e);
          setLive((prev) =>
            prev.length === 0 || ptDist(prev[prev.length - 1], pt) > 0.7
              ? [...prev, pt]
              : prev,
          );
        }}
        onPointerUp={(e) => {
          if (!drawingRef.current) return;
          drawingRef.current = false;
          const pt = getCoord(e);
          const stroke = live.length > 0 ? [...live, pt] : [pt];
          const nextInk = [...ink, stroke];
          setInk(nextInk);
          setLive([]);
          if (acceptsNiqqudInk(currentSign, nextInk)) {
            submitAnswer(true, { completionSpeech: labelReading });
          }
        }}
      >
        <NiqqudSignSvg
          sign={currentSign}
          mode={displayMode}
          userStrokes={live.length > 0 ? [...ink, live] : ink}
          wrong={wrong}
        />
      </div>

      {!solved && (
        <div
          style={{
            display: "flex",
            gap: 8,
            flexWrap: "wrap",
            justifyContent: "center",
          }}
        >
          <button
            type="button"
            className="chip-btn"
            disabled={ink.length === 0}
            onClick={() => {
              setInk((prev) => prev.slice(0, -1));
              setWrong(false);
            }}
          >
            ביטול קו
          </button>
          <button
            type="button"
            className="chip-btn"
            disabled={ink.length === 0}
            onClick={() => {
              setInk([]);
              setWrong(false);
            }}
          >
            ניקוי
          </button>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            disabled={ink.length === 0}
            onClick={() => {
              const ok = acceptsNiqqudInk(currentSign, ink);
              setWrong(!ok);
              submitAnswer(
                ok,
                ok ? { completionSpeech: labelReading } : undefined,
              );
            }}
          >
            בדיקה
          </button>
        </div>
      )}
    </div>
  );
}

interface PointedWordDeal {
  verse: string;
  reading: Reading;
  clusters: string[];
  holes: Record<number, NiqqudKey>;
  cards: NiqqudKey[];
}

const CONFUSABLE_NIQQUD: Record<NiqqudKey, NiqqudKey[]> = {
  PATAH: ["QAMATS", "HATAF_PATAH"],
  QAMATS: ["PATAH", "HATAF_QAMATS"],
  HIRIQ: ["TSERE", "SEGOL", "SHEVA"],
  TSERE: ["SEGOL", "HIRIQ", "SHEVA"],
  SEGOL: ["TSERE", "HATAF_SEGOL", "QUBUTS"],
  HOLAM: ["SHURUK", "HIRIQ"],
  SHEVA: ["TSERE", "HATAF_PATAH", "HATAF_SEGOL", "HATAF_QAMATS"],
  QUBUTS: ["SEGOL", "SHURUK"],
  SHURUK: ["HOLAM", "QUBUTS"],
  HATAF_PATAH: ["PATAH", "HATAF_QAMATS", "SHEVA"],
  HATAF_SEGOL: ["SEGOL", "HATAF_PATAH", "SHEVA"],
  HATAF_QAMATS: ["QAMATS", "HATAF_PATAH", "SHEVA"],
};

function splitHebrewGraphemes(text: string): string[] {
  const clusters: string[] = [];
  for (const ch of Array.from(text)) {
    const code = ch.codePointAt(0) ?? 0;
    const isCombining = code >= 0x0591 && code <= 0x05c7;
    if (isCombining && clusters.length > 0) {
      clusters[clusters.length - 1] += ch;
    } else {
      clusters.push(ch);
    }
  }
  return clusters;
}

function dealPointedWords(
  heb: HebrewCurriculumJson,
  level: Level,
): PointedWordDeal[] {
  const pool = niqqudPool(level);
  const holeCount = Math.max(1, level);
  const boards: PointedWordDeal[] = [];

  for (const row of shuffleArray(heb.examples)) {
    const cleanText = row[1].replace(/\|/g, "");
    if (cleanText.includes(" ") !== (level === 3)) continue;
    const reading = new Reading(row[1], row[2]);
    const clusters = splitHebrewGraphemes(reading.text);
    const holes: Record<number, NiqqudKey> = {};

    for (const idx of shuffleArray(clusters.map((_, i) => i))) {
      const cl = clusters[idx];
      const found = NIQQUD_ORDER.find((key) => {
        const markChar = heb.signs[key]?.[0];
        if (!markChar) return false;
        return (
          cl.includes(markChar) && (key !== "SHURUK" || cl.startsWith("ו"))
        );
      });
      if (found && pool.includes(found)) {
        holes[idx] = found;
        if (Object.keys(holes).length === holeCount) break;
      }
    }
    if (Object.keys(holes).length !== holeCount) continue;

    const cards = Array.from(new Set(Object.values(holes)));
    const near = shuffleArray(
      Object.values(holes)
        .flatMap((h) => CONFUSABLE_NIQQUD[h] ?? [])
        .filter((s) => pool.includes(s)),
    );
    for (const s of [...near, ...shuffleArray(pool)]) {
      if (!cards.includes(s)) cards.push(s);
      if (cards.length >= holeCount + 1) break;
    }
    boards.push({
      verse: row[0],
      reading,
      clusters,
      holes,
      cards: shuffleArray(cards),
    });
    if (boards.length >= 5) break;
  }
  return boards;
}

function NiqqudWordsBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
}: GameEngineProps) {
  const [heb, setHeb] = useState<HebrewCurriculumJson | null>(null);
  const [boards, setBoards] = useState<PointedWordDeal[]>([]);
  const [chosen, setChosen] = useState<NiqqudKey | null>(null);
  const [filled, setFilled] = useState<number[]>([]);
  const [wrongIdx, setWrongIdx] = useState<number | null>(null);

  useEffect(() => {
    configureStage({
      total: 5,
      question: "השלימו את סימני הניקוד",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((data) => {
        if (!active) return;
        setHeb(data);
        setBoards(
          DealHistory.dealFreshRounds(
            `NIQQUD_WORDS:${level}`,
            (b) => b.reading.text,
            () => dealPointedWords(data, level),
          ),
        );
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level]);

  const current = boards[stage];

  useEffect(() => {
    setChosen(null);
    setFilled([]);
    setWrongIdx(null);
    if (!current) return;
    configureStage({
      total: boards.length,
      question: "השלימו את סימני הניקוד",
      source: `בראשית א׳, ${current.verse} · בחרו סימן ניקוד ואז גע באות`,
      hasHint: true,
      narration: [current.reading],
    });
  }, [boards.length, configureStage, current]);

  if (!current || !heb) return null;

  const totalHoles = Object.keys(current.holes).length;
  const placeSign = (sign: NiqqudKey, idx: number) => {
    const expected = current.holes[idx];
    if (solved || !expected || filled.includes(idx)) return;
    if (sign !== expected) {
      setWrongIdx(idx);
      submitAnswer(false);
      return;
    }
    setWrongIdx(null);
    const next = [...filled, idx];
    setFilled(next);
    setChosen(null);
    if (next.length >= totalHoles) {
      submitAnswer(true, { completionSpeech: current.reading });
    }
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 14,
        width: "100%",
      }}
    >
      <button
        type="button"
        className="chip-btn"
        onClick={() => reader.speakReading(current.reading)}
      >
        🔊 האזנה למילה · {filled.length} מתוך {totalHoles}
      </button>

      {/* Word Letters */}
      <div className="word-model niqqud-model">
        <WordPictures text={current.clusters.join("")} />
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 6,
          }}
        >
          {current.clusters.map((cl, idx) => {
            if (cl === " ") {
              return <span key={`sp-${idx}`} style={{ width: 16 }} />;
            }
            const expected = current.holes[idx];
            const isOpen =
              Boolean(expected) && !filled.includes(idx) && !solved;
            const markChar = expected ? heb.signs[expected]?.[0] : null;
            const shownText =
              isOpen && !hintActive && markChar ? cl.replace(markChar, "") : cl;
            return (
              <button
                key={`cl-${idx}`}
                type="button"
                data-destination={isOpen ? String(idx) : undefined}
                onClick={() => {
                  if (isOpen && chosen) placeSign(chosen, idx);
                  else reader.speakReading(current.reading);
                }}
                style={{
                  minWidth: "clamp(36px, 14cqi, 56px)",
                  paddingInline: 3,
                  height: "clamp(62px, 22cqi, 76px)",
                  borderRadius: 14,
                  fontSize: "2.25rem",
                  fontWeight: 800,
                  background:
                    wrongIdx === idx
                      ? "#FFE1DC"
                      : filled.includes(idx)
                        ? "#D8F6EA"
                        : isOpen
                          ? "#FFF8E1"
                          : "#FFFFFF",
                  border: `2.5px solid ${
                    wrongIdx === idx
                      ? "#D32F2F"
                      : isOpen
                        ? "#FF9800"
                        : "rgba(18,101,88,0.35)"
                  }`,
                  cursor: isOpen ? "pointer" : "default",
                }}
              >
                {shownText}
              </button>
            );
          })}
        </div>
      </div>

      {/* Sign Cards */}
      {!solved && (
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 10,
          }}
        >
          {current.cards.map((sign) => {
            const row = heb.signs[sign];
            const signReading = new Reading(row[1], row[2]);
            return (
              <button
                key={sign}
                type="button"
                {...drag((idx) => placeSign(sign, Number(idx)), "svg")}
                onClick={() => {
                  setChosen(sign);
                  setWrongIdx(null);
                  reader.speakReading(signReading);
                }}
                style={{
                  width: 98,
                  padding: 8,
                  borderRadius: 16,
                  background: chosen === sign ? "#FFE0B2" : "#FFFFFF",
                  border: `2.5px solid ${
                    chosen === sign ? "#FF9800" : "var(--teal)"
                  }`,
                  cursor: "pointer",
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 4,
                }}
              >
                <div style={{ width: 64, height: 64 }}>
                  <NiqqudSignSvg sign={sign} mode="card" />
                </div>
                <span style={{ fontWeight: 800, fontSize: "0.9rem" }}>
                  {signReading.text}
                </span>
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 4. CURSIVE_MATCH (דפוס וכתב יד — Using bundled GveretLevin font)
 * ========================================================================== */

const CURSIVE_POOL = Array.from("אבגדהזחטכלמנסעפצקרשת");

function CursiveMatchBoard({
  stage,
  dealNonce,
  solved,
  hintActive,
  reader,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [heb, setHeb] = useState<HebrewCurriculumJson | null>(null);
  const [pages, setPages] = useState<
    Array<{ letters: string[]; rightOrder: string[] }>
  >(() =>
    DealHistory.dealFresh(
      "CURSIVE_MATCH",
      (ps) => ps[0].letters.join(","),
      () => {
        const picked = shuffleArray(CURSIVE_POOL).slice(0, 12);
        return [0, 3, 6, 9].map((start) => {
          const slice = picked.slice(start, start + 3);
          let rightOrder = shuffleArray(slice);
          if (rightOrder.every((c, i) => c === slice[i])) {
            rightOrder = [slice[1], slice[2], slice[0]];
          }
          return { letters: slice, rightOrder };
        });
      },
    ),
  );
  const [matched, setMatched] = useState<string[]>([]);
  const [selectedPrint, setSelectedPrint] = useState<string | null>(null);
  const [wrongCursive, setWrongCursive] = useState<string | null>(null);

  useEffect(() => {
    configureStage({
      total: 4,
      question: "חברו כל אות בדפוס לכתב יד",
      source: "לכל אות בדפוס יש בת זוג בכתב יד",
      hasHint: true,
    });
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then(setHeb)
      .catch(() => {});
  }, [configureStage]);

  useEffect(() => {
    setPages(
      DealHistory.dealFresh(
        "CURSIVE_MATCH",
        (ps) => ps[0].letters.join(","),
        () => {
          const picked = shuffleArray(CURSIVE_POOL).slice(0, 12);
          return [0, 3, 6, 9].map((start) => {
            const slice = picked.slice(start, start + 3);
            let rightOrder = shuffleArray(slice);
            if (rightOrder.every((c, i) => c === slice[i])) {
              rightOrder = [slice[1], slice[2], slice[0]];
            }
            return { letters: slice, rightOrder };
          });
        },
      ),
    );
  }, [dealNonce]);

  const current = pages[stage];

  useEffect(() => {
    setMatched([]);
    setSelectedPrint(null);
    setWrongCursive(null);
    if (!current) return;
    configureStage({
      total: pages.length,
      question: "חברו כל אות בדפוס לכתב יד",
      source: "לכל אות בדפוס יש בת זוג בכתב יד",
      hasHint: true,
    });
  }, [configureStage, current, pages.length]);

  if (!current) return null;

  const speakLetter = (ch: string) => {
    const info = heb?.letters[ch];
    if (info) reader.speakReading(new Reading(info.name, info.ipa));
  };

  const matchLetter = (print: string, ch: string) => {
    if (solved || matched.includes(print) || matched.includes(ch)) return;
    dismissHint();
    if (print !== ch) {
      setWrongCursive(ch);
      submitAnswer(false);
      return;
    }
    setWrongCursive(null);
    const next = [...matched, ch];
    setMatched(next);
    setSelectedPrint(null);
    if (next.length >= current.letters.length) {
      const info = heb?.letters[ch];
      submitAnswer(true, {
        completionSpeech: info ? new Reading(info.name, info.ipa) : ch,
      });
    } else {
      speakLetter(ch);
    }
  };

  return (
    <div
      data-drop-board
      style={{
        display: "grid",
        gridTemplateColumns: "repeat(2, minmax(0, 1fr))",
        gap: 16,
        maxWidth: 540,
        margin: "0 auto",
        width: "100%",
      }}
    >
      {/* Block Print Column */}
      <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
        <div
          style={{ textAlign: "center", fontWeight: 800, color: "var(--teal)" }}
        >
          דפוס
        </div>
        {current.letters.map((ch) => {
          const done = matched.includes(ch) || solved;
          return (
            <button
              key={`p-${ch}`}
              type="button"
              disabled={done}
              {...(done ? {} : drag((target) => matchLetter(ch, target)))}
              onClick={() => {
                setSelectedPrint((prev) => (prev === ch ? null : ch));
                setWrongCursive(null);
                speakLetter(ch);
              }}
              style={{
                height: 88,
                borderRadius: 18,
                fontFamily: "var(--font-hebrew)",
                fontSize: "2.8rem",
                fontWeight: 700,
                background: done
                  ? "#D8F6EA"
                  : selectedPrint === ch
                    ? "#FFF3CD"
                    : "#FFFFFF",
                border: `2.5px solid ${
                  done
                    ? "var(--teal)"
                    : selectedPrint === ch
                      ? "#FF9800"
                      : "var(--border-warm)"
                }`,
                cursor: done ? "default" : "pointer",
              }}
            >
              {ch}
            </button>
          );
        })}
      </div>

      {/* Cursive Column */}
      <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
        <div
          style={{ textAlign: "center", fontWeight: 800, color: "var(--teal)" }}
        >
          כתב יד
        </div>
        {current.rightOrder.map((ch) => {
          const done = matched.includes(ch) || solved;
          const isHint = hintActive && selectedPrint === ch && !done;
          return (
            <button
              key={`c-${ch}`}
              type="button"
              disabled={done}
              data-destination={done ? undefined : ch}
              onClick={() => {
                if (selectedPrint) matchLetter(selectedPrint, ch);
                else speakLetter(ch);
              }}
              style={{
                height: 88,
                borderRadius: 18,
                fontFamily: '"GveretLevin", cursive',
                fontSize: "3rem",
                color: "var(--teal)",
                background: done
                  ? "#D8F6EA"
                  : wrongCursive === ch
                    ? "#FFE1DC"
                    : isHint
                      ? "#FFF3CD"
                      : "#FFFFFF",
                border: `2.5px solid ${
                  wrongCursive === ch
                    ? "#D32F2F"
                    : done
                      ? "var(--teal)"
                      : isHint
                        ? "#FF9800"
                        : "var(--border-warm)"
                }`,
                cursor: done ? "default" : "pointer",
              }}
            >
              {ch}
            </button>
          );
        })}
      </div>
    </div>
  );
}

/* ============================================================================
 * 5. PHONEMES (צליל פותח וסוגר — SoundTrainGame)
 * ========================================================================== */

type TrainRule =
  | "sameStart"
  | "sameEnd"
  | "firstLetter"
  | "lastLetter"
  | "syllable"
  | "chain";

const SYLLABLE_SIGNS: Record<string, string> = {
  balloon: "בַּ",
  egg: "בֵּ",
  fish: "דָּ",
  door: "דֶּ",
  dolphin: "דוֹ",
  elephant: "פִּי",
  flower: "פֶּ",
  hammer: "פַּ",
  cat: "חָ",
  wheat: "חִ",
  beach: "חוֹ",
  horse: "סוּ",
  book: "סֵ",
  boat: "סִי",
  drum: "תּוֹ",
  strawberry: "תּוּ",
  apple: "תַּ",
  jug: "כַּ",
  crown: "כֶּ",
  snake: "נָ",
  candle: "נֵ",
  camel: "גָּ",
  carrot: "גֶּ",
  key: "מַ",
  bed: "מִ",
  bouquet: "זֵ",
  olive: "זַ",
};

interface TrainRound {
  rule: TrainRule;
  question: string;
  source: string;
  engine: PicWord | null;
  order: PicWord[];
  tray: PicWord[];
  signs: string[];
}

function getWordSounds(
  w: PicWord,
  heb: HebrewCurriculumJson,
): { opening: string; closing: string | null; vowels: number } {
  const pair = heb.readings[w.name] ?? heb.answers[w.name];
  const raw = (pair?.[1] ?? "").replace(/[ˈ|]/g, "");
  const vowels = Array.from(raw).filter((c) => "aeiou".includes(c)).length;
  const opening = raw.startsWith("ts") ? "ts" : raw.slice(0, 1);
  const last = raw.slice(-1);
  const closing =
    !last || "aeiou".includes(last) ? null : raw.endsWith("ts") ? "ts" : last;
  return { opening, closing, vowels };
}

function dealSoundTrains(
  heb: HebrewCurriculumJson,
  level: Level,
): TrainRound[] {
  const all = Object.values(PICTURE_WORDS);
  const short = all.filter((w) => {
    const s = getWordSounds(w, heb);
    return s.vowels > 0 && s.vowels <= 2;
  });
  const byStart = new Map<string, PicWord[]>();
  const byEnd = new Map<string, PicWord[]>();
  for (const w of short) {
    const s = getWordSounds(w, heb);
    if (s.opening && s.opening !== "ʔ") {
      byStart.set(s.opening, [...(byStart.get(s.opening) ?? []), w]);
    }
    if (s.closing) {
      byEnd.set(s.closing, [...(byEnd.get(s.closing) ?? []), w]);
    }
  }

  if (level === 0) {
    const startKeys = shuffleArray(
      Array.from(byStart.entries())
        .filter(([, arr]) => arr.length >= 3)
        .map(([k]) => k),
    ).slice(0, 3);
    const endKeys = shuffleArray(
      Array.from(byEnd.entries())
        .filter(([, arr]) => arr.length >= 3)
        .map(([k]) => k),
    );
    const buildSampled = (
      rule: "sameStart" | "sameEnd",
      sound: string,
    ): TrainRound => {
      const grp = shuffleArray(
        (rule === "sameStart" ? byStart : byEnd).get(sound) ?? [],
      ).slice(0, 3);
      const others = shuffleArray(
        short.filter((w) => {
          const s = getWordSounds(w, heb);
          const v = rule === "sameStart" ? s.opening : s.closing;
          return v && v !== sound;
        }),
      ).slice(0, 2);
      const order = grp.slice(1);
      return {
        rule,
        question:
          rule === "sameStart"
            ? "העלו לרכבת תמונות שמתחילות באותו צליל"
            : "העלו לרכבת תמונות שנגמרות באותו צליל",
        source:
          rule === "sameStart" ? "הקשיבו לתחילת המילה" : "הקשיבו לסוף המילה",
        engine: grp[0],
        order,
        tray: shuffleArray([...order, ...others]),
        signs: ["", ""],
      };
    };
    return [
      ...startKeys.map((k) => buildSampled("sameStart", k)),
      buildSampled("sameEnd", endKeys[0]),
    ];
  }

  if (level === 1) {
    const makeLettered = (
      rule: "firstLetter" | "lastLetter",
      map: Map<string, PicWord[]>,
    ): TrainRound[] => {
      const deck = shuffleArray(Array.from(map.values()))
        .slice(0, 8)
        .map((arr) => arr[Math.floor(Math.random() * arr.length)]);
      return [deck.slice(0, 4), deck.slice(4, 8)].map((order) => ({
        rule,
        question:
          rule === "firstLetter"
            ? "העלו כל תמונה לקרון של הצליל הראשון"
            : "העלו כל תמונה לקרון של הצליל האחרון",
        source:
          rule === "firstLetter"
            ? "באיזה צליל המילה מתחילה?"
            : "באיזה צליל המילה נגמרת?",
        engine: null,
        order,
        tray: shuffleArray(order),
        signs: order.map((w) =>
          rule === "firstLetter"
            ? Array.from(w.name)[0]
            : Array.from(w.name).slice(-1)[0],
        ),
      }));
    };
    return [
      ...makeLettered("firstLetter", byStart),
      ...makeLettered("lastLetter", byEnd),
    ];
  }

  // BIG / TEEN: 2 syllable trains + 2 sound-chain trains
  const byFirstChar = new Map<string, string[]>();
  for (const id of Object.keys(SYLLABLE_SIGNS)) {
    const ch = Array.from(PICTURE_WORDS[id].name)[0];
    byFirstChar.set(ch, [...(byFirstChar.get(ch) ?? []), id]);
  }
  const pairs = shuffleArray(
    Array.from(byFirstChar.values())
      .filter((xs) => xs.length >= 2)
      .map((xs) => shuffleArray(xs).slice(0, 2)),
  );
  const vowelTrains: TrainRound[] = [
    [...pairs[0], ...pairs[1]],
    [...pairs[2], ...pairs[3]],
  ].map((ids) => {
    const order = shuffleArray(ids).map((id) => PICTURE_WORDS[id]);
    return {
      rule: "syllable",
      question: "העלו כל תמונה לקרון של הצליל הראשון",
      source: "שימו לב לאות וגם לניקוד",
      engine: null,
      order,
      tray: shuffleArray(order),
      signs: order.map((w) => SYLLABLE_SIGNS[w.id]),
    };
  });

  const makeChain = (): TrainRound => {
    for (let tries = 0; tries < 200; tries += 1) {
      const starters = all.filter(
        (w) => getWordSounds(w, heb).closing !== null,
      );
      const line = [starters[Math.floor(Math.random() * starters.length)]];
      while (line.length < 5) {
        const prevClose = getWordSounds(line[line.length - 1], heb).closing;
        const isLast = line.length === 4;
        const cands = shuffleArray(
          all.filter((w) => {
            const s = getWordSounds(w, heb);
            return (
              s.opening === prevClose &&
              !line.some((x) => x.id === w.id) &&
              (s.closing !== null || isLast)
            );
          }),
        );
        if (cands.length === 0) break;
        line.push(cands[0]);
      }
      const needs = line.slice(0, -1).map((w) => getWordSounds(w, heb).closing);
      if (line.length === 5 && new Set(needs).size === needs.length) {
        const order = line.slice(1);
        const extras = shuffleArray(
          all.filter(
            (w) =>
              !needs.includes(getWordSounds(w, heb).opening) &&
              !line.some((x) => x.id === w.id),
          ),
        );
        return {
          rule: "chain",
          question: "כל מילה מתחילה בצליל שסיים את הקודמת",
          source: "חברו את הקרונות לפי הסדר",
          engine: line[0],
          order,
          tray: shuffleArray([...order, ...(extras[0] ? [extras[0]] : [])]),
          signs: ["", "", "", ""],
        };
      }
    }
    return vowelTrains[0];
  };

  return [...vowelTrains, makeChain(), makeChain()];
}

function PhonemesTrainBoard({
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
  const [heb, setHeb] = useState<HebrewCurriculumJson | null>(null);
  const [rounds, setRounds] = useState<TrainRound[]>([]);
  const [loaded, setLoaded] = useState<Record<number, PicWord>>({});
  const [picked, setPicked] = useState<PicWord | null>(null);
  const [wrongId, setWrongId] = useState<string | null>(null);

  useEffect(() => {
    configureStage({
      total: 4,
      question: "העלו כל תמונה לקרון המתאים",
      hasHint: true,
    });
  }, [configureStage]);

  useEffect(() => {
    let active = true;
    loadGeneratedJson<HebrewCurriculumJson>("hebrew.json")
      .then((data) => {
        if (!active) return;
        setHeb(data);
        setRounds(
          DealHistory.dealFresh(
            `PHONEMES:${level}`,
            (rs) => rs[0].tray.map((w) => w.id).join(","),
            () => dealSoundTrains(data, level),
          ),
        );
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setLoaded({});
    setPicked(null);
    setWrongId(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question: current.question,
      source: current.source,
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  if (!current || !heb) return null;

  const inOrder =
    current.rule === "sameStart" ||
    current.rule === "sameEnd" ||
    current.rule === "chain";

  const fitsWagon = (word: PicWord, wagonIdx: number): boolean => {
    const ws = getWordSounds(word, heb);
    switch (current.rule) {
      case "sameStart":
        return (
          Boolean(current.engine) &&
          ws.opening === getWordSounds(current.engine!, heb).opening
        );
      case "sameEnd":
        return (
          Boolean(current.engine) &&
          ws.closing === getWordSounds(current.engine!, heb).closing
        );
      case "firstLetter":
        return (
          ws.opening === getWordSounds(current.order[wagonIdx], heb).opening
        );
      case "lastLetter":
        return (
          ws.closing === getWordSounds(current.order[wagonIdx], heb).closing
        );
      case "syllable":
        return SYLLABLE_SIGNS[word.id] === current.signs[wagonIdx];
      case "chain": {
        const prev = wagonIdx === 0 ? current.engine : loaded[wagonIdx - 1];
        return (
          Boolean(prev) && ws.opening === getWordSounds(prev!, heb).closing
        );
      }
    }
  };

  const nextEmptyWagon = current.order.findIndex((_, i) => !loaded[i]);

  const tryLoad = (word: PicWord, wagonIdx: number) => {
    if (solved) return;
    const targetWagon = inOrder ? nextEmptyWagon : wagonIdx;
    if (targetWagon < 0 || loaded[targetWagon]) return;
    dismissHint();
    setPicked(null);
    if (!fitsWagon(word, targetWagon)) {
      setWrongId(word.id);
      submitAnswer(false);
      return;
    }
    setWrongId(null);
    const next = { ...loaded, [targetWagon]: word };
    setLoaded(next);
    if (Object.keys(next).length >= current.order.length) {
      submitAnswer(true, { completionSpeech: word.name });
    } else {
      reader.speakText(word.name);
    }
  };

  const loadedIds = new Set(Object.values(loaded).map((w) => w.id));

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
      }}
    >
      {/* Train Track (RTL: Engine at right, wagons extending left) */}
      <div
        style={{
          background:
            "linear-gradient(180deg, #BFE6F7 0%, #E7F5DC 75%, #7DB968 75%)",
          borderRadius: 22,
          padding: "16px 12px",
          border: "2px solid var(--border-warm)",
          display: "flex",
          flexWrap: "wrap",
          alignItems: "flex-end",
          justifyContent: "center",
          gap: 8,
        }}
      >
        {/* Locomotive Engine */}
        {current.engine && (
          <button
            type="button"
            onClick={() => reader.speakText(current.engine!.name)}
            style={{
              width: 102,
              minHeight: 112,
              borderRadius: 16,
              background: "#D8452F",
              color: "#FFFFFF",
              border: "3px solid #274E63",
              padding: 8,
              cursor: "pointer",
              display: "flex",
              flexDirection: "column",
              alignItems: "center",
              justifyContent: "space-between",
            }}
          >
            <span style={{ fontSize: "0.75rem", fontWeight: 800 }}>קטר</span>
            <ArtImage
              stem={current.engine.picture}
              style={{
                width: 58,
                height: 58,
                objectFit: "contain",
                background: "#FFF7E2",
                borderRadius: 10,
                padding: 3,
              }}
            />
            <span style={{ fontSize: "0.85rem", fontWeight: 800 }}>
              {current.engine.name}
            </span>
          </button>
        )}

        {/* Wagons */}
        {current.order.map((expectedWord, idx) => {
          const item = solved ? expectedWord : loaded[idx];
          const sign = current.signs[idx];
          const isNextTarget =
            !solved &&
            !item &&
            ((inOrder && idx === nextEmptyWagon) ||
              (!inOrder && picked !== null));
          const isHintWagon =
            hintActive && !item && picked !== null && fitsWagon(picked, idx);

          return (
            <button
              key={`w-${idx}`}
              type="button"
              data-testid={`wagon-${idx}`}
              data-destination={
                !item && (!inOrder || idx === nextEmptyWagon)
                  ? String(idx)
                  : undefined
              }
              onClick={() => {
                if (item) {
                  reader.speakText(item.name);
                } else if (picked && !inOrder) {
                  tryLoad(picked, idx);
                }
              }}
              style={{
                width: 102,
                minHeight: 124,
                borderRadius: 16,
                background: item ? "#FFFFFF" : "#F9F4E8",
                border: `3px solid ${
                  isHintWagon || isNextTarget ? "#FF9800" : "var(--teal)"
                }`,
                padding: 8,
                cursor: item || inOrder ? "pointer" : "pointer",
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                justifyContent: "space-between",
              }}
            >
              <span
                style={{
                  fontSize: sign ? "1.2rem" : "0.78rem",
                  fontWeight: 900,
                  color: "var(--teal)",
                }}
              >
                {sign || `קרון ${idx + 1}`}
              </span>
              {item ? (
                <>
                  <ArtImage
                    stem={item.picture}
                    style={{ width: 56, height: 56, objectFit: "contain" }}
                  />
                  <span style={{ fontSize: "0.85rem", fontWeight: 800 }}>
                    {item.name}
                  </span>
                </>
              ) : (
                <span style={{ fontSize: "1.5rem", opacity: 0.35 }}>?</span>
              )}
            </button>
          );
        })}
      </div>

      {/* Station Platform Tray */}
      {!solved && (
        <div
          style={{
            background: "#E8D8BC",
            border: "2px solid #C9AE80",
            borderRadius: 20,
            padding: 12,
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 10,
          }}
        >
          <KeepPlaces>
            {current.tray
              .filter((w) => !loadedIds.has(w.id))
              .map((w) => {
                const isPicked = picked?.id === w.id;
                const isHintWord =
                  hintActive &&
                  (inOrder
                    ? nextEmptyWagon >= 0 && fitsWagon(w, nextEmptyWagon)
                    : current.order.some(
                        (_, wi) => !loaded[wi] && fitsWagon(w, wi),
                      ));
                return (
                  <button
                    key={w.id}
                    type="button"
                    aria-label={w.name}
                    {...drag((idx) => tryLoad(w, Number(idx)), "img")}
                    onClick={() => {
                      if (inOrder) {
                        tryLoad(w, nextEmptyWagon);
                      } else {
                        setPicked((prev) => (prev?.id === w.id ? null : w));
                        reader.speakText(w.name);
                      }
                    }}
                    style={{
                      width: 96,
                      padding: 8,
                      borderRadius: 16,
                      background:
                        wrongId === w.id
                          ? "#FFE1DC"
                          : isPicked || isHintWord
                            ? "#FFF3CD"
                            : "#FFFFFF",
                      border: `2.5px solid ${
                        wrongId === w.id
                          ? "#D32F2F"
                          : isPicked || isHintWord
                            ? "#FF9800"
                            : "#DFD5BF"
                      }`,
                      cursor: "pointer",
                      display: "flex",
                      flexDirection: "column",
                      alignItems: "center",
                      gap: 4,
                    }}
                  >
                    <ArtImage
                      stem={w.picture}
                      style={{ width: 60, height: 60, objectFit: "contain" }}
                    />
                    <span style={{ fontWeight: 800, fontSize: "0.86rem" }}>
                      {w.name}
                    </span>
                  </button>
                );
              })}
          </KeepPlaces>
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * 6. RHYMES (חרוזים — RhymeGame)
 * ========================================================================== */

interface RhymeGroup {
  ending: string;
  words: PicWord[];
}

function makeRhymeGroup(ending: string, ...ids: string[]): RhymeGroup {
  return { ending, words: ids.map((id) => PICTURE_WORDS[id]) };
}

const RHYME_SHORT_PAIRS: RhymeGroup[] = [
  makeRhymeGroup("ר", "candle", "bouquet"),
  makeRhymeGroup("וף", "monkey", "drum"),
  makeRhymeGroup("ד", "hand", "jug"),
  makeRhymeGroup("ף", "nose", "spoon"),
  makeRhymeGroup("ן", "tooth", "nest"),
];
const RHYME_LONG_PAIRS: RhymeGroup[] = [
  makeRhymeGroup("תול", "cat", "diaper"),
  makeRhymeGroup("לון", "balloon", "window"),
  makeRhymeGroup("גל", "leg", "flag"),
  makeRhymeGroup("רח", "flower", "ice"),
  makeRhymeGroup("יטה", "bed", "wheat"),
  makeRhymeGroup("ין", "eye", "wine"),
  makeRhymeGroup("יל", "elephant", "coat"),
];
const RHYME_THREES: RhymeGroup[] = [
  makeRhymeGroup("ייה", "umbrella", "mushroom", "cookie", "candy"),
  makeRhymeGroup("יים", "glasses", "bicycle", "pants", "socks", "scissors"),
  makeRhymeGroup("ון", "balloon", "window", "lemon", "bell", "clock", "pencil"),
  makeRhymeGroup("ית", "car", "taxi", "rocket"),
  makeRhymeGroup("וף", "monkey", "drum", "beach", "chicken"),
];

interface RhymeRoundDeal {
  families: RhymeGroup[];
  beads: PicWord[];
  groupLen: number;
}

function dealRhymeRounds(level: Level): RhymeRoundDeal[] {
  if (level >= 2) {
    const fams = shuffleArray(RHYME_THREES);
    return [0, 1, 2, 3].map((r) => {
      const roundFams = [0, 1, 2].map((k) => {
        const f = fams[(k + r) % fams.length];
        return { ending: f.ending, words: shuffleArray(f.words).slice(0, 3) };
      });
      return {
        families: roundFams,
        beads: shuffleArray(roundFams.flatMap((f) => f.words)),
        groupLen: 3,
      };
    });
  }

  const allPairs = shuffleArray(
    level === 0
      ? [
          ...RHYME_SHORT_PAIRS,
          makeRhymeGroup("ית", "house", "olive"),
          makeRhymeGroup("תול", "cat", "diaper"),
          makeRhymeGroup("ירה", "boat", "castle"),
        ]
      : [...RHYME_LONG_PAIRS, ...RHYME_SHORT_PAIRS],
  );
  const size = level === 0 ? 2 : 4;
  const count = level === 0 ? 4 : 3;
  return Array.from({ length: count }, (_, r) => {
    const slice = allPairs.slice(r * size, (r + 1) * size);
    return {
      families: slice,
      beads: shuffleArray(slice.flatMap((f) => f.words)),
      groupLen: 2,
    };
  });
}

function RhymesBoard({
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
  const [rounds, setRounds] = useState<RhymeRoundDeal[]>(() =>
    DealHistory.dealFresh(
      `RHYMES:${level}`,
      (rs) => rs[0].beads.map((b) => b.id).join(","),
      () => dealRhymeRounds(level),
    ),
  );
  const [foundFamilies, setFoundFamilies] = useState<number[]>([]);
  const [strung, setStrung] = useState<number[]>([]);
  const [wrongBead, setWrongBead] = useState<number | null>(null);

  useEffect(() => {
    setRounds(
      DealHistory.dealFresh(
        `RHYMES:${level}`,
        (rs) => rs[0].beads.map((b) => b.id).join(","),
        () => dealRhymeRounds(level),
      ),
    );
  }, [dealNonce, level]);

  const current = rounds[stage];

  useEffect(() => {
    setFoundFamilies([]);
    setStrung([]);
    setWrongBead(null);
    if (!current) return;
    configureStage({
      total: rounds.length,
      question:
        current.groupLen === 2
          ? "מתחו חוט בין שתי מילים שמתחרזות"
          : "השחילו יחד שלוש מילים שמתחרזות",
      source: "הקשיבו לסוף המילה",
      hasHint: true,
    });
  }, [configureStage, current, rounds.length]);

  if (!current) return null;

  const familyOf = (beadIdx: number) =>
    current.families.findIndex((f) =>
      f.words.some((w) => w.id === current.beads[beadIdx].id),
    );

  const hintFamily = hintActive
    ? strung.length > 0
      ? familyOf(strung[0])
      : current.families.findIndex((_, fi) => !foundFamilies.includes(fi))
    : -1;

  const threadBead = (idx: number, from?: number) => {
    const word = current.beads[idx];
    const fam = familyOf(idx);
    if (solved || foundFamilies.includes(fam)) {
      reader.speakText(word.name);
      return;
    }
    if (from === idx) return;
    if (from === undefined && strung.includes(idx)) {
      reader.speakText(word.name);
      setStrung((prev) => prev.filter((x) => x !== idx));
      return;
    }
    dismissHint();
    // A drag joins its two endpoints. Either end of a partial thread
    // can be used to add the third bead.
    const next =
      from === undefined
        ? [...strung, idx]
        : strung.includes(from) || strung.includes(idx)
          ? [...new Set([...strung, from, idx])]
          : [from, idx];
    if (next.some((bead) => familyOf(bead) !== fam)) {
      setStrung([]);
      setWrongBead(idx);
      submitAnswer(false, { retryWord: word.name });
      return;
    }
    setWrongBead(null);
    if (next.length < current.groupLen) {
      setStrung(next);
      reader.speakText(word.name);
      return;
    }
    setStrung([]);
    const nextFound = [...foundFamilies, fam];
    setFoundFamilies(nextFound);
    if (nextFound.length >= current.families.length) {
      submitAnswer(true, { completionSpeech: word.name });
    } else {
      reader.speakText(word.name);
    }
  };

  return (
    <div
      data-drop-board
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 12,
        width: "100%",
      }}
    >
      <div
        style={{
          background: "linear-gradient(180deg, #E3F1EC 0%, #CFE6DE 100%)",
          border: "2px solid #9CC7B8",
          borderRadius: 24,
          padding: 14,
          display: "grid",
          gridTemplateColumns:
            "repeat(auto-fit, minmax(min(100%, 118px), 1fr))",
          gap: 10,
        }}
      >
        {current.beads.map((w, idx) => {
          const fam = familyOf(idx);
          const isDone = foundFamilies.includes(fam) || solved;
          const isSelected = strung.includes(idx);
          const isHint = hintFamily === fam && !isDone;
          return (
            <ChoiceButton
              key={w.id}
              label={w.name}
              testId={`rhyme-${w.id}`}
              selected={isSelected || isHint}
              correct={isDone}
              wrong={!isDone && wrongBead === idx}
              destination={isDone ? undefined : String(idx)}
              dragPiece={
                isDone
                  ? undefined
                  : drag((target) => threadBead(Number(target), idx), "img")
              }
              onSelect={() => threadBead(idx)}
              onPreview={() => reader.speakText(w.name)}
            >
              <span style={{ display: "grid", justifyItems: "center", gap: 6 }}>
                <ArtImage
                  stem={w.picture}
                  style={{ width: 62, height: 62, objectFit: "contain" }}
                />
                <span style={{ fontWeight: 800, fontSize: "0.95rem" }}>
                  {w.name}
                </span>
              </span>
            </ChoiceButton>
          );
        })}
      </div>
    </div>
  );
}

/* ============================================================================
 * 7. CIPHER (כתב סתרים — Pirkei Avot Animal Cipher Wheel & Deduction Code)
 * ========================================================================== */

const CIPHER_ALPHABET = Array.from("אבגדהוזחטיכלמנסעפצקרשת");
const CIPHER_MEDIAL = Array.from("כמנפצ");
const CIPHER_FINAL = Array.from("ךםןףץ");
const CIPHER_ANIMALS: Array<[string, string]> = [
  ["lion", "אריה"],
  ["duck", "ברווז"],
  ["bee", "דבורה"],
  ["snail", "חילזון"],
  ["whale", "לוויתן"],
  ["ant", "נמלה"],
  ["horse", "סוס"],
  ["spider", "עכביש"],
  ["butterfly", "פרפר"],
  ["turtle", "צב"],
  ["monkey", "קוף"],
  ["octopus", "תמנון"],
  ["dove", "יונה"],
  ["shark", "כריש"],
  ["crab", "סרטן"],
  ["owl", "ינשוף"],
  ["frog", "צפרדע"],
  ["rooster", "תרנגול"],
  ["penguin", "פינגווין"],
  ["parrot", "תוכי"],
  ["scorpion", "עקרב"],
  ["bat", "עטלף"],
];

const CIPHER_WHEEL_SAYINGS: Array<[string, string]> = [
  ["עשה לך רב וקנה לך חבר", "אבות א׳, ו׳"],
  ["אם אין אני לי מי לי", "אבות א׳, י״ד"],
  ["איזהו עשיר השמח בחלקו", "אבות ד׳, א׳"],
  ["אמור מעט ועשה הרבה", "אבות א׳, ט״ו"],
  ["עשה תורתך קבע", "אבות א׳, ט״ו"],
  ["יהי ביתך פתוח לרווחה", "אבות א׳, ה׳"],
  ["מרבה תורה מרבה חיים", "אבות ב׳, ז׳"],
  ["הרחק משכן רע", "אבות א׳, ז׳"],
  ["היום קצר והמלאכה מרובה", "אבות ב׳, ט״ו"],
  ["מצוה גוררת מצוה", "אבות ד׳, ב׳"],
  ["אל תסתכל בקנקן", "אבות ד׳, כ׳"],
  ["לא עליך המלאכה לגמור", "אבות ב׳, ט״ז"],
];

const CIPHER_CODE_SAYINGS: Array<[string, string]> = [
  ["איזהו חכם הלומד מכל אדם", "אבות ד׳, א׳"],
  ["איזהו גבור הכובש את יצרו", "אבות ד׳, א׳"],
  ["איזהו מכובד המכבד את הבריות", "אבות ד׳, א׳"],
  ["על שלשה דברים העולם עומד", "אבות א׳, ב׳"],
  ["ולא המדרש הוא העיקר אלא המעשה", "אבות א׳, י״ז"],
  ["והוי מקבל את כל האדם בסבר פנים יפות", "אבות א׳, ט״ו"],
  ["והוי דן את כל האדם לכף זכות", "אבות א׳, ו׳"],
  ["ובמקום שאין אנשים השתדל להיות איש", "אבות ב׳, ה׳"],
  ["אם אין תורה אין דרך ארץ", "אבות ג׳, י״ז"],
  ["יהי כבוד חברך חביב עליך כשלך", "אבות ב׳, י׳"],
  ["אל תהי בז לכל אדם", "אבות ד׳, ג׳"],
];

function cipherIndex(ch: string): number {
  const fin = CIPHER_FINAL.indexOf(ch);
  const base = fin >= 0 ? CIPHER_MEDIAL[fin] : ch;
  return CIPHER_ALPHABET.indexOf(base);
}

function cipherMod(n: number): number {
  return ((n % 22) + 22) % 22;
}

function cipherShownChar(letterIdx: number, isWordEnd: boolean): string {
  const ch = CIPHER_ALPHABET[letterIdx];
  if (!isWordEnd) return ch;
  const med = CIPHER_MEDIAL.indexOf(ch);
  return med >= 0 ? CIPHER_FINAL[med] : ch;
}

interface ParsedSaying {
  text: string;
  source: string;
  words: string[];
  letters: number[];
  wordRanges: Array<[number, number]>;
}

function parseSaying(text: string, source: string): ParsedSaying {
  const words = text.split(" ");
  const letters = Array.from(words.join("")).map(cipherIndex);
  let cursor = 0;
  const wordRanges: Array<[number, number]> = words.map((w) => {
    const start = cursor;
    cursor += Array.from(w).length;
    return [start, cursor];
  });
  return { text, source, words, letters, wordRanges };
}

interface CipherDealRound {
  mode: "wheel" | "code";
  saying: ParsedSaying;
  shiftKey: number;
  animalMap: number[];
  givenSet: number[];
}

function dealCipherRounds(level: Level): CipherDealRound[] {
  if (level === 3) {
    const givenCounts = [4, 3, 3, 2];
    return shuffleArray(CIPHER_CODE_SAYINGS)
      .slice(0, 4)
      .map(([txt, src], idx) => {
        const saying = parseSaying(txt, src);
        const distinct = Array.from(new Set(saying.letters));
        const givenSet = shuffleArray(distinct).slice(0, givenCounts[idx]);
        return {
          mode: "code",
          saying,
          shiftKey: 0,
          animalMap: shuffleArray(Array.from({ length: 22 }, (_, i) => i)),
          givenSet,
        };
      });
  }
  return shuffleArray(CIPHER_WHEEL_SAYINGS)
    .slice(0, 4)
    .map(([txt, src]) => ({
      mode: "wheel",
      saying: parseSaying(txt, src),
      shiftKey: 1 + Math.floor(Math.random() * 21),
      animalMap: Array.from({ length: 22 }, (_, i) => i),
      givenSet: [],
    }));
}

function CipherBoard({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [rounds, setRounds] = useState<CipherDealRound[]>(() =>
    DealHistory.dealFresh(
      `CIPHER:${level}`,
      (rs) => rs[0].saying.text,
      () => dealCipherRounds(level),
    ),
  );
  const [turn, setTurn] = useState(0);
  const [guesses, setGuesses] = useState<Record<number, number>>({});
  const [selectedLetter, setSelectedLetter] = useState<number>(0);

  useEffect(() => {
    setRounds(
      DealHistory.dealFresh(
        `CIPHER:${level}`,
        (rs) => rs[0].saying.text,
        () => dealCipherRounds(level),
      ),
    );
  }, [dealNonce, level]);

  const current = rounds[stage];

  const distinctOrder = useMemo(() => {
    if (!current) return [];
    const ord: number[] = [];
    for (const l of current.saying.letters) {
      if (!ord.includes(l)) ord.push(l);
    }
    return ord;
  }, [current]);

  useEffect(() => {
    setTurn(0);
    if (!current) return;
    const initGuesses: Record<number, number> = {};
    for (const g of current.givenSet) initGuesses[g] = g;
    setGuesses(initGuesses);
    const firstUnknown =
      distinctOrder.find((l) => !current.givenSet.includes(l)) ?? 0;
    setSelectedLetter(firstUnknown);
    configureStage({
      total: rounds.length,
      question: "מה כתוב במכתב הסודי?",
      source:
        current.mode === "wheel"
          ? "סובבו את הגלגל עד שהחיות מדברות עברית, ואז לחצו על פתחו את החותם"
          : "כל חיה היא אות אחת. בחרו חיה ונחשו את האות המתאימה",
      hasHint: true,
    });
  }, [configureStage, current, distinctOrder, rounds.length]);

  if (!current) return null;

  const renderSlot = (slotIdx: number, wordEnd: number) => {
    const trueLetter = current.saying.letters[slotIdx];
    const isEnd = slotIdx + 1 === wordEnd;
    const animalIdx =
      current.mode === "wheel"
        ? cipherMod(trueLetter + current.shiftKey)
        : current.animalMap[trueLetter];
    const decodedIdx = solved
      ? trueLetter
      : current.mode === "wheel"
        ? cipherMod(animalIdx - turn)
        : guesses[trueLetter];
    const displayChar =
      decodedIdx !== undefined ? cipherShownChar(decodedIdx, isEnd) : "";
    const isGiven = current.givenSet.includes(trueLetter);
    const isMarked =
      !solved &&
      ((current.mode === "code" && trueLetter === selectedLetter) ||
        (current.mode === "wheel" && hintActive && slotIdx === 0));

    return (
      <button
        key={slotIdx}
        type="button"
        data-testid={`cipher-slot-${slotIdx}`}
        disabled={solved || current.mode === "wheel" || isGiven}
        onClick={() => {
          if (current.mode === "code" && !isGiven) {
            setSelectedLetter(trueLetter);
          }
        }}
        style={{
          padding: 4,
          borderRadius: 10,
          background:
            solved || isGiven ? "#CCF1DF" : isMarked ? "#FFE08A" : "#FFFFFF",
          border: `2px solid ${isMarked ? "#D8943A" : "#D9B777"}`,
          cursor:
            current.mode === "code" && !isGiven && !solved
              ? "pointer"
              : "default",
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          minWidth: 42,
        }}
      >
        <ArtImage
          stem={`organism_${CIPHER_ANIMALS[animalIdx][0]}`}
          style={{ width: 32, height: 32, objectFit: "contain" }}
        />
        <span
          className="font-heading"
          style={{ fontSize: "1.2rem", fontWeight: 700, minHeight: 24 }}
        >
          {displayChar}
        </span>
      </button>
    );
  };

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        gap: 14,
        width: "100%",
        alignItems: "center",
      }}
    >
      {/* Parchment Message */}
      <div
        style={{
          background: "linear-gradient(180deg, #FBEFD0 0%, #F5E0B0 100%)",
          border: "2px solid #D9B777",
          borderRadius: 20,
          padding: 14,
          width: "100%",
          display: "flex",
          flexDirection: "column",
          alignItems: "center",
          gap: 10,
        }}
      >
        <div
          style={{
            display: "flex",
            flexWrap: "wrap",
            justifyContent: "center",
            gap: 12,
          }}
        >
          {current.saying.wordRanges.map(([start, end]) => (
            <div key={start} style={{ display: "flex", gap: 4 }}>
              {Array.from({ length: end - start }, (_, k) =>
                renderSlot(start + k, end),
              )}
            </div>
          ))}
        </div>
        {solved && (
          <div
            data-testid="cipher-source"
            className="font-heading"
            style={{ fontWeight: 700, color: "#795124" }}
          >
            {current.saying.source}
          </div>
        )}
      </div>

      {/* Wheel Controls OR Alphabet Deduction Keyboard */}
      {!solved && current.mode === "wheel" && (
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 10,
            background: "#FFFFFF",
            border: "2px solid var(--border-warm)",
            borderRadius: 20,
            padding: 14,
          }}
        >
          {hintActive && (
            <div
              style={{ fontWeight: 700, color: "#B26A00", fontSize: "0.92rem" }}
            >
              רמז: סובבו ל־היסט {current.shiftKey} (האות הראשונה היא ״
              {CIPHER_ALPHABET[current.saying.letters[0]]}״)
            </div>
          )}
          <div
            style={{
              display: "flex",
              alignItems: "center",
              gap: 12,
              flexWrap: "wrap",
              justifyContent: "center",
            }}
          >
            <button
              type="button"
              data-testid="cipher-turn-right"
              className="chip-btn"
              onClick={() => setTurn((t) => cipherMod(t + 1))}
            >
              ↻ סובבו ימינה
            </button>
            <span
              style={{ fontWeight: 800, minWidth: 86, textAlign: "center" }}
            >
              היסט: {turn} / 22
            </span>
            <button
              type="button"
              data-testid="cipher-turn-left"
              className="chip-btn"
              onClick={() => setTurn((t) => cipherMod(t - 1))}
            >
              ↺ סובבו שמאלה
            </button>
          </div>

          <button
            type="button"
            data-testid="cipher-seal"
            className="chip-btn chip-btn--active"
            style={{
              background: "#B8342B",
              borderColor: "#8E231D",
              padding: "10px 24px",
            }}
            onClick={() => {
              dismissHint();
              if (turn === current.shiftKey) {
                submitAnswer(true, { completionSpeech: current.saying.text });
              } else {
                submitAnswer(false);
              }
            }}
          >
            פתחו את החותם
          </button>
        </div>
      )}

      {!solved && current.mode === "code" && (
        <div
          style={{
            display: "grid",
            gridTemplateColumns: "repeat(auto-fit, minmax(42px, 1fr))",
            gap: 6,
            width: "100%",
            maxWidth: 560,
          }}
        >
          {CIPHER_ALPHABET.map((ch, lIdx) => {
            const locked = current.givenSet.includes(lIdx);
            const used = Object.values(guesses).includes(lIdx);
            const isHintKey = hintActive && lIdx === selectedLetter;
            return (
              <button
                key={ch}
                type="button"
                disabled={locked}
                onClick={() => {
                  dismissHint();
                  const next = { ...guesses };
                  if (next[selectedLetter] === lIdx) {
                    delete next[selectedLetter];
                    setGuesses(next);
                    return;
                  }
                  for (const k of Object.keys(next)) {
                    if (next[Number(k)] === lIdx) delete next[Number(k)];
                  }
                  next[selectedLetter] = lIdx;
                  setGuesses(next);

                  if (Object.keys(next).length === distinctOrder.length) {
                    const allRight = distinctOrder.every((d) => next[d] === d);
                    submitAnswer(
                      allRight,
                      allRight
                        ? { completionSpeech: current.saying.text }
                        : undefined,
                    );
                  } else {
                    const curPos = distinctOrder.indexOf(selectedLetter);
                    const rotated = [
                      ...distinctOrder.slice(curPos + 1),
                      ...distinctOrder.slice(0, curPos + 1),
                    ];
                    const nextUnknown = rotated.find(
                      (d) => next[d] === undefined,
                    );
                    if (nextUnknown !== undefined)
                      setSelectedLetter(nextUnknown);
                  }
                }}
                style={{
                  height: 44,
                  borderRadius: 12,
                  fontFamily: "var(--font-hebrew)",
                  fontSize: "1.25rem",
                  fontWeight: 700,
                  opacity: locked ? 0.35 : 1,
                  background: isHintKey
                    ? "#FFC94A"
                    : used
                      ? "#E3EFEA"
                      : "#FFFFFF",
                  border: "1.5px solid var(--teal)",
                  cursor: locked ? "default" : "pointer",
                }}
              >
                {ch}
              </button>
            );
          })}
        </div>
      )}
    </div>
  );
}

/* ============================================================================
 * DISPATCHER
 * ========================================================================== */

export default function HebrewSuiteEngine(props: GameEngineProps) {
  switch (props.card.id) {
    case "TRACE":
      return <TraceBoard {...props} />;
    case "NIQQUD_DRAW":
      return <NiqqudDrawBoard {...props} />;
    case "NIQQUD_WORDS":
      return <NiqqudWordsBoard {...props} />;
    case "CURSIVE_MATCH":
      return <CursiveMatchBoard {...props} />;
    case "PHONEMES":
      return <PhonemesTrainBoard {...props} />;
    case "RHYMES":
      return <RhymesBoard {...props} />;
    default:
      return <CipherBoard {...props} />;
  }
}
