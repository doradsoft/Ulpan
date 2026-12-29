import { readFileSync } from "node:fs";
import type { Locator } from "@playwright/test";
import type { LanguagePack } from "../../src/games/engines/language";
import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

const pack: LanguagePack = JSON.parse(
  readFileSync("public/generated/data/languages.json", "utf8"),
).languages.find((lang: LanguagePack) => lang.id === "ENGLISH");
const portrait = { width: 320, height: 653 };
const landscape = { width: 653, height: 320 };
const key = (page: Page, letter: string) =>
  page.locator(`[data-key="${letter}"]`);
const selection = (input: Locator) =>
  input.evaluate((field: HTMLInputElement) => [
    field.selectionStart,
    field.selectionEnd,
  ]);

async function openMuted(page: Page, id: string) {
  await page.setViewportSize(portrait);
  await page.goto(`/game/${id}/`);
  await expect(page.getByTestId("game-question")).toBeVisible();
  await page.getByTestId("sound-toggle").click();
}

async function spelling(page: Page) {
  await openMuted(page, "lang_daily");
  const model = page.getByTestId("language-model");
  for (let i = 0; i < 4; i++) {
    const word = await model.innerText();
    const he = pack.daily.find((entry) => entry.text === word)!.he;
    await page.getByRole("button", { name: he, exact: true }).click();
    await page.getByTestId("advance-button").click();
  }
  const input = page.getByTestId("language-input");
  await expect(input).toBeFocused();
  const word = await model.innerText();
  return { input, word };
}

test("Hebrew locks its prefix, keeps a wrong final through rotation and waits for explicit next", async ({
  page,
}) => {
  await openMuted(page, "typing");
  const input = page.getByTestId("typing-input");
  await expect(input).toHaveAttribute("inputmode", "none");
  const model = page.locator(".typing-letters button");
  const letters = await model.locator("span:first-child").allTextContents();
  const wrong = letters[1] === "ץ" ? "ף" : "ץ";
  for (const ch of "ךםןףץ") await expect(key(page, ch)).toBeVisible();
  await key(page, letters[0]).click();
  await key(page, wrong).click();
  await key(page, letters[1]).click();
  await expect(input).toHaveValue(letters[0] + wrong);
  await expect(model.nth(1)).toHaveAccessibleName(/שגוי/);
  await input.press("Enter");
  for (const size of [landscape, portrait]) {
    await page.setViewportSize(size);
    await expect(input).toHaveValue(letters[0] + wrong);
    await expect(input).toHaveAttribute("aria-invalid", "true");
    await expect(page.getByText("המילה שונה מהדוגמה")).toBeVisible();
    expect(await selection(input)).toEqual([2, 2]);
  }
  await input.selectText();
  await page.keyboard.press("Backspace");
  await expect(input).toHaveValue(letters[0]);
  await page.getByRole("button", { name: "מחיקה", exact: true }).click();
  await expect(input).toHaveValue(letters[0]);
  await page.getByRole("button", { name: "מקלדת המכשיר" }).click();
  await expect(input).toHaveAttribute("inputmode", "text");
  await expect(input).toBeFocused();
  await page.keyboard.insertText(letters.slice(1).join(""));
  await expect(input).toBeDisabled();
  await expect(model.locator("span:last-child")).toHaveText(
    letters.map(() => "✓"),
  );
  await page.keyboard.press("Enter");
  await page.waitForTimeout(2200);
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 5");
  await page.getByTestId("advance-button").click();
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך 5");
  await expect(input).toHaveValue("");
});

test("Hebrew reads the wrong final once, skips blocked input and deletion, then finishes spelling before success", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  await page.goto("/");
  await page.getByTestId("age-2").click();
  await page.getByTestId("game-card-TYPING").first().click();
  const input = page.getByTestId("typing-input");
  await expect(input).toBeFocused();
  const word = (
    await page
      .locator(".typing-letters button span:first-child")
      .allTextContents()
  ).join("");
  const wrong = word.includes("ץ") ? "ף" : "ץ";
  await played(1);
  await key(page, wrong).click();
  await key(page, word[0]).click();
  await expect(input).toHaveValue(wrong);
  await input.press("Backspace");
  await input.fill(word);
  await page.keyboard.press("Enter");
  await played(4 + word.length);
  const audit = await trace();
  expect(audit.requests).toContainEqual({
    speaker: "noa",
    text: wrong === "ף" ? "פה סופית" : "צדי סופית",
  });
  expect(
    audit.playback.slice(1).every((clip) => clip.peak > 0 && !clip.stopped),
  ).toBe(true);
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 5");
});

