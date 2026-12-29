import { type Page, expect, test } from "./test";

const board = (page: Page) => page.getByTestId("oseh-board");
const phase = (page: Page, name: string) =>
  expect(board(page)).toHaveAttribute("data-phase", name);
const foot = (page: Page, side: string) =>
  page.getByTestId(`oseh-foot-${side}`);

async function pull(page: Page, id: string, dx: number, dy: number) {
  const box = (await page.getByTestId(id).boundingBox())!;
  const x = box.x + box.width / 2;
  const y = box.y + box.height / 2;
  await page.mouse.move(x, y);
  await page.mouse.down();
  await page.mouse.move(x + dx / 2, y + dy / 2, { steps: 4 });
  await page.mouse.move(x + dx, y + dy, { steps: 4 });
  await page.mouse.up();
}

test("Pull the feet back, bow to every side and walk forward, from the start after a mistake", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/oseh_shalom/");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  const glow = board(page).locator('[data-print="next"]');
  await expect(glow).toHaveCount(1);
  await foot(page, "right").click();
  await foot(page, "left").click();
  await page.waitForTimeout(400);
  await foot(page, "left").click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await phase(page, "back");
  // Pulling the other way is not a step.
  await pull(page, "oseh-foot-right", 0, -50);
  await expect(board(page).locator("[data-print]")).toHaveCount(4);
  await pull(page, "oseh-foot-right", 0, 30);
  await expect(board(page).locator("[data-print]")).toHaveCount(3);
  await pull(page, "oseh-foot-left", 0, 60);
  await pull(page, "oseh-foot-right", 0, 80);
  await pull(page, "oseh-foot-left", 0, 60);
  await phase(page, "bow");
  await pull(page, "oseh-bow-middle", -70, 5);
  await expect(page.getByTestId("oseh-words")).toHaveText("עושה שלום במרומיו");
  await page
    .getByTestId("oseh-bow-right")
    .click({ position: { x: 20, y: 40 } });
  await expect(page.getByTestId("oseh-words")).toHaveText(
    "הוא יעשה שלום עלינו",
  );
  await pull(page, "oseh-bow-middle", 0, -70);
  await phase(page, "wait");
  await expect(page.getByTestId("oseh-words")).toHaveText(
    "ועל כל ישראל ואמרו אמן",
  );
  await phase(page, "return");
  await pull(page, "oseh-foot-right", 0, -50);
  await foot(page, "left").click();
  await foot(page, "right").click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("A boy who faces the player has his left at the right of the screen, with keys as seen", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1100, height: 720 });
  await page.goto("/game/oseh_shalom/");
  await expect(board(page)).toBeVisible();
  // The Shulchan Aruch starts with the left foot at once.
  for (let round = 0; round < 2; round++) {
    for (const key of ["Left", "Right", "Left"])
      await page.keyboard.press(`Arrow${key}`);
    await phase(page, "bow");
    for (const key of ["1", "2", "3"]) await page.keyboard.press(key);
    await phase(page, "return");
    for (const key of ["1", "2", "1"]) await page.keyboard.press(key);
    await page.getByTestId("advance-button").click();
  }
  await expect(page.getByTestId("oseh-stage")).toHaveAttribute(
    "data-view",
    "front",
  );
  const left = (await foot(page, "left").boundingBox())!;
  const right = (await foot(page, "right").boundingBox())!;
  expect(left.x).toBeGreaterThan(right.x);
  await page.keyboard.press("ArrowRight");
  for (const key of ["Left", "Right"]) await page.keyboard.press(`Arrow${key}`);
  await phase(page, "bow");
  await page.keyboard.press("ArrowLeft");
  await phase(page, "back");
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
});
