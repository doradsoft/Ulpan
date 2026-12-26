"use client";
import { DealHistory } from "@/core/dealHistory";
import type { GameEngineProps } from "@/games/types";
import { useMemo } from "react";
import { type Round, Stage } from "./mitzvot/Board";
import { mezuzah, tefillin } from "./mitzvot/DoorAndTefillin";
import { hanukkiah } from "./mitzvot/Hanukkiah";
import { signs } from "./mitzvot/Signs";
import { blessings, kitchen } from "./mitzvot/Table";
import { terumot } from "./mitzvot/Terumot";
import { tzitzit } from "./mitzvot/Tzitzit";
import "./mitzvot/boards.css";

export const mitzvotDeals: Record<string, (level: number) => Round[]> = {
  MEZUZAH: mezuzah,
  TZITZIT: tzitzit,
  TEFILLIN: tefillin,
  AFTER_BLESSING: blessings,
  KOSHER_KITCHEN: kitchen,
  KOSHER_SIGNS: signs,
  TERUMOT: terumot,
  HANUKKIAH: hanukkiah,
};
export function MitzvotEngine(game: GameEngineProps) {
  const {
    card: { id },
    level,
    stage,
    dealNonce,
  } = game;
  const rounds = useMemo(
    () =>
      DealHistory.dealFresh(
        `${id}:${level}`,
        (deal) => deal.map((r) => r.key ?? r.narration ?? r.question).join(";"),
        () => mitzvotDeals[id](level),
        6,
      ),
    [level, id, dealNonce],
  );
  return (
    <Stage
      key={`${id}:${level}:${stage}:${dealNonce}`}
      round={rounds[stage]}
      total={rounds.length}
      game={game}
    />
  );
}
export default MitzvotEngine;
