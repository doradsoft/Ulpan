import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: number) {
  await page.goto("/game/block_models/");
  const board = page.getByTestId("block-models");
  await expect(board).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  if (level !== 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(board.locator("[data-drag-piece]")).toHaveCount(2 * level + 1);
  return board;
}

async function center(item: Locator) {
  const rect = await item.boundingBox();
  if (!rect) throw new Error("Block not visible");
  return { x: rect.x + rect.width / 2, y: rect.y + rect.height / 2 };
}

// Read the color and cell positions visible on the sample, never hidden answers.
async function modelFor(board: Locator, block: Locator) {
  const color = await block.getAttribute("data-color");
  const sample = board.locator(`[data-model-cell][data-color="${color}"]`);
  const cells = await sample.evaluateAll((nodes) =>
    nodes.map((n) => Number(n.getAttribute("data-model-cell"))),
  );
  const destination = board.locator(`[data-destination="${cells.at(-1)}"]`);
  return { color, cells, destination };
}

test("Drag the shape alone, keep it after an incorrect drop, preview and lock its entire footprint", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1152, height: 864 });
  const board = await open(page, 1);
  const tray = board.locator("[data-drag-piece]");
  const piece = tray.first();
  const { color, cells, destination } = await modelFor(board, piece);
  const other = await modelFor(board, tray.last());
  await piece.dragTo(other.destination);
  await expect(other.destination).toHaveAttribute("data-miss", "true");
  await expect(tray).toHaveCount(3);
  await tray.last().click();
  const from = await center(piece.locator("[data-square]").first());
  const to = await center(destination);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 8 });
  const ghost = page.locator("[data-drag-preview]");
  await expect(ghost).toBeVisible();
  await expect(ghost.locator("[data-square]")).toHaveCount(cells.length);
  await expect(ghost.locator("b")).toHaveCount(0);
  await expect(board.locator("[data-preview]")).toHaveCount(cells.length);
  await page.mouse.up();
  await expect(ghost).toHaveCount(0);
  await expect(board.locator(`[data-placed="${color}"]`)).toHaveCount(
    cells.length,
  );
  await expect(tray).toHaveCount(2);
  await expect(board.locator("[data-preview]")).toHaveCount(0);
  await expect(board.locator("[data-model-cell]")).toHaveCount(9);
});

test("BIG solves four different boards in reverse tray order using placement and rotation hints", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.emulateMedia({ reducedMotion: "reduce" });
  const board = await open(page, 2);
  const rotate = board.getByRole("button", { name: "סיבוב" });
  const hint = page.getByTestId("hint-button");
  const layouts = new Set<string>();
  for (let step = 1; step <= 4; step++) {
    const tray = board.locator("[data-drag-piece]");
    await expect(tray).toHaveCount(5);
    const model = board.locator("[data-model-cell]");
    const layout = await model.evaluateAll((nodes) => {
      const colors = nodes.map((n) => n.getAttribute("data-color"));
      return colors.map((c) => colors.indexOf(c)).join("");
    });
    layouts.add(layout);
    let turned = false;
    for (let count = 5; count > 0; count--) {
      const last = tray.last();
      const { cells, destination } = await modelFor(board, last);
      await last.press("Enter");
      await hint.click();
      await expect(last).toHaveAttribute("data-hint", "true");
      await expect(board.locator("[data-destination][data-hint]")).toHaveCount(
        cells.length,
      );
      if (await rotate.getAttribute("data-hint")) {
        await destination.click();
        await expect(destination).toHaveAttribute("data-miss", "true");
        await expect(tray).toHaveCount(count);
        await rotate.click();
        turned = true;
      }
      await destination.click();
      await expect(tray).toHaveCount(count - 1);
    }
    expect(turned).toBe(true);
    await expect(board.locator("[data-placed]")).toHaveCount(16);
    await expect(model).toHaveCount(16);
    if (step < 4) await page.getByTestId("advance-button").click();
  }
  expect(layouts.size).toBe(4);
  await expect(page.getByTestId("game-progress")).toContainText("4 מתוך 4");
});

test.describe("touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("Cancel a finger drag with no placement, then drop exactly one block", async ({
    page,
  }) => {
    const board = await open(page, 1);
    const tray = board.locator("[data-drag-piece]");
    const piece = tray.last();
    const { cells, destination } = await modelFor(board, piece);
    const touch = await page.context().newCDPSession(page);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [await center(piece)],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [await center(destination)],
      });
      await expect(board.locator("[data-preview]")).toHaveCount(cells.length);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(
        page.locator("[data-drag-preview], [data-preview]"),
      ).toHaveCount(0);
      await expect(tray).toHaveCount(type === "touchCancel" ? 3 : 2);
      await expect(board.locator('[aria-pressed="true"]')).toHaveCount(0);
    }
  });
});
