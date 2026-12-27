import type { MatterCurriculumJson } from "@/games/clientData";

type Substance = MatterCurriculumJson["materials"][number];
export type ThermalRound = Substance & {
  low: number;
  high: number;
  startMelt: number;
  startBoil: number;
};

export function thermalRound(
  item: Substance,
  random = Math.random,
): ThermalRound {
  const span = item.boil - item.melt;
  // Each boundary starts well outside its snap radius, independently above or below.
  const margin = () => Math.round(span * (0.35 + 0.25 * random()));
  const offset = () =>
    Math.round(span * (0.15 + 0.12 * random())) * (random() < 0.5 ? -1 : 1);
  return {
    ...item,
    low: item.melt - margin(),
    high: item.boil + margin(),
    startMelt: item.melt + offset(),
    startBoil: item.boil + offset(),
  };
}

export function numericGuide(value: number | null, target: number) {
  if (value === null || value === target) return null;
  return value > target
    ? { arrow: "↓", label: "גבוה מדי", action: "הורידו את הערך" }
    : { arrow: "↑", label: "נמוך מדי", action: "העלו את הערך" };
}

export interface DividerState {
  value: number;
  adjusted: boolean;
  locked: boolean;
}

export const divider = (value: number): DividerState => ({
  value,
  adjusted: false,
  locked: false,
});

export function moveDivider(
  current: DividerState,
  value: number,
  target: number,
  minimum: number,
  maximum: number,
  tolerance: number,
  released: boolean,
): DividerState {
  if (current.locked) return current;
  const adjusted = Math.max(minimum, Math.min(maximum, value));
  if (!current.adjusted && adjusted === current.value) return current;
  const locked =
    released &&
    target >= minimum &&
    target <= maximum &&
    Math.abs(adjusted - target) <= tolerance;
  return { value: locked ? target : adjusted, adjusted: true, locked };
}
