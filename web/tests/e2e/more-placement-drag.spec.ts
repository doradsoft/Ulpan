import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, id: string) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto(`/game/${id}/`);
  await expect(page.locator("[data-drag-piece]").first()).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
}

async function center(locator: Locator) {
  const box = await locator.boundingBox();
  if (!box) throw new Error("Expected a visible piece or destination");
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

// A stationary press on a spoken choice previews it. Resolve both endpoints
// before pressing so Playwright's target checks can't turn a drag into a hold.
async function dragChoice(page: Page, from: Locator, to: Locator) {
  const [start, end] = await Promise.all([center(from), center(to)]);
  await page.mouse.move(start.x, start.y);
  await page.mouse.down();
  await page.mouse.move(end.x, end.y, { steps: 3 });
  await expect(from).toHaveAttribute("data-dragging", "true");
  if ((await to.getAttribute("data-destination")) !== null)
    await expect(to).toHaveAttribute("data-over", "true");
  else await expect(to).not.toHaveAttribute("data-over", "true");
  await page.mouse.up();
}

test("the pile fills the exact dropped slice once and ignores a release outside the cake", async ({
  page,
}) => {
  await open(page, "slices");
  const pile = page.getByTestId("slice-pile");
  const first = page.getByTestId("cake-slot-0");
  const second = page.getByTestId("cake-slot-1");
  await pile.dragTo(page.getByTestId("game-question"));
  await expect(page.getByText(/נבחרו 0 מתוך/)).toBeVisible();
  await pile.dragTo(second);
  await expect(second).toHaveAttribute("fill", "#F59E0B");
  await expect(first).toHaveAttribute("fill", "#FFF8EA");
  await expect(page.getByText(/נבחרו 1 מתוך/)).toBeVisible();
});

test("a dragged degree takes precedence over the pending selection and locks its slot", async ({
  page,
}) => {
  await open(page, "sanctity");
  const jerusalem = page.getByRole("button", { name: "ירושלים", exact: true });
  const mount = page.getByRole("button", { name: "הר הבית", exact: true });
  await mount.click();
  await dragChoice(
    page,
    jerusalem,
    page.getByRole("button", { name: "דרגה 2", exact: true }),
  );
  const complete = page.getByRole("button", { name: "2. ירושלים" });
  await expect(complete).toBeVisible();
  await dragChoice(page, mount, complete);
  await expect(mount).toBeEnabled();
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await mount.click();
  await page.getByRole("button", { name: "דרגה 3", exact: true }).click();
  await expect(page.getByRole("button", { name: "3. הר הבית" })).toBeVisible();
});

test("a print letter must match the handwritten letter, then both stay locked", async ({
  page,
}) => {
  await open(page, "cursive_match");
  const print = page.locator("button[data-drag-piece]").first();
  const letter = (await print.innerText()).trim();
  const right = page.locator(`button[data-destination="${letter}"]`);
  const wrong = page
    .locator(`button[data-destination]:not([data-destination="${letter}"])`)
    .first();
  await print.dragTo(wrong);
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await print.dragTo(right);
  await expect(page.locator("[data-drop-board] button:disabled")).toHaveCount(
    2,
  );
  await expect(page.locator("button[data-destination]")).toHaveCount(2);
});

test("two drags through the same rhyme bead complete one triple", async ({
  page,
}) => {
  await open(page, "rhymes");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-2").click();
  await expect(page.getByTestId(/^rhyme-/)).toHaveCount(9);
  const lit = page.locator("[data-drop-board] .choice-tile--selected");
  await page
    .getByTestId(/^rhyme-/)
    .first()
    .click({ delay: 550 });
  await expect(lit).toHaveCount(0);
  await page.getByTestId("hint-button").click();
  await expect(lit).toHaveCount(3);
  const [first, middle, last] = (
    await lit.evaluateAll((tiles) =>
      tiles.map((tile) => tile.getAttribute("data-testid")!),
    )
  ).map((id) => page.getByTestId(id));
  await dragChoice(page, first, middle);
  await expect(lit).toHaveCount(2);
  await dragChoice(page, middle, last);
  await expect(
    page.locator("[data-drop-board] .choice-tile--correct"),
  ).toHaveCount(3);
  await expect(page.locator("button[data-destination]")).toHaveCount(6);
});

test("a magic stone lands on the chosen blank and can still be returned by tap", async ({
  page,
}) => {
  await open(page, "magic_squares");
  const stone = page.locator("button[data-drag-piece]").first();
  const number = await stone.innerText();
  const blanks = page.locator("button[data-destination]");
  const before = await blanks.count();
  const cell = page
    .locator("[data-drop-board] button:enabled:not([data-drag-piece])")
    .last();
  await stone.dragTo(cell);
  await expect(cell).toHaveText(number);
  await expect(blanks).toHaveCount(before - 1);
  await cell.click();
  await expect(blanks).toHaveCount(before);
  await expect(stone).toHaveText(number);
});

test("a lead connects free terminals on different parts and tapping removes it", async ({
  page,
}) => {
  await open(page, "circuit");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-2").click();
  const pin = (n: number) => page.getByTestId(`circuit-pin-${n}`);
  const wires = page.getByTestId("circuit-count");
  await expect(wires).toContainText("0 מתוך 3");
  await pin(0).dragTo(pin(1));
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(wires).toContainText("0 מתוך 3");
  await pin(0).dragTo(pin(2));
  await expect(wires).toContainText("1 מתוך 3");
  await expect(pin(0)).not.toHaveAttribute("data-drag-piece");
  await pin(2).click();
  await expect(wires).toContainText("0 מתוך 3");
});

test("moving a matchstick previews only the stick and fills one empty groove", async ({
  page,
}) => {
  await open(page, "matchsticks");
  const stick = page.locator("g[data-drag-piece]").first();
  const groove = page.locator("g[data-destination]").first();
  const from = await center(stick);
  const to = await center(groove);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 8 });
  await expect(page.locator("svg[data-drag-preview] line")).toHaveCount(1);
  await expect(groove).toHaveAttribute("data-over", "true");
  await page.mouse.up();
  await expect(page.locator("[data-drag-preview]")).toHaveCount(0);
  await expect(page.getByText(/הוזזו 1 מתוך/)).toBeVisible();
});

test.describe("touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("a cancelled shop drag adds nothing, a drop adds one, and a tap adds another", async ({
    page,
  }) => {
    await open(page, "lang_shop");
    const product = page.getByTestId(/^shop-product-/).first();
    const basket = page.getByTestId("shop-basket");
    const client = await page.context().newCDPSession(page);
    const from = await center(product);
    const to = await center(basket);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      // A zero-duration fling suppresses the next tap in Chromium.
      const start = Date.now() / 1000 - (type === "touchCancel" ? 0.7 : 0.3);
      await client.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [from],
        timestamp: start,
      });
      await client.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [to],
        timestamp: start + 0.15,
      });
      await expect(page.locator("img[data-drag-preview]")).toBeVisible();
      await client.send("Input.dispatchTouchEvent", {
        type,
        touchPoints: [],
        timestamp: start + 0.3,
      });
      await expect(page.locator("[data-drag-preview]")).toHaveCount(0);
      await expect(basket).toContainText(
        type === "touchCancel" ? "הסל ריק" : "×1",
      );
    }
    await product.tap();
    await expect(basket).toContainText("×2");
  });
});
