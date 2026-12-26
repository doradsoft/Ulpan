"use client";

import { ArtImage, registerVectorLogoStems } from "@/components/ArtImage";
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
    router.push("/");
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

  return (
    <main className="home-container" data-testid={`series-screen-${series.id}`}>
      <header
        style={{
          display: "flex",
          flexWrap: "wrap",
          alignItems: "center",
          justifyContent: "space-between",
          gap: 12,
          background: `#${series.fill}`,
          border: `2px solid #${series.edge}`,
          borderRadius: 24,
          padding: "14px 18px",
        }}
      >
        <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
          <ArtImage
            stem={series.art}
            vectorStems={vectorSet}
            className="library-card-art"
          />
          <div>
            <div
              style={{
                fontSize: "0.9rem",
                fontWeight: 800,
                color: "var(--teal)",
              }}
            >
              סדרת משחקים · {matchingGames.length} משחקים
            </div>
            <h1
              style={{
                margin: "2px 0",
                fontSize: "clamp(1.4rem, 4.5vw, 2rem)",
              }}
            >
              {series.title}
            </h1>
            <p style={{ margin: 0, fontSize: "1rem" }}>{series.subtitle}</p>
          </div>
        </div>
        <div style={{ display: "flex", flexWrap: "wrap", gap: 8 }}>
          {nextUnplayed && (
            <button
              type="button"
              className="chip-btn chip-btn--active"
              data-testid="series-play-next"
              onClick={() => openGame(nextUnplayed)}
            >
              {playedIds.has(nextUnplayed.id)
                ? "שחקו מהתחלה"
                : `המשחק הבא: ${nextUnplayed.title}`}
            </button>
          )}
          <button
            type="button"
            className="chip-btn"
            data-testid="series-back"
            onClick={goHome}
          >
            חזרה לבית
          </button>
        </div>
      </header>

      <section
        style={{
          display: "grid",
          gridTemplateColumns:
            "repeat(auto-fill, minmax(min(100%, 210px), 1fr))",
          gap: 14,
          marginTop: 8,
        }}
      >
        {matchingGames.map((c, idx) => (
          <Link
            key={c.id}
            href={`/game/${c.id.toLowerCase()}/`}
            className="library-card"
            data-testid={`series-item-${c.id}`}
            style={
              {
                width: "100%",
                "--card-fill": `#${c.fill}`,
                "--card-edge": `#${c.edge}`,
              } as React.CSSProperties
            }
            onClick={(e) => {
              e.preventDefault();
              openGame(c);
            }}
          >
            <span className="series-count-badge">שלב {idx + 1}</span>
            {playedIds.has(c.id) && (
              <span className="played-badge" title="שוחק בסבב זה">
                ✓
              </span>
            )}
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
        ))}
      </section>
    </main>
  );
}
