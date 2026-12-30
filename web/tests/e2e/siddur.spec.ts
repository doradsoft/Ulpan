import { type Page, expect, test } from "./test";

async function setLevel(page: Page, level: number) {
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  await expect(page.getByTestId("words-board")).toBeVisible();
}

async function enter(page: Page) {
  await page.goto("/game/prayer_order/");
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
}

test("BIG opens the pointed weekday siddur on demand and keeps placed cards after reading", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 720 });
  const texts: string[] = [];
  page.on("request", (request) => {
    if (request.url().endsWith("/siddur.tsv")) texts.push(request.url());
  });
  await enter(page);
  const open = page.getByTestId("siddur-open");
  for (const level of [0, 1]) {
    await setLevel(page, level);
    await expect(open).toHaveCount(0);
  }
  await setLevel(page, 2);
  const first = page.locator('[data-layout="order"] [data-slot="0"]');
  await page
    .getByTestId("words-board")
    .getByRole("button", { name: /ברכות השחר/ })
    .click();
  await first.click();
  await expect(first).toContainText("ברכות השחר");
  expect(texts).toHaveLength(0);
  const question = await page.getByTestId("game-question").innerText();
  await open.click();
  const panel = page.getByRole("dialog", { name: "סידור לימות החול" });
  const number = panel.getByTestId("siddur-number");
  const article = panel.getByTestId("siddur-page");
  await expect(panel.getByTestId("siddur-rite")).toHaveValue("ashkenaz");
  await expect(panel.getByTestId("siddur-service")).toHaveValue("shacharit");
  await expect(panel.getByTestId("siddur-text")).toContainText("מוֹדֶה אֲנִי");
  expect(texts).toHaveLength(1);
  await expect(panel.getByTestId("flip-prev")).toBeDisabled();
  await article.hover();
  await page.mouse.wheel(0, 340);
  await expect
    .poll(() => article.evaluate((el) => el.scrollTop))
    .toBeGreaterThan(0);
  await expect(number).toHaveText(/^1 \//);
  await panel.getByTestId("flip-next").click();
  await expect(number).toHaveText(/^2 \//);
  await expect(article).toHaveCount(1);
  expect(await article.evaluate((el) => el.scrollTop)).toBe(0);
  await page.keyboard.press("ArrowLeft");
  await expect(number).toHaveText(/^3 \//);
  await page.keyboard.press("ArrowRight");
  await expect(number).toHaveText(/^2 \//);
  await panel.getByTestId("flip-prev").click();
  await expect(number).toHaveText(/^1 \//);
  await panel.getByTestId("siddur-close").click();
  await expect(open).toBeFocused();
  await expect(first).toContainText("ברכות השחר");
  await expect(page.getByTestId("game-question")).toHaveText(question);
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
});

test("TEEN preserves a slip and layout across real RTL turns, service jumps, rite changes and Escape", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1100, height: 850 });
  await enter(page);
  await setLevel(page, 3);
  const slip = page
    .getByTestId("words-board")
    .locator("button[aria-pressed]")
    .first();
  await slip.click();
  await page.getByTestId("amidah-layout").click();
  await page.getByTestId("flip-next").click();
  await expect(page.locator('[data-slot="18"]')).toBeVisible();
  const open = page.getByTestId("siddur-open");
  await open.click();
  const panel = page.getByTestId("siddur-reader");
  const title = panel.getByTestId("siddur-title");
  const rite = panel.getByTestId("siddur-rite");
  const service = panel.getByTestId("siddur-service");
  const section = panel.getByTestId("siddur-section");
  await expect(title).toHaveText("עמידה · אבות");
  const blessing = panel.getByTestId("siddur-text");
  await expect(blessing).toContainText("בָּרוּךְ אַתָּה");
  await expect(blessing).toContainText("אַבְרָהָם");
  await expect(blessing.locator("small").first()).toContainText("[בעשי");
  const number = panel.getByTestId("siddur-number");
  const start = Number.parseInt(await number.innerText());
  await expect(panel.locator(".page")).toHaveCount(6);
  const box = (await panel.getByTestId("flip-page").boundingBox())!;
  const y = box.y + box.height * 0.75;
  await page.mouse.move(box.x + box.width * 0.14, y);
  await page.mouse.down();
  await page.mouse.move(box.x + box.width * 0.7, y - 40, { steps: 7 });
  await expect(panel.locator(".page--folded")).toHaveCount(2);
  await page.mouse.up();
  await expect(number).toHaveText(new RegExp(`^${start + 1} /`));
  await service.selectOption("mincha");
  await expect(title).toHaveText("אשרי");
  await section.selectOption({ label: "עמידה · אבות" });
  await expect(title).toHaveText("עמידה · אבות");
  const firstText = await panel.getByTestId("siddur-text").innerText();
  await rite.selectOption("mizrach");
  await expect(service).toHaveValue("mincha");
  await expect(title).toHaveText("עמידה · אבות");
  await expect(panel.getByTestId("siddur-text")).not.toHaveText(firstText);
  await page.keyboard.press("Escape");
  await expect(panel).toHaveCount(0);
  await expect(page.locator('[data-slot="18"]')).toBeVisible();
  await expect(slip).toHaveAttribute("aria-pressed", "true");
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 5");
  await page.reload();
  await setLevel(page, 3);
  await open.click();
  await expect(rite).toHaveValue("mizrach");
  await expect(service).toHaveValue("shacharit");
  await expect(title).toHaveText("עמידה · אבות");
});

