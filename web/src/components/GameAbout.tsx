import { gameAges, gamePath, seriesPath } from "@/core/seo";
import type {
  CardMeta,
  CatalogData,
  SeriesMeta,
  StudyUnitEntry,
} from "@/core/types";
import Link from "next/link";

/** For parents, teachers and search engines. It stays closed below the board, away from the player. */
export function GameAbout({
  card,
  catalog,
  series,
  related,
  study,
}: {
  card: CardMeta;
  catalog: CatalogData;
  series: SeriesMeta | undefined;
  related: CardMeta[];
  study: StudyUnitEntry | null;
}) {
  const topics = catalog.topics.filter((t) => card.topics.includes(t.id));
  return (
    <details className="game-about selectable-prose" data-testid="game-about">
      <summary>על המשחק</summary>
      <p>{card.subtitle}</p>
      <p>
        מתאים {gameAges(card, catalog.ages)}. נושאים:{" "}
        {topics.map((t) => t.name).join(", ")}.
      </p>
      {study && (
        <>
          <h2>{study.title}</h2>
          <p>{study.explanation}</p>
          {study.passages.map((p) => (
            <blockquote key={p.source + p.text}>
              ״{p.text}״ <cite>{p.source}</cite>
            </blockquote>
          ))}
          <h3>{study.diagram}</h3>
          {study.cards && (
            <dl>
              {study.cards.map((c, i) => (
                <div key={`${c.title}-${i}`}>
                  <dt>{c.subtitle ? `${c.title} · ${c.subtitle}` : c.title}</dt>
                  <dd>{c.detail}</dd>
                </div>
              ))}
            </dl>
          )}
          {study.details?.map((d) => (
            <p key={d}>{d}</p>
          ))}
          {study.caption && <p>{study.caption}</p>}
        </>
      )}
      <h2>עוד משחקים</h2>
      <ul>
        {series && (
          <li>
            <Link href={seriesPath(series)} prefetch={false}>
              כל הסדרה: {series.title}
            </Link>
          </li>
        )}
        {related.map((c) => (
          <li key={c.id}>
            <Link href={gamePath(c)} prefetch={false}>
              {c.title}
            </Link>
          </li>
        ))}
        <li>
          <Link href="/about/" prefetch={false}>
            על אולפן וכל המשחקים
          </Link>
        </li>
      </ul>
    </details>
  );
}
