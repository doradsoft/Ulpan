import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page) {
  await page.goto("/game/tangram/");
  const game = page.getByTestId("tangram");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  return game;
}

async function center(item: Locator) {
  const r = await item.boundingBox();
  if (!r) throw new Error("The tile is missing");
  return { x: r.x + r.width / 2, y: r.y + r.height / 2 };
}

// Measure the projected centroids of the visible hint polygons. No access
// to the puzzle state or the offline solution bank is needed.
async function hintCenters(page: Page) {
  await page.getByTestId("hint-button").click();
  const seams = page.locator("[data-seam]");
  await expect(seams).toHaveCount(7);
  return seams.evaluateAll((nodes) =>
    nodes.map((node) => {
      const shape = node as SVGPolygonElement;
      const mid = new DOMPoint();
      for (const point of Array.from(shape.points)) {
        mid.x += point.x / shape.points.length;
        mid.y += point.y / shape.points.length;
      }
      const { x, y } = mid.matrixTransform(shape.getScreenCTM()!);
      return { x, y };
    }),
  );
}

test("Place, move, undo, reset, reject overlap and fill all seven pieces through the visual hint", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1220, height: 930 });
  const game = await open(page);
  const piece = (i: number) => page.getByTestId(`tan-${i}`);
  const placed = game.locator("[data-placed]");
  await expect(game.locator("[data-seam]")).toHaveCount(0);
  const positions = await hintCenters(page);
  const square = positions[5];
  const from = await center(piece(5));
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(square.x, square.y, { steps: 7 });
  await expect(game.locator('[data-preview="valid"]')).toBeVisible();
  await page.mouse.up();
  await expect(placed).toHaveCount(1);
  await expect(game.locator("[data-seam]")).toHaveCount(0);
  const first = await placed.getAttribute("points");

  // A square can be moved away from its suggested place to another legal
  // position. Locate one by examining only the rendered silhouette.
  const other = await game
    .getByRole("button", { name: /לוח הרכבה/ })
    .locator("polygon")
    .first()
    .evaluate((node, original) => {
      const outline = node as SVGPolygonElement;
      const rect = outline.getBBox();
      for (let x = 1; x < rect.width; x++)
        for (let y = 1; y < rect.height; y++) {
          const spot = new DOMPoint(x, y).matrixTransform(
            outline.getScreenCTM()!,
          );
          if (Math.hypot(original.x - spot.x, original.y - spot.y) < 5)
            continue;
          const offsets = [-0.95, -0.5, 0.5, 0.95];
          if (
            offsets.every((dx) =>
              offsets.every((dy) =>
                outline.isPointInFill(new DOMPoint(x + dx, y + dy)),
              ),
            )
          )
            return { x: spot.x, y: spot.y };
        }
      throw new Error("No second position for this square");
    }, square);
  await page.mouse.move(square.x, square.y);
  await page.mouse.down();
  await page.mouse.move(other.x, other.y, { steps: 6 });
  await page.mouse.up();
  await expect(placed).not.toHaveAttribute("points", first!);
  const undo = game.getByRole("button", { name: "ביטול מהלך" });
  await undo.click();
  await expect(placed).toHaveAttribute("points", first!);
  await game.getByRole("button", { name: "איפוס" }).click();
  await expect(placed).toHaveCount(0);
  await undo.click();
  await expect(placed).toHaveCount(1);

  const triangle = await center(piece(0));
  await page.mouse.move(triangle.x, triangle.y);
  await page.mouse.down();
  await page.mouse.move(square.x, square.y, { steps: 5 });
  await expect(game.locator('[data-preview="invalid"]')).toBeVisible();
  await page.mouse.up();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await expect(placed).toHaveCount(1);
  for (const i of [6, 4, 3, 2, 1, 0]) {
    await piece(i).click();
    await page.mouse.click(positions[i].x, positions[i].y);
  }
  await expect(placed).toHaveCount(7);
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 3");
});

test("TEEN can flip only the parallelogram, turn it and undo both changes", async ({
  page,
}) => {
  const game = await open(page);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 4");
  const flip = game.getByRole("button", { name: /היפוך/ });
  await game.getByTestId("tan-2").press("Enter");
  await expect(flip).toBeDisabled();
  const para = game.getByTestId("tan-6");
  await para.click();
  const shape = para.locator("polygon");
  const before = await shape.getAttribute("points");
  await flip.click();
  await expect(shape).not.toHaveAttribute("points", before!);
  const flipped = await shape.getAttribute("points");
  await game.getByRole("button", { name: /סיבוב/ }).click();
  await expect(shape).not.toHaveAttribute("points", flipped!);
  const undo = game.getByRole("button", { name: "ביטול מהלך" });
  await undo.click();
  await expect(shape).toHaveAttribute("points", flipped!);
  await undo.click();
  await expect(shape).toHaveAttribute("points", before!);
  await expect(undo).toBeDisabled();
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("Cancelling a finger drag leaves the silhouette empty, then a single drop places the triangle", async ({
    page,
  }) => {
    const board = await open(page);
    const [to] = await hintCenters(page);
    const from = await center(board.getByTestId("tan-0"));
    const touch = await page.context().newCDPSession(page);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [from],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [to],
      });
      await expect(board.locator('[data-preview="valid"]')).toBeVisible();
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(board.locator("[data-preview]")).toHaveCount(0);
      await expect(board.locator("[data-placed]")).toHaveCount(
        type === "touchEnd" ? 1 : 0,
      );
    }
  });
});
