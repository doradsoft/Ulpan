import { type Locator, type Page, expect, test } from "@playwright/test";
import materials from "../../public/generated/data/materials.json";
import samples from "../../public/generated/data/samples.json";

const index: Record<string, { image: string; description: string }> = samples;

async function start(page: Page, slug: string) {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.goto(`/game/${slug}/`);
  await expect(page.locator(".sample-context")).toContainText("20 °C");
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
}

async function expectSample(label: Locator) {
  const symbol = await label.getAttribute("data-symbol");
  const sample = index[symbol!];
  const image = label.locator("img");
  await expect(image).toHaveAttribute("src", `/generated/${sample.image}`);
  await expect(image).toHaveAccessibleName(sample.description);
  await expect(image).toHaveJSProperty("complete", true);
  expect(
    await image.evaluate((el: HTMLImageElement) => el.naturalWidth),
  ).toBeGreaterThan(0);
  await expect(label.locator(".sample-formula")).toContainText(symbol!);
  await expect(label.locator("strong")).toHaveText(/[א-ת]/);
}

test("the periodic table leaves vacancies neutral and accepts the dragged sample and the tapped sample", async ({
  page,
}) => {
  await start(page, "elements");
  const tray = page.getByTestId(/^spatial-piece-/);
  const vacancies = page.locator(".element-cell[data-destination]");
  await expect(vacancies).toHaveCount(3);
  await expect(vacancies.locator("img")).toHaveCount(0);
  await expect(vacancies.first()).toHaveText(/^\d+$/);
  for (const sample of await page.locator(".matter-sample").all())
    await expectSample(sample);
  const id = await tray
    .last()
    .locator(".matter-sample")
    .getAttribute("data-symbol");
  const destination = page.getByTestId(`element-slot-${id}`);
  await tray.last().dragTo(destination);
  await expect(tray).toHaveCount(2);
  await expectSample(destination.locator(".matter-sample"));
  await page.setViewportSize({ width: 1024, height: 768 });
  await tray.first().click();
  await destination.click();
  await expect(tray).toHaveCount(2);
  for (let i = 0; i < 2; i++) {
    const symbol = await tray
      .last()
      .locator(".matter-sample")
      .getAttribute("data-symbol");
    await tray.last().click();
    await page.getByTestId(`element-slot-${symbol}`).click();
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await page.getByTestId("advance-button").click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(vacancies).toHaveCount(5);
  await expect(vacancies.first()).toHaveText("?");
  await expect(vacancies.locator(".matter-sample")).toHaveCount(0);
});

for (const game of ["STATES", "MAGNETS"] as const) {
  test(`${game} shows samples at the right time, including after a retry`, async ({
    page,
  }) => {
    await start(page, game.toLowerCase());
    const tray = page.getByTestId(/^drop-item-/);
    const first = tray.first().locator(".matter-sample");
    const symbol = await first.getAttribute("data-symbol");
    const target = materials[game].groups.find((group) =>
      group.items.some((item) => item.symbol === symbol),
    )!;
    if (game === "STATES") {
      await expect(page.locator(".material-board img")).toHaveCount(0);
      await page.getByTestId("hint-button").click();
      await expect(page.locator(".material-board img")).toHaveCount(0);
    } else await expectSample(first);
    await tray.first().click();
    await page
      .locator(`[data-destination]:not([data-destination="${target.name}"])`)
      .first()
      .click();
    await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
    if (game === "STATES")
      await expect(page.locator(".material-board img")).toHaveCount(0);
    const bin = page.locator(`[data-destination="${target.name}"]`);
    await tray.first().dragTo(bin);
    await expectSample(bin.locator(`[data-symbol="${symbol}"]`));
    if (game === "STATES") await expect(tray.locator("img")).toHaveCount(0);
  });
}

test("the temperature sample is tappable and both controls stay usable on a narrow phone", async ({
  page,
}) => {
  await start(page, "temperature");
  const prompt = page.getByTestId("temperature-sample");
  await expectSample(prompt.locator(".matter-sample"));
  await prompt.click();
  await expect(page.locator(".temperature-display > div bdi")).toHaveText([
    /^-?\d+ °C$/,
    /^-?\d+ °C$/,
  ]);
  for (const id of ["boiling-slider", "melting-slider"]) {
    const slider = page.getByTestId(id);
    await expect(slider).toBeEnabled();
    const box = await slider.boundingBox();
    expect(box!.width).toBeGreaterThan(72);
    expect(box!.x + box!.width).toBeLessThanOrEqual(320);
  }
});
