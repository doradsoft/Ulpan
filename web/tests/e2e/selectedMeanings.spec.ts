import { readFileSync } from "node:fs";
import type { AdventurePack } from "../../src/games/engines/adventures/deal";
import type { LanguagePack } from "../../src/games/engines/language";
import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

const language: LanguagePack = JSON.parse(
  readFileSync("public/generated/data/languages.json", "utf8"),
).languages.find((pack: LanguagePack) => pack.id === "ENGLISH");
const adventures: AdventurePack = JSON.parse(
  readFileSync("public/generated/data/adventures.json", "utf8"),
).languages.find((pack: AdventurePack) => pack.id === "ENGLISH");

async function start(page: Page, lesson: string) {
  const audio = await monitorSpeech(page);
  await page.goto("/");
  await page.getByTestId("age-2").click();
  await page.getByTestId(`game-card-LANG_${lesson}`).first().click();
  await audio.played(1);
  return audio;
}

const hebrew = (text: string) => ({ speaker: "noa", text });
const english = (text: string) => ({ speaker: "ljspeech", text });
const retry = hebrew("נסו שוב");

for (const deck of ["daily", "parasha"] as const) {
  test(`${deck} reads the chosen picture before retry and the correct selection before applause`, async ({
    page,
  }) => {
    const { trace, played } = await start(
      page,
      deck === "daily" ? "DAILY" : "TORAH",
    );
    const prompt = await page.getByTestId("language-model").innerText();
    const meaning = language[deck].find((word) => word.text === prompt)!.he;
    const wrong = page
      .getByTestId(/^language-picture-/)
      .and(page.locator(`:not([aria-label="${meaning}"])`))
      .first();
    const selected = await wrong.getAttribute("aria-label");
    await wrong.click();
    await played(3);
    expect((await trace()).requests).toEqual([
      english(prompt),
      hebrew(selected!),
      retry,
    ]);
    await page.getByRole("button", { name: meaning, exact: true }).click();
    await played(5);
    const audit = await trace();
    expect(audit.requests.at(-1)).toEqual(hebrew(meaning));
    expect(
      audit.playback.slice(1).every((clip) => !clip.stopped && clip.peak > 0),
    ).toBe(true);
    await expect(page.getByTestId("advance-button")).toBeVisible();
  });
}

test("Rapid sentence taps read each tile once in the context of this sentence, before grading", async ({
  page,
}) => {
  const { trace, played } = await start(page, "TALK");
  const text = await page.getByTestId("language-model").innerText();
  const target = language.conversation.find((phrase) => phrase.text === text)!;
  const tiles = page.getByTestId(/^language-tile-/);
  const words = await tiles.allTextContents();
  await tiles.first().dragTo(page.getByTestId("language-answer"));
  for (let i = 1; i < words.length; i++)
    await page.keyboard.press(String(i + 1));
  await page.getByTestId("language-check").click();
  await played(2 + 2 * words.length);
  const audit = await trace();
  expect(audit.requests).toEqual([
    english(text),
    ...words.flatMap((word) => [english(word), hebrew(target.meanings![word])]),
    retry,
  ]);
  expect(audit.playback.slice(1).every((clip) => !clip.stopped)).toBe(true);
});

test("A room tap and its destination share one reading, and a direct drag gets its own", async ({
  page,
}) => {
  const { trace, played } = await start(page, "ROOM");
  const text = (await page.getByTestId("adventure-lines").innerText()).trim();
  const line = adventures.room.find((item) => item.text === text)!;
  const correct = adventures.words.find((item) => item.id === line.item)!;
  const choices = page.getByTestId(/^room-item-/);
  const wrong = choices
    .and(page.locator(`:not([aria-label="${correct.he}"])`))
    .first();
  const label = await wrong.getAttribute("aria-label");
  const distractor = adventures.words.find((item) => item.he === label)!;
  const zone = page.getByTestId(`room-zone-${line.place}`);
  await wrong.click();
  await zone.click();
  await played(4);
  expect((await trace()).requests.slice(1)).toEqual([
    english(distractor.text),
    hebrew(distractor.he),
    retry,
  ]);
  await page.getByTestId(`room-item-${line.item}`).dragTo(zone);
  await played(7);
  const audit = await trace();
  expect(audit.requests.slice(-2)).toEqual([
    english(correct.text),
    hebrew(correct.he),
  ]);
  expect(audit.playback.slice(1).every((clip) => !clip.stopped)).toBe(true);
});

