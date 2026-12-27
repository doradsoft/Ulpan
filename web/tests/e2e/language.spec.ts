import { readFileSync } from "node:fs";
import type { LanguagePack } from "../../src/games/engines/language";
import { type Page, expect, test } from "./test";

const packs: LanguagePack[] = JSON.parse(
  readFileSync("public/generated/data/languages.json", "utf8"),
).languages;
const pack = packs.find((p) => p.id === "ENGLISH")!;

const pictures = (page: Page) => page.getByTestId(/^language-picture-/);
const model = (page: Page) => page.getByTestId("language-model");
const advance = (page: Page) => page.getByTestId("advance-button");
const check = (page: Page) => page.getByTestId("language-check");
const footer = (page: Page) => page.getByTestId("feedback-footer");

async function open(page: Page, slug: string) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto(`/game/lang_${slug}/`);
  await expect(page.getByTestId("game-question")).toBeVisible();
  await page.getByTestId("sound-toggle").click();
  await expect(page.getByTestId("language-replay")).toBeDisabled();
}

// The words lie above the button that replays the whole prompt, so press its speaker.
async function replay(page: Page) {
  const button = page.getByTestId("language-replay");
  const { width, height } = (await button.boundingBox())!;
  await button.click({ position: { x: width - 25, y: height / 2 } });
}

test("English in either selector enables the same games and the same random pool", async ({
  page,
}) => {
  await page.goto("/");
  const cards = page.getByTestId(/^game-card-LANG_/);
  await expect(cards.first()).toBeVisible();
  await page.getByTestId("filter-categories").click();
  const dialog = page.getByRole("dialog");
  const languages = dialog.getByRole("checkbox", { name: /לימוד שפות/ });
  await expect(languages).toHaveAccessibleName(/לימוד שפות.*6/);
  await languages.check();
  await dialog.getByRole("combobox").first().selectOption("ערבית");
  await expect(languages).toHaveAccessibleName(/לימוד שפות.*0/);
  await page.getByTestId("filter-apply").click();
  await expect(cards).toHaveCount(0);
  await expect(page.getByTestId("play-random")).toBeDisabled();
  await page.getByRole("button", { name: "הוספת אנגלית" }).click();
  await expect(page.getByRole("combobox").last()).toHaveValue("אנגלית");
  await expect(cards).toHaveCount(12);
  await page.getByTestId("age-1").click();
  await expect(page.getByTestId("game-card-LANG_TALK")).toHaveCount(0);
  await page.getByTestId("play-random").click();
  await expect(page).toHaveURL(/\/game\/lang_(torah|daily|room|story|shop)\/$/);
  await expect(page.getByTestId("language-replay")).toBeVisible();
});

test("LITTLE previews without scoring, requires no typing, and reviews one miss only once", async ({
  page,
}) => {
  await open(page, "torah");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  await expect(pictures(page)).toHaveCount(2);
  const first = await model(page).innerText();
  await page.getByTestId("study-button").click();
  await expect(page.getByTestId("study-unit")).toBeVisible();
  await page.getByTestId("study-close").click();
  for (let index = 0; index < 4; index++) {
    await expect(page.getByTestId("game-progress")).toContainText(
      `${index + 1} מתוך`,
    );
    const word = await model(page).innerText();
    if (index === 3) expect(word).toBe(first);
    const item = pack.parasha.find((entry) => entry.text === word)!;
    const correct = page.getByRole("button", { name: item.he, exact: true });
    await expect(correct).toContainText(item.he);
    if (index === 0) {
      await correct.click({ delay: 600 });
      await expect(advance(page)).toHaveCount(0);
      await page.getByTestId("hint-button").click();
      await expect(correct).toHaveClass(/choice-tile--selected/);
    }
    if (index === 0 || index === 3) {
      const wrong = pictures(page).and(
        page.locator(`[aria-label]:not([aria-label="${item.he}"])`),
      );
      await wrong.click();
      await wrong.click();
      await expect(footer(page)).toContainText("נסו שוב");
      await expect(page.getByTestId("game-progress")).toContainText("מתוך 4");
      await expect(advance(page)).toHaveCount(0);
    }
    await correct.click();
    await expect(footer(page)).toContainText(item.he);
    await expect(footer(page)).toContainText(item.source!);
    if (index < 3) await advance(page).click();
  }
  await expect(advance(page)).toHaveText("משחק נוסף");
  await advance(page).click();
  await expect(page.getByTestId("game-progress")).toContainText("1 מתוך 3");
  await expect(model(page)).not.toHaveText(first);
});

