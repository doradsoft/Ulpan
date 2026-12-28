import type { Level } from "@/core/types";

export function lightRules(level: Level) {
  if (level === 3) return { count: 6, initial: 4, flash: 330 };
  if (level === 2) return { count: 4, initial: 3, flash: 450 };
  return { count: 3, initial: 2, flash: 600 };
}

export type LightRun = {
  phase:
    | "idle"
    | "lead"
    | "flash"
    | "gap"
    | "input"
    | "won"
    | "miss"
    | "paused";
  sequence: number[];
  index: number;
  lit: number | null;
  score: number;
};

export const idle: LightRun = {
  phase: "idle",
  sequence: [],
  index: 0,
  lit: null,
  score: 0,
};

export function newSequence(level: Level, random = Math.random) {
  const { count, initial } = lightRules(level);
  return Array.from({ length: initial }, () => Math.floor(random() * count));
}

export function stepDelay(run: LightRun, level: Level) {
  switch (run.phase) {
    case "lead":
      return 300;
    case "flash":
      return lightRules(level).flash;
    case "gap":
      return 180;
    case "won":
      return 600;
    case "miss":
    case "input":
      return run.lit === null ? null : 170;
    default:
      return null;
  }
}

type Action =
  | { type: "start"; sequence: number[] }
  | { type: "tap"; light: number; next: number }
  | { type: "replay" | "pause" | "resume" | "tick" };

export function lightStep(run: LightRun, action: Action): LightRun {
  const { phase, sequence, index } = run;
  switch (action.type) {
    case "start":
      return { ...idle, phase: "lead", sequence: action.sequence };
    case "pause":
      if (phase === "idle" || phase === "miss") return run;
      return { ...run, phase: "paused", lit: null, index: 0 };
    case "resume":
      return phase === "paused" ? { ...run, phase: "lead" } : run;
    case "replay":
      return phase === "input"
        ? { ...run, phase: "lead", index: 0, lit: null }
        : run;
    case "tick":
      if (phase === "won") return { ...run, phase: "lead", lit: null };
      if (phase === "lead")
        return { ...run, phase: "flash", index: 0, lit: sequence[0] };
      if (phase === "flash") return { ...run, phase: "gap", lit: null };
      if (phase === "gap")
        return index + 1 === sequence.length
          ? { ...run, phase: "input", index: 0 }
          : {
              ...run,
              phase: "flash",
              index: index + 1,
              lit: sequence[index + 1],
            };
      if (phase === "input" || phase === "miss") return { ...run, lit: null };
      return run;
    case "tap":
      if (phase !== "input") return run;
      if (sequence[index] !== action.light)
        return { ...run, phase: "miss", lit: action.light };
      if (index + 1 < sequence.length)
        return { ...run, index: index + 1, lit: action.light };
      return {
        phase: "won",
        sequence: [...sequence, action.next],
        index: 0,
        lit: action.light,
        score: sequence.length,
      };
  }
}

export function bestLength(level: Level, achieved = 0) {
  const key = `ulpan.light-sequence.best.${level}`;
  try {
    const value = Number(localStorage.getItem(key));
    const old = Number.isSafeInteger(value) && value > 0 ? value : 0;
    if (achieved > old) localStorage.setItem(key, String(achieved));
    return Math.max(old, achieved);
  } catch {
    // Private browsing can disable storage. Keep playing with the in-memory score.
    return achieved;
  }
}
