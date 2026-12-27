import { type Locator, type Page, expect, test } from "@playwright/test";
import materials from "../../public/generated/data/materials.json";
import matter from "../../public/generated/data/matter.json";
import samples from "../../public/generated/data/samples.json";

const index: Record<string, { image: string; description: string }> = samples;

async function start(page: Page, slug: string) {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.goto(`/game/${slug}/`);
  await expect(page.locator(".sample-context")).toContainText("20 °C");
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.evaluate(() => {
    const spoken: string[] = [];
    Object.assign(window, { spoken });
    const post = Worker.prototype.postMessage;
    Worker.prototype.postMessage = function (this: Worker, ...args: unknown[]) {
      const request = args[0] as { type: string; text: string };
      if (request?.type === "synthesize") spoken.push(request.text);
      Reflect.apply(post, this, args);
    };
  });
}

async function expectReplayOnly(page: Page, control: Locator) {
  const name = await control.locator("strong").innerText();
  const speech = () =>
    page.evaluate(() => (window as unknown as { spoken: string[] }).spoken);
  const state = () =>
    page.evaluate(() => ({
      selected: document
        .querySelector(".choice-tile--selected")
        ?.getAttribute("data-testid"),
      progress: document.querySelector('[data-testid="game-progress"]')
        ?.textContent,
      open: document.querySelectorAll(
        '[data-destination], [data-testid^="drop-item-"]',
      ).length,
    }));
  const before = await state();
  await control.click();
  expect(await speech()).not.toContain(name);
  await page.getByTestId("sound-toggle").click();
  await control.click();
  await expect.poll(speech).toContain(name);
  await page.getByTestId("sound-toggle").click();
  expect(await state()).toEqual(before);
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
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
  await expectReplayOnly(
    page,
    page.locator(".element-cell:not([data-destination])").first(),
  );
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
  await expectReplayOnly(page, destination);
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
  test(`${game} keeps samples visible from the initial deal through hints, retries and placement`, async ({
    page,
  }) => {
    await start(page, game.toLowerCase());
    const tray = page.getByTestId(/^drop-item-/);
    const first = tray.first().locator(".matter-sample");
    const symbol = await first.getAttribute("data-symbol");
    const target = materials[game].groups.find((group) =>
      group.items.some((item) => item.symbol === symbol),
    )!;
    const count = await tray.count();
    for (const sample of await tray.locator(".matter-sample").all()) {
      await expectSample(sample);
      await expect(sample.locator("img")).toBeVisible();
      await expect(sample.locator(".sample-formula")).toBeInViewport();
    }
    await page.getByTestId("hint-button").click();
    await expect(tray.locator("img")).toHaveCount(count);
    await tray.first().click();
    await page
      .locator(`[data-destination]:not([data-destination="${target.name}"])`)
      .first()
      .click();
    await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
    await expectSample(first);
    await expect(tray.locator("img")).toHaveCount(count);
    const bin = page.locator(`[data-destination="${target.name}"]`);
    await tray.first().dragTo(bin);
    await expectSample(bin.locator(`[data-symbol="${symbol}"]`));
    await expectReplayOnly(page, bin.locator("button.sample-replay"));
    await expect(tray.locator("img")).toHaveCount(count - 1);
  });
}

test("the temperature sample is tappable and both controls stay usable on a narrow phone", async ({
  page,
}) => {
  await start(page, "temperature");
  const prompt = page.getByTestId("temperature-sample");
  await expectSample(prompt.locator(".matter-sample"));
  await prompt.click();
  const boundaries = page.locator(".temperature-display > div bdi");
  await expect(boundaries).toHaveText(["?", "?"]);
  await expect(page.getByTestId("numeric-guide")).toHaveCount(0);
  for (const id of ["boiling-slider", "melting-slider"]) {
    const slider = page.getByTestId(id);
    await expect(slider).toBeEnabled();
    const box = await slider.boundingBox();
    expect(box!.width).toBeGreaterThan(72);
    expect(box!.x + box!.width).toBeLessThanOrEqual(320);
  }
  const melting = page.getByTestId("melting-slider");
  const boiling = page.getByTestId("boiling-slider");
  await melting.press("Home");
  await expect(melting).toHaveAttribute("aria-valuetext", /נמוך מדי.*העלו/);
  await expect(page.getByTestId("melting-control")).toContainText("↑");
  await expect(boundaries.first()).toHaveText("?");
  await boiling.press("End");
  await expect(boiling).toHaveAttribute("aria-valuetext", /גבוה מדי.*הורידו/);
  await expect(page.getByTestId("boiling-control")).toContainText("↓");
  await expect(page.getByTestId("numeric-guide")).toHaveCount(2);
  const symbol = await prompt
    .locator("[data-symbol]")
    .getAttribute("data-symbol");
  const target = matter.materials.find((s) => s.symbol === symbol)!;
  for (const [slider, degree] of [
    [melting, target.melt],
    [boiling, target.boil],
  ] as const) {
    await slider.fill(String(degree - 1));
    await slider.press("ArrowUp");
    await expect(slider).toBeDisabled();
    await expect(slider).toHaveValue(String(degree));
  }
  await page.getByTestId("advance-button").click();
  await expect(boundaries).toHaveText(["?", "?"]);
  await expect(page.getByTestId("numeric-guide")).toHaveCount(0);
});