test("BIG spells the same four words after the pictures and can edit a miss", async ({
  page,
}) => {
  await open(page, "daily");
  const words: string[] = [];
  for (let i = 0; i < 4; i++) {
    await expect(pictures(page)).toHaveCount(3);
    await expect(model(page)).toHaveAttribute("dir", "ltr");
    const text = await model(page).innerText();
    words.push(text);
    const item = pack.daily.find((entry) => entry.text === text)!;
    await page.getByRole("button", { name: item.he, exact: true }).click();
    await advance(page).click();
  }
  const input = page.getByTestId("language-input");
  await expect(input).toHaveAttribute("lang", pack.locale);
  await expect(input).toHaveCSS("direction", "ltr");
  const spelling: string[] = [];
  for (let i = 0; i < 5; i++) {
    await expect(input).toHaveValue("");
    const word = await model(page).innerText();
    spelling.push(word);
    if (i === 0) {
      await input.fill("oops");
      await input.press("Enter");
      await expect(input).toHaveValue("oops");
      await expect(input).toBeEditable();
      await expect(footer(page)).toContainText("נסו שוב");
    }
    await input.fill(`  ${word.toUpperCase()} `);
    await input.press("Enter");
    if (i !== 4) await advance(page).click();
  }
  expect(spelling.pop()).toBe(spelling[0]);
  expect(spelling).not.toEqual(words);
  expect(spelling.sort()).toEqual(words.sort());
  await expect(advance(page)).toHaveText("משחק נוסף");
});

test("TEEN builds a left-to-right sentence with a hint, undo and whole-answer scoring", async ({
  page,
}) => {
  await open(page, "talk");
  await expect(model(page)).toBeVisible();
  await page.getByTestId("difficulty-button").click();
  await expect(page.getByTestId("level-stop-1")).toBeDisabled();
  await page.getByTestId("level-stop-3").click();
  await expect(model(page)).toHaveCount(0);
  await page.getByTestId("hint-button").click();
  const phrase = await model(page).innerText();
  const tiles = page.getByTestId(/^language-tile-/);
  const answer = page.getByTestId("language-answer");
  await expect(answer).toHaveCSS("direction", "ltr");
  const count = await tiles.count();
  for (let i = 0; i < count; i++) await tiles.nth(i).click();
  await check(page).click();
  await expect(footer(page)).toContainText("נסו שוב");
  for (let i = 0; i < count; i++)
    await page.getByTestId("language-undo").click();
  await expect(answer).toBeEmpty();
  await expect(check(page)).toBeDisabled();
  for (const word of phrase.split(" ")) {
    await page
      .getByRole("button", { name: word, exact: true, disabled: false })
      .first()
      .click();
  }
  await expect(answer).toHaveText(phrase);
  await check(page).click();
  await expect(advance(page)).toBeVisible();
  await expect(page.getByTestId("game-progress")).toContainText("מתוך 6");
});

async function monitorSpeech(page: Page) {
  test.setTimeout(75_000);
  type AudioTrace = {
    requests: { speaker: string; text: string }[];
    playback: { peak: number; length: number; rate: number; state: string }[];
  };
  await page.addInitScript(() => {
    Object.defineProperty(window, "speechSynthesis", { value: undefined });
    const trace: AudioTrace = { requests: [], playback: [] };
    Object.assign(window, { audioTrace: trace });
    // Observe the actual worker and audio graph without replacing synthesis.
    const send = Worker.prototype.postMessage;
    Worker.prototype.postMessage = function (this: Worker, ...args: unknown[]) {
      const msg = args[0] as { type: string; speaker: string; text: string };
      if (msg?.type === "synthesize")
        trace.requests.push({ speaker: msg.speaker, text: msg.text });
      Reflect.apply(send, this, args);
    };
    const start = AudioBufferSourceNode.prototype.start;
    AudioBufferSourceNode.prototype.start = function (...args) {
      start.apply(this, args);
      if (!this.buffer) return;
      const samples = this.buffer.getChannelData(0);
      let peak = 0;
      for (const sample of samples) peak = Math.max(peak, Math.abs(sample));
      trace.playback.push({
        peak,
        length: samples.length,
        rate: this.buffer.sampleRate,
        state: this.context.state,
      });
    };
  });
  const trace = () =>
    page.evaluate(
      () => (window as unknown as { audioTrace: AudioTrace }).audioTrace,
    );
  const played = (count: number) =>
    expect
      .poll(async () => (await trace()).playback.length, { timeout: 25_000 })
      .toBe(count);
  return { trace, played };
}

