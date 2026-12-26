"use client";
import { DealHistory } from "@/core/dealHistory";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { type ReactElement, useEffect, useMemo, useState } from "react";
import { Emotion, FaceParts, emotions, parts } from "./world/Faces";
import { feeding, homes, recycling } from "./world/Nature";
import { Emergency, Road, emergency, road } from "./world/Safety";
import { Moon, Week, moon, week } from "./world/Time";
import { Weather, weather } from "./world/Weather";
import { type Board, Sort, type World } from "./world/shared";
import "./world/world.css";

type Display = (p: Board) => ReactElement;
function makeDeck<T>(
  rounds: T[],
  View: (props: { p: Board; round: T }) => ReactElement,
) {
  return {
    signature: JSON.stringify(rounds[0], (k, v) =>
      ["view", "display"].includes(k) ? undefined : v,
    ),
    screens: rounds.map((round) => (p: Board) => <View p={p} round={round} />),
  };
}
function deal(
  id: string,
  level: number,
  d: World,
): { signature: string; screens: Display[] } {
  switch (id) {
    case "ANIMAL_DIET":
      return makeDeck(feeding(d, level), Sort);
    case "ANIMAL_HOMES":
      return makeDeck(homes(d, level), Sort);
    case "RECYCLING":
      return makeDeck(recycling(d, level), Sort);
    case "EMOTIONS":
      return makeDeck(emotions(d, level), Emotion);
    case "FACE_PARTS":
      return makeDeck(parts(), FaceParts);
    case "WEEKDAYS":
      return makeDeck(week(level), Week);
    case "MOON_PHASES":
      return makeDeck(moon(level), Moon);
    case "WEATHER":
      return makeDeck(weather(d, level), Weather);
    case "EMERGENCY":
      return makeDeck(emergency(d, level), Emergency);
    case "ROAD_SAFETY":
      return makeDeck(road(d, level), Road);
    default:
      throw new Error(`Unknown game: ${id}`);
  }
}

export function WorldEngine(props: GameEngineProps) {
  const { card, level, dealNonce, stage } = props;
  const [data, load] = useState<World>();
  const [failed, fail] = useState(false);
  useEffect(() => {
    loadGeneratedJson<World>("world.json")
      .then(load)
      .catch(() => fail(true));
  }, []);
  const screens = useMemo(
    () =>
      data &&
      DealHistory.dealFresh(
        `${card.id}:${level}`,
        (d) => d.signature,
        () => deal(card.id, level, data),
      ).screens,
    [card.id, level, dealNonce, data],
  );
  if (failed)
    return <div role="alert">לא ניתן לטעון את המשחק. נסו לרענן את הדף.</div>;
  if (!data || !screens) return <div role="status">טוענים…</div>;
  return (
    <div
      className="world"
      key={[card.id, level, dealNonce, stage].join("-")}
      inert={props.solved}
    >
      {screens[stage]({ ...props, data, total: screens.length })}
      {props.solved && card.id === "RECYCLING" && (
        <div className="world-truck">
          <img src="/generated/art/object_truck.webp" alt="" width="96" />
        </div>
      )}
    </div>
  );
}
export default WorldEngine;
