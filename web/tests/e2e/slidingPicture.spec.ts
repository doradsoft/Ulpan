import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 1 | 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/sliding_picture/");
  const game = page.getByTestId("sliding-picture");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const tiles = game.locator("[data-tile]");
  const count = (level + 2) ** 2 - 1;
  if ((await tiles.count()) !== count) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(tiles).toHaveCount(count);
  await expect(game.locator("[data-tile]:enabled").first()).toBeVisible();
  return game;
}

async function center(item: Locator) {
  const box = await item.boundingBox();
  if (!box) throw new Error("Missing tile");
  return { x: box.x + box.width / 2, y: box.y + box.height / 2 };
}

async function readBoard(game: Locator) {
  return game.locator("[data-tile]").evaluateAll((nodes) => {
    const tiles = new Array<number>(nodes.length + 1).fill(nodes.length);
    for (const node of nodes)
      tiles[Number(node.getAttribute("data-position"))] = Number(
        node.getAttribute("data-tile"),
      );
    return tiles;
  });
}

// Search using the visible pieces only, independently of the game's shuffle history.
function solveSmall(start: number[]) {
  const queue = [{ tiles: start, path: [] as number[] }];
  const seen = new Set([start.join(",")]);
  for (const { tiles, path } of queue) {
    if (tiles.every((id, i) => i === id)) return path;
    if (path.length >= 8) continue;
    const blank = tiles.indexOf(8);
    for (let i = 0; i < 9; i++) {
      if (
        Math.abs((i % 3) - (blank % 3)) +
          Math.abs(Math.floor(i / 3) - Math.floor(blank / 3)) !==
        1
      )
        continue;
      const next = tiles.slice();
      [next[i], next[blank]] = [next[blank], next[i]];
      const key = next.join(",");
      if (seen.has(key)) continue;
      seen.add(key);
      queue.push({ tiles: next, path: [...path, i] });
    }
  }
  throw new Error("The 3×3 puzzle is not reachable in eight moves");
}

test("Restore the centered crop, see the complete scene and proceed to a different painting", async ({
  page,
}) => {
  await page.setViewportSize({ width: 360, height: 760 });
  const game = await open(page, 1);
  const story = game.locator("strong").first();
  const firstStory = await story.innerText();
  expect(firstStory.length).toBeGreaterThan(0);
  const original = await readBoard(game);
  const solution = solveSmall(original);
  expect(solution.length).toBeGreaterThan(1);
  const src = await game.locator("image").first().getAttribute("href");
  await page.getByTestId("hint-button").click();
  const reference = page.getByTestId("sliding-reference");
  await expect(reference).toHaveAttribute("src", src!);
  await expect(reference).toHaveCSS("object-fit", "cover");
  await expect(game.locator("[data-tile]:enabled")).toHaveCount(0);
  await expect(reference).toBeHidden({ timeout: 7000 });
  expect(await readBoard(game)).toEqual(original);
  for (const at of solution)
    await game.locator(`[data-position="${at}"]`).click();
  const complete = page.getByTestId("sliding-complete");
  await expect(complete).toHaveAttribute("src", src!);
  await expect(complete).toHaveCSS("object-fit", "contain");
  await expect(game.locator('[data-tile="8"][data-position="8"]')).toHaveCount(
    1,
  );
  await expect(game.locator("[data-blank]")).toHaveCount(0);
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 3");
  await expect(story).not.toHaveText(firstStory);
  await expect(game.locator("image").first()).not.toHaveAttribute("href", src!);
});

test("Dragging into the opening moves exactly one tile, undo and restart keep the same deal", async ({
  page,
}) => {
  const game = await open(page, 2);
  const original = await readBoard(game);
  const tile = game.locator("[data-tile]:enabled").first();
  const from = await center(tile);
  const to = await center(game.locator("[data-blank]"));
  const at = Number(await tile.getAttribute("data-position"));
  const undo = game.getByRole("button", { name: "ביטול מהלך" });
  const restart = game.getByRole("button", { name: "התחלה מחדש" });
  await expect(undo).toBeDisabled();
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 6 });
  await expect(game.locator("[data-moving]")).toHaveCount(1);
  await page.mouse.up();
  const expected = original.slice();
  expected[original.indexOf(15)] = original[at];
  expected[at] = 15;
  await expect.poll(() => readBoard(game)).toEqual(expected);
  await undo.click();
  expect(await readBoard(game)).toEqual(original);
  await tile.press("Enter");
  await expect.poll(() => readBoard(game)).toEqual(expected);
  await restart.click();
  expect(await readBoard(game)).toEqual(original);
  await expect(undo).toBeDisabled();
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("Every tile clips to its own square in phone portrait and landscape, and a cancelled drag is safe", async ({
    page,
  }) => {
    const game = await open(page, 3);
    const grid = game.getByRole("group", { name: "לוח התמונה" });
    for (const viewport of [
      { width: 844, height: 390 },
      { width: 390, height: 844 },
    ]) {
      await page.setViewportSize(viewport);
      const inside = await grid.evaluate((node) => {
        const box = node.getBoundingClientRect();
        const unit = box.width / 5;
        return (
          box.left >= 0 &&
          box.right <= innerWidth &&
          document.documentElement.scrollWidth <= innerWidth &&
          Array.from(node.querySelectorAll("[data-tile]")).every((tile) => {
            const pos = Number(tile.getAttribute("data-position"));
            const svg = tile.querySelector("svg")!;
            const rect = svg.getBoundingClientRect();
            return (
              getComputedStyle(svg).overflow === "hidden" &&
              Math.abs(rect.left - box.left - unit * (pos % 5)) < 1 &&
              Math.abs(rect.top - box.top - unit * Math.floor(pos / 5)) < 1 &&
              Math.abs(rect.width - unit) < 1 &&
              Math.abs(rect.height - unit) < 1
            );
          })
        );
      });
      expect(inside).toBe(true);
    }
    const tile = game.locator("[data-tile]:enabled").first();
    const from = await center(tile);
    const to = await center(game.locator("[data-blank]"));
    const original = await readBoard(game);
    const at = Number(await tile.getAttribute("data-position"));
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
      await expect(game.locator("[data-moving]")).toHaveCount(1);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(game.locator("[data-moving]")).toHaveCount(0);
      if (type === "touchCancel")
        expect(await readBoard(game)).toEqual(original);
    }
    await expect(game.locator("[data-blank]")).toHaveAttribute(
      "data-blank",
      String(at),
    );
    await expect(game.getByRole("status")).toContainText("1");
  });
});
