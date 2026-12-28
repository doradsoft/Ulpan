import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/magic_triangle/");
  const game = page.getByTestId("magic-triangle");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const slots = game.locator("[data-slot]");
  if ((await slots.count()) !== level * 3) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(slots).toHaveCount(level * 3);
  await expect(game.locator("[data-tile]")).toHaveCount(level * 3);
  return game;
}
const slot = (game: Locator, i: number) => game.locator(`[data-slot="${i}"]`);
const number = (game: Locator, n: number) =>
  game.locator(`button:has([data-tile="${n}"])`);
const sums = (game: Locator) => game.locator("[data-side] strong");

async function center(node: Locator) {
  const r = await node.boundingBox();
  if (!r) throw new Error("Missing place or number");
  return { x: r.x + r.width / 2, y: r.y + r.height / 2 };
}

async function drag(page: Page, source: Locator, destination: Locator) {
  const from = await center(source);
  const to = await center(destination);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 7 });
  await expect(destination).toHaveAttribute("data-over", "true");
  await page.mouse.up();
}

test("Real mouse drags, swaps, undo, both ways back to the tray and a timed hint", async ({
  page,
}) => {
  const game = await open(page, 2);
  const tray = game.getByRole("group", { name: "מגש המספרים" });
  await expect(game.getByRole("button", { name: "בדיקה" })).toBeDisabled();
  await drag(page, number(game, 2), slot(game, 0));
  await expect(sums(game)).toHaveText(["2", "0", "2"]);
  await number(game, 4).click();
  await slot(game, 1).click();
  await expect(sums(game)).toHaveText(["6", "0", "2"]);
  await drag(page, slot(game, 0), slot(game, 1));
  await expect(sums(game)).toHaveText(["6", "0", "4"]);

  await page.getByTestId("hint-button").click();
  await expect(game.locator("[data-hint-source]")).toHaveCount(1);
  await expect(game.locator("[data-hint-target]")).toHaveCount(1);
  await expect(game.locator("[data-hint-target]")).toHaveCount(0, {
    timeout: 7000,
  });
  await expect(sums(game)).toHaveText(["6", "0", "4"]);

  await game.getByRole("button", { name: "ביטול מהלך" }).click();
  await expect(sums(game)).toHaveText(["6", "0", "2"]);
  await drag(page, slot(game, 1), tray);
  await expect(sums(game)).toHaveText(["2", "0", "2"]);
  await slot(game, 0).click();
  await game.getByRole("button", { name: "החזרה למגש" }).click();
  await expect(tray.locator("[data-tile]")).toHaveCount(6);
  await number(game, 3).click();
  await slot(game, 3).click();
  await game.getByRole("button", { name: "איפוס" }).click();
  await expect(sums(game)).toHaveText(["0", "0", "0"]);
  await expect(game.getByRole("button", { name: "ביטול מהלך" })).toBeDisabled();
});

test("A full but unequal board can be corrected and explicitly checked with the alternate sum 12", async ({
  page,
}) => {
  const game = await open(page, 2);
  const check = game.getByRole("button", { name: "בדיקה" });
  for (const [i, n] of [2, 4, 6, 1, 5, 3].entries()) {
    await number(game, n).click();
    await slot(game, i).click();
  }
  await expect(sums(game)).toHaveText(["12", "12", "10"]);
  await check.click();
  await expect(game.getByRole("status")).toContainText("הסכומים שונים");
  await slot(game, 0).click();
  await slot(game, 1).click();
  await expect(sums(game)).toHaveText(["12", "12", "12"]);
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await check.click();
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
  await expect(game.locator('[data-tile="1"]')).toHaveCount(0);
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("Cancel then complete a real drop and finish the nine-place board with the alternate sum 23", async ({
    page,
  }) => {
    const game = await open(page, 3);
    const from = await center(number(game, 7));
    const to = await center(slot(game, 0));
    const touch = await page.context().newCDPSession(page);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [from],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [to],
      });
      await expect(slot(game, 0)).toHaveAttribute("data-over", "true");
      // Settle on the target before release. An instantaneous cross-screen
      // flick can cause Chromium to use the following tap to stop a fling.
      await page.waitForTimeout(160);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(slot(game, 0).locator("[data-tile]")).toHaveCount(
        type === "touchCancel" ? 0 : 1,
      );
    }
    await expect(sums(game)).toHaveText(["7", "0", "7"]);
    for (const [i, n] of [1, 6, 9, 2, 4, 8, 3, 5].entries()) {
      await number(game, n).tap();
      await slot(game, i + 1).tap();
      await expect(slot(game, i + 1).locator("[data-tile]")).toHaveText(
        String(n),
      );
    }
    await expect(sums(game)).toHaveText(["23", "23", "23"]);
    await expect(game.locator("[data-slot] [data-tile]")).toHaveCount(9);
    expect(await game.evaluate((el) => el.scrollWidth <= el.clientWidth)).toBe(
      true,
    );
    await game.getByRole("button", { name: "בדיקה" }).tap();
    await expect(page.getByTestId("advance-button")).toBeVisible();
    await expect(page.getByTestId("advance-button")).toBeInViewport({
      ratio: 0.99,
    });
  });
});
