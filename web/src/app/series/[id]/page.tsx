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
  return {
    title: series.title,
    description: `${series.title} — ${series.subtitle}`,
  };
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

  return (
    <SeriesClient
      series={series}
      catalog={catalog}
      picturesUnion={getServerPicturesUnion()}
      vectorStems={getServerVectorLogoStems()}
    />
  );
}
