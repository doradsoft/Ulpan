"use client";

import { DealHistory } from "@/core/dealHistory";
import { languageCards } from "@/core/languages";
import { loadGeneratedJson } from "@/games/clientData";
import type { GameEngineProps } from "@/games/types";
import { useEffect, useState } from "react";
import { Room } from "./Room";
import { Shop } from "./Shop";
import { StoryBook } from "./StoryBook";
import { type AdventurePack, adventureDeal, opener } from "./deal";
import "./adventures.css";

export default function AdventureEngine(props: GameEngineProps) {
  const [pack, setPack] = useState<AdventurePack | null>();
  const lang = languageCards.get(props.card.id);
  useEffect(() => {
    let active = true;
    loadGeneratedJson<{ languages: AdventurePack[] }>("adventures.json")
      .then(({ languages }) => {
        if (active) setPack(languages.find((p) => p.id === lang?.id) ?? null);
      })
      .catch(() => {
        if (active) setPack(null);
      });
    return () => {
      active = false;
    };
  }, [lang]);
  if (!pack || pack.id !== lang?.id)
    return (
      <p>{pack === null ? "לא הצלחנו לטעון את השיעור" : "מכינים את השיעור…"}</p>
    );
  return (
    <Adventure
      key={`${props.card.id}:${props.level}:${props.dealNonce}`}
      {...props}
      pack={pack}
    />
  );
}

function Adventure(props: GameEngineProps & { pack: AdventurePack }) {
  const { pack, card, level, stage } = props;
  const [boards] = useState(() =>
    DealHistory.dealFresh(
      `${card.id}:${level}`,
      (rounds) => opener(rounds[0]),
      () => adventureDeal(pack, card.id, level),
    ),
  );
  const board = boards[stage];
  const shared = { ...props, total: boards.length };
  return (
    <div
      key={stage}
      className={`adventure adventure--${board.kind}`}
      data-drop-board
    >
      {board.kind === "room" ? (
        <Room {...shared} board={board} />
      ) : board.kind === "shop" ? (
        <Shop {...shared} board={board} />
      ) : (
        <StoryBook {...shared} board={board} />
      )}
    </div>
  );
}
