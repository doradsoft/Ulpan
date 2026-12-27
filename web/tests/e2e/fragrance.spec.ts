import { readFileSync } from "node:fs";
import { type Page, expect, test } from "@playwright/test";
import type { VisualCurriculumJson } from "../../src/games/clientData";

const { fragrances }: VisualCurriculumJson = JSON.parse(
  readFileSync("public/generated/data/visual.json", "utf8"),
);
const right = (page: Page) => page.getByTestId(/^line-right-/);
const left = (page: Page) => page.getByTestId(/^line-left-/);
const question = (page: Page) => page.getByTestId("game-question");

async function open(page: Page) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/fragrance/");
  await expect(question(page)).toHaveText("חברו כל ריח לברכה שלו");
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await expect(right(page)).toHaveCount(2);
  await expect(left(page)).toHaveCount(2);
  await expect(left(page).filter({ hasText: "בורא עצי בשמים" })).toBeVisible();
  await expect(left(page).filter({ hasText: "בורא עשבי בשמים" })).toBeVisible();
}

async function level(page: Page, n: 1 | 3) {
  await page.getByTestId("difficulty-button").click();
  await expect(page.getByTestId("level-stop-0")).toBeDisabled();
  await page.getByTestId(`level-stop-${n}`).click();
  await expect(right(page)).toHaveCount(n === 3 ? 3 : 2);
}

test("Fragrance shows the weekday context, illustrated study, and beginner plant clues", async ({
  page,
}) => {
  await open(page);
  await expect(page.getByTestId("feedback-footer")).toContainText("ביום חול");
  await expect(page.locator(".fragrance-clue")).toHaveCount(0);
  await page.getByTestId("study-button").click();
  await expect(page.getByTestId("study-diagram").locator("strong")).toHaveCount(
    3,
  );
  await expect(
    page.getByTestId("study-diagram").locator("img").first(),
  ).toBeVisible();
  await page.getByTestId("study-close").click();
  await level(page, 1);
  await expect(page.getByText("עץ", { exact: true })).toBeVisible();
  await expect(page.getByText("עשב", { exact: true })).toBeVisible();
  await expect(left(page)).toHaveCount(2);
  await page.setViewportSize({ width: 280, height: 653 });
  await expect(page.locator("body")).toBeVisible();
  expect(
    await page.evaluate(() => document.documentElement.scrollWidth),
  ).toBeLessThanOrEqual(280);
  await left(page).first().click();
  await expect(question(page)).toHaveText("בחרו מה להריח");
  await page.getByTestId("hint-button").click();
  await right(page).and(page.locator(".choice-tile--selected")).click();
  await expect(page.locator(".choice-tile--correct")).toHaveCount(2);
});

test("Fragrance scores the illustrated specimen with its distinct blessing through four boards", async ({
  page,
}) => {
  await open(page);
  await level(page, 3);
  await expect(page.locator(".fragrance-clue")).toHaveCount(0);
  for (let board = 1; board <= 4; board++) {
    await expect(page.getByTestId("game-progress")).toContainText(
      `לוח ${board} מתוך 4`,
    );
    await expect(left(page)).toHaveCount(3);
    await expect(
      left(page).filter({ hasText: "בורא מיני בשמים" }),
    ).toBeVisible();
    await expect(page.locator(".choice-tile--correct")).toHaveCount(0);
    for (let i = 0; i < 3; i++) {
      const tile = right(page).nth(i);
      const name = await tile.locator(".spoken-word-wrap").innerText();
      const item = fragrances.find((f) => f.name === name);
      if (!item) throw new Error(`Missing specimen ${name}`);
      await expect(tile.locator("img")).toHaveAttribute(
        "src",
        `/generated/art/${item.image}.webp`,
      );
      await expect
        .poll(() =>
          tile
            .locator("img")
            .evaluate((img: HTMLImageElement) => img.naturalWidth),
        )
        .toBeGreaterThan(0);
      const correct = left(page).filter({ hasText: item.blessing });
      if (board === 1 && i === 0) {
        await tile.click();
        await expect(question(page)).toHaveText("מה מברכים?");
        // Holding an answer lets a non-reader preview it without submitting.
        await correct.click({ delay: 600 });
        await expect(page.locator(".choice-tile--correct")).toHaveCount(0);
        await expect(tile).toHaveClass(/choice-tile--selected/);
        await left(page).filter({ hasNotText: item.blessing }).first().click();
        await expect(page.getByTestId("feedback-footer")).toContainText(
          "נסו שוב",
        );
        await expect(page.locator(".choice-tile--correct")).toHaveCount(0);
      }
      await tile.click();
      await correct.click();
      await expect(tile).toHaveClass(/choice-tile--correct/);
    }
    const advance = page.getByTestId("advance-button");
    await expect(advance).toBeVisible();
    if (board < 4) await advance.click();
  }
  await expect(page.getByTestId("feedback-footer")).toContainText("יישר כוח");
});
