import { readFileSync } from "node:fs";
import { type Page, expect, test } from "@playwright/test";
import { wordPictures } from "../../src/core/wordArt";

test.use({ serviceWorkers: "block", viewport: { width: 320, height: 720 } });

async function open(page: Page, id: string) {
  await page.goto(`/game/${id}/`);
  await expect(page.getByTestId("game-question")).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
}

test("writing an illustrated long word preserves the letter targets and keyboard space", async ({
  page,
}) => {
  const heb = JSON.parse(
    readFileSync("public/generated/data/hebrew.json", "utf8"),
  );
  for (const key of Object.keys(heb.topics))
    heb.topics[key].words = ["אבטיחים"];
  heb.examples = heb.examples.filter(
    (row: string[]) => row[1].replace(/[\p{M}|]/gu, "") === "כוכבים",
  );
  await page.route("**/generated/data/hebrew.json", (route) =>
    route.fulfill({ json: heb }),
  );
  await open(page, "typing");
  const pictures = page.getByTestId("word-pictures").locator("img");
  await expect(pictures).toHaveAttribute(
    "src",
    /object_vocab_watermelon.webp$/,
  );
  const input = page.getByTestId("typing-input");
  await input.fill("אב");
  await page.setViewportSize({ width: 320, height: 400 });
  await expect(input).toBeFocused();
  await expect(input).toBeInViewport({ ratio: 1 });
  await expect(pictures).toBeInViewport();
  await expect(page.locator(".typing-letters button")).toHaveCount(7);
  await input.fill("אבטיחים");
  await expect(input).toBeDisabled();
  await expect(page.getByTestId("advance-button")).toBeVisible();

  await page.setViewportSize({ width: 320, height: 720 });
  await open(page, "trace");
  await expect(pictures).toHaveAttribute(
    "src",
    /object_vocab_watermelon.webp$/,
  );
  await page.getByRole("button", { name: "אותיות", exact: true }).click();
  await expect(pictures).toHaveCount(0);
  await open(page, "niqqud_words");
  await expect(pictures).toHaveAttribute(
    "src",
    `/generated/art/${wordPictures("כוכבים")[0]}.webp`,
  );
});

test("the quiz illustrates the visible prompt and all short answers without revealing a missing word", async ({
  page,
}) => {
  const row = [
    "123",
    "מילים",
    "word",
    "דג ← ?",
    "-",
    "היכן שוחה הדג?",
    "מים",
    "כדור|פנס|ירח",
    "-",
  ].join("\t");
  await page.route("**/generated/data/quiz_word_relations.tsv", (route) =>
    route.fulfill({ body: row }),
  );
  await open(page, "word_relations");
  const prompt = page.getByTestId("word-pictures").locator("img");
  await expect(prompt).toHaveCount(1);
  await expect(prompt).toHaveAttribute("src", /object_fish.webp$/);
  const options = page.getByTestId(/^quiz-choice-/);
  await expect(options.locator("img")).toHaveCount(await options.count());
  await page.getByRole("button", { name: "מים", exact: true }).click();
  await expect(prompt).toHaveCount(2);
  await expect(prompt.last()).toHaveAttribute(
    "src",
    /object_vocab_water.webp$/,
  );
});

test("single-operation stories count actual objects with additions and removals, including the choices", async ({
  page,
}) => {
  await open(page, "word_problems");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  const groups = page.getByTestId("story-counters");
  const changes = new Set<string>();
  const stems = new Set<string>();
  for (let stage = 0; stage < 5; stage++) {
    await expect(groups).toHaveCount(4);
    const counters = groups.first();
    const stem = await counters.locator("img").first().getAttribute("src");
    stems.add(stem!);
    const [start, operation] = await page
      .locator(".story-board p")
      .allTextContents();
    const count = (text: string) => Number(text.match(/\d+/)?.[0] ?? 1);
    const change = operation.includes("הוסיפו") ? "added" : "removed";
    changes.add(change);
    const answer =
      count(start) + (change === "added" ? 1 : -1) * count(operation);
    await expect(counters.locator(`[data-change="${change}"]`)).toHaveCount(
      count(operation),
    );
    await expect(counters.locator("img")).toHaveCount(
      Math.max(answer, count(start)),
    );
    for (const choice of await page.getByTestId(/^story-choice-/).all()) {
      const n = Number(await choice.getAttribute("aria-label"));
      expect(n).toBeLessThanOrEqual(10);
      await expect(choice.locator(`img[src="${stem}"]`)).toHaveCount(n);
      await expect(choice.locator("[data-change]")).toHaveCount(0);
    }
    await page
      .getByRole("button", { name: String(answer), exact: true })
      .click();
    if (stage < 4) await page.getByTestId("advance-button").click();
  }
  expect(changes.size).toBe(2);
  expect(stems.size).toBe(5);
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

for (const id of ["travel", "electric_power"]) {
  test(`${id} illustrates every printed vehicle or device and preserves the scratch table`, async ({
    page,
  }) => {
    await open(page, id);
    for (let stage = 0; stage < 5; stage++) {
      const lines = await page.locator(".story-board p").allTextContents();
      expect(lines.join(" ")).not.toContain("undefined");
      const expected = wordPictures(lines.join(" "));
      expect(expected).toHaveLength(id === "travel" ? 1 : 2);
      const images = page.getByTestId("word-pictures").locator("img");
      for (const [i, stem] of expected.entries())
        await expect(images.nth(i)).toHaveAttribute(
          "src",
          `/generated/art/${stem}.webp`,
        );
      const scratch = page
        .getByTestId("scratch-table")
        .locator("input")
        .first();
      await scratch.fill("45");
      await expect(page.getByTestId("advance-button")).toHaveCount(0);
      const [a, b] = lines[0].match(/\d+/g)!.map(Number);
      await page
        .getByRole("button", { name: String(a * b), exact: true })
        .click();
      if (stage < 4) await page.getByTestId("advance-button").click();
    }
  });
}
