import { getServerCatalog, getServerStudyUnits } from "@/core/serverData";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";

export const dynamic = "force-static";

export function GET() {
  const catalog = getServerCatalog();
  const study = getServerStudyUnits();
  const cards = catalog.cards.filter((c) => IMPLEMENTED_GAME_IDS.has(c.id));

  const lines = [
    "# אולפן · Ulpan (DoradSoft)",
    "",
    "> משחקי למידה בעברית לילדים ולנוער — תורה, משנה, ירושלים, עברית, חשבון, הנדסה, מדעים, אנטומיה וגאוגרפיה. פועל בדפדפן ובאופליין עם קריינות עברית מקומית וללא פרסומות.",
    "",
    "## משחקים זמינים באתר",
    ...cards.map((c) => {
      const hasStudy = c.id in study ? " (כולל יחידת לימוד ומקורות)" : "";
      return `- [${c.title}](/game/${c.id.toLowerCase()}/): ${c.subtitle}${hasStudy}`;
    }),
  ];

  return new Response(lines.join("\n"), {
    headers: { "content-type": "text/plain; charset=utf-8" },
  });
}
