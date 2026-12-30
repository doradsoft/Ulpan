import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(
  page: Page,
  id: "prayer_order" | "hebrew_calendar",
  level: number,
) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto(`/game/${id}/`);
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  const book = page.getByTestId("flip-book");
  await expect(book).toBeVisible();
  return book;
}

async function swipe(page: Page, leaf: Locator, dy: number, dx = 0) {
  const box = (await leaf.boundingBox())!;
  const x = box.x + box.width / 2;
  const y = box.y + box.height / 2;
  await page.mouse.move(x, y);
  await page.mouse.down();
  await page.mouse.move(x + dx, y + dy, { steps: 6 });
  await page.mouse.up();
}

test("Calendar buttons, drags starting on dates and focused arrow keys agree without answering", async ({
  page,
}) => {
  const book = await open(page, "hebrew_calendar", 2);
  const dates = book.getByTestId("flip-page").getByRole("button");
  const previous = book.getByRole("button", { name: "החודש הקודם" });
  const next = book.getByRole("button", { name: "החודש הבא" });
  const question = page.getByTestId("game-question");
  const initial = await question.innerText();
  const start = Number(await book.getAttribute("data-page"));
  const date = dates.nth(12);
  await expect(next).toContainText("↑");
  await expect(previous).toContainText("↓");
  await swipe(page, date, -90);
  await expect(book).toHaveAttribute("data-page", String(start + 1));
  await swipe(page, date, 90);
  await expect(book).toHaveAttribute("data-page", String(start));
  await swipe(page, date, -18);
  await swipe(page, date, 3, 96);
  await date.press("ArrowLeft");
  await expect(book).toHaveAttribute("data-page", String(start));
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await date.press("ArrowUp");
  await expect(book).toHaveAttribute("data-page", String(start + 1));
  await page.keyboard.press("ArrowDown");
  await expect(book).toHaveAttribute("data-page", String(start));
  for (let i = 0; i < start; i++) await previous.click();
  await expect(previous).toBeDisabled();
  await swipe(page, date, 90);
  await expect(book).toContainText("תשרי");
  for (let i = 0; i < 11; i++) {
    await next.click();
    if (i === 6) {
      const festival = dates.nth(17);
      await expect(festival).toContainText("ל״ג בעומר");
      await expect(festival).toContainText("5/5");
    }
  }
  await expect(next).toBeDisabled();
  await swipe(page, date, -90);
  await expect(book).toContainText("אלול");
  await expect(question).toHaveText(initial);
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
});

test("a wheel turn moves one month even with trackpad momentum", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1024, height: 1000 });
  const book = await open(page, "hebrew_calendar", 2);
  await page.emulateMedia({ reducedMotion: "no-preference" });
  const start = Number(await book.getAttribute("data-page"));
  await book.getByTestId("flip-page").hover();
  await page.mouse.wheel(0, 100);
  await page.mouse.wheel(0, 60);
  await expect(book).toHaveAttribute("data-page", String(start + 1));
  await page.mouse.wheel(0, -100);
  await expect(book).toHaveAttribute("data-page", String(start));
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
});

test("LITTLE keeps a single month and dates still work", async ({ page }) => {
  const book = await open(page, "hebrew_calendar", 1);
  await expect(book.getByTestId("flip-prev")).toHaveCount(0);
  await expect(book.getByTestId("flip-next")).toHaveCount(0);
  const month = book.locator('[aria-live="polite"]');
  const title = await month.textContent();
  const date = book.getByRole("button").nth(10);
  await swipe(page, date, -95);
  await date.press("ArrowUp");
  await expect(month).toHaveText(title!);
  await page.getByTestId("hint-button").click();
  await book.locator("button[data-hint]").click();
  await expect(book.locator('button[aria-pressed="true"]')).toHaveCount(1);
});

test("Each TEEN question opens at its own month and its hint leads forward to an interactive date", async ({
  page,
}) => {
  const book = await open(page, "hebrew_calendar", 3);
  for (let i = 0; i < 4; i++) {
    const question = await page.getByTestId("game-question").innerText();
    const initial = question.includes("באייר")
      ? "אייר"
      : question.includes("המעוברת")
        ? "אדר א׳"
        : question.includes("שבט")
          ? "טבת"
          : "תשרי";
    await expect(book).toContainText(initial);
    await page.getByTestId("hint-button").click();
    const next = book.getByTestId("flip-next");
    await expect(next).toHaveAttribute("data-hint", "true");
    await next.click();
    await book.getByTestId("flip-page").locator("button[data-hint]").click();
    const advance = page.getByTestId("advance-button");
    await expect(advance).toBeVisible();
    if (i < 3) await advance.click();
  }
});

