import { describe, expect, test } from "bun:test";
import { Visit, body, reports } from "../../src/core/analytics";

function record() {
  const sent: Array<{ name: string } & Record<string, string | number>> = [];
  const clock = { time: 0 };
  const visit = new Visit(
    (name, params) => sent.push({ ...params, name }),
    () => clock.time,
  );
  return { sent, clock, visit, names: () => sent.map((e) => e.name) };
}

describe("anonymous play counts (Android and iOS parity)", () => {
  test("a game reports its start, boards and totals", () => {
    const { sent, clock, visit, names } = record();
    visit.library(null);
    visit.opening("home");
    visit.start("GATES", 1);
    clock.time += 3000;
    visit.mistake();
    visit.hint();
    visit.board(false);
    clock.time += 4000;
    visit.board(true);
    visit.library(null);
    expect(names()).toEqual([
      "page_view",
      "page_view",
      "game_start",
      "hint_use",
      "board_finish",
      "game_finish",
      "page_view",
    ]);
    expect(sent[2].opened_from).toBe("home");
    expect(sent[5]).toEqual({
      name: "game_finish",
      engagement_time_msec: 4000,
      page_title: "Game/GATES",
      page_location: "https://ulpan.games/game/gates/",
      game: "GATES",
      level: "LITTLE",
      boards: 2,
      mistakes: 1,
      hints: 1,
      seconds: 7,
    });
  });

  test("an effect that runs twice starts a game once", () => {
    const { sent, visit, names } = record();
    visit.start("GATES", 2);
    visit.start("GATES", 2);
    visit.level(2);
    expect(names()).toEqual(["page_view", "game_start"]);
    expect(sent[1].opened_from).toBe("link");
  });

  test("leaving an unfinished game is reported once", () => {
    const { visit, names } = record();
    visit.start("GATES", 2);
    visit.library("GAMES");
    visit.library("GAMES");
    expect(names()).toEqual([
      "page_view",
      "game_start",
      "game_leave",
      "page_view",
    ]);
  });

  test("another round starts with the next action", () => {
    const { sent, visit, names } = record();
    visit.start("GATES", 2);
    visit.board(true);
    visit.board(false);
    expect(names().slice(-2)).toEqual(["game_start", "board_finish"]);
    expect(sent[sent.length - 2].opened_from).toBe("replay");
  });

  test("a new level starts the totals again", () => {
    const { sent, visit } = record();
    visit.start("GATES", 2);
    visit.mistake();
    visit.level(3);
    visit.board(true);
    const last = sent[sent.length - 1];
    expect([last.level, last.mistakes]).toEqual(["TEEN", 0]);
  });

  test("time with the page hidden is not counted", () => {
    const { sent, clock, visit } = record();
    visit.start("GATES", 2);
    clock.time += 2000;
    visit.pause();
    clock.time += 60000;
    visit.resume();
    visit.board(true);
    expect(sent[sent.length - 1].seconds).toBe(2);
  });

  test("an event carries only the listed fields", () => {
    const { sent, visit } = record();
    visit.start("GATES", 2);
    const { name, ...params } = sent[1];
    const event = JSON.parse(body("1.2", "3", name, params));
    expect(event.consent).toEqual({
      ad_user_data: "DENIED",
      ad_personalization: "DENIED",
    });
    expect(Object.keys(event).sort()).toEqual([
      "client_id",
      "consent",
      "events",
    ]);
    expect(Object.keys(event.events[0].params).sort()).toEqual([
      "engagement_time_msec",
      "game",
      "level",
      "opened_from",
      "page_location",
      "page_title",
      "session_id",
      "source_platform",
    ]);
    expect(event.events[0].params.source_platform).toBe("Web");
  });

  test("only the published site reports", () => {
    expect(reports("G-1", "ulpan.games", false)).toBe(true);
    expect(reports("", "ulpan.games", false)).toBe(false);
    expect(reports("G-1", "localhost", false)).toBe(false);
    expect(reports("G-1", "ulpan.games", true)).toBe(false);
  });
});
