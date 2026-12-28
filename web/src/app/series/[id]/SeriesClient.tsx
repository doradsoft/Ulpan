"use client";

import { ArtImage, registerVectorLogoStems } from "@/components/ArtImage";
import { HomeButton } from "@/components/NativeControls";
import { visit } from "@/core/analytics";
import { type PictureCalendarUnion, filterEligibleCards } from "@/core/catalog";
import { useUlpanSession } from "@/core/sessionContext";
import type { CardMeta, CatalogData, SeriesMeta } from "@/core/types";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import { unlockWebAudio } from "@/speech/WebBoardReader";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useMemo } from "react";

export function SeriesClient({
  series,
  catalog,
  picturesUnion,
  vectorStems,
}: {
  series: SeriesMeta;
  catalog: CatalogData;
  picturesUnion: PictureCalendarUnion;
  vectorStems: string[];
}) {
  const router = useRouter();
  const { filter, today, playedIds, setReturnSeriesId } = useUlpanSession();

  const vectorSet = useMemo(() => {
    registerVectorLogoStems(vectorStems);
    return new Set(vectorStems);
  }, [vectorStems]);

  const matchingGames = useMemo(() => {
    const eligible = new Map(
      filterEligibleCards(
        catalog,
        filter,
        today,
        picturesUnion,
        IMPLEMENTED_GAME_IDS,
      ).map((c) => [c.id, c]),
    );
    const filtered = series.games
      .map((gid) => eligible.get(gid))
      .filter((c): c is CardMeta => Boolean(c));
    if (filtered.length >= 2) return filtered;
    // Fallback when entered directly via deep link regardless of active Home filter
    return series.games
      .filter((gid) => IMPLEMENTED_GAME_IDS.has(gid))
      .map((gid) => catalog.cards.find((c) => c.id === gid))
      .filter((c): c is CardMeta => Boolean(c));
  }, [catalog, filter, picturesUnion, series.games, today]);

  useEffect(() => visit().library(series.id), [series.id]);

  const goHome = useCallback(() => {
    setReturnSeriesId(null);
    router.push("/", { scroll: false });
  }, [router, setReturnSeriesId]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        goHome();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [goHome]);

  const openGame = (card: CardMeta) => {
    unlockWebAudio();
    setReturnSeriesId(series.id);
    visit().opening("series");
    router.push(`/game/${card.id.toLowerCase()}/`);
  };

  const nextUnplayed =
    matchingGames.find((g) => !playedIds.has(g.id)) ?? matchingGames[0];

  const done = matchingGames.filter((c) => playedIds.has(c.id)).length;
  return (
    <main
      className="home-container series-screen"
      data-testid={`series-screen-${series.id}`}
    >
      <header className="series-header">
        <HomeButton onClick={goHome} series />
        <div>
          <h1>{series.title}</h1>
          <p>{series.subtitle}</p>
        </div>
        <ArtImage
          stem={series.art}
          vectorStems={vectorSet}
          className="series-logo"
          eager
        />
      </header>
      <div
        className="series-progress"
        data-testid="series-progress"
        style={{
          background: `#${series.fill}`,
          borderColor: `#${series.edge}`,
        }}
      >
        {matchingGames.length} משחקים פתוחים בסדרה · שיחקתם {done} מתוך{" "}
        {matchingGames.length}
        <div aria-hidden="true">
          {matchingGames.map((c) => (
            <span
              key={c.id}
              data-played={playedIds.has(c.id)}
              data-next={c === nextUnplayed}
            />
          ))}
        </div>
      </div>
      {nextUnplayed && (
        <button
          type="button"
          className="series-play"
          data-testid="series-play-next"
          onClick={() => openGame(nextUnplayed)}
        >
          {done === 0
            ? "התחילו בסדרה"
            : done < matchingGames.length
              ? "המשיכו למשחק הבא"
              : "שחקו שוב"}
          : {nextUnplayed.title}
        </button>
      )}
      <section className="series-grid">
        {matchingGames.map((c, idx) => {
          const played = playedIds.has(c.id);
          const next = c === nextUnplayed && done > 0 && !played;
          return (
            <Link
              key={c.id}
              href={`/game/${c.id.toLowerCase()}/`}
              className="library-card"
              data-testid={`series-item-${c.id}`}
              style={
                {
                  "--card-fill": `#${c.fill}`,
                  "--card-edge": `#${c.edge}`,
                } as React.CSSProperties
              }
              onNavigate={(e) => {
                e.preventDefault();
                openGame(c);
              }}
            >
              <span className="series-order" data-played={played}>
                <span aria-label={played ? "שיחקתם" : undefined}>
                  {played ? "✓" : idx + 1}
                </span>
                {next && <strong>הבא</strong>}
              </span>
              <ArtImage
                stem={c.art}
                vectorStems={vectorSet}
                className="library-card-art"
              />
              <div>
                <h2 className="library-card-title">{c.title}</h2>
                <p className="library-card-subtitle">{c.subtitle}</p>
              </div>
            </Link>
          );
        })}
      </section>
    </main>
  );
}
