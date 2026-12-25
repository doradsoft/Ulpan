import { getServerCatalog } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import type { MetadataRoute } from "next";

export const dynamic = "force-static";

const SITE_URL = process.env.NEXT_PUBLIC_SITE_URL || "https://ulpan.dorad.fyi";

export default function sitemap(): MetadataRoute.Sitemap {
  const catalog = getServerCatalog();
  const entries: MetadataRoute.Sitemap = [
    { url: `${SITE_URL}/`, changeFrequency: "weekly", priority: 1.0 },
    { url: `${SITE_URL}/privacy/`, changeFrequency: "monthly", priority: 0.4 },
    { url: `${SITE_URL}/credits/`, changeFrequency: "monthly", priority: 0.4 },
  ];

  for (const s of catalog.series) {
    const activeCount = s.games.filter((gid) =>
      IMPLEMENTED_GAME_IDS.has(gid),
    ).length;
    if (activeCount >= 2) {
      entries.push({
        url: `${SITE_URL}/series/${s.id.toLowerCase()}/`,
        changeFrequency: "weekly",
        priority: 0.8,
      });
    }
  }

  for (const c of catalog.cards) {
    if (IMPLEMENTED_GAME_IDS.has(c.id)) {
      entries.push({
        url: `${SITE_URL}/game/${c.id.toLowerCase()}/`,
        changeFrequency: "weekly",
        priority: 0.9,
      });
    }
  }

  return entries;
}
