"use client";

import { ArtImage, registerVectorLogoStems } from "@/components/ArtImage";
import { FilterDialog, LanguagePicker } from "@/components/FilterDialog";
import { GameSearch } from "@/components/GameSearch";
import {
  InfoDialog,
  OfflinePackDialog,
} from "@/components/InfoAndOfflineModals";
import { AgeOptions } from "@/components/NativeControls";
import { visit } from "@/core/analytics";
import {
  DEFAULT_FILTER,
  type PictureCalendarUnion,
  buildHomeSections,
  computeCarouselLayout,
  filterEligibleCards,
} from "@/core/catalog";
import { DealHistory } from "@/core/dealHistory";
import { FIRST_COPYRIGHT_YEAR, copyrightYears } from "@/core/hebrewCalendar";
import { hasLanguageLessons } from "@/core/languages";
import { useCurrentRelease } from "@/core/release";
import { useUlpanSession } from "@/core/sessionContext";
import type {
  CardMeta,
  CatalogData,
  LibraryRowItem,
  SeriesMeta,
  TopicMeta,
} from "@/core/types";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import { unlockWebAudio } from "@/speech/WebBoardReader";
import Link from "next/link";
import { useRouter } from "next/navigation";
import {
  useCallback,
  useEffect,
  useLayoutEffect,
  useMemo,
  useRef,
  useState,
  useSyncExternalStore,
} from "react";

