"use client";

import { ArtImage } from "@/components/ArtImage";
import { SpokenText } from "@/components/SpokenText";
import { DealHistory } from "@/core/dealHistory";
import {
  type HebrewDay,
  preferMatching,
  shuffleArray,
} from "@/core/hebrewCalendar";
import type { CharRange } from "@/core/reading";
import type { Level } from "@/core/types";
import {
  type HebrewCurriculumJson,
  type MathCurriculumJson,
  type VisualCurriculumJson,
  loadGeneratedJson,
} from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useSpokenControl } from "@/speech/useSpokenControl";
import type React from "react";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { CountableNumberView } from "./ChoiceButton";
import { CountPictureSvg } from "./CountPictureSvg";
import { fragranceBoards, fragrancePrompts } from "./fragrance";
import { type Endpoint, useLineDrag } from "./useLineDrag";
import "./fragrance.css";

interface LineFaceSpec {
  speechText: string;
  canPreview: boolean;
  render: (highlight: CharRange | null) => React.ReactNode;
}

interface LinePairSpec {
  id: string;
  right: LineFaceSpec;
  left: LineFaceSpec;
}

interface LineBoardSpec {
  pairs: LinePairSpec[];
  order: number[]; // leftSlot -> pairIndex
  instruction: string;
  source: string;
}

const LINE_COLORS = [
  "#126558",
  "#D88924",
  "#3B6FB6",
  "#8E44AD",
  "#2E7D32",
  "#C0392B",
];
const HEB_LETTERS = ["א", "ב", "ג", "ד", "ה", "ו"];

function makePermutation(size: number, previous: number[]): number[] {
  const slots = Array.from({ length: size }, (_, i) => i);
  let order = shuffleArray(slots);
  let guard = 0;
  while (
    size > 2 &&
    guard < 30 &&
    (order.every((v, idx) => v === idx) ||
      (previous.length === size &&
        order.every((v, idx) => v === previous[idx])))
  ) {
    order = shuffleArray(slots);
    guard += 1;
  }
  return order;
}

function CakeFractionSvg({ n, d, hue }: { n: number; d: number; hue: string }) {
  const cx = 44;
  const cy = 44;
  const r = 36;
  const slices = Array.from({ length: d }, (_, idx) => {
    const a0 = (idx / d) * Math.PI * 2 - Math.PI / 2;
    const a1 = ((idx + 1) / d) * Math.PI * 2 - Math.PI / 2;
    const x0 = cx + r * Math.cos(a0);
    const y0 = cy + r * Math.sin(a0);
    const x1 = cx + r * Math.cos(a1);
    const y1 = cy + r * Math.sin(a1);
    const large = 1 / d > 0.5 ? 1 : 0;
    const filled = idx < n;
    return (
      <path
        key={idx}
        d={`M ${cx} ${cy} L ${x0} ${y0} A ${r} ${r} 0 ${large} 1 ${x1} ${y1} Z`}
        fill={filled ? hue : "#FFF9EE"}
        stroke="#133F39"
        strokeWidth={1.6}
      />
    );
  });
  return (
    <svg viewBox="0 0 88 88" style={{ width: 74, height: 74 }}>
      {slices}
    </svg>
  );
}

function StackedFraction({ n, d }: { n: number; d: number }) {
  return (
    <div
      className="physical-ltr"
      style={{
        display: "inline-flex",
        flexDirection: "column",
        alignItems: "center",
        fontWeight: 900,
        fontSize: "1.45rem",
        color: "var(--teal)",
        lineHeight: 1.05,
      }}
    >
      <span>{n}</span>
      <span
        style={{
          width: 28,
          height: 2.5,
          background: "var(--ink)",
          marginBlock: 2,
        }}
      />
      <span>{d}</span>
    </div>
  );
}

