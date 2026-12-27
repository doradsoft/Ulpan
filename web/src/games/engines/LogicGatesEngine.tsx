"use client";

import { DealHistory } from "@/core/dealHistory";
import { shuffleArray } from "@/core/hebrewCalendar";
import type { Level } from "@/core/types";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";

type GateType = "NOT" | "AND" | "OR" | "XOR" | "NAND" | "NOR";

const GATE_HEBREW_INFO: Record<GateType, string> = {
  NOT: "שער NOT הופך את הכניסה: 0 הופך ל־1, ו־1 הופך ל־0",
  AND: "שער AND מוציא 1 רק כששתי הכניסות הן 1",
  OR: "שער OR מוציא 1 כשלפחות אחת הכניסות היא 1",
  XOR: "שער XOR מוציא 1 כשבדיוק כניסה אחת היא 1",
  NAND: "שער NAND הופך את AND: מוציא 0 רק כששתי הכניסות הן 1",
  NOR: "שער NOR הופך את OR: מוציא 1 רק כששתי הכניסות הן 0",
};

function evalGate(gate: GateType, a: number, b = 0): number {
  switch (gate) {
    case "NOT":
      return a === 1 ? 0 : 1;
    case "AND":
      return a === 1 && b === 1 ? 1 : 0;
    case "OR":
      return a === 1 || b === 1 ? 1 : 0;
    case "XOR":
      return a !== b ? 1 : 0;
    case "NAND":
      return a === 1 && b === 1 ? 0 : 1;
    case "NOR":
      return a === 1 || b === 1 ? 0 : 1;
  }
}

interface LogicBoard {
  twoGates: boolean;
  gate1: GateType;
  gate2?: GateType;
  initialBits: number[];
  targetMid?: number;
  targetOut: number;
}

function evaluateBoard(
  board: LogicBoard,
  bits: number[],
): { mid: number; out: number; solved: boolean } {
  if (!board.twoGates) {
    const out = evalGate(board.gate1, bits[0], bits[1] ?? 0);
    return { mid: out, out, solved: out === board.targetOut };
  }
  const mid = evalGate(board.gate1, bits[0], bits[1]);
  const out = evalGate(board.gate2!, mid, bits[2]);
  return {
    mid,
    out,
    solved: mid === board.targetMid && out === board.targetOut,
  };
}

function dealLogicBoards(level: Level): LogicBoard[] {
  if (level === 2) {
    const gates: GateType[] = shuffleArray([
      "NOT",
      "AND",
      "OR",
      "XOR",
      "NAND",
      "NOR",
    ]);
    return gates.map((g) => {
      const inputCount = g === "NOT" ? 1 : 2;
      const targetOut = Math.random() < 0.5 ? 1 : 0;
      let initialBits: number[] = Array.from({ length: inputCount }, () =>
        Math.random() < 0.5 ? 1 : 0,
      );
      for (let mask = 0; mask < 1 << inputCount; mask += 1) {
        const cand = Array.from(
          { length: inputCount },
          (_, i) => (mask >> i) & 1,
        );
        if (evalGate(g, cand[0], cand[1] ?? 0) !== targetOut) {
          initialBits = cand;
          break;
        }
      }
      return { twoGates: false, gate1: g, initialBits, targetOut };
    });
  }

  // TEEN: 5 two-gate boards, starting at least 2 toggles from any solution (spec.md)
  const binaryGates: GateType[] = shuffleArray([
    "AND",
    "OR",
    "XOR",
    "NAND",
    "NOR",
  ]);
  const secondGates: GateType[] = [...binaryGates.slice(1), binaryGates[0]];

  return binaryGates.map((g1, idx) => {
    const g2 = secondGates[idx];
    const validConfigs: Array<{
      sol: number[];
      start: number[];
      mid: number;
      out: number;
    }> = [];
    for (let solMask = 0; solMask < 8; solMask += 1) {
      const sol = [solMask & 1, (solMask >> 1) & 1, (solMask >> 2) & 1];
      const mid = evalGate(g1, sol[0], sol[1]);
      const out = evalGate(g2, mid, sol[2]);
      // Ensure C actually matters for this mid
      if (evalGate(g2, mid, 1 - sol[2]) === out) continue;

      for (let startMask = 0; startMask < 8; startMask += 1) {
        const start = [
          startMask & 1,
          (startMask >> 1) & 1,
          (startMask >> 2) & 1,
        ];
        // Check Hamming distance to ALL solutions of (mid, out) is >= 2
        let minDist = 99;
        for (let m = 0; m < 8; m += 1) {
          const b = [m & 1, (m >> 1) & 1, (m >> 2) & 1];
          if (
            evalGate(g1, b[0], b[1]) === mid &&
            evalGate(g2, mid, b[2]) === out
          ) {
            const dist =
              (b[0] !== start[0] ? 1 : 0) +
              (b[1] !== start[1] ? 1 : 0) +
              (b[2] !== start[2] ? 1 : 0);
            if (dist < minDist) minDist = dist;
          }
        }
        if (minDist >= 2) {
          validConfigs.push({ sol, start, mid, out });
        }
      }
    }

    const picked = shuffleArray(validConfigs)[0] ?? {
      start: [0, 0, 0],
      mid: 1,
      out: 1,
    };
    return {
      twoGates: true,
      gate1: g1,
      gate2: g2,
      initialBits: picked.start,
      targetMid: picked.mid,
      targetOut: picked.out,
    };
  });
}