const destinations: Record<string, number> = {
  "משיב הרוח ומוריד הגשם": 1,
  "ותן טל ומטר": 8,
  "אתה חוננתנו": 3,
  "יעלה ויבוא": 16,
  "על הניסים": 17,
  "עננו: יחיד במנחה": 15,
  "עננו: שליח ציבור": 6,
};

test("Amidah preserves tapped and dragged slips, manual turns after hints and the RTL spread on resize", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 950 });
  const book = await open(page, "prayer_order", 3);
  const blessed = page.locator('[data-layout="amidah"]');
  const slot = (id: number) => blessed.locator(`[data-slot="${id}"]`);
  const slips = page.getByTestId("words-board").locator("button[aria-pressed]");
  const next = book.getByRole("button", { name: "העמוד הבא" });
  const prev = book.getByRole("button", { name: "העמוד הקודם" });
  await expect(prev).toBeDisabled();
  await expect(blessed.getByRole("button")).toHaveCount(10);
  await expect(slot(0)).toHaveText("אבות");
  await expect(slot(9)).toHaveText("קיבוץ גלויות");
  await slot(5).press("ArrowLeft");
  await expect(slot(18)).toBeVisible();
  await slot(15).press("ArrowRight");
  await expect(slot(0)).toBeVisible();
  await expect(slips).toHaveCount(3);
  const [first, second, third] = await slips.allInnerTexts();
  const id = destinations[first];
  const onFirst = id < 10;
  if (onFirst) await next.click();
  await slips.first().click();
  await page.getByTestId("hint-button").click();
  await expect(slot(id)).toHaveAttribute("data-hint", "true");
  await (onFirst ? next : prev).click();
  await expect(slot(id)).toHaveCount(0);
  await expect(slips.first()).toHaveAttribute("aria-pressed", "true");
  await (onFirst ? prev : next).click();
  await slot(id).click();
  await expect(slot(id)).toContainText(first);
  await expect(slips).toHaveCount(2);
  if (onFirst) await next.click();
  await expect(next).toBeDisabled();
  await expect(blessed.getByRole("button")).toHaveCount(9);
  await expect(slot(10)).toHaveText("דין");
  await expect(slot(18)).toHaveText("שלום");
  await page.setViewportSize({ width: 600, height: 950 });
  await expect(book).toHaveCount(0);
  await expect(blessed.getByRole("button")).toHaveCount(19);
  expect((await slot(0).boundingBox())!.x).toBeGreaterThan(
    (await slot(10).boundingBox())!.x,
  );
  await expect(slot(id)).toContainText(first);
  await slips.first().dragTo(slot(destinations[second]));
  await expect(slot(destinations[second])).toContainText(second);
  await expect(slips).toHaveCount(1);
  await page.setViewportSize({ width: 599, height: 950 });
  await expect(slot(18)).toBeVisible();
  await prev.click();
  if (onFirst) await expect(slot(id)).toContainText(first);
  if (destinations[third] >= 10) await next.click();
  await slips.first().click();
  await slot(destinations[third]).click();
  await page.getByTestId("advance-button").click();
  await expect(book).toHaveAttribute("data-page", "0");
  await expect(slips).toHaveCount(6);
  await expect(slot(1)).toHaveText("גבורות");
});

test("the spiral sheet follows the drag before committing a new month", async ({
  page,
}) => {
  await page.setViewportSize({ width: 375, height: 812 });
  const book = await open(page, "hebrew_calendar", 3);
  await page.emulateMedia({ reducedMotion: "no-preference" });
  const start = Number(await book.getAttribute("data-page"));
  const pages = book.locator(".flipbook--vertical .page");
  const front = pages.nth(2 * start);
  const back = pages.nth(2 * start + 1);
  const next = pages.nth(2 * start + 2);
  const box = (await front.getByRole("button").nth(20).boundingBox())!;
  const x = box.x + box.width / 2;
  const y = box.y + box.height / 2;
  const height = (await front.boundingBox())!.height;
  await page.mouse.move(x, y);
  await page.mouse.down();
  await page.mouse.move(x, y - 120, { steps: 8 });
  await expect(front).toHaveClass(/page--flipping/);
  await expect(back).toHaveClass(/page--flipping/);
  await expect(next.locator("button").nth(20)).toBeAttached();
  await expect(book).toHaveAttribute("data-page", String(start));
  expect((await front.boundingBox())!.height).toBeLessThan(height);
  const underlay = (await next.boundingBox())!;
  const lastDate = (await next.locator("button").last().boundingBox())!;
  expect(lastDate.y + lastDate.height).toBeLessThanOrEqual(
    underlay.y + underlay.height,
  );
  await page.mouse.move(x, y - height * 0.6, { steps: 4 });
  await expect(back).toBeVisible();
  expect((await back.boundingBox())!.y).toBeLessThan(
    (await next.boundingBox())!.y,
  );
  await page.mouse.up();
  await expect(book).toHaveAttribute("data-page", String(start + 1));
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await expect(next.getByRole("button").nth(20)).toBeVisible();
  await book.getByTestId("flip-prev").click();
  await expect(book).toHaveAttribute("data-page", String(start));
});

