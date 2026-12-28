"use client";

import { ArtImage } from "@/components/ArtImage";
import { searchGameTitles } from "@/core/catalog";
import type { CardMeta } from "@/core/types";
import Link from "next/link";
import { type CSSProperties, useLayoutEffect, useRef, useState } from "react";
import styles from "./GameSearch.module.css";

type SearchProps = {
  cards: readonly CardMeta[];
  vectorSet: ReadonlySet<string>;
  onOpenGame: (game: CardMeta) => void;
  searchY: number | null;
  setSearchY: (y: number | null) => void;
};

export function GameSearch(props: SearchProps) {
  return (
    <>
      <button
        type="button"
        aria-haspopup="dialog"
        aria-label="חיפוש משחק"
        className={styles.open}
        onClick={() => {
          // Browser Back dismisses the overlay. No query in history or the URL.
          window.history.pushState({ ulpanSearch: true }, "");
          props.setSearchY(window.scrollY);
        }}
      >
        <svg
          viewBox="0 0 24 24"
          aria-hidden="true"
          fill="none"
          stroke="currentColor"
          strokeWidth="2.4"
        >
          <circle cx="10" cy="10" r="7" />
          <path d="M15 15l6 6" strokeLinecap="round" />
        </svg>
      </button>
      {props.searchY !== null && (
        <SearchDialog {...props} searchY={props.searchY} />
      )}
    </>
  );
}

function SearchDialog({
  cards,
  vectorSet,
  searchY,
  setSearchY,
  onOpenGame,
}: SearchProps & { searchY: number }) {
  const ref = useRef<HTMLDialogElement>(null);
  const list = useRef<HTMLDivElement>(null);
  const [query, setQuery] = useState("");
  const results = searchGameTitles(cards, query);

  useLayoutEffect(() => {
    const panel = ref.current!;
    const leave = () => setSearchY(null);
    window.addEventListener("popstate", leave);
    document.documentElement.classList.add(styles.locked);
    panel.showModal();
    panel.querySelector("input")?.focus({ preventScroll: true });
    return () => {
      window.removeEventListener("popstate", leave);
      panel.close();
      document.documentElement.classList.remove(styles.locked);
      window.scrollTo({ top: searchY, behavior: "instant" });
    };
  }, [searchY, setSearchY]);

  function close() {
    if (window.history.state?.ulpanSearch) window.history.back();
    else setSearchY(null);
  }

  return (
    <dialog
      ref={ref}
      className={styles.dialog}
      aria-label="חיפוש משחק"
      onCancel={(event) => {
        event.preventDefault();
        close();
      }}
      onClick={(event) => {
        if (event.target === event.currentTarget) close();
      }}
    >
      <div className={styles.bar}>
        <input
          role="searchbox"
          aria-label="חיפוש משחק"
          placeholder="חיפוש משחק"
          dir="auto"
          autoComplete="off"
          spellCheck={false}
          value={query}
          onChange={(event) => {
            const value = event.currentTarget.value;
            if (list.current) list.current.scrollTop = 0;
            if (!value && query) close();
            else setQuery(value);
          }}
        />
        <button type="button" aria-label="סגירת החיפוש" onClick={close}>
          ×
        </button>
      </div>
      {results.length === 0 ? (
        <p role="status" className={styles.empty}>
          לא נמצאו משחקים
        </p>
      ) : (
        <div className={styles.results} ref={list}>
          {results.map((card) => (
            <Link
              key={card.id}
              href={`/game/${card.id.toLowerCase()}/`}
              className="library-card"
              style={
                {
                  "--card-fill": `#${card.fill}`,
                  "--card-edge": `#${card.edge}`,
                } as CSSProperties
              }
              prefetch={false}
              onNavigate={(event) => {
                event.preventDefault();
                onOpenGame(card);
              }}
            >
              <ArtImage
                stem={card.art}
                className="library-card-art"
                vectorStems={vectorSet}
              />
              <span className="library-card-title">{card.title}</span>
            </Link>
          ))}
        </div>
      )}
    </dialog>
  );
}