function TopicCarousel({
  topic,
  paused,
  items,
  vectorSet,
  playedIds,
  savedPage,
  onSavePage,
  onOpenGame,
  onOpenSeries,
}: {
  topic: TopicMeta;
  paused: boolean;
  items: LibraryRowItem[];
  vectorSet: ReadonlySet<string>;
  playedIds: ReadonlySet<string>;
  savedPage: number;
  onSavePage: (topicId: string, page: number) => void;
  onOpenGame: (card: CardMeta) => void;
  onOpenSeries: (series: SeriesMeta) => void;
}) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const trackRef = useRef<HTMLDivElement>(null);
  const [layout, setLayout] = useState({ width: 880, wide: true });
  const [dragging, setDragging] = useState(false);
  const [hovering, setHovering] = useState(false);
  const [focused, setFocused] = useState(false);

  useLayoutEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const update = () =>
      setLayout({ width: el.clientWidth, wide: window.innerWidth >= 820 });
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const { gap, slots, cardWidth } = computeCarouselLayout(
    layout.width,
    layout.wide,
  );
  const lastStart = Math.max(0, items.length - slots);
  const activePage = Math.min(savedPage, lastStart);

  const stride = cardWidth + gap;

  // Restore the saved starting card when the library mounts or the device rotates.
  useLayoutEffect(() => {
    if (trackRef.current) trackRef.current.scrollLeft = -activePage * stride;
  }, [stride, lastStart]);

  const goToPage = useCallback(
    (page: number) => {
      onSavePage(topic.id, page);
      trackRef.current?.scrollTo({
        left: -page * stride,
        behavior: window.matchMedia("(prefers-reduced-motion: reduce)").matches
          ? "instant"
          : "smooth",
      });
    },
    [onSavePage, topic.id, stride],
  );

  useEffect(() => {
    const track = trackRef.current;
    if (!track || lastStart === 0) return;
    let timeout: number;
    const onScroll = () => {
      window.clearTimeout(timeout);
      timeout = window.setTimeout(() => {
        onSavePage(
          topic.id,
          Math.min(lastStart, Math.round(Math.abs(track.scrollLeft) / stride)),
        );
      }, 150);
    };
    track.addEventListener("scroll", onScroll);
    return () => {
      track.removeEventListener("scroll", onScroll);
      window.clearTimeout(timeout);
    };
  }, [lastStart, stride, topic.id, onSavePage]);

  useEffect(() => {
    if (lastStart <= 0 || hovering || focused || dragging || paused) return;
    const reduced = window.matchMedia("(prefers-reduced-motion: reduce)");
    const timer = window.setInterval(() => {
      if (!document.hidden && !reduced.matches && document.hasFocus()) {
        goToPage((activePage + 1) % (lastStart + 1));
      }
    }, 8500);
    return () => window.clearInterval(timer);
  }, [activePage, focused, hovering, dragging, paused, lastStart, goToPage]);

  const buttonCount = lastStart + 1;
  const buttonsThatFit = Math.max(1, Math.floor(layout.width / 40));
  const buttonRows = Math.ceil(buttonCount / buttonsThatFit);
  const maxPerRow = Math.ceil(buttonCount / buttonRows);

  return (
    <div
      ref={containerRef}
      className="carousel-block"
      data-testid={`carousel-${topic.id}`}
      onPointerEnter={(e) => setHovering(e.pointerType === "mouse")}
      onPointerDown={() => setDragging(true)}
      onPointerUp={() => setDragging(false)}
      onPointerCancel={() => setDragging(false)}
      onPointerLeave={() => {
        setHovering(false);
        setDragging(false);
      }}
      onFocus={() => setFocused(true)}
      onBlur={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget as Node | null)) {
          setFocused(false);
        }
      }}
    >
      <div className="carousel-header">
        <h3 className="carousel-title">{topic.name}</h3>
        {lastStart > 0 && (
          <div
            className="carousel-dots"
            style={
              buttonRows > 1
                ? {
                    width: "100%",
                    maxWidth: `${maxPerRow * 40}px`,
                    marginInline: "auto",
                  }
                : undefined
            }
          >
            {Array.from({ length: buttonCount }, (_, idx) => (
              <button
                key={idx}
                type="button"
                className="page-dot-btn"
                aria-label={`${topic.name} עמוד ${idx + 1} מתוך ${buttonCount}`}
                aria-current={idx === activePage ? "true" : undefined}
                onClick={() => goToPage(idx)}
              >
                <span className="page-dot-pill" />
              </button>
            ))}
          </div>
        )}
      </div>

      <div
        ref={trackRef}
        className="carousel-track"
        style={{ "--carousel-gap": `${gap}px` } as React.CSSProperties}
      >
        {items.map((item) => {
          if (item.kind === "series") {
            const s = item.series;
            const playedInSeries = item.matchingGames.filter((g) =>
              playedIds.has(g.id),
            ).length;
            return (
              <Link
                key={`series-${s.id}`}
                href={`/series/${s.id.toLowerCase()}/`}
                className="library-card library-card--series"
                data-testid={`series-card-${s.id}`}
                style={
                  {
                    width: `${cardWidth}px`,
                    "--card-fill": `#${s.fill}`,
                    "--card-edge": `#${s.edge}`,
                  } as React.CSSProperties
                }
                prefetch={false}
                onNavigate={(e) => {
                  e.preventDefault();
                  onOpenSeries(s);
                }}
              >
                <span className="series-count-badge">
                  סדרה ·{" "}
                  {playedInSeries > 0 ? (
                    <bdi dir="ltr">
                      {playedInSeries}/{item.matchingGames.length}
                    </bdi>
                  ) : (
                    `${item.matchingGames.length} משחקים`
                  )}
                </span>
                <ArtImage
                  stem={s.art}
                  className="library-card-art"
                  vectorStems={vectorSet}
                />
                <div>
                  <h4 className="library-card-title">{s.title}</h4>
                  <p className="library-card-subtitle">{s.subtitle}</p>
                </div>
              </Link>
            );
          }

          const c = item.card;
          return (
            <Link
              key={c.id}
              href={`/game/${c.id.toLowerCase()}/`}
              className="library-card"
              data-testid={`game-card-${c.id}`}
              style={
                {
                  width: `${cardWidth}px`,
                  "--card-fill": `#${c.fill}`,
                  "--card-edge": `#${c.edge}`,
                } as React.CSSProperties
              }
              prefetch={false}
              onNavigate={(e) => {
                e.preventDefault();
                onOpenGame(c);
              }}
            >
              <ArtImage
                stem={c.art}
                className="library-card-art"
                vectorStems={vectorSet}
              />
              <div>
                <h4 className="library-card-title">{c.title}</h4>
                <p className="library-card-subtitle">{c.subtitle}</p>
              </div>
            </Link>
          );
        })}
      </div>
    </div>
  );
}

