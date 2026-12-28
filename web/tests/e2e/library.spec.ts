import { expect, test } from "./test";

test("On a phone, players can read the credits and privacy policy without losing the filtered library", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/");
  await page.getByTestId("age-1").click();
  await page.getByTestId("open-credits").click();
  const credits = page.getByRole("dialog", { name: "מקורות וקריינות" });
  await expect(credits).toContainText("Piper Hebrew");
  const license = credits.getByRole("heading", {
    name: "ONNX Runtime License",
  });
  await license.scrollIntoViewIfNeeded();
  await expect(license).toBeInViewport();
  await page.keyboard.press("Escape");
  await expect(credits).toBeHidden();

  await page.getByTestId("open-privacy").click();
  const policy = page.getByRole("dialog", {
    name: "מדיניות פרטיות ותנאי שימוש",
  });
  const instructions = policy.getByText(/ניקוי המטמון בתחתית מסך הבית/);
  await instructions.scrollIntoViewIfNeeded();
  await expect(instructions).toBeInViewport();
  await expect(instructions).toHaveCSS("user-select", "text");
  await policy.getByRole("button", { name: "סגירה" }).click();
  await expect(policy).toBeHidden();
  await expect(page.getByTestId("age-1")).toBeChecked();
});

test("Both store links point to Ulpan and horizontal rows keep the raised outline visible", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1280, height: 900 });
  await page.goto("/");
  await expect(page.getByRole("link", { name: /Google Play/ })).toHaveAttribute(
    "href",
    "https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&gl=IL&hl=iw",
  );
  await expect(page.getByRole("link", { name: /App Store/ })).toHaveAttribute(
    "href",
    "https://apps.apple.com/il/app/id6849685047",
  );
  const row = page.getByTestId("carousel-ARITHMETIC");
  const neighbor = page.getByTestId("game-card-WORD_PROBLEMS");
  const top = await neighbor.evaluate((el) => el.getBoundingClientRect().top);
  for (const card of [
    row.getByTestId("game-card-ADDITION"),
    row.getByTestId("series-card-SHELF_MATH"),
  ]) {
    await card.hover();
    await card.evaluate(async (el) => {
      await Promise.all(
        el.getAnimations().map((animation) => animation.finished),
      );
    });
    const bounds = await card.evaluate((el) => {
      const frame = el.parentElement!.getBoundingClientRect();
      const rect = el.getBoundingClientRect();
      const stacked = Number.parseFloat(getComputedStyle(el).marginTop);
      return {
        top: rect.top - stacked - frame.top,
        bottom: frame.bottom - rect.bottom,
      };
    });
    expect(bounds.top).toBeGreaterThanOrEqual(0);
    expect(bounds.bottom).toBeGreaterThanOrEqual(5);
    expect(
      await neighbor.evaluate((el) => el.getBoundingClientRect().top),
    ).toBe(top);
  }
});

test("Series and single games have equal fronts and artwork below the stack and badge", async ({
  page,
}) => {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  const shelf = page.getByTestId("series-card-SHELF_MATH");
  await expect(shelf).toBeVisible();
  await page.evaluate(() => document.fonts.ready);
  for (const width of [1328, 820, 390, 280]) {
    await page.setViewportSize({ width, height: 844 });
    await shelf.scrollIntoViewIfNeeded();
    const layout = await shelf.evaluate((card) => {
      const row = card.parentElement!;
      const neighbor = row.querySelector('[data-testid="game-card-ADDITION"]')!;
      const box = (el: Element) => {
        const { top, bottom, width } = el.getBoundingClientRect();
        return { top, bottom, width };
      };
      const face = (el: Element) => ({
        frame: box(el),
        art: box(el.querySelector(".library-card-art")!),
        titleTop: box(el.querySelector(".library-card-title")!).top,
      });
      const badge = card
        .querySelector(".series-count-badge")!
        .getBoundingClientRect();
      const art = card
        .querySelector(".library-card-art")!
        .getBoundingClientRect();
      return {
        series: face(card),
        single: face(neighbor),
        backs: getComputedStyle(card, "::before").boxShadow,
        headroom: box(card).top - box(row).top,
        gap: art.top - badge.bottom,
        offset: badge.left + badge.width / 2 - (art.left + art.width / 2),
      };
    });
    expect(layout.series).toEqual(layout.single);
    expect(layout.backs).not.toBe("none");
    expect(layout.headroom).toBeGreaterThanOrEqual(10);
    expect(layout.gap).toBeGreaterThanOrEqual(3);
    expect(Math.abs(layout.offset)).toBeLessThan(1);
  }
});

