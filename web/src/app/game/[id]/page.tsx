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
  return {
    title: card.title,
    description: `${card.title} — ${card.subtitle}. משחק למידה בעברית באולפן.`,
    openGraph: {
      title: `${card.title} | אולפן · Ulpan`,
      description: card.subtitle,
    },
  };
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

  const gameJsonLd = {
    "@context": "https://schema.org",
    "@type": "LearningResource",
    name: card.title,
    description: card.subtitle,
    inLanguage: "he",
    learningResourceType: "EducationalGame",
  };

  return (
    <>
      <script
        type="application/ld+json"
        // biome-ignore lint/security/noDangerouslySetInnerHtml: deterministic static JSON-LD
        dangerouslySetInnerHTML={{ __html: JSON.stringify(gameJsonLd) }}
      />
      <GameShellClient card={card} ages={catalog.ages} studyUnit={studyUnit} />
    </>
  );
}
