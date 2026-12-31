"use client";

import type React from "react";
import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
} from "react";
import { DEFAULT_FILTER } from "./catalog";
import { HebrewDay } from "./hebrewCalendar";
import { markReturn } from "./release";
import type { GameFilterState, Level } from "./types";

// Local to this tab's mounted app. Search text never enters the URL or history.
type SearchReturn = { query: string; top: number; game: string };

interface UlpanSessionContextValue {
  searchReturn: SearchReturn | null;
  setSearchReturn: (value: SearchReturn | null) => void;
  filter: GameFilterState;
  setFilter: React.Dispatch<React.SetStateAction<GameFilterState>>;
  level: Level;
  setLevel: (level: Level) => void;
  soundOn: boolean;
  setSoundOn: (on: boolean) => void;
  playedIds: Set<string>;
  markPlayed: (gameId: string) => void;
  today: HebrewDay;
  carouselPages: Record<string, number>;
  setCarouselPage: (topicId: string, page: number) => void;
  homeScrollY: number;
  setHomeScrollY: (y: number) => void;
  returnSeriesId: string | null;
  setReturnSeriesId: (seriesId: string | null) => void;
}

const UlpanSessionContext = createContext<UlpanSessionContextValue | null>(
  null,
);

export function UlpanSessionProvider({
  children,
}: { children: React.ReactNode }) {
  const [filter, setFilter] = useState<GameFilterState>(DEFAULT_FILTER);
  const [level, setLevel] = useState<Level>(2);
  const [soundOn, setSoundOn] = useState<boolean>(true);
  const [playedList, setPlayedList] = useState<string[]>([]);
  const [today, setToday] = useState<HebrewDay>(() => HebrewDay.today());
  const [carouselPages, setCarouselPagesState] = useState<
    Record<string, number>
  >({});
  const [searchReturn, setSearchReturn] = useState<SearchReturn | null>(null);
  const [homeScrollY, setHomeScrollY] = useState(0);
  const [returnSeriesId, setReturnSeriesId] = useState<string | null>(null);

  // Recheck Hebrew date on visibility resume and every 30s (spec.md)
  useEffect(() => {
    const refresh = () => {
      const next = HebrewDay.today();
      setToday((prev) =>
        prev.year === next.year &&
        prev.month === next.month &&
        prev.day === next.day
          ? prev
          : next,
      );
    };
    refresh();
    const id = window.setInterval(refresh, 30_000);
    const onVis = () => {
      if (document.visibilityState !== "visible") return;
      refresh();
      markReturn();
    };
    document.addEventListener("visibilitychange", onVis);
    return () => {
      window.clearInterval(id);
      document.removeEventListener("visibilitychange", onVis);
    };
  }, []);

  // Register Service Worker & ask for persistent client storage where available (D4 bandwidth shield)
  useEffect(() => {
    if (process.env.NODE_ENV !== "production") return;
    if ("serviceWorker" in navigator) {
      navigator.serviceWorker.register("/sw.js").catch(() => {});
    }
    if (navigator.storage?.persist) {
      navigator.storage.persist().catch(() => {});
    }
  }, []);

  const markPlayed = useCallback((gameId: string) => {
    setPlayedList((prev) => (prev.includes(gameId) ? prev : [...prev, gameId]));
  }, []);

  const setCarouselPage = useCallback((topicId: string, page: number) => {
    setCarouselPagesState((prev) =>
      prev[topicId] === page ? prev : { ...prev, [topicId]: page },
    );
  }, []);

  const playedIds = useMemo(() => new Set(playedList), [playedList]);

  const value = useMemo<UlpanSessionContextValue>(
    () => ({
      filter,
      setFilter,
      level,
      setLevel,
      soundOn,
      setSoundOn,
      playedIds,
      markPlayed,
      today,
      carouselPages,
      setCarouselPage,
      homeScrollY,
      setHomeScrollY,
      searchReturn,
      setSearchReturn,
      returnSeriesId,
      setReturnSeriesId,
    }),
    [
      carouselPages,
      filter,
      homeScrollY,
      level,
      markPlayed,
      playedIds,
      returnSeriesId,
      searchReturn,
      setCarouselPage,
      soundOn,
      today,
    ],
  );

  return (
    <UlpanSessionContext.Provider value={value}>
      {children}
    </UlpanSessionContext.Provider>
  );
}

export function useUlpanSession(): UlpanSessionContextValue {
  const ctx = useContext(UlpanSessionContext);
  if (!ctx)
    throw new Error("useUlpanSession must be used inside UlpanSessionProvider");
  return ctx;
}
