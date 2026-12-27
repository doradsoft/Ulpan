import type { Level } from "./types";
import { LEVEL_IDS } from "./types";

type Params = Record<string, string | number>;
type Send = (event: string, params: Params) => void;

interface Play {
  game: string;
  level: Level;
  from: string;
  began: number;
  started: boolean;
  boards: number;
  mistakes: number;
  hints: number;
}

/**
 * Turns play into the same anonymous events as the Android and iOS apps.
 * See Play counts in spec.md.
 */
export class Visit {
  private play: Play | null = null;
  private title = "";
  private location = "";
  private idle = 0;
  private stopped: number | null = null;
  private last: number;
  private from = "link";

  constructor(
    private readonly send: Send,
    private readonly clock: () => number = () => performance.now(),
  ) {
    this.last = clock();
  }

  /** Time with the page on screen. */
  private now() {
    return (this.stopped ?? this.clock()) - this.idle;
  }

  pause() {
    this.stopped ??= this.clock();
  }

  resume() {
    if (this.stopped !== null) this.idle += this.clock() - this.stopped;
    this.stopped = null;
  }

  /** Remembers what opened the next game. A game opened by its address counts as a link. */
  opening(from: "home" | "random" | "series") {
    this.from = from;
  }

  /** Home, or a series page. Coming back from an unfinished game also reports leaving it. */
  library(series: string | null) {
    if (this.play?.started) this.event("game_leave", this.totals(this.play));
    this.play = null;
    this.from = "link";
    if (series === null) this.page("Home", "");
    else this.page(`Series/${series}`, `series/${series.toLowerCase()}/`);
  }

  start(game: string, level: Level) {
    // React can run an effect again for the game that is already open.
    if (this.play?.game === game) return;
    if (this.play?.started) this.event("game_leave", this.totals(this.play));
    this.page(`Game/${game}`, `game/${game.toLowerCase()}/`);
    this.play = {
      game,
      level,
      from: this.from,
      began: this.now(),
      started: true,
      boards: 0,
      mistakes: 0,
      hints: 0,
    };
    this.from = "link";
    this.reportStart(this.play);
  }

  level(level: Level) {
    const play = this.play;
    if (!play || play.level === level) return;
    play.level = level;
    this.reset(play);
    if (play.started) this.event("level_change", this.names(play));
  }

  mistake() {
    const play = this.active();
    if (play) play.mistakes++;
  }

  hint() {
    const play = this.active();
    if (!play) return;
    play.hints++;
    this.event("hint_use", { ...this.names(play), board: play.boards + 1 });
  }

  study() {
    if (this.play) this.event("study_open", this.names(this.play));
  }

  board(last: boolean) {
    const play = this.active();
    if (!play) return;
    play.boards++;
    this.event(last ? "game_finish" : "board_finish", this.totals(play));
    if (last) {
      // Another round of the same game begins with the player's next action.
      play.started = false;
      play.from = "replay";
      this.reset(play);
    }
  }

  private active() {
    const play = this.play;
    if (play && !play.started) {
      play.started = true;
      this.reportStart(play);
    }
    return play;
  }

  private reset(play: Play) {
    play.began = this.now();
    play.boards = 0;
    play.mistakes = 0;
    play.hints = 0;
  }

  private reportStart(play: Play) {
    this.event("game_start", { ...this.names(play), opened_from: play.from });
  }

  private names(play: Play): Params {
    return { game: play.game, level: LEVEL_IDS[play.level] };
  }

  private totals(play: Play): Params {
    return {
      ...this.names(play),
      boards: play.boards,
      mistakes: play.mistakes,
      hints: play.hints,
      seconds: Math.floor((this.now() - play.began) / 1000),
    };
  }

  private page(title: string, path: string) {
    if (title === this.title) return;
    this.title = title;
    this.location = `https://ulpan.games/${path}`;
    this.event("page_view", {});
  }

  private event(name: string, details: Params) {
    const now = this.now();
    this.send(name, {
      engagement_time_msec: Math.max(1, Math.round(now - this.last)),
      page_title: this.title,
      page_location: this.location,
      ...details,
    });
    this.last = now;
  }
}

declare global {
  interface Window {
    dataLayer?: unknown[];
  }
}

const GA_ID = process.env.NEXT_PUBLIC_GA_ID ?? "";

/** Only the published site reports. A local or preview copy, or a browser run by a test, never does. */
export function reports(id: string, host: string, automated: boolean) {
  return id !== "" && host === "ulpan.games" && !automated;
}

/**
 * Google's own tag, without cookies or any other stored identifier. The visitor number is random and lasts
 * until the page is closed.
 */
function connect(): Send {
  if (typeof window === "undefined") return () => {};
  if (!reports(GA_ID, window.location.hostname, navigator.webdriver))
    return () => {};
  window.dataLayer = window.dataLayer ?? [];
  // Google's tag reads the arguments object itself, so an array would be ignored.
  function gtag(..._args: unknown[]) {
    // biome-ignore lint/style/noArguments: required by gtag.js
    window.dataLayer?.push(arguments);
  }
  gtag("consent", "default", {
    ad_storage: "denied",
    ad_user_data: "denied",
    ad_personalization: "denied",
    analytics_storage: "granted",
  });
  gtag("js", new Date());
  const random = crypto.getRandomValues(new Uint32Array(2));
  gtag("config", GA_ID, {
    client_storage: "none",
    client_id: `${random[0]}.${random[1]}`,
    send_page_view: false,
    allow_google_signals: false,
    allow_ad_personalization_signals: false,
    source_platform: "Web",
  });
  const script = document.createElement("script");
  script.async = true;
  script.src = `https://www.googletagmanager.com/gtag/js?id=${GA_ID}`;
  document.head.appendChild(script);
  return (event, params) => gtag("event", event, params);
}

let shared: Visit | null = null;

/** The page's single visit. Call it from effects and handlers, never while rendering. */
export function visit(): Visit {
  if (!shared) {
    const created = new Visit(connect());
    document.addEventListener("visibilitychange", () => {
      if (document.visibilityState === "hidden") created.pause();
      else created.resume();
    });
    shared = created;
  }
  return shared;
}
