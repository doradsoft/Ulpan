import { expect, test } from "./test";

test("teen checkers requires a whole four- then five-piece chain before a match", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/checkers/");
  const enemy = page.getByRole("button", { name: /של היריב$/ });
  await expect(enemy.first()).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  for (const count of [4, 5]) {
    await expect(enemy).toHaveCount(count);
    for (let n = count; n > 0; n--) {
      await page.getByTestId("hint-button").click();
      const from = page.locator('button[data-hint="from"]');
      const to = page.locator('button[data-hint="to"]');
      await from.dragTo(to);
      await expect(enemy).toHaveCount(n - 1);
    }
    await page.getByTestId("advance-button").click();
  }
  await expect(enemy).toHaveCount(12);
});