test("a wide siddur can fold a single leaf and return to the spread without losing a slip", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1100, height: 950 });
  await page.emulateMedia({ reducedMotion: "no-preference" });
  await page.goto("/game/prayer_order/");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  const toggle = page.getByTestId("amidah-layout");
  const slots = page.locator('[data-layout="amidah"]');
  await expect(slots.getByRole("button")).toHaveCount(19);
  const slip = page
    .getByTestId("words-board")
    .locator("button[aria-pressed]")
    .first();
  await slip.click();
  await toggle.click();
  await expect(toggle).toHaveText("שני עמודים");
  const book = page.getByTestId("flip-book");
  await expect(slots.getByRole("button")).toHaveCount(10);
  const box = (await book.getByTestId("flip-page").boundingBox())!;
  const x = box.x + box.width * 0.15;
  const y = box.y + box.height * 0.75;
  await page.mouse.move(x, y);
  await page.mouse.down();
  await page.mouse.move(x + box.width * 0.5, y - 40, { steps: 6 });
  await expect(book.locator(".page--folded")).toHaveCount(2);
  await expect(book).toHaveAttribute("data-page", "0");
  await page.mouse.up();
  await expect(book).toHaveAttribute("data-page", "1");
  await expect(slots.getByRole("button")).toHaveCount(9);
  await expect(slip).toHaveAttribute("aria-pressed", "true");
  await toggle.click();
  await expect(slots.getByRole("button")).toHaveCount(19);
  await expect(slip).toHaveAttribute("aria-pressed", "true");
  await toggle.click();
  await expect(book).toHaveAttribute("data-page", "1");
});

test.describe("touchscreen", () => {
  test.use({ hasTouch: true, viewport: { width: 375, height: 812 } });

  test("a vertical touch over a date can cancel, advance, return and still tap the answer", async ({
    page,
  }) => {
    const book = await open(page, "hebrew_calendar", 3);
    const start = Number(await book.getAttribute("data-page"));
    const touch = await page.context().newCDPSession(page);
    const date = book.getByTestId("flip-page").getByRole("button").nth(13);
    // Even a sub-millisecond CSS transition puts the day above the binding for one frame.
    const sheet = book
      .locator(".page")
      .filter({ has: page.getByRole("button") });
    await expect(sheet).toHaveCSS("transition-duration", "0s");
    await page.getByTestId("hint-button").tap();
    const scrollY = await page.evaluate(() => window.scrollY);
    for (const [dy, end, result] of [
      [-105, "touchCancel", start],
      [-105, "touchEnd", start + 1],
      [105, "touchEnd", start],
      [-105, "touchEnd", start + 1],
    ] as const) {
      const box = (await date.boundingBox())!;
      const x = box.x + box.width / 2;
      const y = box.y + box.height / 2;
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [{ x, y }],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [{ x, y: y + dy }],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: end,
        touchPoints: [],
      });
      await expect(book).toHaveAttribute("data-page", String(result));
      expect(await page.evaluate(() => window.scrollY)).toBe(scrollY);
      await expect(page.getByTestId("advance-button")).toHaveCount(0);
      await expect(page.getByTestId("feedback-footer")).not.toContainText(
        "נסו שוב",
      );
    }
    await book.getByTestId("flip-page").locator("button[data-hint]").tap();
    await expect(page.getByTestId("advance-button")).toBeVisible();
  });

  test("a cancelled turn preserves a selected slip and turning over a blessing never drops it", async ({
    page,
  }) => {
    const book = await open(page, "prayer_order", 3);
    const slip = page
      .getByTestId("words-board")
      .locator("button[aria-pressed]")
      .first();
    await slip.tap();
    const touch = await page.context().newCDPSession(page);
    const from = { x: 112, y: 355 };
    for (const [dx, end, result] of [
      [100, "touchCancel", "0"],
      [100, "touchEnd", "1"],
      [100, "touchEnd", "1"],
      [-72, "touchEnd", "0"],
    ] as const) {
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [from],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [{ x: from.x + dx, y: from.y }],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: end,
        touchPoints: [],
      });
      await expect(book).toHaveAttribute("data-page", result);
      await expect(slip).toHaveAttribute("aria-pressed", "true");
    }
    await expect(page.getByTestId("feedback-footer")).not.toContainText(
      "נסו שוב",
    );
    await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 5");
  });
});
