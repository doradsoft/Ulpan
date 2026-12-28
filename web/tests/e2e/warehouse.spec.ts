import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 1 | 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/warehouse/");
  const game = page.getByTestId("warehouse");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const boxes = game.locator("[data-box]");
  if ((await boxes.count()) !== level) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(boxes).toHaveCount(level);
  await expect(
    game.getByRole("switch", { name: "השלמת מילים" }),
  ).not.toBeChecked();
  return game;
}

async function position(game: Locator) {
  return game
    .locator("[data-player],[data-box]")
    .evaluateAll((items) =>
      items.map((n) => [
        n.getAttribute("data-cell"),
        n.getAttribute("data-box"),
      ]),
    );
}

async function hint(page: Page, game: Locator) {
  await page.getByTestId("hint-button").click();
  const arrow = game.locator("[data-direction][data-hint]");
  const cell = game.locator("[data-cell][data-hint]");
  await expect(arrow).toBeEnabled();
  await expect(cell).toBeVisible();
  return { arrow, cell };
}

test("Use an adjacent tile, keyboard and arrows to solve a board, including a final push into the word slot", async ({
  page,
}) => {
  const game = await open(page, 1);
  const start = await position(game);
  const player = game.locator("[data-player]");
  const undo = game.getByRole("button", { name: "ביטול מהלך" });
  await expect(game.getByTestId("warehouse-verse")).toHaveCount(0);
  const first = await hint(page, game);
  const at = await first.cell.getAttribute("data-cell");
  await first.cell.click();
  await expect(player).toHaveAttribute("data-cell", at!);
  await undo.click();
  expect(await position(game)).toEqual(start);

  await game.getByRole("switch").click();
  const verse = game.getByTestId("warehouse-verse");
  const word = await game.locator("[data-box] b").innerText();
  await expect(verse.locator("strong")).toHaveText(/בראשית|אבות/);
  await expect(verse.locator("[data-gap]")).toHaveText("1___");
  for (let turn = 0; turn < 6; turn++) {
    const { arrow, cell } = await hint(page, game);
    const dest = await cell.getAttribute("data-cell");
    const d = await arrow.getAttribute("data-direction");
    const keys: Record<string, string> = {
      R: "ArrowRight",
      L: "ArrowLeft",
      U: "ArrowUp",
      D: "ArrowDown",
    };
    if (turn % 2 === 0) await page.keyboard.press(keys[d!]);
    else await arrow.click();
    await expect(player).toHaveAttribute("data-cell", dest!);
    if (await game.locator("[data-box][data-target]").count()) break;
  }
  await expect(verse.locator('[data-gap][data-correct="true"]')).toContainText(
    word,
  );
  await expect(game.locator('[data-box][data-target="1"]')).toHaveCount(1);
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
  await expect(game.getByRole("switch")).toBeChecked();
});

test("Three numbered RTL gaps and destinations survive switching, with the same original deal after reset", async ({
  page,
}) => {
  const game = await open(page, 3);
  const start = await position(game);
  const toggle = game.getByRole("switch");
  await toggle.click();
  const verse = game.getByTestId("warehouse-verse");
  const excerpt = await verse.innerText();
  const words = await game.locator("[data-box] b").allInnerTexts();
  expect(words.length).toBe(3);
  await expect(verse).toHaveCSS("direction", "rtl");
  await expect(verse.locator("[data-gap]")).toHaveText([
    "1___",
    "2___",
    "3___",
  ]);
  for (let n = 1; n <= 3; n++)
    await expect(game.locator(`[data-target="${n}"]`)).toContainText(String(n));
  const { arrow } = await hint(page, game);
  await arrow.click();
  await expect.poll(() => position(game)).not.toEqual(start);
  await game.getByRole("button", { name: "התחלה מחדש" }).click();
  expect(await position(game)).toEqual(start);
  await (await hint(page, game)).cell.click();
  await toggle.click();
  await expect(verse).toHaveCount(0);
  expect(await position(game)).toEqual(start);
  await toggle.click();
  expect(await verse.innerText()).toBe(excerpt);
  expect(await game.locator("[data-box] b").allInnerTexts()).toEqual(words);
});

async function center(node: Locator) {
  const box = await node.boundingBox();
  if (!box) throw new Error("Missing square");
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("A cancelled gesture does nothing and one swipe moves exactly one square", async ({
    page,
  }) => {
    const game = await open(page, 2);
    const player = game.locator("[data-player]");
    const start = await position(game);
    const { cell } = await hint(page, game);
    const at = await cell.getAttribute("data-cell");
    const from = await center(player);
    const to = await center(cell);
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
      // Pause over the destination before lifting the finger. With a
      // zero-duration flick Chromium may consume the next tap to stop a fling.
      await page.waitForTimeout(160);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      if (type === "touchCancel") expect(await position(game)).toEqual(start);
    }
    await expect(player).toHaveAttribute("data-cell", at!);
    // Keep the swipe and tap on one touchscreen.
    const undo = await center(game.getByRole("button", { name: "ביטול מהלך" }));
    await touch.send("Input.dispatchTouchEvent", {
      type: "touchStart",
      touchPoints: [undo],
    });
    await touch.send("Input.dispatchTouchEvent", {
      type: "touchEnd",
      touchPoints: [],
    });
    await expect.poll(() => position(game)).toEqual(start);
  });
});