test("English preserves the selection and error in either orientation and inserts at the selection", async ({
  page,
}) => {
  const { input, word } = await spelling(page);
  await expect(input).toHaveAttribute("inputmode", "none");
  await expect(key(page, "q")).toBeInViewport({ ratio: 1 });
  await expect(page.getByRole("button", { name: "מחיקה" })).toBeInViewport({
    ratio: 1,
  });
  await page.keyboard.type("zzz");
  await input.press("Enter");
  await input.evaluate((field: HTMLInputElement) =>
    field.setSelectionRange(1, 2),
  );
  for (const size of [landscape, portrait]) {
    await page.setViewportSize(size);
    expect(await selection(input)).toEqual([1, 2]);
    await expect(input).toHaveAttribute("aria-invalid", "true");
  }
  await key(page, "r").click();
  await expect(input).toHaveValue("zrz");
  expect(await selection(input)).toEqual([2, 2]);
  await page.getByRole("button", { name: "אותיות גדולות" }).click();
  await input.selectText();
  for (const ch of word.toUpperCase()) await key(page, ch).click();
  await expect(input).toHaveValue(word.toUpperCase());
  await expect(input).toBeDisabled();
  await page.keyboard.press("Enter");
  await page.waitForTimeout(2200);
  await expect(page.getByTestId("game-progress")).toContainText("5 מתוך 9");
});

test("English voices committed repeated and wrong letters, then the last letter, meaning and applause", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  const { input, word } = await spelling(page);
  const meaning = pack.daily.find((item) => item.text === word)!.he;
  const start = (await trace()).playback.length;
  await page.getByTestId("sound-toggle").click();
  await played(start + 1);
  await input.focus();
  const session = await page.context().newCDPSession(page);
  await session.send("Input.imeSetComposition", {
    text: "x",
    selectionStart: 1,
    selectionEnd: 1,
  });
  await expect(input).toHaveValue("x");
  await session.send("Input.insertText", { text: "zz" });
  await expect(input).toHaveValue("zz");
  await input.press("Backspace");
  await input.press("Backspace");
  await input.pressSequentially(word);
  await played(start + 5 + word.length);
  const audit = await trace();
  const playback = audit.playback.slice(start + 1);
  expect(playback[0].length).toEqual(playback[1].length);
  expect(playback.every((item) => item.peak > 0 && !item.stopped)).toBe(true);
  const spoken = audit.requests.filter(
    (item) => item.speaker === "ljspeech" && /^[A-Z]$/.test(item.text),
  );
  expect(spoken.map((item) => item.text)).toEqual([
    ...new Set(`zz${word}`.toUpperCase()),
  ]);
  expect(audit.requests.at(-1)).toEqual({ speaker: "noa", text: meaning });
  await expect(input).toBeDisabled();
});

test("Crossword voices changed Hebrew cells only and cancels rapid letters on mute", async ({
  page,
}) => {
  const { trace, played, resume } = await monitorSpeech(page, { suspendAt: 5 });
  await page.goto("/");
  await page.getByTestId("age-2").click();
  await page.getByTestId("game-card-ARROW_CROSSWORD").first().click();
  await played(1);
  await key(page, "ץ").click();
  await key(page, "ץ").click();
  await page.keyboard.press("Backspace");
  await page.getByTestId("crossword-input").fill("שש");
  await played(4);
  const audit = await trace();
  expect(audit.requests.slice(-2)).toEqual([
    { speaker: "noa", text: "צדי סופית" },
    { speaker: "noa", text: "שין" },
  ]);
  expect(audit.playback[2].length).toEqual(audit.playback[3].length);
  // A full paste starts at the first cell, with ק queued behind ף.
  // Mute while ף is actually playing, never between synthesis and playback.
  const cells = await page.locator("[data-word]").count();
  await page.getByTestId("crossword-input").fill("ף".padEnd(cells, "ק"));
  await played(5);
  const sound = page.getByTestId("sound-toggle");
  await sound.click();
  await expect(sound).toHaveAttribute("aria-pressed", "false");
  await resume();
  await key(page, "ת").click();
  const muted = await trace();
  expect(muted.requests).toEqual([
    ...audit.requests,
    { speaker: "noa", text: "פה סופית" },
  ]);
  expect(muted.playback).toHaveLength(5);
  expect(muted.playback[4].stopped).toBe(true);
  await page.waitForTimeout(1200);
  expect(await trace()).toEqual(muted);
});
