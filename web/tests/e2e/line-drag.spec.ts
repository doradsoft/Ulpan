import { readFileSync } from "node:fs";
import type { Locator } from "@playwright/test";
import type { VisualCurriculumJson } from "../../src/games/clientData";
import { type Page, expect, test } from "./test";

const { fragrances }: VisualCurriculumJson = JSON.parse(
  readFileSync("public/generated/data/visual.json", "utf8"),
);

const pending = (page: Page) => page.getByTestId("pending-wire");
const locked = (page: Page) => page.locator(".choice-tile--correct");

async function open(page: Page) {
  await page.goto("/game/fragrance/");
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await expect(page.getByTestId(/^line-right-/)).toHaveCount(2);
  return Promise.all(
    [0, 1].map(async (i) => {
      const right = page.getByTestId(`line-right-${i}`);
      const name = await right.locator(".spoken-word-wrap").innerText();
      const item = fragrances.find((f) => f.name === name);
      if (!item) throw new Error(`Unknown specimen ${name}`);
      const left = page
        .getByTestId(/^line-left-/)
        .filter({ hasText: item.blessing });
      await expect(left).toBeVisible();
      return { right, left };
    }),
  );
}

async function center(tile: Locator) {
  const box = await tile.boundingBox();
  if (!box) throw new Error("Missing line endpoint");
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

test("a live wire joins either direction and ignores locked endpoints", async ({
  page,
}) => {
  const [first, second] = await open(page);
  const start = await center(first.right);
  const end = await center(first.left);
  await page.mouse.move(start.x, start.y);
  await page.mouse.down();
  await page.mouse.move((start.x + end.x) / 2, start.y, { steps: 4 });
  await expect(pending(page)).toHaveAttribute("stroke", "#E69A10");
  const middle = Number(await pending(page).getAttribute("x2"));
  await page.mouse.move(end.x, end.y, { steps: 4 });
  await expect
    .poll(async () => Number(await pending(page).getAttribute("x2")))
    .toBeLessThan(middle);
  await expect(locked(page)).toHaveCount(0);
  await page.mouse.up();
  await expect(pending(page)).toHaveCount(0);
  await expect(first.left).toHaveClass(/choice-tile--correct/);
  await expect(first.right).toHaveClass(/choice-tile--correct/);
  await page.setViewportSize({ width: 390, height: 844 });
  await first.right.dragTo(second.left);
  await second.right.dragTo(first.left);
  await expect(locked(page)).toHaveCount(2);
  await expect(page.locator(".choice-tile--selected")).toHaveCount(0);
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  await second.left.dragTo(second.right);
  await expect(locked(page)).toHaveCount(4);
  await page.getByTestId("advance-button").click();
  await expect(locked(page)).toHaveCount(0);
  await expect(page.locator(".choice-tile--selected")).toHaveCount(0);
});

test("invalid drops and muted holds preserve a tap; wrong pairs retry and keyboard selection still works", async ({
  page,
}) => {
  const [first, second] = await open(page);
  await second.right.click();
  await second.left.click({ delay: 550 });
  await first.right.dragTo(second.right);
  const start = await center(first.left);
  await page.mouse.move(start.x, start.y);
  await page.mouse.down();
  await page.mouse.move(2, 2, { steps: 4 });
  await page.mouse.up();
  await expect(pending(page)).toHaveCount(0);
  await expect(second.right).toHaveClass(/choice-tile--selected/);
  await expect(locked(page)).toHaveCount(0);
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  // The drag's own origin takes precedence over the pending tap.
  await first.right.dragTo(second.left);
  await expect(page.getByTestId("missed-wire")).toHaveAttribute(
    "stroke",
    "#B52F1E",
  );
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(page.locator(".choice-tile--selected")).toHaveCount(0);
  await expect(page.getByTestId("missed-wire")).toHaveCount(0);
  await page.keyboard.press("1");
  const slot = Number(await first.left.getAttribute("data-line-slot"));
  await page.keyboard.press(slot === 0 ? "a" : "b");
  await expect(locked(page)).toHaveCount(2);
  await second.left.click();
  await second.right.click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test.describe("finger input", () => {
  test.use({ hasTouch: true, viewport: { width: 375, height: 760 } });
  test("touch cancellation leaves no selection, then a direct drop locks exactly one pair", async ({
    page,
  }) => {
    const [first, second] = await open(page);
    const from = await center(first.left);
    const to = await center(first.right);
    const client = await page.context().newCDPSession(page);
    async function drag(end: "touchCancel" | "touchEnd") {
      // Pace the synthetic drag without sleeping. Chromium treats an instant
      // swipe as a fling and can skip the click for the very next real tap.
      const start = Date.now() / 1000 - (end === "touchCancel" ? 0.7 : 0.3);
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
      await expect(pending(page)).toHaveCount(1);
      await client.send("Input.dispatchTouchEvent", {
        type: end,
        touchPoints: [],
        timestamp: start + 0.3,
      });
    }
    await drag("touchCancel");
    await expect(pending(page)).toHaveCount(0);
    await expect(locked(page)).toHaveCount(0);
    await expect(page.locator(".choice-tile--selected")).toHaveCount(0);
    await drag("touchEnd");
    await expect(locked(page)).toHaveCount(2);
    await second.right.tap();
    await expect(second.right).toHaveClass(/choice-tile--selected/);
    await second.left.tap();
    await expect(page.getByTestId("advance-button")).toBeVisible();
  });
});
