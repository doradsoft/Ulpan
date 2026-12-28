import type { Locator } from "@playwright/test";
import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

async function open(page: Page, level: 1 | 2 | 3) {
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/game/word_search/");
  const game = page.getByTestId("word-search");
  await expect(game).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  const cards = game.locator("[data-word]");
  if ((await cards.count()) !== level + 2) {
    await page.getByTestId("difficulty-button").click();
    await page.getByTestId(`level-stop-${level}`).click();
  }
  await expect(cards).toHaveCount(level + 2);
  await expect(game.locator("[data-cell]")).toHaveCount((level * 2 + 3) ** 2);
  return game;
}

// Read only the visible letter grid and list. Find real occurrences instead
// of assuming one specific placement for a given word.
async function runs(game: Locator, diagonalOnly = false) {
  const letters = await game.locator("[data-cell]").allTextContents();
  const words = await game
    .locator("[data-word] .spoken-word-wrap")
    .allTextContents();
  const size = Math.sqrt(letters.length);
  const found: { index: number; word: string; first: number; last: number }[] =
    [];
  for (const [index, word] of words.entries()) {
    const directions = diagonalOnly
      ? [[-1, 1]]
      : [
          [-1, 0],
          [0, 1],
        ];
    search: for (const [dx, dy] of directions) {
      for (let first = 0; first < letters.length; first++) {
        const x = first % size;
        const y = Math.floor(first / size);
        if (
          x + dx * (word.length - 1) < 0 ||
          y + dy * (word.length - 1) >= size
        )
          continue;
        const step = dx + dy * size;
        if ([...word].every((ch, i) => letters[first + i * step] === ch)) {
          found.push({
            index,
            word,
            first,
            last: first + step * (word.length - 1),
          });
          break search;
        }
      }
    }
  }
  return found;
}

function cell(game: Locator, at: number) {
  return game.locator(`[data-cell="${at}"]`);
}
async function center(item: Locator) {
  const r = await item.boundingBox();
  if (!r) throw new Error("Missing letter");
  return { x: r.x + r.width / 2, y: r.y + r.height / 2 };
}

test("Solving from the displayed grid with drag and end taps keeps every mark and advances to another topic", async ({
  page,
}) => {
  const game = await open(page, 1);
  const theme = await game.locator("strong").innerText();
  const answers = await runs(game);
  expect(answers).toHaveLength(3);
  await expect
    .poll(() =>
      game
        .locator("[data-word] img")
        .evaluateAll(
          (nodes) =>
            nodes.filter((n) => (n as HTMLImageElement).naturalWidth > 0)
              .length,
        ),
    )
    .toBe(3);
  const [first, ...others] = answers;
  await page.getByTestId("hint-button").click();
  await expect(game.locator('[data-clue="0"]')).toHaveCount(1);
  const from = await center(cell(game, first.first));
  const to = await center(cell(game, first.last));
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(to.x, to.y, { steps: 5 });
  await expect(game.locator("[data-preview]")).toHaveCount(1);
  await page.mouse.up();
  await expect(game.locator("[data-clue]")).toHaveCount(0);
  await expect(game.locator("[data-mark]")).toHaveCount(1);
  await cell(game, first.first).click();
  await cell(game, first.last).click();
  await expect(game.locator("[data-mark]")).toHaveCount(1);
  await page.getByTestId("hint-button").click();
  await expect(game.locator('[data-clue="1"]')).toHaveCount(1);
  for (const result of others) {
    await expect(page.getByTestId("advance-button")).toHaveCount(0);
    await cell(game, result.first).click();
    await expect(game.locator("[data-preview]")).toHaveCount(1);
    await cell(game, result.last).click();
    await expect(game.locator("[data-found]")).toHaveCount(result.index + 1);
  }
  await expect(game.locator("[data-mark]")).toHaveCount(3);
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 3");
  await expect(game.locator("strong")).not.toHaveText(theme);
  await expect(game.locator("[data-mark]")).toHaveCount(0);
});

test("A completed picture remains playable through the local Hebrew voice", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  const game = await open(page, 2);
  const answer = (await runs(game))[0];
  await cell(game, answer.first).press("Enter");
  await cell(game, answer.last).press("Enter");
  const card = game.locator("[data-found]");
  await expect(card).toHaveCount(1);
  await page.getByTestId("sound-toggle").click();
  const before = (await trace()).playback.length;
  await card.click();
  await expect
    .poll(async () => (await trace()).requests, { timeout: 25000 })
    .toContainEqual({ speaker: "noa", text: answer.word });
  await expect
    .poll(async () => (await trace()).playback.length, { timeout: 25000 })
    .toBeGreaterThan(before);
  const clip = (await trace()).playback.at(-1)!;
  expect(clip.state).toBe("running");
  expect(clip.peak).toBeGreaterThan(0.01);
  await expect(game.locator("[data-found]")).toHaveCount(1);
});

test.describe("Touch", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("TEEN can find a physical down-left word by touch, and cancelling leaves no mark", async ({
    page,
  }) => {
    const game = await open(page, 3);
    const answer = (await runs(game, true))[0];
    const from = await center(cell(game, answer.first));
    const to = await center(cell(game, answer.last));
    expect(from.x).toBeGreaterThan(to.x);
    expect(from.y).toBeLessThan(to.y);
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
      await expect(game.locator("[data-preview]")).toHaveCount(1);
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(game.locator("[data-preview]")).toHaveCount(0);
      await expect(game.locator("[data-mark]")).toHaveCount(
        type === "touchEnd" ? 1 : 0,
      );
    }
    await expect(game.locator("[data-found]")).toContainText(answer.word);
  });
});