export default function LogicGatesEngine({
  level,
  stage,
  dealNonce,
  solved,
  hintActive,
  configureStage,
  submitAnswer,
  dismissHint,
}: GameEngineProps) {
  const [boards, setBoards] = useState<LogicBoard[]>([]);
  const [bits, setBits] = useState<number[]>([0, 0]);
  const [gateNote, setGateNote] = useState<string | null>(null);

  useEffect(() => {
    const dealt = DealHistory.dealFresh(
      `LOGIC:${level}`,
      (bs) =>
        bs.map((b) => `${b.gate1}-${b.gate2 ?? ""}-${b.targetOut}`).join(","),
      () => dealLogicBoards(level),
    );
    setBoards(dealt);
  }, [dealNonce, level]);

  const current = boards[stage];

  useEffect(() => {
    setGateNote(null);
    if (!current) return;
    setBits(current.initialBits);
    configureStage({
      total: boards.length,
      question: "שנו את מתגי הכניסה כדי להגיע לפלט המבוקש בכל נורה",
      source:
        "מעגל ספרתי משמאל לימין · נורה דולקת מסמלת 1 · לחצו על סמל שער להסבר",
      hasHint: true,
    });
  }, [boards.length, configureStage, current]);

  if (!current) return null;

  const state = evaluateBoard(current, bits);

  // Compute shortest-route hint switch index
  let hintSwitch = -1;
  if (hintActive && !solved) {
    let bestDist = 99;
    const count = bits.length;
    for (let mask = 0; mask < 1 << count; mask += 1) {
      const cand = Array.from({ length: count }, (_, i) => (mask >> i) & 1);
      if (!evaluateBoard(current, cand).solved) continue;
      const diffs = cand
        .map((v, i) => (v !== bits[i] ? i : -1))
        .filter((i) => i >= 0);
      if (diffs.length > 0 && diffs.length < bestDist) {
        bestDist = diffs.length;
        hintSwitch = diffs[0];
      }
    }
  }

  const toggleSwitch = (idx: number) => {
    if (solved) return;
    dismissHint();
    const next = [...bits];
    next[idx] = next[idx] === 1 ? 0 : 1;
    setBits(next);
    if (evaluateBoard(current, next).solved) {
      submitAnswer(true, {
        explanation: GATE_HEBREW_INFO[current.gate2 ?? current.gate1],
      });
    }
  };

  const switchLabels = ["A", "B", "C"];

  return (
    <div
      style={{
        display: "flex",
        flexDirection: "column",
        alignItems: "center",
        gap: 16,
        width: "100%",
        maxWidth: 880,
        marginInline: "auto",
      }}
    >
      {/* Unmirrored Physical Left-to-Right Circuit */}
      <div
        className="physical-ltr"
        style={{
          background: "#FFFFFF",
          border: "2px solid var(--border-warm)",
          borderRadius: 22,
          padding: 20,
          width: "100%",
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-around",
          gap: 16,
        }}
      >
        {/* Input Switches */}
        <div style={{ display: "flex", flexDirection: "column", gap: 10 }}>
          {bits.map((bit, idx) => (
            <button
              key={switchLabels[idx]}
              type="button"
              disabled={solved}
              data-testid={`logic-switch-${switchLabels[idx]}`}
              aria-pressed={bit === 1}
              onClick={() => toggleSwitch(idx)}
              style={{
                minWidth: 106,
                minHeight: 48,
                borderRadius: 14,
                border: `2.5px solid ${
                  hintSwitch === idx
                    ? "#E69A10"
                    : bit === 1
                      ? "var(--teal)"
                      : "var(--ink)"
                }`,
                background:
                  hintSwitch === idx
                    ? "var(--amber-highlight)"
                    : bit === 1
                      ? "var(--success-bg)"
                      : "var(--paper)",
                fontWeight: 900,
                fontSize: "1.1rem",
                cursor: solved ? "default" : "pointer",
              }}
            >
              {switchLabels[idx]} = {bit}
            </button>
          ))}
        </div>

        <span
          style={{ fontSize: "1.6rem", fontWeight: 900, color: "var(--teal)" }}
        >
          ━━▶
        </span>

        {/* Gate 1 */}
        <button
          type="button"
          data-testid="logic-gate-1"
          onClick={() => setGateNote(GATE_HEBREW_INFO[current.gate1])}
          style={{
            padding: "16px 22px",
            borderRadius: "12px 32px 32px 12px",
            border: "2.5px solid var(--ink)",
            background: "#E7E1FF",
            fontWeight: 900,
            fontSize: "1.25rem",
            cursor: "pointer",
          }}
        >
          {current.gate1}
          {["NOT", "NAND", "NOR"].includes(current.gate1) ? " ○" : ""}
        </button>

        {current.twoGates && (
          <>
            {/* Intermediate Lamp 1 */}
            <div
              style={{
                display: "flex",
                flexDirection: "column",
                alignItems: "center",
                gap: 4,
              }}
            >
              <div
                style={{
                  width: 48,
                  height: 48,
                  borderRadius: "50%",
                  border: "2.5px solid var(--ink)",
                  background: state.mid === 1 ? "#FFD77C" : "#E2E8F0",
                  display: "flex",
                  alignItems: "center",
                  justifyContent: "center",
                  fontWeight: 900,
                }}
              >
                {state.mid}
              </div>
              <span dir="rtl" style={{ fontSize: "0.82rem", fontWeight: 800 }}>
                נורה 1 (יעד: {current.targetMid})
              </span>
            </div>

            <span
              style={{
                fontSize: "1.6rem",
                fontWeight: 900,
                color: "var(--teal)",
              }}
            >
              ━━▶
            </span>

            {/* Gate 2 */}
            <button
              type="button"
              data-testid="logic-gate-2"
              onClick={() => setGateNote(GATE_HEBREW_INFO[current.gate2!])}
              style={{
                padding: "16px 22px",
                borderRadius: "12px 32px 32px 12px",
                border: "2.5px solid var(--ink)",
                background: "#DDF3F7",
                fontWeight: 900,
                fontSize: "1.25rem",
                cursor: "pointer",
              }}
            >
              {current.gate2}
              {["NOT", "NAND", "NOR"].includes(current.gate2!) ? " ○" : ""}
            </button>
          </>
        )}

        <span
          style={{ fontSize: "1.6rem", fontWeight: 900, color: "var(--teal)" }}
        >
          ━━▶
        </span>

        {/* Output Lamp */}
        <div
          style={{
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 4,
          }}
        >
          <div
            data-testid="logic-output-lamp"
            style={{
              width: 60,
              height: 60,
              borderRadius: "50%",
              border: "3px solid var(--ink)",
              background: state.out === 1 ? "#FFD77C" : "#E2E8F0",
              boxShadow:
                state.out === 1 ? "0 0 16px rgba(245,158,11,0.65)" : "none",
              display: "flex",
              alignItems: "center",
              justifyContent: "center",
              fontSize: "1.35rem",
              fontWeight: 900,
            }}
          >
            {state.out}
          </div>
          <strong dir="rtl" style={{ color: "var(--teal)" }}>
            נורת פלט (יעד: {current.targetOut})
          </strong>
        </div>
      </div>

      {gateNote && (
        <div
          style={{
            background: "var(--teal-soft)",
            border: "1.5px solid var(--teal)",
            borderRadius: 14,
            padding: "8px 16px",
            fontWeight: 800,
            textAlign: "center",
          }}
        >
          ℹ️ {gateNote}
        </div>
      )}
    </div>
  );
}
