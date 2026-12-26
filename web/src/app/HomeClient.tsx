"use client";

import { ArtImage, registerVectorLogoStems } from "@/components/ArtImage";
import { FilterDialog, LanguagePicker } from "@/components/FilterDialog";
import {
  InfoDialog,
  OfflinePackDialog,
} from "@/components/InfoAndOfflineModals";
import { visit } from "@/core/analytics";
import {
  DEFAULT_FILTER,
  type PictureCalendarUnion,
  buildHomeSections,
  computeCarouselLayout,
  filterEligibleCards,
} from "@/core/catalog";
import { DealHistory } from "@/core/dealHistory";
import { useUlpanSession } from "@/core/sessionContext";
import type {
  CardMeta,
  CatalogData,
  Level,
  LibraryRowItem,
  SeriesMeta,
  TopicMeta,
} from "@/core/types";
import { IMPLEMENTED_GAME_IDS } from "@/games/registry";
import { unlockWebAudio } from "@/speech/WebBoardReader";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";

function TopicCarousel({
  topic,
  items,
  vectorSet,
  playedIds,
  savedPage,
  onSavePage,
  onOpenGame,
  onOpenSeries,
}: {
  topic: TopicMeta;
  items: LibraryRowItem[];
  vectorSet: ReadonlySet<string>;
  playedIds: ReadonlySet<string>;
  savedPage: number;
  onSavePage: (topicId: string, page: number) => void;
  onOpenGame: (card: CardMeta) => void;
  onOpenSeries: (series: SeriesMeta) => void;
}) {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const [usableWidth, setUsableWidth] = useState(880);
  const [hovering, setHovering] = useState(false);
  const [focused, setFocused] = useState(false);

  useEffect(() => {
    const el = containerRef.current;
    if (!el) return;
    const update = () => setUsableWidth(el.clientWidth || window.innerWidth);
    update();
    const ro = new ResizeObserver(update);
    ro.observe(el);
    return () => ro.disconnect();
  }, []);

  const { gap, slots, cardWidth } = useMemo(
    () => computeCarouselLayout(usableWidth),
    [usableWidth],
  );
  const lastStart = Math.max(0, items.length - slots);
  const activePage = Math.min(savedPage, lastStart);

  // 8.5s idle auto-advance respecting hover, focus, visibility, and prefers-reduced-motion (spec.md)
  useEffect(() => {
    if (lastStart <= 0 || hovering || focused) return;
    const reduced =
      typeof window !== "undefined" &&
      window.matchMedia?.("(prefers-reduced-motion: reduce)").matches;
    if (reduced) return;

    const timer = window.setTimeout(() => {
      if (document.visibilityState === "visible") {
        onSavePage(topic.id, (activePage + 1) % (lastStart + 1));
      }
    }, 8500);
    return () => window.clearTimeout(timer);
  }, [activePage, focused, hovering, lastStart, onSavePage, topic.id]);

  const visibleItems = items.slice(activePage, activePage + slots);
  const buttonCount = lastStart + 1;
  const buttonsThatFit = Math.max(1, Math.floor(usableWidth / 42));
  const buttonRows = Math.ceil(buttonCount / buttonsThatFit);
  const maxPerRow = Math.ceil(buttonCount / buttonRows);

  return (
    <div
      ref={containerRef}
      className="carousel-block"
      data-testid={`carousel-${topic.id}`}
      onPointerEnter={() => setHovering(true)}
      onPointerLeave={() => setHovering(false)}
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
                    maxWidth: `${maxPerRow * 42}px`,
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
                aria-label={`${topic.name} עמוד ${idx + 1}`}
                aria-current={idx === activePage ? "true" : undefined}
                onClick={() => onSavePage(topic.id, idx)}
              >
                <span className="page-dot-pill">{idx + 1}</span>
              </button>
            ))}
          </div>
        )}
      </div>

      <div
        className="carousel-track"
        style={{ "--carousel-gap": `${gap}px` } as React.CSSProperties}
      >
        {visibleItems.map((item) => {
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
                onClick={(e) => {
                  e.preventDefault();
                  onOpenSeries(s);
                }}
              >
                <span className="series-count-badge">
                  {item.matchingGames.length} משחקים
                </span>
                {playedInSeries > 0 && (
                  <span className="played-badge" title="שוחק בסבב זה">
                    ✓
                  </span>
                )}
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
              onClick={(e) => {
                e.preventDefault();
                onOpenGame(c);
              }}
            >
              {playedIds.has(c.id) && (
                <span className="played-badge" title="שוחק בסבב זה">
                  ✓
                </span>
              )}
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
    homeScrollY,
    setHomeScrollY,
    setReturnSeriesId,
  } = useUlpanSession();

  const [choosingCategories, setChoosingCategories] = useState(false);
  const [infoModal, setInfoModal] = useState<
    "credits" | "privacy" | "offline" | null
  >(null);
  const [wideHero, setWideHero] = useState(false);

  const vectorSet = useMemo(() => {
    registerVectorLogoStems(vectorStems);
    return new Set(vectorStems);
  }, [vectorStems]);

  useEffect(() => {
    const check = () => setWideHero(window.innerWidth >= 820);
    check();
    window.addEventListener("resize", check);
    return () => window.removeEventListener("resize", check);
  }, []);

  useEffect(() => visit().library(null), []);

  // Restore vertical scroll position on return to Home (spec.md)
  useEffect(() => {
    if (homeScrollY > 0) {
      window.scrollTo({
        top: homeScrollY,
        behavior: "instant" as ScrollBehavior,
      });
    }
  }, [homeScrollY]);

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
      setHomeScrollY(window.scrollY);
      setReturnSeriesId(fromSeries);
      router.push(path);
    },
    [router, setHomeScrollY, setReturnSeriesId],
  );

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
      if (choosingCategories || infoModal !== null) return;
      if (e.key !== "Enter") return;
      const active = document.activeElement;
      if (!active || active === document.body) {
        e.preventDefault();
        playRandom();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [choosingCategories, infoModal, playRandom]);

  const langTopicIds = useMemo(
    () =>
      new Set(
        catalog.topics
          .filter((t) => t.category === "לימוד שפות")
          .map((t) => t.id),
      ),
    [catalog.topics],
  );
  const languagesSelected =
    filter.selectedTopics.length > 0 &&
    filter.selectedTopics.some((id) => langTopicIds.has(id));

  const playButton = (overHero: boolean) => (
    <button
      type="button"
      className={`play-random-btn ${overHero ? "play-random-btn--over-hero" : ""}`}
      data-testid="play-random"
      disabled={eligibleCards.length === 0}
      onClick={playRandom}
    >
      <span
        style={{
          width: 34,
          height: 34,
          borderRadius: "50%",
          background: eligibleCards.length > 0 ? "var(--gold)" : "var(--paper)",
          display: "inline-flex",
          alignItems: "center",
          justifyContent: "center",
          flex: "none",
        }}
        aria-hidden="true"
      >
        <svg width="18" height="18" viewBox="0 0 24 24">
          <path d="M8 5l11 7-11 7z" fill="#133F39" />
        </svg>
      </span>
      <span>משחקים</span>
    </button>
  );

  return (
    <main className="home-container" data-testid="library">
      {/* Hero */}
      {wideHero ? (
        <header className="home-hero">
          <div className="home-hero-side">
            <div className="home-brand">
              <img src="/generated/art/ulpan.webp" alt="" />
              <h1>אולפן</h1>
            </div>
            {playButton(false)}
          </div>
          <div className="home-landscape-box">
            <img
              src="/generated/art/landscape.webp"
              alt=""
              aria-hidden="true"
              className="home-landscape-img"
            />
          </div>
        </header>
      ) : (
        <header className="home-hero">
          <div className="home-brand">
            <img src="/generated/art/ulpan.webp" alt="" />
            <h1>אולפן</h1>
          </div>
          <div className="home-landscape-box">
            <img
              src="/generated/art/landscape.webp"
              alt=""
              aria-hidden="true"
              className="home-landscape-img"
            />
            {playButton(true)}
          </div>
        </header>
      )}

      {/* Filter Bar */}
      <section className="filter-bar" aria-label="סינון משחקים">
        <div className="filter-top-row">
          <button
            type="button"
            className="chip-btn"
            data-testid="filter-seasonal"
            aria-pressed={filter.seasonal}
            onClick={() => setFilter((f) => ({ ...f, seasonal: !f.seasonal }))}
          >
            מעגל השנה
          </button>

          <button
            type="button"
            className={`chip-btn ${filter.selectedTopics.length > 0 ? "chip-btn--active" : ""}`}
            data-testid="filter-categories"
            onClick={() => setChoosingCategories(true)}
          >
            <span>
              קטגוריות נבחרות
              {filter.selectedTopics.length > 0
                ? ` (${filter.selectedTopics.length})`
                : ""}
            </span>
          </button>

          {filter.selectedTopics.length > 0 && (
            <button
              type="button"
              className="chip-btn"
              onClick={() => setChoosingCategories(true)}
            >
              לשינוי
            </button>
          )}
        </div>

        <div
          className="age-radio-row"
          role="radiogroup"
          aria-label="קבוצת גיל מומלצת"
        >
          <button
            type="button"
            role="radio"
            aria-checked={filter.age === null}
            className="chip-btn"
            data-testid="age-all"
            onClick={() => setFilter((f) => ({ ...f, age: null }))}
          >
            הכל
          </button>
          {catalog.ages.map((age, idx) => {
            const lvl = idx as Level;
            return (
              <button
                key={age.label}
                type="button"
                role="radio"
                aria-checked={filter.age === lvl}
                aria-label={`${age.label} (${age.description})`}
                className="chip-btn"
                data-testid={`age-${lvl}`}
                onClick={() => setFilter((f) => ({ ...f, age: lvl }))}
              >
                <span>{age.label}</span>
                <span
                  className="physical-ltr"
                  style={{ fontSize: "0.82rem", opacity: 0.88 }}
                >
                  {age.range}
                </span>
              </button>
            );
          })}
        </div>
      </section>

      {/* Hebrew Calendar Summary */}
      {filter.seasonal && (
        <div className="calendar-summary" data-testid="calendar-summary">
          {today.formatSummary(hebrewLabels)}
        </div>
      )}

      {/* Languages Category Preview */}
      {languagesSelected && (
        <section>
          <div className="subject-heading">
            <h2>לימוד שפות</h2>
            <div className="subject-heading-rule" />
          </div>
          <div
            style={{
              marginTop: 8,
              display: "flex",
              flexDirection: "column",
              gap: 8,
            }}
          >
            <LanguagePicker
              value={filter.languages}
              onChange={(languages) => setFilter((f) => ({ ...f, languages }))}
            />
            <div style={{ textAlign: "center", fontSize: "0.98rem" }}>
              תתי־קטגוריות:{" "}
              {catalog.topics
                .filter(
                  (t) =>
                    langTopicIds.has(t.id) &&
                    filter.selectedTopics.includes(t.id),
                )
                .map((t) => t.name)
                .join(" · ")}{" "}
              · משחקי השפות יתווספו בהמשך
            </div>
          </div>
        </section>
      )}

      {/* Empty Filter State */}
      {eligibleCards.length === 0 && !languagesSelected ? (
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
                gap: 14,
                marginTop: 8,
              }}
            >
              {section.rows.map(({ topic, items }) => (
                <TopicCarousel
                  key={topic.id}
                  topic={topic}
                  items={items}
                  vectorSet={vectorSet}
                  playedIds={playedIds}
                  savedPage={carouselPages[topic.id] ?? 0}
                  onSavePage={setCarouselPage}
                  onOpenGame={(card) => {
                    navigateFromHome(`/game/${card.id.toLowerCase()}/`, null);
                    visit().opening("home");
                  }}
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
