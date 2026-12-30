import type { Locator, Page } from "@playwright/test";
import { monitorSpeech } from "./speechMonitor";
import { expect, test } from "./test";

const state = (board: Locator) =>
  board.evaluate((element) => ({
    ...(element as HTMLElement).dataset,
  })) as Promise<Record<string, string>>;
const chooseLevel = async (page: Page, level: number) => {
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
};

test("Jump to the called side by tap, swipe and key, and start over after a mistake", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 800 });
  await page.goto("/game/sea_land/");
  await chooseLevel(page, 1);
  await page.getByTestId("sound-toggle").click();
  const board = page.getByTestId("sea-board");
  await page.getByTestId("listening-start").click();
  await expect(board).toHaveAttribute("data-phase", "react");
  const first = await state(board);
  // Whatever was called, the other side is a mistake.
  if (first.target === first.place)
    await page.getByTestId(`side-${1 - Number(first.place)}`).click();
  await expect(board).toHaveAttribute("data-phase", "missed");
  await expect(page.getByText("נסו שוב")).toBeVisible();
  // The whole call stays, to compare it with what was heard.
  await expect(page.getByTestId("call")).toHaveText(/^(ים|יבשה)$/);
  await expect(board).toHaveAttribute("data-phase", /listen|open|react/);
  await expect(board).toHaveAttribute("data-index", "0");
  let jumps = 0;
  await expect
    .poll(
      async () => {
        const now = await state(board);
        if (now.phase === "react" && now.place !== now.target) {
          const left = now.target === "0";
          if (jumps % 3 === 0)
            await page.getByTestId(`side-${now.target}`).click();
          else if (jumps % 3 === 1)
            await page.keyboard.press(left ? "ArrowLeft" : "ArrowRight");
          else {
            const box = await board.boundingBox();
            if (!box) throw new Error("The board is gone");
            const x = box.x + box.width / 2;
            const y = box.y + box.height * 0.7;
            await page.mouse.move(x, y);
            await page.mouse.down();
            await page.mouse.move(x + (left ? -90 : 90), y, { steps: 3 });
            await page.mouse.up();
          }
          jumps++;
        }
        expect(now.phase).not.toBe("missed");
        return now.phase;
      },
      { intervals: [50], timeout: 25000 },
    )
    .toBe("done");
  expect(jumps).toBeGreaterThanOrEqual(3);
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("Hear the names, make noise at המן by swinging, and go on when it is quiet", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  await page.goto("/game/haman/");
  await chooseLevel(page, 0);
  const board = page.getByTestId("haman-board");
  await page.getByTestId("listening-start").click();
  await expect
    .poll(
      async () => {
        const now = await state(board);
        return now.phase === "react" && now.target === "1";
      },
      { intervals: [60], timeout: 30000 },
    )
    .toBe(true);
  await expect(page.getByTestId("call")).toContainText("המן");
  const { index } = await state(board);
  // The voice itself was heard, and not only the words on the scroll.
  expect((await trace()).playback.some((clip) => clip.peak > 0)).toBe(true);
  const box = await page.getByTestId("gragger").boundingBox();
  if (!box) throw new Error("No gragger");
  const x = box.x + box.width / 2;
  const y = box.y + box.height / 3;
  await page.mouse.move(x, y);
  await page.mouse.down();
  for (let i = 0; i < 8; i++)
    await page.mouse.move(x + (i % 2 ? -60 : 60), y, { steps: 3 });
  await expect(board).toHaveAttribute("data-phase", /noise|hush/);
  await page.mouse.up();
  // The next name is called, or the round ends when המן was the last one.
  await expect
    .poll(async () => {
      const now = await state(board);
      return now.phase === "done" || now.index !== index;
    })
    .toBe(true);
  await expect(page.getByText("נסו שוב")).toHaveCount(0);
});
