import type { Page } from "@playwright/test";
import { monitorSpeech } from "./speechMonitor";
import { expect, test } from "./test";

async function open(page: Page, level: number) {
  await page.goto("/game/shofar/");
  const board = page.getByTestId("shofar-board");
  await expect(board).toBeVisible();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  await expect(board).toHaveAttribute(
    "data-mode",
    level === 3 ? "memory" : "guided",
  );
  const status = page.getByTestId("shofar-status");
  const horn = page.getByTestId("shofar");
  /** The page's own clock decides how long a sound is, so a busy test machine can't stretch it. */
  const blow = (seconds: number) =>
    horn.evaluate(async (element, length) => {
      const real = performance.now.bind(performance);
      const at = real();
      const event = (type: string) =>
        element.dispatchEvent(
          new PointerEvent(type, { bubbles: true, pointerId: 1, button: 0 }),
        );
      element.setPointerCapture = () => {};
      performance.now = () => at;
      event("pointerdown");
      await new Promise((done) => setTimeout(done, 30));
      performance.now = () => at + length * 1000;
      event("pointerup");
      performance.now = real;
      await new Promise((done) => requestAnimationFrame(done));
    }, seconds);
  return { board, status, horn, blow };
}

test("A long sound starts the middle again, and the set ends with a full תקיעה", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  await page.setViewportSize({ width: 360, height: 740 });
  const { board, status, horn, blow } = await open(page, 1);
  const groans = (await board.getAttribute("data-set")) === "תש״ת";
  const [good, bad, count] = groans ? [0.7, 1.2, 3] : [0.1, 0.5, 9];
  await blow(2);
  await expect(status).toContainText("עד הקו");
  await expect(board).toHaveAttribute("data-part", "0");
  await blow(3.3);
  await expect(board).toHaveAttribute("data-part", "1");
  await blow(good);
  await expect(status).toContainText(`1 מתוך ${count}`);
  await blow(bad);
  await expect(status).toContainText("ארוך מדי");
  await expect(board).toHaveAttribute("data-part", "1");
  for (let i = 0; i < count; i++) await blow(good);
  await expect(board).toHaveAttribute("data-part", "2");
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await blow(3.3);
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await expect(horn).toBeDisabled();
  const breaths = (await trace()).playback.filter(
    ({ length, rate }) => length / rate > 8,
  );
  expect(breaths.length).toBeGreaterThanOrEqual(count + 3);
  expect(breaths.every(({ peak }) => peak > 0.5)).toBe(true);
});

test("The space bar blows from memory, and a real hold shows its ribbon", async ({
  page,
}) => {
  await page.setViewportSize({ width: 1280, height: 800 });
  const { board, status } = await open(page, 3);
  await expect(board.locator("[data-kind]").first()).toBeEmpty();
  await page.keyboard.down("Space");
  await expect(board.locator('[data-live="true"]')).toHaveCount(1);
  // The longest set of this level asks for 4.5 seconds.
  await expect(status).toContainText("אפשר לעצור", { timeout: 6000 });
  await page.keyboard.up("Space");
  await expect(board).toHaveAttribute("data-part", "1");
  await expect(status).toContainText("ומה עכשיו?");
  await page.keyboard.down("Space");
  await page.getByTestId("study-button").click();
  await page.keyboard.up("Space");
  await expect(board).toHaveAttribute("data-part", "1");
  await expect(board.locator('[data-live="true"]')).toHaveCount(0);
});

test("An echo plays its set first, and then takes the answer", async ({
  page,
}) => {
  test.setTimeout(70_000);
  await page.setViewportSize({ width: 740, height: 360 });
  const { board, horn, blow } = await open(page, 1);
  for (let round = 0; round < 2; round++) {
    const sobs = (await board.getAttribute("data-set")) === "תר״ת";
    await blow(3.3);
    for (let i = 0; i < (sobs ? 9 : 3); i++) await blow(sobs ? 0.1 : 0.7);
    await blow(3.3);
    await page.getByTestId("advance-button").click();
  }
  await expect(board).toHaveAttribute("data-mode", "echo");
  await expect(horn).toBeDisabled();
  await expect(board).toHaveAttribute("data-listening", "false", {
    timeout: 25_000,
  });
  await expect(horn).toBeEnabled();
  await blow(3.3);
  await expect(board).toHaveAttribute("data-part", "1");
});