test("with system speech absent, the bundled model speaks English and Hebrew in the same game", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto("/");
  await page.getByTestId("age-2").click();
  await expect(page.getByTestId("age-2")).toBeChecked();
  await page.getByTestId("game-card-LANG_TALK").first().click();
  const phrase = await model(page).textContent();
  await played(1);
  const request = { speaker: "ljspeech", text: phrase };
  expect((await trace()).requests).toContainEqual(request);
  // The replay reuses the clip, while the word requires fresh offline synthesis.
  await page.context().setOffline(true);
  await replay(page);
  await played(2);
  expect(
    (await trace()).requests.filter((item) => item.text === phrase),
  ).toEqual([request]);
  const tile = page.getByTestId(/^language-tile-/).first();
  const word = await tile.getAttribute("aria-label");
  await tile.click({ delay: 600 });
  await played(3);
  expect((await trace()).requests).toContainEqual({
    speaker: "ljspeech",
    text: word,
  });
  await expect(page.getByTestId("language-answer")).toBeEmpty();
  await page.getByTestId("replay-question").click();
  await played(4);
  const { requests, playback } = await trace();
  expect(requests).toContainEqual({
    speaker: "noa",
    text: pack.instructions.sentence,
  });
  for (const clip of playback) {
    expect(clip.rate).toBe(22050);
    expect(clip.peak).toBeGreaterThan(0.2);
    expect(clip.length).toBeGreaterThan(2500);
    expect(clip.state).toBe("running");
  }
});

test("a tapped word is read by itself and the prompt alternates between regular speed and 1.75", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  await page.goto("/");
  await page.getByTestId("age-1").click();
  await expect(page.getByTestId("age-1")).toBeChecked();
  await page.getByTestId("game-card-LANG_ROOM").first().click();
  const lines = page.getByTestId("adventure-lines");
  await played(1);
  const line = (await lines.innerText()).trim();
  const words = line.split(" ");
  await expect(lines.getByRole("button")).toHaveText(words);
  await replay(page);
  await played(2);
  // A word neither uses up a speed nor changes the prompt.
  const last = words.length - 1;
  await lines.getByRole("button").nth(last).click();
  await played(3);
  await expect(lines.locator(".spoken-active-span")).toHaveText(words[last]);
  await replay(page);
  await played(4);
  await replay(page);
  await played(5);
  const { requests, playback } = await trace();
  expect(requests).toEqual([
    { speaker: "ljspeech", text: line },
    { speaker: "ljspeech", text: words[last].replace(".", "") },
  ]);
  const length = playback.map((clip) => clip.length);
  expect(length[0] / length[1]).toBeCloseTo(1.75, 2);
  expect(length[2]).toBeLessThan(length[1]);
  expect(length[3]).toBe(length[0]);
  expect(length[4]).toBe(length[1]);
  await page.getByTestId("sound-toggle").click();
  await expect(lines).toHaveText(line);
  await expect(lines.getByRole("button")).toHaveCount(0);
});

