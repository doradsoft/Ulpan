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

const GA_ID = process.env.NEXT_PUBLIC_GA_ID ?? "";
/** Anyone can read this key in the published page. It can only add events, and only to the website's stream. */
const GA_SECRET = process.env.NEXT_PUBLIC_GA_SECRET ?? "";

/** Only the published site reports. A local or preview copy, or a browser run by a test, never does. */
export function reports(key: string, host: string, automated: boolean) {
  return key !== "" && host === "ulpan.games" && !automated;
}

/** One event as Google Analytics receives it, the same as on Android and iOS. */
export function body(
  client: string,
  session: string,
  name: string,
  params: Params,
) {
  return JSON.stringify({
    client_id: client,
    consent: { ad_user_data: "DENIED", ad_personalization: "DENIED" },
    events: [
      {
        name,
        params: { session_id: session, source_platform: "Web", ...params },
      },
    ],
  });
}

/**
 * Sends events without Google's script, which stores a visitor number in cookies. The visit number here is
 * random and lasts until the page is closed.
 */
function connect(): Send {
  if (typeof window === "undefined") return () => {};
  const key = GA_ID && GA_SECRET;
  if (!reports(key, window.location.hostname, navigator.webdriver))
    return () => {};
  const [first, second, session] = crypto.getRandomValues(new Uint32Array(3));
  const url = `https://www.google-analytics.com/mp/collect?measurement_id=${GA_ID}&api_secret=${GA_SECRET}`;
  return (event, params) => {
    // The answer is unreadable and unneeded. Drop the event on any failure, such as offline play.
    fetch(url, {
      method: "POST",
      mode: "no-cors",
      credentials: "omit",
      keepalive: true,
      body: body(`${first}.${second}`, String(session), event, params),
    }).catch(() => {});
  };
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
