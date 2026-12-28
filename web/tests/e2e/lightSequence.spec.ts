import { monitorSpeech } from "./speechMonitor";
import { expect, test } from "./test";

test("Follow the flashing lanterns with the keyboard, replay a partial answer and retain only completed scores", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  await page.setViewportSize({ width: 360, height: 760 });
  await page.goto("/game/light_sequence/");
  const board = page.getByTestId("light-board");
  const lamps = board.locator("button[data-lit]");
  const best = page.getByTestId("light-best");
  const score = page.getByTestId("light-score");
  const phase = (name: string) =>
    expect(board).toHaveAttribute("data-phase", name, { timeout: 10000 });
  const button = (name: string) => board.getByRole("button", { name });
  await expect(lamps).toHaveCount(4);
  // Observe only the flashes rendered to the player, including repeated lamps.
  await board.evaluate((element) => {
    const flashes: number[] = [];
    Object.assign(window, { flashes });
    new MutationObserver((changes) => {
      for (const { target } of changes) {
        const lamp = target as HTMLButtonElement;
        if (element.dataset.phase === "flash" && lamp.dataset.lit === "true")
          flashes.push(Number(lamp.textContent));
      }
    }).observe(element, {
      attributes: true,
      subtree: true,
      attributeFilter: ["data-lit"],
    });
  });
  const readLights = () =>
    page.evaluate(() =>
      (window as unknown as { flashes: number[] }).flashes.splice(0),
    );
  const effects = async () =>
    (await trace()).playback.filter(
      (clip) => Math.abs(clip.length / clip.rate - 0.18) < 0.005,
    );
  await button("מתחילים").click();
  await expect(lamps.first()).toBeDisabled();
  await page.keyboard.press("1");
  await phase("input");
  const first = await readLights();
  expect(first).toHaveLength(3);
  const heard = await effects();
  expect(heard).toHaveLength(3);
  expect(heard.every((clip) => clip.state === "running" && clip.peak > 0)).toBe(
    true,
  );
  await page.getByTestId("sound-toggle").click();
  await lamps.nth(first[0] - 1).click();
  await expect(board.getByRole("status")).toContainText("1 מתוך 3");
  await button("שוב מהתחלה").click();
  await phase("input");
  expect(await readLights()).toEqual(first);
  await expect(board.getByRole("status")).toContainText("0 מתוך 3");
  for (const light of first) await page.keyboard.press(String(light));
  await expect(best).toContainText("3");
  await phase("input");
  const longer = await readLights();
  expect(longer).toHaveLength(4);
  expect(longer.slice(0, 3)).toEqual(first);
  expect(await effects()).toHaveLength(3);
  await page.keyboard.press(String(longer[0]));
  await page.keyboard.press(String((longer[1] % 4) + 1));
  await phase("miss");
  await expect(score).toContainText("3");
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await button("משחק חדש").click();
  await expect(score).toContainText("0");
  await expect(best).toContainText("3");
  await button("סיום המשחק").click();
  await phase("end");
  await page.getByTestId("advance-button").click();
  await phase("idle");
  await page.reload();
  await expect(best).toContainText("3");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(lamps).toHaveCount(6);
  await expect(best).toContainText("0");
});

test("Difficulty overlay pauses and restarts the demonstration and changing level cancels the old run", async ({
  page,
}) => {
  await page.setViewportSize({ width: 700, height: 380 });
  await page.goto("/game/light_sequence/");
  const board = page.getByTestId("light-board");
  const difficulty = page.getByTestId("difficulty-button");
  await board.getByRole("button", { name: "מתחילים" }).click();
  await expect(board.locator('[data-lit="true"]')).toHaveCount(1);
  await difficulty.click();
  await expect(board).toHaveAttribute("data-phase", "paused");
  await expect(board.locator('[data-lit="true"]')).toHaveCount(0);
  await page.getByRole("button", { name: "סגירה" }).click();
  await expect(board.locator('[data-lit="true"]')).toHaveCount(1);
  await difficulty.click();
  await page.getByTestId("level-stop-1").click();
  await expect(board.locator("button[data-lit]")).toHaveCount(3);
  await expect(board).toHaveAttribute("data-phase", "idle");
  await board.getByRole("button", { name: "מתחילים" }).click();
  await expect(board).toHaveAttribute("data-phase", "input");
  await expect(board.getByRole("status")).toContainText("0 מתוך 2");
});