test("the shop replays both lines offline, clarifies products and counts, and reads Hebrew guidance", async ({
  page,
}) => {
  const { trace, played } = await monitorSpeech(page);
  await page.goto("/");
  await page.getByTestId("age-3").click();
  await expect(page.getByTestId("age-3")).toBeChecked();
  await page.getByTestId("game-card-LANG_SHOP").first().click();
  const lines = page.getByTestId("adventure-lines").locator(":scope > span");
  await expect(lines).toHaveCount(2);
  await played(2);
  const initial = (await lines.allTextContents()).map((text) => ({
    text: text.trim(),
    speaker: "ljspeech",
  }));
  expect((await trace()).requests).toEqual(initial);
  await page.context().setOffline(true);
  await replay(page);
  await played(4);
  expect((await trace()).requests).toEqual(initial);
  await page.getByTestId("shop-which").click();
  await played(7);
  await page.getByTestId("shop-howMany").click();
  await played(10);
  await page.getByTestId("replay-question").click();
  await played(11);
  const { requests, playback } = await trace();
  expect(requests).toContainEqual({ speaker: "ljspeech", text: "Which item?" });
  expect(requests).toContainEqual({ speaker: "ljspeech", text: "How many?" });
  expect(requests.at(-1)).toEqual({
    speaker: "noa",
    text: "הכינו את הסל ללקוח",
  });
  expect(
    playback.every((clip) => clip.state === "running" && clip.peak > 0.1),
  ).toBe(true);
  await expect(page.getByTestId("shop-serve")).toBeDisabled();
});

test("packs without an embedded speaker can use a local device voice", async ({
  page,
}) => {
  await page.route("**/generated/data/languages.json", (route) =>
    route.fulfill({
      json: {
        languages: [{ ...pack, speaker: undefined, pronunciations: undefined }],
      },
    }),
  );
  await page.addInitScript(() => {
    const synth = new EventTarget();
    const log: string[] = [];
    Object.defineProperty(window, "speechSynthesis", {
      value: Object.assign(synth, {
        getVoices: () => [
          { lang: "en-US", localService: false },
          { lang: "en-GB", localService: true },
        ],
        speak: (u: SpeechSynthesisUtterance) => log.push(`${u.lang} ${u.text}`),
        cancel: () => log.push("stop"),
        log,
      }),
    });
    Object.defineProperty(window, "SpeechSynthesisUtterance", {
      value: class {
        constructor(public text: string) {}
      },
    });
  });
  const log = () =>
    page.evaluate(
      () => (speechSynthesis as SpeechSynthesis & { log: string[] }).log,
    );
  await page.goto("/game/lang_daily/");
  const expected = `en-GB ${await model(page).innerText()}`;
  await expect.poll(log).toEqual([expected]);
  await replay(page);
  await expect.poll(log).toEqual([expected, "stop", expected]);
  await page.getByTestId("sound-toggle").click();
  await expect.poll(log).toEqual([expected, "stop", expected, "stop"]);
  await page.getByTestId("sound-toggle").click();
  await expect
    .poll(log)
    .toEqual([expected, "stop", expected, "stop", expected]);
  await page.getByTestId("game-home").click();
  await expect
    .poll(log)
    .toEqual([expected, "stop", expected, "stop", expected, "stop"]);
});

test("the lesson stays playable without audio and TEEN can reveal spelling on request", async ({
  page,
}) => {
  await page.addInitScript(() => {
    Object.defineProperty(window, "speechSynthesis", { value: undefined });
    Object.defineProperty(window, "Worker", { value: undefined });
  });
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.setViewportSize({ width: 844, height: 390 });
  await page.goto("/game/lang_torah/");
  await expect(footer(page)).toContainText("ההקראה אינה זמינה");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-3").click();
  await expect(pictures(page)).toHaveCount(4);
  await expect(model(page)).toBeVisible();
  await expect(footer(page)).toBeInViewport({ ratio: 1 });
  await page.getByTestId("sound-toggle").click();
  for (let i = 0; i < 5; i++) {
    await page.getByTestId("hint-button").click();
    await pictures(page).and(page.locator(".choice-tile--selected")).click();
    await advance(page).click();
  }
  await expect(page.getByTestId("language-input")).toBeVisible();
  await expect(model(page)).toHaveCount(0);
  await page.getByTestId("hint-button").click();
  const label = await page.getByTestId("language-cue").innerText();
  await expect(model(page)).toHaveText(
    pack.parasha.find((i) => i.he === label)!.text,
  );
});
