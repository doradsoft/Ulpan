import { expect, test } from "@playwright/test";

test("moving past the target cancels success, pausing on it solves one board", async ({
  page,
}) => {
  await page.goto("/game/slices/");
  const add = page.getByRole("button", { name: /הוספת פרוסה/ });
  await expect(add).toBeVisible();
  const target = Number(
    (await page.getByTestId("game-question").innerText()).match(/(\d+)\//)?.[1],
  );
  expect(target).toBeGreaterThan(0);
  const advance = page.getByTestId("advance-button");
  await page.clock.install();
  await page.clock.pauseAt(new Date(Date.now() + 300));
  for (let i = 0; i < target; i++) await add.click();
  await page.clock.fastForward(600);
  await add.click();
  await page.clock.fastForward(1000);
  await expect(advance).toHaveCount(0);
  await page.getByRole("button", { name: /ביטול פרוסה/ }).click();
  await page.clock.fastForward(910);
  await expect(advance).toBeVisible();
  await advance.click();
  await page.clock.fastForward(1000);
  await expect(advance).toHaveCount(0);
  await expect(page.getByText(/נבחרו 0 מתוך/)).toBeVisible();
});
test("a long press on a rhyme previews without threading or making a mistake", async ({
  page,
}) => {
  await page.goto("/game/rhymes/");
  const bead = page.locator('button[data-testid^="rhyme-"]').first();
  await expect(bead).toBeVisible();
  const background = () =>
    bead.evaluate((el) => getComputedStyle(el).backgroundColor);
  const initial = await background();
  await bead.hover();
  await page.mouse.down();
  await page.waitForTimeout(580);
  await page.mouse.up();
  expect(await background()).toBe(initial);
  await bead.click();
  await expect.poll(background).not.toBe(initial);
});
