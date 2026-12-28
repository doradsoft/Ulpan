import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 1 | 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/sum_pyramid/");
  const game = page.getByTestId("sum-pyramid");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const rows = level + 2;
  if (!(await game.locator(`[data-rows="${rows}"]`).count())) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(game.locator("[data-brick]")).toHaveCount(
    (rows * (rows + 1)) / 2,
  );
  return game;
}

function brick(game: Locator, i: number) {
  return game.locator(`[data-brick="${i}"]`);
}
function digit(game: Locator, n: number) {
  return game.getByRole("button", { name: String(n), exact: true });
}

test("Explicit check, error recovery and locking on the small board using the number keys and keypad", async ({
  page,
}) => {
  const game = await open(page, 1);
  const base = (await game.locator("[data-given] span").allTextContents()).map(
    Number,
  );
  expect(base).toHaveLength(3);
  const left = base[0] + base[1];
  const right = base[1] + base[2];
  const check = game.getByRole("button", { name: "בדיקה" });
  await brick(game, 2).click();
  await page.getByTestId("hint-button").click();
  await expect(brick(game, 2)).toHaveAttribute("data-inferred", "true");
  await expect(game.locator("[data-support]")).toHaveCount(2);
  await expect(game.getByRole("status")).toHaveText(
    `${base[1]} + ${base[2]} = ?`,
  );
  await digit(game, 0).click();
  await expect(brick(game, 2)).toBeEnabled();
  await check.click();
  await expect(brick(game, 2)).toHaveAttribute("data-error", "true");
  await expect(game.locator("[data-correct]")).toHaveCount(0);
  await game.getByRole("button", { name: "מחיקה" }).click();
  await digit(game, right).click();
  await expect(brick(game, 2)).toBeEnabled();
  await check.click();
  await expect(brick(game, 2)).toBeDisabled();
  await expect(brick(game, 2)).toHaveAttribute("data-correct", "true");

  // The top can be selected and filled before the other middle brick.
  await brick(game, 0).click();
  await page.keyboard.press("9");
  await page.keyboard.press("Backspace");
  for (const n of String(left + right)) await page.keyboard.press(n);
  await page.keyboard.press("Enter");
  await expect(brick(game, 0)).toBeDisabled();
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await page.keyboard.press(String(left));
  await page.keyboard.press("Enter");
  await expect(game.locator("[data-correct]")).toHaveCount(3);
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
  expect(
    (await game.locator("[data-given] span").allTextContents()).map(Number),
  ).not.toEqual(base);
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("Solve a five-row board using only the two visible numbers highlighted by each clue", async ({
    page,
  }) => {
    const game = await open(page, 3);
    const count = await game.locator("[data-brick]:enabled").count();
    let subtract = false;
    for (let solved = 0; solved < count; solved++) {
      await page.getByTestId("hint-button").tap();
      const support = game.locator("[data-support] span");
      await expect(support).toHaveCount(2);
      const known = (await support.allTextContents())
        .map(Number)
        .sort((a, b) => a - b);
      const formula = await game.getByRole("status").innerText();
      const [a, op, b] = formula.trim().split(/\s+/);
      expect([Number(a), Number(b)].sort((x, y) => x - y)).toEqual(known);
      const difference = op === "−";
      if (difference) subtract = true;
      const result = difference ? Number(a) - Number(b) : Number(a) + Number(b);
      const selected = Number(
        await game.locator("[data-inferred]").getAttribute("data-brick"),
      );
      for (const n of String(result)) await digit(game, Number(n)).tap();
      await expect(brick(game, selected)).toBeEnabled();
      await game.getByRole("button", { name: "בדיקה" }).tap();
      await expect(brick(game, selected)).toBeDisabled();
    }
    expect(subtract).toBe(true);
    await expect(page.getByTestId("advance-button")).toBeVisible();
    expect(await game.evaluate((el) => el.scrollWidth <= el.clientWidth)).toBe(
      true,
    );
  });
});