function TriangleSvg({
  kind,
  level,
}: {
  kind: "equilateral" | "isosceles" | "scalene" | "acute" | "right" | "obtuse";
  level: Level;
}) {
  const showCue = level < 3;
  if (kind === "equilateral") {
    return (
      <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
        <polygon
          points="50,10 14,72 86,72"
          fill="#E3F4EE"
          stroke="#133F39"
          strokeWidth={2.5}
        />
        <line
          x1={29}
          y1={39}
          x2={35}
          y2={43}
          stroke="#133F39"
          strokeWidth={2.2}
        />
        <line
          x1={71}
          y1={39}
          x2={65}
          y2={43}
          stroke="#133F39"
          strokeWidth={2.2}
        />
        <line
          x1={50}
          y1={68}
          x2={50}
          y2={76}
          stroke="#133F39"
          strokeWidth={2.2}
        />
      </svg>
    );
  }
  if (kind === "isosceles") {
    return (
      <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
        <polygon
          points="50,8 26,74 74,74"
          fill="#E3F4EE"
          stroke="#133F39"
          strokeWidth={2.5}
        />
        <line
          x1={34}
          y1={40}
          x2={42}
          y2={42}
          stroke="#133F39"
          strokeWidth={2.2}
        />
        <line
          x1={66}
          y1={40}
          x2={58}
          y2={42}
          stroke="#133F39"
          strokeWidth={2.2}
        />
      </svg>
    );
  }
  if (kind === "scalene") {
    return (
      <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
        <polygon
          points="24,14 10,72 90,72"
          fill="#E3F4EE"
          stroke="#133F39"
          strokeWidth={2.5}
        />
      </svg>
    );
  }
  if (kind === "right") {
    return (
      <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
        <polygon
          points="18,14 18,72 84,72"
          fill="#FFF3E0"
          stroke="#133F39"
          strokeWidth={2.5}
        />
        <rect
          x={18}
          y={59}
          width={13}
          height={13}
          fill={showCue ? "rgba(230,126,34,0.32)" : "none"}
          stroke={showCue ? "#D35400" : "#133F39"}
          strokeWidth={showCue ? 2 : 1.4}
        />
      </svg>
    );
  }
  if (kind === "obtuse") {
    return (
      <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
        <polygon
          points="12,20 34,72 92,72"
          fill="#FFF3E0"
          stroke="#133F39"
          strokeWidth={2.5}
        />
        {showCue && (
          <path
            d="M 29 60 A 14 14 0 0 1 48 72"
            fill="none"
            stroke="#E67E22"
            strokeWidth={3}
          />
        )}
      </svg>
    );
  }
  return (
    <svg viewBox="0 0 100 84" style={{ width: 84, height: 70 }}>
      <polygon
        points="50,12 18,72 82,72"
        fill="#FFF3E0"
        stroke="#133F39"
        strokeWidth={2.5}
      />
      {showCue && (
        <path
          d="M 31 72 A 13 13 0 0 0 24 60"
          fill="none"
          stroke="#E67E22"
          strokeWidth={3}
        />
      )}
    </svg>
  );
}

function AngleRaySvg({ deg }: { deg: number }) {
  const rad = (-deg * Math.PI) / 180;
  const x2 = 24 + 54 * Math.cos(rad);
  const y2 = 66 + 54 * Math.sin(rad);
  return (
    <svg
      viewBox="0 0 100 84"
      className="physical-ltr"
      style={{ width: 84, height: 70 }}
    >
      <line
        x1={24}
        y1={66}
        x2={84}
        y2={66}
        stroke="#133F39"
        strokeWidth={3}
        strokeLinecap="round"
      />
      <line
        x1={24}
        y1={66}
        x2={x2}
        y2={y2}
        stroke="#133F39"
        strokeWidth={3}
        strokeLinecap="round"
      />
      {deg === 90 ? (
        <rect
          x={24}
          y={53}
          width={13}
          height={13}
          fill="rgba(230,126,34,0.28)"
          stroke="#D35400"
          strokeWidth={2}
        />
      ) : (
        <circle
          cx={24}
          cy={66}
          r={14}
          fill="none"
          stroke="#E67E22"
          strokeWidth={2.4}
          strokeDasharray="18 70"
        />
      )}
    </svg>
  );
}