test("Rows scroll to the chosen starting card and preserve series progress and filter on return", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  const row = page.getByTestId("carousel-ARITHMETIC");
  const series = row.getByTestId("series-card-SHELF_MATH");
  await page.getByTestId("age-2").click();
  // Remember the last selected page. The shelf series starts on page two,
  // with both number puzzles following it.
  const last = row.locator(".page-dot-btn").nth(1);
  await last.click();
  await expect(last).toHaveAttribute("aria-current", "true");
  await expect(row.getByTestId("game-card-WORD_PROBLEMS")).toBeInViewport({
    ratio: 0.99,
  });
  await expect(row.getByTestId("game-card-ADDITION")).not.toBeInViewport();
  await page.evaluate(() => window.scrollTo(0, 180));
  await series.click();
  await expect(page.getByTestId("series-progress")).toContainText("שיחקתם 0");
  await page.getByTestId("series-play-next").click();
  await expect(page.getByTestId("game-question")).toBeVisible();
  await page.getByTestId("game-home").click();
  await expect(page.getByTestId("series-progress")).toContainText("שיחקתם 1");
  await page.getByTestId("series-back").click();
  await expect(page.getByTestId("age-2")).toBeChecked();
  await expect.poll(() => page.evaluate(() => window.scrollY)).toBe(180);
  await expect(last).toHaveAttribute("aria-current", "true");
  await expect(row.getByTestId("game-card-WORD_PROBLEMS")).toBeInViewport({
    ratio: 0.99,
  });
  await expect(series).toContainText("1/");
});

test("Touch-size addition keeps both operands, signs and result in one physical row and restarts when switching modes", async ({
  page,
}) => {
  await page.setViewportSize({ width: 320, height: 720 });
  await page.goto("/game/addition/");
  const left = page.getByTestId("addend-0");
  const right = page.getByTestId("addend-1");
  await expect(left).toBeVisible();
  await page.getByTestId("sound-toggle").click();
  const positions = await page
    .locator(
      ".addition-equation button,.addition-equation>div>span,.addition-equation strong",
    )
    .evaluateAll((els) =>
      els.map((el) => {
        const r = el.getBoundingClientRect();
        return { x: r.x, y: r.y + r.height / 2 };
      }),
    );
  expect(positions).toHaveLength(5);
  for (let i = 1; i < positions.length; i++) {
    expect(positions[i].x).toBeGreaterThan(positions[i - 1].x);
    expect(positions[i].y).toBeCloseTo(positions[0].y, 0);
  }
  await left.click();
  await expect(left).toHaveText(/^\d+$/);
  await expect(right.locator(".addition-objects")).toBeVisible();
  await right.click();
  const sum = Number(await left.innerText()) + Number(await right.innerText());
  const answers = page.locator(".addition-choices");
  const correct = answers.getByRole("button", {
    name: String(sum),
    exact: true,
  });
  await answers.locator(`button:not([aria-label="${sum}"])`).first().click();
  await expect(page.getByTestId("feedback-footer")).toHaveText("נסו שוב");
  await correct.click();
  await expect(page.getByTestId("addition-result")).toHaveText(String(sum));
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 5");
  await page.getByRole("button", { name: "מספרים" }).click();
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 5");
  await expect(page.getByTestId("game-question")).toContainText("מה הסכום");
  await expect(left).toHaveText(/^\d{2}$/);
});

test("Difficulty dialog leaves unsupported levels disabled and Escape preserves the game", async ({
  page,
}) => {
  await page.goto("/game/tefillin/");
  const q = page.getByTestId("game-question");
  await expect(q).toBeVisible();
  const prompt = await q.textContent();
  await page.getByTestId("difficulty-button").click();
  await expect(page.getByTestId("level-stop-0")).toBeDisabled();
  await expect(page.getByTestId("level-stop-1")).toBeDisabled();
  await expect(page.getByTestId("level-stop-2")).toBeChecked();
  await page.keyboard.press("Escape");
  await expect(page.getByRole("dialog")).toBeHidden();
  await expect(q).toHaveText(prompt!);
});

test("The typing field and its button fit a narrow phone", async ({ page }) => {
  await page.setViewportSize({ width: 320, height: 653 });
  await page.goto("/game/typing/");
  for (const id of ["typing-input", "typing-submit"]) {
    const box = (await page.getByTestId(id).boundingBox())!;
    expect(box.x).toBeGreaterThanOrEqual(0);
    expect(box.x + box.width).toBeLessThanOrEqual(320);
  }
});
