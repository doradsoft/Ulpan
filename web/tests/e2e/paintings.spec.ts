import { readFileSync } from "node:fs";
import { expect, test } from "@playwright/test";
import type { VisualCurriculumJson } from "../../src/games/clientData";
import { clueCrop, memoryCrops } from "../../src/games/engines/paintings";

const { scenes }: VisualCurriculumJson = JSON.parse(
  readFileSync("public/generated/data/visual.json", "utf8"),
);

test.beforeEach(async ({ page }) => {
  // The week of Parashat Shemot has five chapter paintings.
  await page.clock.setFixedTime(new Date("2026-01-05T09:00:00Z"));
  await page.setViewportSize({ width: 390, height: 844 });
});

for (const game of ["hidden", "difference", "jigsaw"]) {
  test(`Shemot artwork and full caption in ${game}`, async ({ page }) => {
    await page.goto(`/game/${game}/`);
    const painting = page.locator('img[src*="/generated/art/shemot_"]');
    await expect(painting).toBeVisible();
    await expect
      .poll(() =>
        painting.evaluate((img: HTMLImageElement) => img.naturalWidth),
      )
      .toBeGreaterThan(0);
    const src = await painting.getAttribute("src");
    const scene = scenes.find((s) => src === `/generated/art/${s.image}.webp`);
    if (!scene) throw new Error(`Unregistered painting: ${src}`);
    if (game === "hidden") {
      const clues = page.locator(`button svg image[href="${src}"]`);
      await expect(clues).toHaveCount(4);
      const name = await clues
        .first()
        .locator("xpath=ancestor::button")
        .innerText();
      const detail = scene.details.find((d) => d.name === name.trim());
      if (!detail) throw new Error(`Missing named detail: ${name}`);
      const { x, y, rx, ry } = clueCrop(scene, detail);
      await expect(clues.first().locator("..")).toHaveAttribute(
        "viewBox",
        `${x - rx} ${y - ry} ${rx * 2} ${ry * 2}`,
      );
      const rect = await painting.boundingBox();
      if (!rect) throw new Error("No visible painting");
      await painting.click({
        position: {
          x: (rect.width * detail.x) / scene.width,
          y: (rect.height * detail.y) / scene.height,
        },
      });
      await expect(page.getByText("מצאתם 1 מתוך 4")).toBeVisible();
    } else if (game === "difference") {
      // A resized but otherwise unchanged painting is not a playable difference.
      await expect
        .poll(() =>
          painting.evaluate((img: HTMLImageElement) => {
            const edited = document.querySelector("canvas");
            if (!edited || edited.width !== img.naturalWidth) return false;
            const original = document.createElement("canvas");
            original.width = edited.width;
            original.height = edited.height;
            const context = original.getContext("2d")!;
            context.drawImage(img, 0, 0);
            const before = context.getImageData(
              0,
              0,
              original.width,
              original.height,
            ).data;
            const after = edited
              .getContext("2d")!
              .getImageData(0, 0, edited.width, edited.height).data;
            return before.some((channel, i) => channel !== after[i]);
          }),
        )
        .toBe(true);
    } else {
      const piece = page.getByRole("button", { name: "חלק 1", exact: true });
      await expect(piece.locator("div")).toHaveCSS(
        "background-image",
        new RegExp(scene.image),
      );
    }
    const caption = page.getByRole("button", { name: /לקריאת הכיתוב המלא/ });
    await caption.click();
    const dialog = page.getByRole("dialog", { name: scene.story });
    await expect(dialog).toBeVisible();
    await expect(dialog.locator("p")).toHaveText(scene.caption);
    await dialog.getByRole("button", { name: "סגירה" }).click();
    await expect(dialog).toHaveCount(0);
    await page.setViewportSize({ width: 280, height: 653 });
    await expect
      .poll(() => page.evaluate(() => document.documentElement.scrollWidth))
      .toBeLessThanOrEqual(281);
  });
}

test("Shemot memory hides the clue until flipped, then opens the matching painting and caption", async ({
  page,
}) => {
  await page.goto("/game/memory/");
  const cards = page.getByTestId(/^memory-card-/);
  await expect(cards).toHaveCount(12);
  await expect(cards.locator("image")).toHaveCount(0);
  const seen = new Map<string, number>();
  for (let i = 0; i < 12; i++) {
    // Changing the roster clears a single open tile while preserving the deal.
    if (i) await page.getByTestId(`memory-players-${(i % 2) + 1}`).click();
    const card = cards.nth(i);
    await card.click();
    const name = await card.innerText();
    const src = await card.locator("image").getAttribute("href");
    if (!src?.includes("/shemot_")) continue;
    const scene = scenes.find((s) => src === `/generated/art/${s.image}.webp`);
    if (!scene) throw new Error(`Unregistered painting: ${src}`);
    const crop = memoryCrops(scene).find((c) => c.name === name.trim());
    if (!crop) throw new Error(`Missing named crop: ${name}`);
    const { x, y, rx, ry } = crop;
    await expect(card.locator("svg")).toHaveAttribute(
      "viewBox",
      `${x - rx} ${y - ry} ${rx * 2} ${ry * 2}`,
    );
    const first = seen.get(src);
    if (first === undefined) {
      seen.set(src, i);
      continue;
    }
    await cards.nth(first).click();
    await card.click();
    const dialog = page.getByRole("dialog", { name: scene.story });
    await expect(dialog.locator("img")).toHaveAttribute("src", src);
    await expect(dialog.locator("p")).toHaveText(scene.caption);
    return;
  }
  throw new Error("No matching Shemot pair in the opening board");
});