function buildLineBoards(
  gameId: string,
  level: Level,
  today: HebrewDay,
  visual: VisualCurriculumJson,
  math: MathCurriculumJson,
  hebrew: HebrewCurriculumJson,
): LineBoardSpec[] {
  let prevLayout = DealHistory.previousLayout(`${gameId}:${level}`);

  const finalize = (
    groups: LinePairSpec[][],
    instructions: string[],
    sources: string[],
  ): LineBoardSpec[] => {
    const pages = groups.map((group, idx) => {
      const pairs = shuffleArray(group);
      prevLayout = makePermutation(pairs.length, prevLayout);
      return {
        pairs,
        order: prevLayout,
        instruction: instructions[Math.min(idx, instructions.length - 1)],
        source: sources[Math.min(idx, sources.length - 1)],
      };
    });
    DealHistory.recordLayout(`${gameId}:${level}`, prevLayout);
    return pages;
  };

  if (gameId === "GATES") {
    const size = [2, 3, 4, 4][level];
    const shuffled = shuffleArray(visual.tour);
    const groups: LinePairSpec[][] = [];
    for (let i = 0; i < shuffled.length; i += size) {
      groups.push(
        shuffled.slice(i, i + size).map((g) => ({
          id: g.image,
          right: {
            speechText: g.name,
            canPreview: true,
            render: () => (
              <div
                style={{
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 4,
                }}
              >
                <ArtImage stem={g.image} className="gate-thumb" />
                <style>
                  {
                    ".gate-thumb { width: 100%; max-width: 132px; max-height: 82px; object-fit: cover; border-radius: 10px; }"
                  }
                </style>
              </div>
            ),
          },
          left: {
            speechText: g.name,
            canPreview: true,
            render: () => (
              <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                {level === 0 && (
                  <img
                    src={`/generated/art/${g.image}.webp`}
                    alt=""
                    style={{
                      width: 34,
                      height: 34,
                      borderRadius: 8,
                      objectFit: "cover",
                    }}
                  />
                )}
                <strong>{g.name}</strong>
              </div>
            ),
          },
        })),
      );
    }
    return finalize(
      groups,
      ["חברו בקו כל שער לשמו"],
      ["עֹמְדוֹת הָיוּ רַגְלֵינוּ בִּשְׁעָרַיִךְ יְרוּשָׁלָ͏ִם · תהלים קכ״ב, ב׳"],
    );
  }

  if (gameId === "FRAGRANCE") {
    const groups = fragranceBoards(visual.fragrances, level).map((board) =>
      board.map(
        (item): LinePairSpec => ({
          id: `${item.group}-${item.image}`,
          right: {
            speechText: item.name,
            canPreview: true,
            render: (highlight) => (
              <div className="fragrance-item">
                <ArtImage stem={item.image} />
                <SpokenText text={item.name} highlight={highlight} />
                {level === 1 && (
                  <span className="fragrance-clue">
                    {item.group === "TREE" ? "עץ" : "עשב"}
                  </span>
                )}
              </div>
            ),
          },
          left: {
            speechText: item.blessing,
            canPreview: true,
            render: (highlight) => (
              <SpokenText text={item.blessing} highlight={highlight} />
            ),
          },
        }),
      ),
    );
    return finalize(
      groups,
      [fragrancePrompts.instruction],
      [fragrancePrompts.source],
    );
  }

  if (gameId === "BLESSINGS") {
    const byGroup = new Map<string, typeof visual.foods>();
    for (const f of visual.foods) {
      if (!byGroup.has(f.group)) byGroup.set(f.group, []);
      byGroup.get(f.group)!.push(f);
    }
    for (const [k, list] of byGroup) {
      byGroup.set(
        k,
        preferMatching(list, today, (item, d) =>
          d.matches(item.dates, item.portions),
        ),
      );
    }
    const extras = shuffleArray(["HAMOTZI", "MEZONOT", "GEFEN", "SHEHAKOL"]);
    const pairA = extras.slice(0, 2);
    const pairB = extras.slice(2, 4);
    const bigRotation = shuffleArray([pairA, pairB, pairA, pairB]);
    const cursors: Record<string, number> = {};

    const groups: LinePairSpec[][] = Array.from(
      { length: 4 },
      (_, boardIdx) => {
        const keys = ["TREE", "GROUND"];
        if (level === 2) keys.push(...bigRotation[boardIdx]);
        if (level === 3) keys.push("HAMOTZI", "MEZONOT", "GEFEN", "SHEHAKOL");
        return keys.map((k) => {
          const pool = byGroup.get(k)!;
          const pos = cursors[k] ?? 0;
          cursors[k] = pos + 1;
          const food = pool[pos % pool.length];
          return {
            id: `${k}-${food.image}`,
            right: {
              speechText: food.name,
              canPreview: true,
              render: () => (
                <div
                  style={{
                    display: "flex",
                    flexDirection: "column",
                    alignItems: "center",
                    gap: 4,
                  }}
                >
                  <ArtImage stem={food.image} className="blessing-food-img" />
                  <span style={{ fontSize: "0.95rem", fontWeight: 800 }}>
                    {food.name}
                  </span>
                  <style>
                    {
                      ".blessing-food-img { width: 58px; height: 58px; object-fit: contain; }"
                    }
                  </style>
                </div>
              ),
            },
            left: {
              speechText: food.blessing,
              canPreview: true,
              render: () => (
                <div style={{ display: "flex", alignItems: "center", gap: 8 }}>
                  {level === 0 && (
                    <img
                      src={`/generated/art/${food.image}.webp`}
                      alt=""
                      style={{ width: 28, height: 28, objectFit: "contain" }}
                    />
                  )}
                  {level === 1 ? (
                    <span
                      style={{ fontSize: "1.9rem" }}
                      aria-label={food.blessing}
                    >
                      {k === "TREE" ? "🌳" : "🌱"}
                    </span>
                  ) : (
                    <strong>{food.blessing}</strong>
                  )}
                </div>
              ),
            },
          };
        });
      },
    );
    return finalize(
      groups,
      ["חברו כל מאכל לברכה המתאימה"],
      ["משנה ברכות ו׳, א׳"],
    );
  }

  if (gameId === "FRACTIONS") {
    const maxDen = level === 1 ? 4 : level === 2 ? 6 : 10;
    const width = level === 1 ? 2 : level === 2 ? 3 : 4;
    const hues = ["#F59E0B", "#EC4899", "#10B981", "#6366F1", "#F97316"];
    const pool = shuffleArray(math.fractions.filter((f) => f.d <= maxDen));
    const groups = [pool.slice(0, width), pool.slice(width, width * 2)].map(
      (g, bIdx) =>
        g.map((f, idx) => ({
          id: `${f.n}/${f.d}`,
          right: {
            speechText: f.label,
            canPreview: true,
            render: () => (
              <CakeFractionSvg
                n={f.n}
                d={f.d}
                hue={hues[(bIdx * 4 + idx) % hues.length]}
              />
            ),
          },
          left: {
            speechText: f.label,
            canPreview: true,
            render: () => <StackedFraction n={f.n} d={f.d} />,
          },
        })),
    );
    return finalize(groups, ["חברו כל עוגה לשבר המתאים"], ["בראשית י״ח, ו׳"]);
  }

  if (gameId === "NUMBERS") {
    const width = [2, 3, 4, 4][level];
    const boardCount = [4, 2, 2, 3][level];
    let pool = math.counts.filter((c) => level >= 2 || c.amount <= 8);
    pool = preferMatching(pool, today, (c, d) =>
      d.matches(c.dates, c.portions),
    );
    const groups: LinePairSpec[][] = [];
    const sources: string[] = [];

    for (let b = 0; b < boardCount; b += 1) {
      const picked: typeof math.counts = [];
      const usedAmounts = new Set<number>();
      if (level === 3) {
        const doubleDigit = pool.find(
          (c) => c.amount >= 10 && !usedAmounts.has(c.amount),
        );
        if (doubleDigit) {
          picked.push(doubleDigit);
          usedAmounts.add(doubleDigit.amount);
        }
      }
      for (const cand of pool) {
        if (picked.length >= width) break;
        if (usedAmounts.has(cand.amount)) continue;
        if (
          level === 3 &&
          picked.some((p) => p.amount >= 10) &&
          cand.amount >= 10
        )
          continue;
        picked.push(cand);
        usedAmounts.add(cand.amount);
      }
      pool = pool.filter((c) => !picked.includes(c));
      sources.push(picked.map((p) => p.source).join(" · "));
      groups.push(
        picked.map((item) => ({
          id: item.id,
          right: {
            speechText: item.label,
            canPreview: true,
            render: () => (
              <div
                style={{
                  display: "flex",
                  flexDirection: "column",
                  alignItems: "center",
                  gap: 4,
                }}
              >
                <CountPictureSvg
                  id={item.id}
                  amount={item.amount}
                  label={item.label}
                />
                <span style={{ fontSize: "0.88rem", fontWeight: 800 }}>
                  {item.label}
                </span>
              </div>
            ),
          },
          left: {
            speechText: String(item.amount),
            canPreview: true,
            render: () =>
              level === 0 ? (
                <CountableNumberView value={item.amount} />
              ) : (
                <span
                  style={{
                    fontSize: "2.2rem",
                    fontWeight: 900,
                    color: "var(--teal)",
                  }}
                >
                  {item.amount}
                </span>
              ),
          },
        })),
      );
    }
    return finalize(groups, ["חברו כל איור למספר המתאים"], sources);
  }

  if (gameId === "COLORS") {
    const half = level + 2; // 2, 3, or 4
    const palette = preferMatching(
      math.colors.slice(0, half * 2),
      today,
      (c, d) => d.matches(c.dates, c.portions),
    );
    const halves = [palette.slice(0, half), palette.slice(half, half * 2)];
    const modes = level === 2 ? [false, true] : [true, false]; // BIG names first, BABY/LITTLE objects first
    const groups: LinePairSpec[][] = [];
    const instructions: string[] = [];

    for (const grp of halves) {
      for (const showPicture of modes) {
        instructions.push(
          showPicture ? "חברו כל חפץ לצבע שלו" : "חברו כל שם לצבע המתאים",
        );
        groups.push(
          grp.map((p) => {
            const hex = `#${p.rgb.toString(16).padStart(6, "0")}`;
            return {
              id: `${p.id}-${showPicture ? "pic" : "txt"}`,
              right: showPicture
                ? {
                    speechText: p.item,
                    canPreview: false,
                    render: () => (
                      <ArtImage stem={p.image} className="color-obj-img" />
                    ),
                  }
                : {
                    speechText: p.label,
                    canPreview: true,
                    render: () => <strong>{p.label}</strong>,
                  },
              left: {
                speechText: p.label,
                canPreview: true,
                render: () => (
                  <span
                    aria-label={p.label}
                    style={{
                      width: 52,
                      height: 52,
                      borderRadius: "42% 58% 55% 45% / 48% 42% 58% 52%",
                      background: hex,
                      border: "2px solid var(--ink)",
                      display: "inline-block",
                    }}
                  />
                ),
              },
            };
          }),
        );
      }
    }
    return finalize(groups, instructions, ["עולם הצבעים"]);
  }

  if (gameId === "TRIANGLES") {
    const board1: LinePairSpec[] = [
      { id: "eq", kind: "equilateral" as const, name: "שווה צלעות" },
      { id: "iso", kind: "isosceles" as const, name: "שווה שוקיים" },
      { id: "sca", kind: "scalene" as const, name: "שונה צלעות" },
    ].map((t) => ({
      id: t.id,
      right: {
        speechText: t.name,
        canPreview: false,
        render: () => <TriangleSvg kind={t.kind} level={level} />,
      },
      left: {
        speechText: t.name,
        canPreview: true,
        render: () => <strong>{t.name}</strong>,
      },
    }));

    const board2: LinePairSpec[] = [
      { id: "ac", kind: "acute" as const, name: "חד זווית" },
      { id: "rt", kind: "right" as const, name: "ישר זווית" },
      { id: "ob", kind: "obtuse" as const, name: "קהה זווית" },
    ].map((t) => ({
      id: t.id,
      right: {
        speechText: t.name,
        canPreview: false,
        render: () => <TriangleSvg kind={t.kind} level={level} />,
      },
      left: {
        speechText: t.name,
        canPreview: true,
        render: () => <strong>{t.name}</strong>,
      },
    }));

    return finalize(
      [board1, board2],
      [
        "חברו את המשולש לסוג שלו לפי הצלעות",
        level === 1
          ? "חברו את המשולש לסוג שלו לפי הזווית המסומנת"
          : "חברו את המשולש לסוג שלו",
      ],
      ["במשולש שווה שוקיים כאן רק שתי צלעות שוות", "סיווג משולשים לפי זוויות"],
    );
  }

  if (gameId === "ANGLES") {
    const acuteDeg = level === 3 ? 78 : 48;
    const obtuseDeg = level === 3 ? 104 : 126;
    const b1: LinePairSpec[] = [
      { id: "ray-ac", deg: acuteDeg, name: "חדה" },
      { id: "ray-rt", deg: 90, name: "ישרה" },
      { id: "ray-ob", deg: obtuseDeg, name: "קהה" },
    ].map((a) => ({
      id: a.id,
      right: {
        speechText: a.name,
        canPreview: false,
        render: () => <AngleRaySvg deg={a.deg} />,
      },
      left: {
        speechText: a.name,
        canPreview: true,
        render: () => <strong>{a.name}</strong>,
      },
    }));

    const b2: LinePairSpec[] = [
      { id: "tri-ac", kind: "acute" as const, name: "חדה" },
      { id: "tri-rt", kind: "right" as const, name: "ישרה" },
      { id: "tri-ob", kind: "obtuse" as const, name: "קהה" },
    ].map((a) => ({
      id: a.id,
      right: {
        speechText: a.name,
        canPreview: false,
        render: () => <TriangleSvg kind={a.kind} level={1} />,
      },
      left: {
        speechText: a.name,
        canPreview: true,
        render: () => <strong>{a.name}</strong>,
      },
    }));

    const boards = [b1, b2];
    const prompts = [
      "חברו כל זווית לסוג שלה",
      "חברו את הזווית המסומנת במשולש לסוג שלה",
    ];
    if (level >= 2) {
      const degPool = shuffleArray([30, 60, 90, 120, 150]).slice(
        0,
        level === 2 ? 3 : 4,
      );
      boards.push(
        degPool.map((d) => ({
          id: `deg-${d}`,
          right: {
            speechText: `${d}°`,
            canPreview: false,
            render: () => <AngleRaySvg deg={d} />,
          },
          left: {
            speechText: String(d),
            canPreview: true,
            render: () => <strong className="physical-ltr">{d}°</strong>,
          },
        })),
      );
      prompts.push("חברו כל זווית למעלות שלה");
    }
    return finalize(boards, prompts, ["הנדסה · זוויות"]);
  }

  // NIQQUD_NAMES
  const signKeys = [
    "PATACH",
    "KAMATZ",
    "CHIRIK",
    "TZERE",
    "SEGOL",
    "CHOLAM",
    ...(level >= 2 ? ["SHVA", "KUBUTZ", "SHURUK"] : []),
    ...(level >= 3 ? ["CHATAF_PATACH", "CHATAF_SEGOL", "CHATAF_KAMATZ"] : []),
  ].filter((k) => k in hebrew.signs);

  const width = level === 1 ? 2 : level === 2 ? 3 : 4;
  const chosen = shuffleArray(signKeys).slice(0, width * 3);
  const groups: LinePairSpec[][] = [];
  for (let i = 0; i < chosen.length; i += width) {
    groups.push(
      chosen.slice(i, i + width).map((k) => {
        const [markChar, label] = hebrew.signs[k];
        const carrier = k === "SHURUK" ? `ו${markChar}` : `◌${markChar}`;
        return {
          id: k,
          right: {
            speechText: label,
            canPreview: true,
            render: () => (
              <span
                className="font-heading"
                style={{ fontSize: "2.4rem", lineHeight: 1.1 }}
              >
                {carrier}
              </span>
            ),
          },
          left: {
            speechText: label,
            canPreview: true,
            render: () => <strong>{label}</strong>,
          },
        };
      }),
    );
  }
  return finalize(
    groups,
    ["חברו כל סימן ניקוד לשמו"],
    ["שמות סימני הניקוד לפי האקדמיה ללשון העברית"],
  );
}

