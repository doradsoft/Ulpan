import {
  APP_STORE_URL,
  PLAY_URL,
  SITE_URL,
  gameAges,
  gameCategory,
  gamePath,
} from "@/core/seo";
import { getServerCatalog, getSiteDescription } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";

export const dynamic = "force-static";

export function GET() {
  const catalog = getServerCatalog();
  const cards = catalog.cards.filter((c) => IMPLEMENTED_GAME_IDS.has(c.id));
  const categories = [...new Set(catalog.topics.map((t) => t.category))];

  const lines = [
    "# אולפן · Ulpan",
    "",
    `> ${getSiteDescription()}`,
    "",
    `- [על אולפן](${SITE_URL}/about/): גילים, מחיר, פרטיות ואיפה משחקים`,
    `- [Google Play](${PLAY_URL}): אנדרואיד 8 ומעלה ומחשב, בישראל`,
    `- [App Store](${APP_STORE_URL}): אייפון ואייפד עם iOS 17 ומעלה, בישראל`,
    `- [מדיניות פרטיות ותנאי שימוש](${SITE_URL}/privacy/)`,
    ...categories.flatMap((category) => {
      const games = cards.filter((c) => gameCategory(c, catalog) === category);
      return games.length === 0
        ? []
        : [
            "",
            `## ${category}`,
            "",
            ...games.map(
              (c) =>
                `- [${c.title}](${SITE_URL}${gamePath(c)}): ${c.subtitle} (${gameAges(c, catalog.ages)})`,
            ),
          ];
    }),
  ];

  return new Response(`${lines.join("\n")}\n`, {
    headers: { "content-type": "text/plain; charset=utf-8" },
  });
}
