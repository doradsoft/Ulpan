import { monitorSpeech } from "./speechMonitor";
import { expect, test } from "./test";

test("a generated clock instruction and its requested time play separate Hebrew audio offline", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  await page.goto("/game/digital_clock/");
  const target = page.getByTestId("clock-requested-time");
  await expect(target).toBeVisible();
  const time = (await target.locator("strong").innerText()).trim();
  const question = page.getByTestId("replay-question");
  const prompt = (await question.innerText()).trim();
  expect(prompt).toContain(time);
  const progress = await page.getByTestId("game-progress").innerText();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "false")
    await sound.click();
  const replay = async (button: typeof question, text: string) => {
    const before = (await trace()).playback.length;
    await button.click();
    await expect
      .poll(async () => (await trace()).playback.length, { timeout: 25_000 })
      .toBeGreaterThan(before);
    const audit = await trace();
    expect(audit.requests).toContainEqual({ speaker: "noa", text });
    const clip = audit.playback.at(-1)!;
    expect(clip.state).toBe("running");
    expect(clip.peak).toBeGreaterThan(0.01);
    expect(clip.length).toBeGreaterThan(clip.rate * 0.3);
    return clip.length;
  };
  const sentence = await replay(question, prompt);
  await page.context().setOffline(true);
  const timeOnly = await replay(target, time);
  expect(sentence).toBeGreaterThan(timeOnly);
  expect(await replay(question, prompt)).toBe(sentence);
  await sound.click();
  const count = (await trace()).playback.length;
  await question.click();
  await target.click();
  await page.waitForTimeout(250);
  expect((await trace()).playback).toHaveLength(count);
  await expect(page.getByTestId("game-progress")).toHaveText(progress);
});
