import { SITE_URL } from "@/core/seo";
import { getServerCatalog } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import type { MetadataRoute } from "next";

export const dynamic = "force-static";

export default function sitemap(): MetadataRoute.Sitemap {
  const catalog = getServerCatalog();
  const entries: MetadataRoute.Sitemap = [
    { url: `${SITE_URL}/` },
    { url: `${SITE_URL}/about/` },
    { url: `${SITE_URL}/privacy/` },
    { url: `${SITE_URL}/credits/` },
  ];

  for (const s of catalog.series) {
    const activeCount = s.games.filter((gid) =>
      IMPLEMENTED_GAME_IDS.has(gid),
    ).length;
    if (activeCount >= 2) {
      entries.push({
        url: `${SITE_URL}/series/${s.id.toLowerCase()}/`,
      });
    }
  }

  for (const c of catalog.cards) {
    if (IMPLEMENTED_GAME_IDS.has(c.id)) {
      entries.push({
        url: `${SITE_URL}/game/${c.id.toLowerCase()}/`,
      });
    }
  }

  return entries;
}
