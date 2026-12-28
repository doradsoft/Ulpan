import { expect, test } from "./test";

test("TEEN plays the generated square challenge, multiplication and the eight-stick fish on a phone", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/matchsticks/");
  const board = page.getByTestId("stick-game");
  await expect(board).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  for (const [kind, moves] of [
    ["exercise", 2],
    ["squares", 3],
    ["product", 2],
    ["fish", 3],
  ] as const) {
    await expect(board).toHaveAttribute("data-kind", kind);
    if (kind === "fish")
      await expect(board.locator("g[data-drag-piece]")).toHaveCount(8);
    for (let i = 1; i <= moves; i++) {
      await page.getByTestId("hint-button").click();
      const from = board.locator('g[data-hint="from"]');
      const to = await board
        .locator('g[data-hint="to"]')
        .getAttribute("data-destination");
      await from.click();
      await board.locator(`g[data-destination="${to}"]`).click();
      await expect(board).toContainText(`הוזזו ${i} מתוך ${moves}`);
      if (i === 1 && kind === "squares") {
        await page.getByTestId("stick-undo").click();
        await expect(board).toContainText("הוזזו 0 מתוך 3");
        await page.getByTestId("hint-button").click();
        await from.click();
        await board.locator(`g[data-destination="${to}"]`).click();
      }
    }
    const next = page.getByTestId("advance-button");
    await expect(next).toBeVisible();
    // A browser outline measured in SVG units can cover the solved board.
    const stick = board.locator('g[role="button"]').first();
    await stick.focus();
    await expect(stick).toHaveCSS("outline-style", "none");
    if (kind !== "fish") await next.click();
  }
});