function MatchCard({
  side,
  slot,
  selected,
  matched,
  wrong,
  onPick,
  onPreview,
  buttonRef,
  children,
}: {
  side: Endpoint["side"];
  slot: number;
  selected: boolean;
  matched: boolean;
  wrong: boolean;
  onPick: () => void;
  onPreview?: () => void;
  buttonRef: (el: HTMLButtonElement | null) => void;
  children: React.ReactNode;
}) {
  const handlers = useSpokenControl({
    submitsOnTap: true,
    disabled: false,
    onTap: onPick,
    onPreview,
  });
  const badge = side === "right" ? String(slot + 1) : HEB_LETTERS[slot];

  return (
    <button
      ref={buttonRef}
      type="button"
      data-testid={`line-${side}-${slot}`}
      data-line-side={side}
      data-line-slot={slot}
      data-locked={matched ? "true" : undefined}
      className={[
        "choice-tile spoken-control",
        selected ? "choice-tile--selected" : "",
        matched ? "choice-tile--correct" : "",
        wrong ? "choice-tile--wrong" : "",
      ]
        .filter(Boolean)
        .join(" ")}
      style={{
        minHeight: 84,
        width: "100%",
        justifyContent: "space-between",
        paddingInline: "var(--line-padding, 12px)",
        touchAction: "none",
      }}
      {...handlers}
    >
      <span className="key-badge">{matched ? "✓" : badge}</span>
      <div
        style={{
          flex: 1,
          display: "flex",
          justifyContent: "center",
          alignItems: "center",
        }}
      >
        {children}
      </div>
    </button>
  );
}