test.describe("interrupted text download", () => {
  test.use({ serviceWorkers: "block" });

  test("a retry opens the book on a solved BIG board and the next round still has the reader", async ({
    page,
  }) => {
    await page.clock.install();
    await page.route("**/siddur.tsv", (route) => route.abort(), { times: 1 });
    await enter(page);
    await setLevel(page, 2);
    const board = page.getByTestId("words-board");
    const cards = [
      "ברכות השחר",
      "פסוקי דזמרה",
      "קריאת שמע וברכותיה",
      "תפילת העמידה",
      "עלינו לשבח",
    ];
    for (const [i, name] of cards.entries()) {
      await board.getByRole("button", { name }).click();
      // Tapping the last card places it automatically.
      if (i < cards.length - 1)
        await board.locator(`[data-slot="${i}"]`).click();
    }
    const advance = page.getByTestId("advance-button");
    await expect(advance).toBeVisible();
    const open = page.getByTestId("siddur-open");
    await open.press("Enter");
    const panel = page.getByTestId("siddur-reader");
    await panel.getByRole("button", { name: "נסו שוב" }).click();
    await expect(panel.getByTestId("siddur-title")).toHaveText("הכנה לתפילה");
    await page.clock.runFor(3000);
    await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
    await panel.getByTestId("siddur-close").click();
    await advance.click();
    await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
    await open.click();
    await expect(panel.getByTestId("siddur-title")).toHaveText("הכנה לתפילה");
  });
});

test.describe("scrollable paper on a phone", () => {
  test.use({
    hasTouch: true,
    isMobile: true,
    viewport: { width: 375, height: 720 },
  });

  test("vertical finger motion scrolls the prayer and a horizontal swipe still turns to the next page", async ({
    page,
  }) => {
    await enter(page);
    await setLevel(page, 2);
    await page.getByTestId("siddur-open").tap();
    const article = page.getByTestId("siddur-page");
    await expect(article).toBeVisible();
    const number = page.getByTestId("siddur-number");
    const touch = await page.context().newCDPSession(page);
    async function swipe(dx: number, dy: number) {
      const { x, y, width, height } = (await article.boundingBox())!;
      const start = { x: x + width / 4, y: y + height * 0.75 };
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [start],
      });
      for (let step = 1; step <= 6; step++)
        await touch.send("Input.dispatchTouchEvent", {
          type: "touchMove",
          touchPoints: [
            { x: start.x + (dx * step) / 6, y: start.y + (dy * step) / 6 },
          ],
        });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchEnd",
        touchPoints: [],
      });
    }
    await swipe(0, -305);
    await expect
      .poll(() =>
        article.evaluate(
          (el) => el.scrollHeight - el.scrollTop - el.clientHeight,
        ),
      )
      .toBeLessThan(2);
    await expect(number).toHaveText(/^1 \//);
    await swipe(145, 0);
    await expect(number).toHaveText(/^2 \//);
    expect(await article.evaluate((el) => el.scrollTop)).toBe(0);
  });
});
