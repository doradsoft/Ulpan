import { type Page, expect, test } from "./test";

async function start(page: Page, level: number) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/symmetry/");
  await expect(page.locator(".mirror-game")).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  return page.getByTestId("hint-button");
}
test("a toddler can drag the actual reflected half to the mirror", async ({
  page,
}) => {
  const hint = await start(page, 0);
  await expect(page.locator(".mirror-tray button")).toHaveCount(2);
  await hint.click();
  await page
    .locator(".mirror-tray button[data-lit=true]")
    .dragTo(page.locator(".mirror-blank"));
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await expect(page.locator(".mirror-pair img")).toHaveCount(2);
});
test("paint is reversible and the example remains fixed", async ({ page }) => {
  const hint = await start(page, 2);
  await expect(page.locator("[data-way=water]")).toBeVisible();
  await hint.click();
  const example = page.locator("path[data-fixed=true][data-lit=true]");
  const paint = await example.getAttribute("fill");
  const index = await page
    .locator("path[data-fixed=false][data-lit=true]")
    .getAttribute("data-cell");
  const target = page.locator(`path[data-cell="${index}"]`);
  const blank = await target.getAttribute("fill");
  await page.locator(".mirror-pot[data-lit=true]").click();
  await example.click();
  await expect(example).toHaveAttribute("fill", paint!);
  await target.click();
  await expect(target).toHaveAttribute("fill", paint!);
  await target.click();
  await expect(target).toHaveAttribute("fill", blank!);
});
test("a teen folds along distinct axes and decides when no mirrors remain", async ({
  page,
}) => {
  const hint = await start(page, 3);
  const fold = page.getByRole("button", { name: "מקפלים!" });
  const finish = page.getByRole("button", { name: "אין עוד!" });
  await finish.click();
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  for (let i = 1; i <= 6; i++) {
    await expect(fold).toBeEnabled();
    await hint.click();
    // The knob may already overlap the hint dot. Both rotate the same hinge.
    const dot = page.getByTestId("mirror-hint").locator("circle").first();
    await expect(dot).toBeVisible();
    const bounds = await dot.boundingBox();
    if (!bounds) throw Error("The hint must be on the sheet");
    await page.mouse.click(
      bounds.x + bounds.width / 2,
      bounds.y + bounds.height / 2,
    );
    await fold.click();
    await expect(page.locator(".mirror-tools [role=status]")).toHaveText(
      `קווי מראה: ${i}`,
    );
    await expect(fold).toBeEnabled();
    await hint.click();
    await expect(
      page.locator(
        "[data-testid=mirror-hint],.mirror-tools button[data-lit=true]",
      ),
    ).toHaveCount(1);
    if ((await finish.getAttribute("data-lit")) === "true") break;
  }
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await expect(finish).toHaveAttribute("data-lit", "true");
  await finish.click();
  await page.getByTestId("advance-button").click();
  await expect(
    page.locator("[data-way=quarters] [data-fixed=false]"),
  ).toHaveCount(27);
});
