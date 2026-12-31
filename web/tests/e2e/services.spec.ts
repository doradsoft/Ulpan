import type { Locator } from "@playwright/test";
import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

async function open(page: Page, game: string) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`/game/${game}/`);
  const board = page.getByTestId("service-board");
  await expect(board).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  return board;
}

type Rank = { name: string; art: string };

/** The ranks of the track that this deal drew, from the lowest to the highest. */
async function dealtTrack(page: Page, board: Locator) {
  const data = await page.request.get("/generated/data/services.json");
  const { tracks } = (await data.json()).IDF as {
    tracks: { name: string; ranks: Rank[] }[];
  };
  const title = await board.getByRole("button").first().innerText();
  return tracks.find((track) => track.name === title.trim())!.ranks;
}

test("An illustrated badge accepts its rank after a miss, then switches to ordering named badges", async ({
  page,
}) => {
  const board = await open(page, "idf_ranks");
  const badge = (rank: Rank) =>
    board.locator("[data-destination]").filter({
      has: page.locator(`img[src$="/${rank.art}.webp"]`),
    });
  const name = (rank: Rank) =>
    board
      .locator("[data-drag-piece]")
      .and(board.getByRole("button", { name: rank.name, exact: true }));
  const names = async () =>
    board
      .locator("[data-drag-piece]")
      .evaluateAll((all) => all.map((one) => one.getAttribute("aria-label")));
  const track = await dealtTrack(page, board);
  const shown = await names();
  const [first, second, third] = track.filter((r) => shown.includes(r.name));
  for (const rank of [first, second, third])
    await expect(badge(first)).not.toHaveAccessibleName(rank.name);
  await name(first).dragTo(badge(first));
  await expect(board.locator("[data-drag-piece]")).toHaveCount(2);
  await name(second).click();
  await expect(name(second)).toHaveAttribute("aria-pressed", "true");
  await badge(third).click({ delay: 600 });
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await badge(third).click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(board.locator("[data-destination]")).toHaveCount(2);
  await page.getByTestId("hint-button").click();
  await expect(board.locator("[data-hint] img")).toHaveAttribute(
    "src",
    new RegExp(`${second.art}\\.webp$`),
  );
  await badge(second).click();
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await name(third).dragTo(badge(third));
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await page.getByTestId("advance-button").click();
  await expect(board.locator("[data-destination]")).toHaveCount(3);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(board.locator("[data-drag-piece] img")).toHaveCount(3);
  const ladder = await dealtTrack(page, board);
  const drawn = await names();
  for (const [i, rank] of ladder
    .filter((r) => drawn.includes(r.name))
    .entries()) {
    const slot = page.getByTestId(`service-slot-${i}`);
    await name(rank).click();
    await slot.click();
    await expect(slot).toContainText(rank.name);
    await expect(slot.locator("img")).toHaveAttribute(
      "src",
      new RegExp(`${rank.art}\\.webp$`),
    );
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("An officer is dressed from either side, and every later pin finds its own unit", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/police_units/");
  const board = page.getByTestId("uniform-board");
  await expect(board).toHaveAttribute("data-kind", "places");
  const requests = async () =>
    (await trace()).requests.map((request) => request.text);
  const pieces = board.locator("[data-drag-piece]");
  const piece = (name: string) =>
    pieces.and(board.getByRole("button", { name, exact: true }));
  const names = await pieces.evaluateAll((all) =>
    all.map((one) => one.getAttribute("aria-label")!),
  );
  expect(names.toSorted()).toEqual(
    ["דרגות קצין", "כובע", "סיכת יחידה", "תג המשטרה", "תג שם"].toSorted(),
  );
  const place = (name: string) =>
    page.getByTestId(`uniform-place-${names.indexOf(name)}`);
  const cap = "כובע";
  // The dashes show where to try, and a wrong place keeps the item in the tray.
  await piece(cap).click();
  await expect.poll(requests).toContain(cap);
  await place("תג שם").click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(pieces).toHaveCount(5);
  await place(cap).click();
  await expect(board.locator(`[data-worn="${cap}"] img`)).toBeVisible();
  // Starting from the place works too.
  await place("תג שם").click();
  await piece("תג שם").click();
  await expect(pieces).toHaveCount(3);
  await piece("תג המשטרה").dragTo(place("תג המשטרה"));
  await piece("סיכת יחידה").dragTo(place("סיכת יחידה"));
  // The ranks go to either shoulder and appear on both.
  await piece("דרגות קצין").dragTo(place("דרגות קצין"));
  await expect(board.locator('img[src*="rank_police_officers"]')).toHaveCount(
    2,
  );
  await page.getByTestId("advance-button").click();
  await expect(board).toHaveAttribute("data-kind", "line");

  const data = await page.request.get("/generated/data/services.json");
  const { units } = (await data.json()).POLICE.insignia[0] as {
    units: { name: string; look: string }[];
  };
  const people = board.locator("[data-destination]");
  const look = async (index: number) => {
    const name = await people.nth(index).getAttribute("aria-label");
    return units.find((unit) => unit.name === name)!;
  };
  await expect(people).toHaveCount(3);
  const first = await look(0);
  await people.first().click({ delay: 600 });
  await expect.poll(requests).toContain(first.name);
  await expect(pieces).toHaveCount(3);
  for (let left = 3; left > 0; left--) {
    await piece((await look(0)).look).dragTo(people.first());
    await expect(people).toHaveCount(left - 1);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("A soldier takes only the items of the named unit, and the older players sort a mixed kit", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/idf_units/");
  const board = page.getByTestId("uniform-board");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(board).toHaveAttribute("data-kind", "places");
  const data = await page.request.get("/generated/data/services.json");
  const { insignia, uniform } = (await data.json()).IDF as {
    insignia: { units: { name: string; look: string }[] }[];
    uniform: {
      kits: {
        name: string;
        question: string;
        items: { look: string }[];
      }[];
    };
  };
  const pieces = board.locator("[data-drag-piece]");
  const people = board.locator("[data-destination]");
  const put = async (name: string, target: Locator) =>
    pieces.and(board.getByRole("button", { name, exact: true })).dragTo(target);
  const labels = await pieces.evaluateAll((all) =>
    all.map((one) => one.getAttribute("aria-label")!),
  );
  for (const [i, label] of labels.entries())
    await put(label, page.getByTestId(`uniform-place-${i}`));
  await page.getByTestId("advance-button").click();

  await expect(board).toHaveAttribute("data-kind", "dress");
  await expect(pieces).toHaveCount(6);
  const text = await page.locator("main").innerText();
  const kit = uniform.kits.find((one) => text.includes(one.question))!;
  for (const { look } of kit.items) await put(look, people.first());
  await page.getByTestId("advance-button").click();

  await expect(board).toHaveAttribute("data-kind", "line");
  await expect(pieces).toHaveCount(5);
  for (let left = 3; left > 0; left--) {
    const name = await people.first().getAttribute("aria-label");
    const tray = await pieces.evaluateAll((all) =>
      all.map((one) => one.getAttribute("aria-label")),
    );
    const unit = insignia
      .flatMap((set) => set.units)
      .find((one) => one.name === name && tray.includes(one.look))!;
    await put(unit.look, people.first());
    await expect(people).toHaveCount(left - 1);
  }
  await page.getByTestId("advance-button").click();

  await expect(board).toHaveAttribute("data-kind", "mixed");
  await expect(pieces).toHaveCount(6);
  for (let left = 3; left > 0; left--) {
    const name = await people.first().getAttribute("aria-label");
    const { items } = uniform.kits.find((one) => one.name === name)!;
    for (const { look } of items.slice(0, 2)) await put(look, people.first());
    await expect(people).toHaveCount(left - 1);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("Equipment labels stay attached to crates and their destinations through undo, reset and delivery", async ({
  page,
}) => {
  await page.goto("/game/fire_rescue_depot/");
  const key = page.getByTestId("depot-key");
  const grid = page.getByTestId("warehouse-grid");
  await expect(key.getByRole("button")).toHaveCount(2);
  await expect(page.getByRole("switch", { name: "השלמת מילים" })).toHaveCount(
    0,
  );
  const labels = await key.getByRole("button").allTextContents();
  for (let i = 0; i < 2; i++) {
    const icon = await grid
      .locator(`[data-box="${i}"] [aria-hidden="true"]:not(svg)`)
      .innerText();
    expect(labels[i]).toContain(icon);
    const shelf = labels[i].split(String(i + 1))[1].trim();
    await expect(grid.locator(`[data-target="${i + 1}"]`)).toHaveAccessibleName(
      new RegExp(shelf),
    );
  }
  const step = async () => {
    await page.getByTestId("hint-button").click();
    await page.locator("[data-direction][data-hint]").click();
  };
  const player = grid.locator("[data-player]");
  const start = await player.getAttribute("data-cell");
  for (const action of ["ביטול מהלך", "התחלה מחדש"]) {
    await step();
    await expect(player).not.toHaveAttribute("data-cell", start!);
    await page.getByRole("button", { name: action }).click();
    await expect(player).toHaveAttribute("data-cell", start!);
    expect(await key.getByRole("button").allTextContents()).toEqual(labels);
  }
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  await expect(key.getByRole("button")).toHaveCount(1);
  for (
    let n = 0;
    n < 6 && !(await grid.locator("[data-box][data-target]").count());
    n++
  )
    await step();
  await expect(key.getByRole("button")).toHaveAttribute("data-correct", "true");
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
});
