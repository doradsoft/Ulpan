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

test("An illustrated badge accepts its rank after a miss, then switches to ordering named badges", async ({
  page,
}) => {
  const board = await open(page, "idf_ranks");
  await expect(board.getByText("מסלול הקצונה בצה״ל")).toBeVisible();
  const badge = (index: number) =>
    board.locator("[data-destination]").filter({
      has: page.locator(`img[src$="rank_idf_${index}.webp"]`),
    });
  const name = (title: string) =>
    board.getByRole("button", { name: title, exact: true });
  await expect(badge(1)).not.toHaveAccessibleName(/סגן/);
  await name("סגן משנה").dragTo(badge(1));
  await expect(board.locator("[data-drag-piece]")).toHaveCount(2);
  await name("סגן").click();
  await expect(name("סגן")).toHaveAttribute("aria-pressed", "true");
  await badge(3).click({ delay: 600 });
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await badge(3).click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(board.locator("[data-destination]")).toHaveCount(2);
  await page.getByTestId("hint-button").click();
  await expect(board.locator("[data-hint] img")).toHaveAttribute(
    "src",
    /rank_idf_2.webp$/,
  );
  await badge(2).click();
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await name("סרן").dragTo(badge(3));
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await page.getByTestId("advance-button").click();
  await expect(board.locator("[data-destination]")).toHaveCount(3);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(board.locator("[data-drag-piece] img")).toHaveCount(3);
  const names = ["סגן משנה", "סגן", "סרן"];
  for (const [i, rank] of names.entries()) {
    const slot = page.getByTestId(`service-slot-${i}`);
    await name(rank).click();
    await slot.click();
    await expect(slot).toContainText(rank);
    await expect(slot.locator("img")).toHaveAttribute(
      "src",
      new RegExp(`rank_idf_${i + 1}\\.webp$`),
    );
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("A held role is read without placing the unit, and the completed branch survives a resize", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  const board = await open(page, "police_units");
  await page.getByTestId("sound-toggle").click();
  const item = board.getByRole("button", {
    name: "חטיבת הזיהוי הפלילי",
    exact: true,
  });
  const target = board.getByRole("button", { name: /בדיקה של טביעות אצבע/ });
  await item.click();
  const requests = async () =>
    (await trace()).requests.map((request) => request.text);
  await expect.poll(requests).toContain("חטיבת הזיהוי הפלילי");
  await target.click({ delay: 600 });
  await expect.poll(requests).toContain("בדיקה של טביעות אצבע");
  await expect(board.locator("[data-drag-piece]")).toHaveCount(3);
  await target.click();
  await expect(target).toContainText("חטיבת הזיהוי הפלילי");
  await page.setViewportSize({ width: 1024, height: 768 });
  await expect(target).toContainText("חטיבת הזיהוי הפלילי");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  const pairs = [
    ["משטרת התנועה הארצית", "אגף התנועה"],
    ["חטיבת הזיהוי הפלילי", "אגף החקירות והמודיעין"],
    ["מחלקת מתנדבים", "אגף קהילות ומתנדבים"],
  ];
  for (const [unit, parent] of pairs) {
    const piece = board.getByRole("button", { name: unit, exact: true });
    const slot = board.getByRole("button", { name: parent, exact: true });
    await piece.dragTo(slot);
    await expect(
      board.getByRole("button", { name: `${parent}, ${unit}` }),
    ).toBeVisible();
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
