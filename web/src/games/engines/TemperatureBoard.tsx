import { Reading } from "@/core/reading";
import type { GameEngineProps } from "@/games/types";
import { useState } from "react";
import { MatterSample, SampleContext } from "./MatterSample";
import { NumericGuide } from "./NumericGuide";
import {
  type DividerState,
  type ThermalRound,
  divider,
  moveDivider,
  numericGuide,
} from "./thermal";

type Boundary = "boiling" | "melting";

const temperature = (state: DividerState) =>
  state.adjusted ? `${state.value} °C` : "?";

export function TemperatureBoard({
  round,
  reader,
  submitAnswer,
  solved,
  hintActive,
}: Pick<
  GameEngineProps,
  "reader" | "submitAnswer" | "solved" | "hintActive"
> & { round: ThermalRound }) {
  const [limits, setLimits] = useState(() => ({
    melting: divider(round.startMelt),
    boiling: divider(round.startBoil),
  }));
  const name = round.name.replace(/\|/g, "");
  const { melting, boiling } = limits;
  const tolerance = Math.max(1, Math.round((round.high - round.low) * 0.02));
  const targets = { melting: round.melt, boiling: round.boil };
  const labels = { melting: "התכה", boiling: "רתיחה" };
  function adjust(which: Boundary, value: number, released: boolean) {
    if (solved || limits[which].locked) return;
    const next = moveDivider(
      limits[which],
      value,
      targets[which],
      which === "melting" ? round.low : melting.value + 1,
      which === "boiling" ? round.high : boiling.value - 1,
      tolerance,
      released,
    );
    const updated = { ...limits, [which]: next };
    setLimits(updated);
    if (updated.boiling.locked && updated.melting.locked) {
      submitAnswer(true, {
        explanation: `${name} (${round.symbol}): התכה \u2066${round.melt} °C\u2069, רתיחה \u2066${round.boil} °C\u2069`,
      });
    }
  }

  function boundary(which: Boundary) {
    const state = limits[which];
    return (
      <div
        className="temperature-boundary"
        data-locked={state.locked}
        data-adjusted={state.adjusted}
      >
        {labels[which]}:{" "}
        <bdi dir="ltr">
          {hintActive ? `${targets[which]} °C` : temperature(state)}
        </bdi>{" "}
        {state.locked && "✓"}
      </div>
    );
  }

  return (
    <div className="dual-pane-board temperature-board">
      <div className="temperature-display">
        <button
          type="button"
          className="temperature-sample spoken-control"
          data-testid="temperature-sample"
          onClick={() =>
            reader.speakReading(new Reading(round.name, round.ipa))
          }
        >
          <MatterSample name={name} symbol={round.symbol} />
          <SampleContext />
        </button>
        <div
          className="temperature-column"
          style={{
            gridTemplateRows: `minmax(26px,${round.high - boiling.value}fr) auto minmax(26px,${boiling.value - melting.value}fr) auto minmax(26px,${melting.value - round.low}fr)`,
          }}
        >
          <div style={{ background: "#E0F2FE" }}>גז</div>
          {boundary("boiling")}
          <div style={{ background: "#BAE6FD" }}>נוזל</div>
          {boundary("melting")}
          <div style={{ background: "#CBD5E1" }}>מוצק</div>
        </div>
      </div>
      <div className="temperature-controls">
        {(["boiling", "melting"] as const).map((which) => {
          const state = limits[which];
          const label = `נקודת ${labels[which]}`;
          const disabled = state.locked || solved;
          const value = state.adjusted ? state.value : null;
          const guide = numericGuide(value, targets[which]);
          const spoken =
            value === null
              ? "טרם כוונתם"
              : `${value} מעלות צלזיוס ${state.locked ? "נכון" : guide ? `${guide.label}, ${guide.action}` : ""}`;
          return (
            <div
              key={which}
              data-testid={`${which}-control`}
              data-locked={state.locked}
              data-adjusted={state.adjusted}
            >
              <strong>
                {which === "boiling" ? "גבול עליון" : "גבול תחתון"} · {label}
              </strong>
              <div className="temperature-response">
                <bdi dir="ltr">
                  {temperature(state)} {state.locked && "✓"}
                </bdi>
                <NumericGuide value={value} target={targets[which]} />
              </div>
              <div className="temperature-adjust" dir="ltr">
                <button
                  type="button"
                  className="icon-pill-btn"
                  disabled={disabled}
                  aria-label={`הורדת ${label} במעלה אחת`}
                  onClick={() => adjust(which, state.value - 1, true)}
                >
                  −1°
                </button>
                <input
                  type="range"
                  aria-label={label}
                  aria-valuetext={spoken}
                  data-testid={`${which}-slider`}
                  min={round.low}
                  max={round.high}
                  value={state.value}
                  disabled={disabled}
                  onChange={(e) =>
                    adjust(which, Number(e.currentTarget.value), false)
                  }
                  onPointerUp={(e) =>
                    adjust(which, Number(e.currentTarget.value), true)
                  }
                  onKeyUp={(e) =>
                    adjust(which, Number(e.currentTarget.value), true)
                  }
                />
                <button
                  type="button"
                  className="icon-pill-btn"
                  disabled={disabled}
                  aria-label={`העלאת ${label} במעלה אחת`}
                  onClick={() => adjust(which, state.value + 1, true)}
                >
                  +1°
                </button>
              </div>
            </div>
          );
        })}
      </div>
    </div>
  );
}
