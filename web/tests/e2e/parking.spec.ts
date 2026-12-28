import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: number) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/parking/");
  const game = page.getByTestId("parking");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
  return game;
}

// Follow the car, direction and number of squares shown in the hint.
// No access to the offline solution or the engine's state.
async function hint(page: Page, game: Locator) {
  await page.getByTestId("hint-button").click();
  const highlighted = game.locator("[data-car][data-hint]");
  await expect(highlighted).toBeVisible();
  const index = await highlighted.getAttribute("data-car");
  const car = game.locator(`[data-car="${index}"]`);
  const vertical = (await car.getAttribute("data-vertical")) === "1";
  const axis = vertical ? "data-y" : "data-x";
  const other = vertical ? "data-x" : "data-y";
  const before = Number(await car.getAttribute(axis));
  const lane = await car.getAttribute(other);
  const d = Number(
    await game.getByRole("status").getAttribute("data-distance"),
  );
  const key = vertical
    ? d < 0
      ? "ArrowUp"
      : "ArrowDown"
    : d < 0
      ? "ArrowLeft"
      : "ArrowRight";
  await expect(game.locator("[data-guide]")).toHaveAttribute(
    "data-direction",
    key,
  );
  const rect = await car.boundingBox();
  if (!rect) throw new Error("Missing car");
  const from = { x: rect.x + rect.width / 2, y: rect.y + rect.height / 2 };
  const to = {
    x: from.x + (vertical ? 0 : d * rect.height),
    y: from.y + (vertical ? d * rect.width : 0),
  };
  return { car, axis, other, lane, from, to, before, d, key };
}

test("Drag through a small lot and move the red car to the physical exit to finish", async ({
  page,
}) => {
  const game = await open(page, 1);
  const red = game.locator('[data-car="0"]');
  const exit = game.getByRole("img", { name: "יציאה" });
  const exitBox = await exit.boundingBox();
  const redBox = await red.boundingBox();
  expect(exitBox!.x).toBeGreaterThan(redBox!.x + redBox!.width);
  expect(Math.abs(exitBox!.y - redBox!.y)).toBeLessThan(1);
  for (let n = 0; n < 3; n++) {
    const { car, axis, other, lane, before, d, from, to } = await hint(
      page,
      game,
    );
    await expect(page.getByTestId("advance-button")).toHaveCount(0);
    await page.mouse.move(from.x, from.y);
    await page.mouse.down();
    await page.mouse.move(to.x, to.y, { steps: 6 });
    await expect(car).toHaveAttribute("data-moving", "true");
    await page.mouse.up();
    await expect(car).toHaveAttribute(axis, String(before + d));
    await expect(car).toHaveAttribute(other, lane!);
    await expect(game.locator("[data-hint]")).toHaveCount(0);
    if ((await red.getAttribute("data-x")) === "4") break;
  }
  await expect(red).toHaveAttribute("data-x", "4");
  await expect(game.getByRole("status")).toContainText("יצאתם מהחניון");
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
});

test("The selected car responds to arrows on its own axis, undo and restart preserve the deal", async ({
  page,
}) => {
  const game = await open(page, 3);
  const position = () =>
    game
      .locator("[data-car]")
      .evaluateAll((nodes) =>
        nodes.map((n) => [n.getAttribute("data-x"), n.getAttribute("data-y")]),
      );
  const original = await position();
  const { car, axis, before, key, d } = await hint(page, game);
  await car.click();
  await expect(car).toHaveAttribute("aria-pressed", "true");
  await car.press(axis === "data-x" ? "ArrowUp" : "ArrowLeft");
  expect(await position()).toEqual(original);
  const coordinate = String(before + Math.sign(d));
  await car.press(key);
  await expect(car).toHaveAttribute(axis, coordinate);
  await game.getByRole("button", { name: "ביטול מהלך" }).click();
  expect(await position()).toEqual(original);
  await car.click();
  await game.locator(`[data-direction="${key}"]`).click();
  await expect(car).toHaveAttribute(axis, coordinate);
  await game.getByRole("button", { name: "התחלה מחדש" }).click();
  expect(await position()).toEqual(original);
  await expect(game.getByRole("button", { name: "ביטול מהלך" })).toBeDisabled();
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("A cancelled touch returns to the same place and a completed swipe stays in its lane", async ({
    page,
  }) => {
    const game = await open(page, 2);
    const { car, from, to, axis, other, lane, before, d } = await hint(
      page,
      game,
    );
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
      await expect(car).toHaveAttribute("data-moving", "true");
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(car).not.toHaveAttribute("data-moving", "true");
      await expect(car).toHaveAttribute(
        axis,
        String(type === "touchCancel" ? before : before + d),
      );
      await expect(car).toHaveAttribute(other, lane!);
    }
  });
});