test("A wrong story card reads its own scene, and the next choice speaks while ordering opens", async ({
  page,
}) => {
  const { trace } = await start(page, "STORY");
  const title = await page.locator(".story-title").innerText();
  const story = adventures.stories.find((s) => s.title === title)!;
  const wrong = story.scenes.find((s) => s.item !== story.answer)!;
  const right = story.scenes.find((s) => s.item === story.answer)!;
  const choose = (item: string) =>
    page.getByTestId(`story-card-${item}`).click();
  const spoken = async () =>
    (await trace()).requests.filter((req) => req.speaker === "noa");
  await choose(wrong.item);
  await expect
    .poll(spoken, { timeout: 20000 })
    .toEqual([hebrew(wrong.he), retry]);
  await choose(right.item);
  await expect(page.getByTestId("story-strip")).toBeVisible();
  await expect
    .poll(spoken, { timeout: 20000 })
    .toEqual([hebrew(wrong.he), retry, hebrew(right.he)]);
});

test("Repeated basket additions replay cached translations, and mute cancels pending selections", async ({
  page,
}) => {
  const { trace, played } = await start(page, "SHOP");
  const products = page.getByTestId(/^shop-product-/);
  const first = products.first();
  const second = products.nth(1);
  const words = await Promise.all(
    [first, second].map(async (item) => {
      const he = await item.getAttribute("aria-label");
      return adventures.words.find((word) => word.he === he)!;
    }),
  );
  await first.click();
  await first.click();
  await second.dragTo(page.getByTestId("shop-basket"));
  await page.getByTestId("shop-serve").click();
  await played(8);
  const audit = await trace();
  expect(audit.requests.slice(1)).toEqual([
    ...words.flatMap((word) => [english(word.text), hebrew(word.he)]),
    retry,
  ]);
  const lengths = audit.playback.map((clip) => clip.length);
  expect(lengths.slice(1, 3)).toEqual(lengths.slice(3, 5));
  expect(audit.playback.slice(1).every((clip) => !clip.stopped)).toBe(true);
  await page.getByTestId("shop-clear").click();
  await first.click();
  await second.click();
  await page.getByTestId("sound-toggle").click();
  await first.click();
  const muted = (await trace()).playback;
  expect(muted.at(-1)?.stopped).toBe(true);
  await page.waitForTimeout(1000);
  expect((await trace()).playback).toEqual(muted);
});

test("Enter advances during speech and leaving a board drops pending selections", async ({
  page,
}) => {
  const { trace, played } = await start(page, "DAILY");
  const model = page.getByTestId("language-model");
  const first = await model.innerText();
  const meaning = language.daily.find((item) => item.text === first)!.he;
  await page.getByRole("button", { name: meaning, exact: true }).click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
  await played(2);
  await page.keyboard.press("Enter");
  await expect(model).not.toHaveText(first);
  await expect(page.getByTestId("game-progress")).toContainText("2 מתוך");
  const next = await model.innerText();
  await played(3);
  expect((await trace()).requests.at(-1)).toEqual(english(next));
  const right = language.daily.find((item) => item.text === next)!.he;
  const options = page
    .getByTestId(/^language-picture-/)
    .and(page.locator(`:not([aria-label="${right}"])`));
  const before = (await trace()).playback.length;
  await options.first().click();
  await options.last().click();
  await played(before + 1);
  await page.getByTestId("game-home").click();
  await expect(page.getByTestId("library")).toBeVisible();
  const after = (await trace()).playback;
  expect(after.at(-1)?.stopped).toBe(true);
  await page.waitForTimeout(1000);
  expect((await trace()).playback).toEqual(after);
});