export function HomeClient({
  catalog,
  hebrewLabels,
  picturesUnion,
  vectorStems,
  creditsSections,
  privacySections,
}: {
  catalog: CatalogData;
  hebrewLabels: Record<string, string>;
  picturesUnion: PictureCalendarUnion;
  vectorStems: string[];
  creditsSections: Array<{ title: string; text: string }>;
  privacySections: Array<{ heading: string; paragraphs: string[] }>;
}) {
  const router = useRouter();
  const {
    filter,
    setFilter,
    today,
    playedIds,
    carouselPages,
    setCarouselPage,
    searchReturn,
    homeScrollY,
    setHomeScrollY,
    setReturnSeriesId,
  } = useUlpanSession();
  // The exported page may be older than the current Hebrew year.
  const hebrewYear = useSyncExternalStore(
    () => () => {},
    () => today.year,
    () => FIRST_COPYRIGHT_YEAR,
  );

  const [choosingCategories, setChoosingCategories] = useState(false);
  const [searchY, setSearchY] = useState<number | null>(
    searchReturn ? homeScrollY : null,
  );
  const [infoModal, setInfoModal] = useState<
    "credits" | "privacy" | "offline" | null
  >(null);

  useCurrentRelease(
    !choosingCategories && searchY === null && infoModal === null,
  );

  const vectorSet = useMemo(() => {
    registerVectorLogoStems(vectorStems);
    return new Set(vectorStems);
  }, [vectorStems]);

  useEffect(() => visit().library(null), []);

  // Restore vertical scroll position on return to Home (spec.md)
  useLayoutEffect(() => {
    window.scrollTo({ top: homeScrollY, behavior: "instant" });
  }, []);

  const eligibleCards = useMemo(
    () =>
      filterEligibleCards(
        catalog,
        filter,
        today,
        picturesUnion,
        IMPLEMENTED_GAME_IDS,
      ),
    [catalog, filter, picturesUnion, today],
  );

  const sections = useMemo(
    () => buildHomeSections(catalog, eligibleCards, filter),
    [catalog, eligibleCards, filter],
  );

  const navigateFromHome = useCallback(
    (path: string, fromSeries: string | null) => {
      unlockWebAudio();
      setHomeScrollY(searchY ?? window.scrollY);
      setReturnSeriesId(fromSeries);
      // Keep the overlay in history. Back from the game returns to the search,
      // and a second Back dismisses it without leaving the library.
      router.push(path);
    },
    [router, searchY, setHomeScrollY, setReturnSeriesId],
  );

  function openGame(card: CardMeta) {
    navigateFromHome(`/game/${card.id.toLowerCase()}/`, null);
    visit().opening("home");
  }

  const playRandom = useCallback(() => {
    const chosen = DealHistory.pickRandomGame(eligibleCards);
    if (chosen) {
      navigateFromHome(`/game/${chosen.id.toLowerCase()}/`, null);
      visit().opening("random");
    }
  }, [eligibleCards, navigateFromHome]);

  // Home keyboard rule: Enter starts random play ONLY when focus is on body/non-control;
  // letter/number/F-keys never launch a specific lesson (spec.md).
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (choosingCategories || infoModal !== null || searchY !== null) return;
      if (e.key !== "Enter") return;
      const active = document.activeElement;
      if (!active || active === document.body) {
        e.preventDefault();
        playRandom();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choosingCategories, infoModal, searchY, playRandom]);

  const selectedNames = [
    ...new Set(catalog.topics.map((t) => t.category)),
  ].flatMap((category) => {
    const topics = catalog.topics.filter((t) => t.category === category);
    const chosen = topics.filter((t) => filter.selectedTopics.includes(t.id));
    return chosen.length === topics.length
      ? [category]
      : chosen.map((t) => t.name);
  });

  return (
    <main className="home-container" data-testid="library">
      <header className="home-hero">
        <div className="home-brand">
          <img src="/generated/art/ulpan.webp" alt="" />
          <h1>אולפן</h1>
          <GameSearch
            cards={eligibleCards}
            vectorSet={vectorSet}
            searchY={searchY}
            setSearchY={setSearchY}
            onOpenGame={openGame}
          />
        </div>
        <img
          src="/generated/art/landscape.webp"
          alt=""
          className="home-landscape-img"
          fetchPriority="high"
        />
        <button
          type="button"
          className="play-random-btn"
          data-testid="play-random"
          disabled={eligibleCards.length === 0}
          onClick={playRandom}
        >
          <svg viewBox="0 0 32 32" aria-hidden="true">
            <circle cx="16" cy="16" r="16" fill="var(--gold)" />
            <path d="M12 8L24 16L12 24Z" fill="var(--ink)" />
          </svg>
          משחקים
        </button>
        <nav className="native-links" aria-label="הורדת אולפן">
          <a
            href="https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw"
            target="_blank"
            rel="noopener noreferrer"
            aria-label="אולפן ב־Google Play לאנדרואיד ולמחשב"
          >
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
              <path d="M3 2.1v19.8L13 12zM4.4 1.2l9.7 9.7 3-3L5.6 1.4q-.6-.4-1.2-.2M4.4 22.8l9.7-9.7 3 3-11.5 6.5q-.6.4-1.2.2M15.2 12l3.2 3.2 3.2-1.8q1.6-1.4 0-2.8l-3.2-1.8z" />
            </svg>
            <bdi>Google Play</bdi>
          </a>
          <a
            href="https://apps.apple.com/il/app/id6849685047"
            target="_blank"
            rel="noopener noreferrer"
            aria-label="אולפן ב־App Store לאייפון ולאייפד"
          >
            <svg aria-hidden="true" viewBox="0 0 24 24" fill="currentColor">
              <path d="M16.9 1c.2 2.4-1.9 5.1-4.5 5.1C12.2 3.8 14.4 1.2 16.9 1ZM20.8 8.5c-4 2.5-3.4 7.1.5 8.7-1.1 3-3.1 5.8-5 5.8-1.4 0-2.2-.9-4-.9s-2.6.9-3.9.9c-2.7-.1-6.1-6-6.1-10.5 0-3.8 2.5-6.3 5.6-6.3 1.6 0 3 .9 4.2.9s2.8-1 4.5-1c1.8 0 3.2.9 4.2 2.4Z" />
            </svg>
            <bdi>App Store</bdi>
          </a>
        </nav>
      </header>

      <section className="filter-bar" aria-label="סינון משחקים">
        <div className="filter-top-row">
          <label>
            <input
              type="checkbox"
              data-testid="filter-seasonal"
              checked={filter.seasonal}
              onChange={() =>
                setFilter((f) => ({ ...f, seasonal: !f.seasonal }))
              }
            />
            מעגל השנה
          </label>
          <label>
            <input
              type="checkbox"
              data-testid="filter-categories"
              checked={selectedNames.length > 0}
              onChange={() =>
                selectedNames.length
                  ? setFilter((f) => ({ ...f, selectedTopics: [] }))
                  : setChoosingCategories(true)
              }
            />
            קטגוריות נבחרות
          </label>
        </div>
        {selectedNames.length > 0 && (
          <button
            className="edit-topics"
            type="button"
            onClick={() => setChoosingCategories(true)}
          >
            {selectedNames.join(" · ")} <strong>לשינוי ›</strong>
          </button>
        )}
        <AgeOptions
          ages={catalog.ages}
          level={filter.age}
          choose={(age) => setFilter((f) => ({ ...f, age }))}
        />
      </section>

      {/* Hebrew Calendar Summary */}
      {filter.seasonal && (
        <div className="calendar-summary" data-testid="calendar-summary">
          {today.formatSummary(hebrewLabels)}
        </div>
      )}

      {/* Empty Filter State */}
      {sections.length === 0 ? (
        <section
          style={{
            padding: "28px 16px",
            textAlign: "center",
            display: "flex",
            flexDirection: "column",
            alignItems: "center",
            gap: 14,
          }}
          data-testid="empty-filters"
        >
          <p style={{ margin: 0, fontSize: "1.22rem", fontWeight: 700 }}>
            אין משחקים מתאימים לבחירה הזו
          </p>
          <button
            type="button"
            className="chip-btn chip-btn--active"
            onClick={() => setFilter(DEFAULT_FILTER)}
          >
            להצגת כל המשחקים
          </button>
        </section>
      ) : (
        sections.map((section) => (
          <section key={section.category}>
            <div className="subject-heading">
              <h2>{section.category}</h2>
              <div className="subject-heading-rule" />
            </div>
            <div
              style={{
                display: "flex",
                flexDirection: "column",
                gap: 8,
                marginTop: 8,
              }}
            >
              {section.category === "לימוד שפות" && (
                <>
                  <LanguagePicker
                    value={filter.languages}
                    onChange={(languages) =>
                      setFilter((f) => ({ ...f, languages }))
                    }
                  />
                  {section.rows.length === 0 &&
                    hasLanguageLessons(filter.languages) && (
                      <p className="language-availability">
                        אין משחקי שפות שמתאימים לסינון הנוכחי.
                        <button
                          type="button"
                          className="chip-btn"
                          onClick={() => setFilter(DEFAULT_FILTER)}
                        >
                          להצגת כל המשחקים
                        </button>
                      </p>
                    )}
                </>
              )}
              {section.rows.map(({ topic, items }) => (
                <TopicCarousel
                  key={topic.id}
                  paused={
                    choosingCategories || infoModal !== null || searchY !== null
                  }
                  topic={topic}
                  items={items}
                  vectorSet={vectorSet}
                  playedIds={playedIds}
                  savedPage={carouselPages[topic.id] ?? 0}
                  onSavePage={setCarouselPage}
                  onOpenGame={openGame}
                  onOpenSeries={(series) =>
                    navigateFromHome(
                      `/series/${series.id.toLowerCase()}/`,
                      series.id,
                    )
                  }
                />
              ))}
            </div>
          </section>
        ))
      )}

      {/* Footer Info & Offline Pack Links */}
      <footer
        style={{
          marginTop: 18,
          paddingTop: 12,
          borderTop: "1.5px solid var(--border-warm)",
          display: "flex",
          flexWrap: "wrap",
          justifyContent: "center",
          gap: "8px 18px",
        }}
      >
        <Link href="/about/" className="chip-btn" prefetch={false}>
          על אולפן
        </Link>
        <button
          type="button"
          className="chip-btn"
          data-testid="open-credits"
          onClick={() => setInfoModal("credits")}
        >
          מקורות וקריינות
        </button>
        <button
          type="button"
          className="chip-btn"
          data-testid="open-privacy"
          onClick={() => setInfoModal("privacy")}
        >
          מדיניות פרטיות ותנאי שימוש
        </button>
        <button
          type="button"
          className="chip-btn"
          data-testid="open-offline"
          onClick={() => setInfoModal("offline")}
        >
          שמירה למשחק אופליין
        </button>
        <small className="publisher-credit" dir="ltr" lang="en">
          ©{" "}
          <bdi dir="rtl" lang="he">
            {copyrightYears(hebrewYear)}
          </bdi>{" "}
          <a
            href="https://dorad.fyi/"
            target="_blank"
            rel="noopener noreferrer"
          >
            DoradSoft
          </a>
          <span aria-hidden="true"> · </span>
          <a
            href="https://github.com/doradsoft/Ulpan"
            target="_blank"
            rel="noopener noreferrer"
          >
            GitHub
          </a>
        </small>
      </footer>

      {choosingCategories && (
        <FilterDialog
          catalog={catalog}
          filter={filter}
          today={today}
          picturesUnion={picturesUnion}
          implementedIds={IMPLEMENTED_GAME_IDS}
          onClose={() => setChoosingCategories(false)}
          onApply={(next) => {
            setFilter(next);
            setChoosingCategories(false);
          }}
        />
      )}

      {infoModal === "credits" && (
        <InfoDialog
          title="מקורות וקריינות"
          creditsSections={creditsSections}
          onClose={() => setInfoModal(null)}
        />
      )}
      {infoModal === "privacy" && (
        <InfoDialog
          title="מדיניות פרטיות ותנאי שימוש"
          privacySections={privacySections}
          onClose={() => setInfoModal(null)}
        />
      )}
      {infoModal === "offline" && (
        <OfflinePackDialog onClose={() => setInfoModal(null)} />
      )}
    </main>
  );
}
