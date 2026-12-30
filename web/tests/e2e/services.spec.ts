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

type Insignia = { name: string; look: string };

/** The insignia of the set that this deal drew, by the unit that wears them. */
async function dealtUnits(page: Page, board: Locator, service: string) {
  const data = await page.request.get("/generated/data/services.json");
  const { insignia } = (await data.json())[service] as {
    insignia: { name: string; units: Insignia[] }[];
  };
  const title = await board.getByRole("button").first().innerText();
  return insignia.find((set) => set.name === title.trim())!.units;
}

test("A held unit is read without dressing the figure, and the insignia fit from either side", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  const board = await open(page, "police_units");
  await page.getByTestId("sound-toggle").click();
  const requests = async () =>
    (await trace()).requests.map((request) => request.text);
  const pieces = board.locator("[data-drag-piece]");
  const slots = board.locator("[data-destination]");
  const next = async (index: number) => {
    const units = await dealtUnits(page, board, "POLICE");
    const name = await slots.nth(index).getAttribute("aria-label");
    const unit = units.find((one) => one.name === name)!;
    return {
      unit,
      slot: slots.nth(index),
      piece: pieces.and(
        board.getByRole("button", { name: unit.look, exact: true }),
      ),
    };
  };
  const first = await next(0);
  await first.piece.click();
  await expect.poll(requests).toContain(first.unit.look);
  await first.slot.click({ delay: 600 });
  await expect.poll(requests).toContain(first.unit.name);
  await expect(pieces).toHaveCount(3);
  await first.slot.click();
  const dressed = board.getByRole("button", {
    name: `${first.unit.name}, ${first.unit.look}`,
  });
  await expect(dressed.locator("img")).toHaveCount(2);
  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(dressed.locator("img")).toHaveCount(2);
  // Starting from the figure works too.
  const second = await next(0);
  await second.slot.click();
  await second.piece.click();
  await expect(pieces).toHaveCount(1);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(pieces).toHaveCount(5);
  for (let left = 3; left > 0; left--) {
    const { piece, slot } = await next(0);
    await piece.dragTo(slot);
    await expect(slots).toHaveCount(left - 1);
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