export default function LineMatchingEngine({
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
}: GameEngineProps) {
  const [boards, setBoards] = useState<LineBoardSpec[]>([]);
  const [matched, setMatched] = useState<Set<number>>(new Set());
  const [selected, setSelected] = useState<Endpoint | null>(null);
  const [mismatch, setMismatch] = useState<{
    rightSlot: number;
    leftSlot: number;
  } | null>(null);

  const wrapRef = useRef<HTMLDivElement | null>(null);
  const rightRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const leftRefs = useRef<Array<HTMLButtonElement | null>>([]);
  const [anchors, setAnchors] = useState<{
    w: number;
    h: number;
    right: Array<{ x: number; y: number }>;
    left: Array<{ x: number; y: number }>;
  }>({ w: 0, h: 0, right: [], left: [] });

  useEffect(() => {
    let active = true;
    Promise.all([
      loadGeneratedJson<VisualCurriculumJson>("visual.json"),
      loadGeneratedJson<MathCurriculumJson>("math.json"),
      loadGeneratedJson<HebrewCurriculumJson>("hebrew.json"),
    ])
      .then(([vis, math, heb]) => {
        if (!active) return;
        const dealt = DealHistory.dealFresh(
          `LINE:${card.id}:${level}`,
          (bs) =>
            bs[0]?.pairs
              .map((p) => p.id)
              .sort()
              .join(",") ?? "",
          () => buildLineBoards(card.id, level, today, vis, math, heb),
        );
        setBoards(dealt);
      })
      .catch(() => {});
    return () => {
      active = false;
    };
  }, [card.id, dealNonce, level, today]);

  const current = boards[stage];
  const prompts = card.id === "FRAGRANCE" ? fragrancePrompts : undefined;
  const finalBoard = stage + 1 === boards.length;

  useEffect(() => {
    setMatched(new Set());
    setSelected(null);
    setMismatch(null);
  }, [current]);

  useEffect(() => {
    if (!mismatch) return;
    const timer = setTimeout(() => setMismatch(null), 1000);
    return () => clearTimeout(timer);
  }, [mismatch]);

  const followUpQuestion = selected
    ? prompts?.afterPick[selected.side]
    : undefined;
  useEffect(() => {
    if (!current) return;
    configureStage({
      total: boards.length,
      question: current.instruction,
      followUpQuestion,
      advanceLabel: finalBoard ? undefined : prompts?.next,
      source: current.source,
      hasHint: true,
    });
  }, [
    boards.length,
    configureStage,
    current,
    followUpQuestion,
    finalBoard,
    prompts,
  ]);

  const measureAnchors = useCallback(() => {
    const wrap = wrapRef.current;
    if (!wrap || !current) return;
    const rect = wrap.getBoundingClientRect();
    const right = current.pairs.map((_, idx) => {
      const el = rightRefs.current[idx];
      if (!el) return { x: rect.width * 0.7, y: 40 };
      const r = el.getBoundingClientRect();
      return { x: r.left - rect.left, y: r.top - rect.top + r.height / 2 };
    });
    const left = current.order.map((_, idx) => {
      const el = leftRefs.current[idx];
      if (!el) return { x: rect.width * 0.3, y: 40 };
      const r = el.getBoundingClientRect();
      return { x: r.right - rect.left, y: r.top - rect.top + r.height / 2 };
    });
    setAnchors({ w: rect.width, h: rect.height, right, left });
  }, [current]);

  useEffect(() => {
    measureAnchors();
    const wrap = wrapRef.current;
    if (!wrap) return;
    const ro = new ResizeObserver(measureAnchors);
    ro.observe(wrap);
    window.addEventListener("resize", measureAnchors);
    return () => {
      ro.disconnect();
      window.removeEventListener("resize", measureAnchors);
    };
  }, [measureAnchors]);

  const handlePick = useCallback(
    (side: Endpoint["side"], slot: number, origin = selected) => {
      if (!current || slot < 0 || slot >= current.pairs.length) return;
      const pairIdx = side === "right" ? slot : current.order[slot];
      const face =
        side === "right"
          ? current.pairs[slot].right
          : current.pairs[pairIdx].left;

      // Tapping an already matched card reads its own content (spec.md)
      if (matched.has(pairIdx)) {
        if (face.canPreview) reader.speakText(face.speechText);
        return;
      }
      if (solved) return;

      setMismatch(null);
      if (!origin || origin.side === side) {
        setSelected({ side, slot });
        if (face.canPreview) {
          const prompt = prompts?.afterPick[side];
          reader.speakText(
            face.speechText,
            prompt ? { followUps: [prompt] } : undefined,
          );
        }
        return;
      }

      const rightSlot = side === "right" ? slot : origin.slot;
      const leftSlot = side === "left" ? slot : origin.slot;
      setSelected(null);

      if (current.order[leftSlot] === rightSlot) {
        const nextMatched = new Set(matched);
        nextMatched.add(rightSlot);
        setMatched(nextMatched);
        if (nextMatched.size === current.pairs.length) {
          submitAnswer(true, {
            explanation: finalBoard ? prompts?.complete : prompts?.solved,
            completionSpeech: prompts
              ? face.speechText
              : current.pairs[rightSlot].left.speechText,
          });
        } else {
          submitAnswer(true, { partial: true });
          if (face.canPreview) reader.speakText(face.speechText);
        }
      } else {
        setMismatch({ rightSlot, leftSlot });
        submitAnswer(false, {
          retryWord: face.canPreview ? face.speechText : undefined,
        });
      }
    },
    [
      current,
      matched,
      reader,
      selected,
      solved,
      submitAnswer,
      finalBoard,
      prompts,
    ],
  );

  const { wire, cancel, hold, handlers } = useLineDrag(
    current,
    ({ side, slot }) => {
      if (!current) return;
      const face =
        current.pairs[side === "right" ? slot : current.order[slot]][side];
      if (face.canPreview) reader.speakText(face.speechText);
    },
    (from, to) => handlePick(to.side, to.slot, from),
  );
  const start = wire && anchors[wire.from.side][wire.from.slot];
  const end = wire?.to ? anchors[wire.to.side][wire.to.slot] : wire;
  const active = (side: Endpoint["side"], slot: number) => {
    if (wire)
      return (
        (wire.from.side === side && wire.from.slot === slot) ||
        (wire.to?.side === side && wire.to.slot === slot)
      );
    return (
      (selected?.side === side && selected.slot === slot) ||
      hintPair === (side === "right" ? slot : current.order[slot])
    );
  };

  // Keyboard support: 1–4 selects right column, A–D selects left column (spec.md)
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!current || solved) return;
      const tag = (e.target as HTMLElement | null)?.tagName;
      if (tag === "INPUT" || tag === "TEXTAREA") return;
      const n = Number.parseInt(e.key, 10);
      if (n >= 1 && n <= current.pairs.length) {
        e.preventDefault();
        cancel();
        handlePick("right", n - 1);
        return;
      }
      const upper = e.key.toUpperCase();
      const letterIdx = ["A", "B", "C", "D", "E", "F"].indexOf(upper);
      const hebIdx = HEB_LETTERS.indexOf(e.key);
      const slot = letterIdx >= 0 ? letterIdx : hebIdx;
      if (slot >= 0 && slot < current.order.length) {
        e.preventDefault();
        cancel();
        handlePick("left", slot);
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [cancel, current, handlePick, solved]);

  const hintPair = useMemo(() => {
    if (!hintActive || !current) return null;
    if (selected) {
      return selected.side === "right"
        ? selected.slot
        : current.order[selected.slot];
    }
    return current.pairs.findIndex((_, idx) => !matched.has(idx));
  }, [current, hintActive, matched, selected]);

  if (!current) return null;

  return (
    <div
      ref={wrapRef}
      {...handlers}
      style={{
        position: "relative",
        width: "100%",
        maxWidth: 920,
        marginInline: "auto",
      }}
    >
      <style>
        {`.color-obj-img { width: 58px; height: 58px; object-fit: contain; }
           @keyframes line-miss { 0%, 35% { opacity: 1; } 100% { opacity: 0; } }`}
      </style>

      {/* SVG Persistent & Pending Lines Overlay (physical coordinates inside wrapRef) */}
      <svg
        aria-hidden="true"
        style={{
          position: "absolute",
          inset: 0,
          width: "100%",
          height: "100%",
          pointerEvents: "none",
          zIndex: 2,
        }}
      >
        {Array.from(matched).map((pairIdx) => {
          const leftSlot = current.order.indexOf(pairIdx);
          const p1 = anchors.right[pairIdx];
          const p2 = anchors.left[leftSlot];
          if (!p1 || !p2) return null;
          return (
            <line
              key={`done-${pairIdx}`}
              x1={p1.x}
              y1={p1.y}
              x2={p2.x}
              y2={p2.y}
              stroke={LINE_COLORS[pairIdx % LINE_COLORS.length]}
              strokeWidth={4.5}
              strokeLinecap="round"
            />
          );
        })}

        {start && end && (
          <line
            data-testid="pending-wire"
            x1={start.x}
            y1={start.y}
            x2={end.x}
            y2={end.y}
            stroke="#E69A10"
            strokeWidth={4.5}
            strokeLinecap="round"
          />
        )}

        {!wire &&
          mismatch &&
          anchors.right[mismatch.rightSlot] &&
          anchors.left[mismatch.leftSlot] && (
            <line
              key={`miss-${mismatch.rightSlot}-${mismatch.leftSlot}`}
              data-testid="missed-wire"
              style={{ animation: "line-miss 1s linear forwards" }}
              x1={anchors.right[mismatch.rightSlot].x}
              y1={anchors.right[mismatch.rightSlot].y}
              x2={anchors.left[mismatch.leftSlot].x}
              y2={anchors.left[mismatch.leftSlot].y}
              stroke="#B52F1E"
              strokeWidth={4.5}
              strokeLinecap="round"
            />
          )}

        {!wire &&
          hintPair !== null &&
          hintPair >= 0 &&
          anchors.right[hintPair] &&
          anchors.left[current.order.indexOf(hintPair)] && (
            <line
              x1={anchors.right[hintPair].x}
              y1={anchors.right[hintPair].y}
              x2={anchors.left[current.order.indexOf(hintPair)].x}
              y2={anchors.left[current.order.indexOf(hintPair)].y}
              stroke="#E69A10"
              strokeWidth={4}
              strokeDasharray="8 6"
              strokeLinecap="round"
            />
          )}
      </svg>

      {/* Two Columns: Right (1..N) and Left (א..ד) — respects Foldable Book-mode hinge automatically */}
      <div
        className={
          card.id === "FRAGRANCE"
            ? "dual-pane-board fragrance-board"
            : "dual-pane-board"
        }
        data-pairs={current.pairs.length}
        style={{
          display: "grid",
          gridTemplateColumns: "1fr 1fr",
          columnGap: "clamp(28px, 8vw, 96px)",
          alignItems: "stretch",
        }}
      >
        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          {current.pairs.map((pair, idx) => (
            <MatchCard
              key={`r-${pair.id}`}
              side="right"
              slot={idx}
              selected={active("right", idx)}
              matched={matched.has(idx)}
              wrong={!wire && mismatch?.rightSlot === idx}
              onPick={() => handlePick("right", idx)}
              onPreview={() => hold({ side: "right", slot: idx })}
              buttonRef={(el) => {
                rightRefs.current[idx] = el;
              }}
            >
              {pair.right.render(reader.highlightFor(pair.right.speechText))}
            </MatchCard>
          ))}
        </div>

        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          {current.order.map((pairIdx, leftSlot) => {
            const pair = current.pairs[pairIdx];
            return (
              <MatchCard
                key={`l-${pair.id}`}
                side="left"
                slot={leftSlot}
                selected={active("left", leftSlot)}
                matched={matched.has(pairIdx)}
                wrong={!wire && mismatch?.leftSlot === leftSlot}
                onPick={() => handlePick("left", leftSlot)}
                onPreview={() => hold({ side: "left", slot: leftSlot })}
                buttonRef={(el) => {
                  leftRefs.current[leftSlot] = el;
                }}
              >
                {pair.left.render(reader.highlightFor(pair.left.speechText))}
              </MatchCard>
            );
          })}
        </div>
      </div>
    </div>
  );
}
