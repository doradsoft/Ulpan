import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 1 | 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/color_paths/");
  const game = page.getByTestId("color-paths");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const cells = game.locator("[data-cell]");
  if ((await cells.count()) !== (level + 3) ** 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(cells).toHaveCount((level + 3) ** 2);
  await expect(game.locator("[data-dot]")).toHaveCount((level + 2) * 2);
  await expect(game.locator("[data-route],[data-example]")).toHaveCount(0);
  return game;
}

// Collect the visible dashed sample only. Each subsequent hint depends on
// what the player actually completed in this session.
async function example(page: Page, game: Locator) {
  await page.getByTestId("hint-button").click();
  const line = game.locator("[data-example]");
  await expect(line).toHaveCount(1);
  return line.evaluate((node) => {
    const route = node as SVGPolylineElement;
    const matrix = route.getScreenCTM()!;
    const stride = route.ownerSVGElement!.viewBox.baseVal.width / 100;
    return Array.from(route.points).map((pt) => {
      const { x, y } = new DOMPoint(pt.x, pt.y).matrixTransform(matrix);
      return {
        x,
        y,
        id: Math.floor(pt.y / 100) * stride + Math.floor(pt.x / 100),
      };
    });
  });
}

type Route = Awaited<ReturnType<typeof example>>;
async function drag(page: Page, route: Route) {
  await page.mouse.move(route[0].x, route[0].y);
  await page.mouse.down();
  for (let i = 1; i < route.length; i++) {
    const { x, y } = route[i];
    // Deliberately send a single event for a complete straight run.
    if (
      i < route.length - 1 &&
      (route[i - 1].x === route[i + 1].x || route[i - 1].y === route[i + 1].y)
    )
      continue;
    await page.mouse.move(x, y);
  }
  await page.mouse.up();
}

test("Follow three marked pairs with fast mouse strokes and adjacent taps, including undo and redraw", async ({
  page,
}) => {
  const game = await open(page, 1);
  const markShapes = await game
    .locator("[data-dot] path")
    .evaluateAll((nodes) => nodes.map((n) => n.getAttribute("d")));
  expect(new Set(markShapes).size).toBe(3);
  for (const mark of markShapes)
    expect(markShapes.filter((m) => m === mark)).toHaveLength(2);
  const first = await example(page, game);
  await drag(page, first);
  const pipe = game.locator('[data-route="0"]');
  await expect(pipe).toHaveCount(1);
  expect(
    await pipe.evaluate((n) => (n as SVGPolylineElement).points.length),
  ).toBe(first.length);
  await expect(game.locator("[data-example]")).toHaveCount(0);
  await game.getByRole("button", { name: "ביטול מהלך" }).click();
  await expect(pipe).toHaveCount(0);
  await drag(page, first.slice().reverse());
  const second = await example(page, game);
  for (const point of second)
    await game.locator(`[data-cell="${point.id}"]`).click();
  await expect(game.locator("[data-route]")).toHaveCount(2);
  const last = await example(page, game);
  await drag(page, last);
  await expect(game.getByRole("status")).toContainText("מילאתם את הלוח");
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 4");
  await expect(game.locator("[data-route]")).toHaveCount(0);
});

test("A timed hint leaves the board empty and a keyboard path can be backtracked and reset", async ({
  page,
}) => {
  const game = await open(page, 3);
  const route = await example(page, game);
  await expect(game.locator("[data-example]")).toHaveCount(0, {
    timeout: 7000,
  });
  await expect(game.locator("[data-route]")).toHaveCount(0);
  const cell = (i: number) => game.locator(`[data-cell="${route[i].id}"]`);
  await cell(0).press("Enter");
  const delta = route[1].id - route[0].id;
  await page.keyboard.press(
    delta === 1
      ? "ArrowRight"
      : delta === -1
        ? "ArrowLeft"
        : delta === 6
          ? "ArrowDown"
          : "ArrowUp",
  );
  await expect(cell(1)).toBeFocused();
  await page.keyboard.press("Enter");
  await expect(game.locator("[data-route]")).toHaveCount(1);
  await cell(0).press("Enter");
  await expect(game.locator("[data-route]")).toHaveCount(0);
  await cell(1).press("Enter");
  await game.getByRole("button", { name: "התחלה מחדש" }).click();
  await expect(game.locator("[data-route],[data-tip]")).toHaveCount(0);
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("A finger can draw a complete path, but cancelling discards the preview", async ({
    page,
  }) => {
    const game = await open(page, 2);
    const route = await example(page, game);
    const touch = await page.context().newCDPSession(page);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      const [start, ...rest] = route;
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [{ x: start.x, y: start.y }],
      });
      for (const { x, y } of rest)
        await touch.send("Input.dispatchTouchEvent", {
          type: "touchMove",
          touchPoints: [{ x, y }],
        });
      await expect(game.locator("[data-route]")).toHaveCount(1);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(game.locator("[data-route]")).toHaveCount(
        type === "touchCancel" ? 0 : 1,
      );
    }
    await expect(game.locator("strong")).toContainText("1 מתוך 4");
  });
});
