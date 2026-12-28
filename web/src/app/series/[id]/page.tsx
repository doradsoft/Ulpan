import { JsonLd } from "@/components/JsonLd";
import { pageMetadata, seriesJsonLd, seriesPath } from "@/core/seo";
import {
  getServerCatalog,
  getServerPicturesUnion,
  getServerVectorLogoStems,
} from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import type { Metadata } from "next";
import { notFound } from "next/navigation";
import { SeriesClient } from "./SeriesClient";

export const dynamicParams = false;

export function generateStaticParams() {
  const catalog = getServerCatalog();
  return catalog.series
    .filter(
      (s) => s.games.filter((g) => IMPLEMENTED_GAME_IDS.has(g)).length >= 2,
    )
    .map((s) => ({ id: s.id.toLowerCase() }));
}

export async function generateMetadata({
  params,
}: {
  params: Promise<{ id: string }>;
}): Promise<Metadata> {
  const { id } = await params;
  const catalog = getServerCatalog();
  const series = catalog.series.find(
    (s) => s.id.toLowerCase() === id.toLowerCase(),
  );
  if (!series) return {};
  const games = series.games.filter((g) => IMPLEMENTED_GAME_IDS.has(g)).length;
  return pageMetadata({
    title: `${series.title}: סדרת משחקי למידה`,
    description: `${series.subtitle}. סדרה של ${games} משחקי למידה בעברית עם קריינות, בלי הרשמה ובלי פרסומות.`,
    path: seriesPath(series),
    image: `/og/series_${series.id.toLowerCase()}.jpg`,
  });
}

export default async function SeriesPage({
  params,
}: {
  params: Promise<{ id: string }>;
}) {
  const { id } = await params;
  const catalog = getServerCatalog();
  const series = catalog.series.find(
    (s) => s.id.toLowerCase() === id.toLowerCase(),
  );
  if (!series) notFound();

  const cards = series.games
    .filter((g) => IMPLEMENTED_GAME_IDS.has(g))
    .flatMap((g) => catalog.cards.filter((c) => c.id === g));

  return (
    <>
      <JsonLd data={seriesJsonLd(series, cards)} />
      <SeriesClient
        series={series}
        catalog={catalog}
        picturesUnion={getServerPicturesUnion()}
        vectorStems={getServerVectorLogoStems()}
      />
    </>
  );
}
