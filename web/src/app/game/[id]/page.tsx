import { GameAbout } from "@/components/GameAbout";
import { JsonLd } from "@/components/JsonLd";
import {
  gameDescription,
  gameJsonLd,
  gamePath,
  gameTitle,
  pageMetadata,
} from "@/core/seo";
import { getServerCatalog, getServerStudyUnits } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { GameShellClient } from "./GameShellClient";

export const dynamicParams = false;

export function generateStaticParams() {
  const catalog = getServerCatalog();
  return catalog.cards
    .filter((c) => IMPLEMENTED_GAME_IDS.has(c.id))
    .map((c) => ({ id: c.id.toLowerCase() }));
}

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}): Promise<Metadata> {
  const { id } = await params;
  const catalog = getServerCatalog();
  const card = catalog.cards.find(
    (c) => c.id.toLowerCase() === id.toLowerCase(),
  );
  if (!card) return {};
  return pageMetadata({
    title: gameTitle(card, catalog),
    description: gameDescription(card, catalog),
    path: gamePath(card),
    image: `/og/${card.id.toLowerCase()}.jpg`,
  });
}

export default async function GamePage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const catalog = getServerCatalog();
  const card = catalog.cards.find(
    (c) => c.id.toLowerCase() === id.toLowerCase(),
  );
  if (!card || !IMPLEMENTED_GAME_IDS.has(card.id)) notFound();

  const studyUnits = getServerStudyUnits();
  const studyUnit = studyUnits[card.id] ?? null;

  const playable = catalog.cards.filter(
    (c) => IMPLEMENTED_GAME_IDS.has(c.id) && c.id !== card.id,
  );
  const series = catalog.series.find((s) => s.games.includes(card.id));
  // The rest of the series first, then games on the same main topic.
  const related = [
    ...playable.filter((c) => series?.games.includes(c.id)),
    ...playable.filter(
      (c) => !series?.games.includes(c.id) && c.topics.includes(card.topics[0]),
    ),
  ].slice(0, 8);

  return (
    <>
      <JsonLd data={gameJsonLd(card, catalog, series)} />
      <GameShellClient card={card} ages={catalog.ages} studyUnit={studyUnit} />
      <GameAbout
        card={card}
        catalog={catalog}
        series={series}
        related={related}
        study={studyUnit}
      />
    </>
  );
}
