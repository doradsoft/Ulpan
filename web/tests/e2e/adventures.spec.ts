import { readFileSync } from "node:fs";
import { type Page, expect, test } from "@playwright/test";
import type { AdventurePack } from "../../src/games/engines/adventures/deal";

const pack: AdventurePack = JSON.parse(
  readFileSync("public/generated/data/adventures.json", "utf8"),
).languages[0];
const hint = (page: Page) => page.getByTestId("adventure-hint");
const next = (page: Page) => page.getByTestId("advance-button");
const line = (page: Page) => page.getByTestId("adventure-lines");
const phone = { width: 375, height: 812 };
const desktop = { width: 1280, height: 800 };

async function open(page: Page, slug: string, level: number) {
  await page.setViewportSize(phone);
  await page.emulateMedia({ reducedMotion: "reduce" });
  await page.goto(`/game/lang_${slug}/`);
  await expect(page.getByTestId("language-replay")).toBeVisible();
  await page.getByTestId("sound-toggle").click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  await expect(page.getByTestId("language-replay")).toBeDisabled();
}

async function fits(page: Page) {
  await expect
    .poll(() =>
      page
        .locator(".adventure img")
        .evaluateAll((images) =>
          images.every((img) => (img as HTMLImageElement).naturalWidth > 0),
        ),
    )
    .toBe(true);
  const box = await page.locator(".adventure").boundingBox();
  expect(box!.x).toBeGreaterThanOrEqual(0);
  expect(box!.x + box!.width).toBeLessThanOrEqual(page.viewportSize()!.width);
  expect(box!.y + box!.height).toBeLessThanOrEqual(page.viewportSize()!.height);
}

// The words lie above the button that replays the whole prompt, so press its speaker.
async function replay(page: Page) {
  const button = page.getByTestId("language-replay");
  const { width, height } = (await button.boundingBox())!;
  await button.click({ position: { x: width - 25, y: height / 2 } });
}

test("a teen places two distinct objects, keeps the first on resize, and starts the next room clean", async ({
  page,
}) => {
  await open(page, "room", 3);
  await expect(page.getByTestId(/^room-item-/)).toHaveCount(4);
  await fits(page);
  const instruction = async () => {
    const text = (await line(page).innerText()).trim();
    return pack.room.find((item) => item.text === text)!;
  };
  const first = await instruction();
  const tile = page.getByTestId(`room-item-${first.item}`);
  const zone = page.getByTestId(`room-zone-${first.place}`);
  await tile.click({ delay: 560 });
  await expect(tile).toHaveAttribute("aria-pressed", "false");
  await page.getByTestId("hint-button").click();
  await expect(hint(page)).toHaveText(first.he);
  await tile.click();
  await page
    .getByTestId(first.place === "on" ? "room-zone-under" : "room-zone-on")
    .click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await tile.dragTo(zone);
  await expect(zone.locator("img")).toBeVisible();
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  const second = await instruction();
  expect(second.item).not.toEqual(first.item);
  expect(second.place).not.toEqual(first.place);
  await expect(next(page)).toHaveCount(0);
  await page.setViewportSize(desktop);
  await fits(page);
  await expect(zone.locator("img")).toBeVisible();
  await page.getByTestId(`room-item-${second.item}`).click();
  await page.getByTestId(`room-zone-${second.place}`).click();
  await expect(hint(page)).toHaveText(second.he);
  await next(page).click();
  await expect(page.getByTestId(/^room-item-/)).toHaveCount(4);
  await expect(page.locator(".room-zone img")).toHaveCount(0);
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-1").click();
  await expect(page.getByTestId(/^room-item-/)).toHaveCount(2);
  await expect(page.getByTestId("room-zone-next")).toHaveCount(0);
});

test("story holds are ungraded; TEEN listens, reads with a hint, orders, corrects and advances", async ({
  page,
}) => {
  await open(page, "story", 3);
  const name = await page.locator(".story-title").innerText();
  const story = pack.stories.find((s) => s.title === name)!;
  const card = (id: string) => page.getByTestId(`story-card-${id}`);
  await fits(page);
  await page.getByTestId("sound-toggle").click();
  await expect(line(page)).toHaveText(story.question);
  await replay(page);
  await page.getByTestId("hint-button").click();
  await expect(hint(page)).toContainText(story.questionHe);
  await expect(line(page)).toContainText(story.question);
  await page.getByTestId("sound-toggle").click();
  await card(story.answer).click({ delay: 560 });
  await expect(page.getByTestId("story-strip")).toHaveCount(0);
  await card(
    story.scenes.find((scene) => scene.item !== story.answer)!.item,
  ).click();
  await expect(page.getByTestId("feedback-footer")).toContainText("נסו שוב");
  await card(story.answer).click();
  await expect(page.getByTestId("story-check")).toBeDisabled();
  await expect(page.getByTestId("feedback-footer")).not.toContainText(
    "נסו שוב",
  );
  for (const scene of [...story.scenes].reverse())
    await card(scene.item).click();
  await page.getByTestId("story-check").click();
  await expect(page.getByTestId("story-strip")).toHaveAttribute(
    "data-wrong",
    "true",
  );
  for (const _ of story.scenes) await page.getByTestId("story-undo").click();
  await fits(page);
  for (const scene of story.scenes) await card(scene.item).click();
  await expect(page.getByTestId("story-check")).toBeDisabled();
  await expect(hint(page)).toContainText(story.he);
  await next(page).click();
  await expect(page.getByTestId("story-strip")).toHaveCount(0);
  await expect(page.locator(".story-title")).not.toHaveText(name);
});

test("LITTLE chooses a scene without rebuilding the story", async ({
  page,
}) => {
  await open(page, "story", 1);
  const name = await page.locator(".story-title").innerText();
  const story = pack.stories.find((s) => s.title === name)!;
  await page.getByTestId(`story-card-${story.answer}`).click();
  await expect(page.getByTestId("story-strip")).toHaveCount(0);
  await expect(next(page)).toBeVisible();
});

test("shop keeps an incorrect basket, supports editing, and accepts a two-line request in reverse order", async ({
  page,
}) => {
  await open(page, "shop", 3);
  const goods = page.getByTestId(/^shop-product-/);
  await expect(goods).toHaveCount(4);
  await fits(page);
  const text = await line(page).innerText();
  const lines = pack.shop.filter((r) => text.includes(r.text));
  expect(lines).toHaveLength(2);
  await page.getByTestId("hint-button").click();
  for (const target of lines) await expect(hint(page)).toContainText(target.he);
  await expect(page.getByTestId("shop-which")).toBeDisabled();
  await goods.first().click({ delay: 560 });
  await expect(page.getByTestId("shop-serve")).toBeDisabled();
  await goods.first().click();
  await page.getByTestId("shop-serve").click();
  await expect(page.getByTestId("shop-basket")).toHaveAttribute(
    "data-wrong",
    "true",
  );
  await expect(page.getByTestId(/^shop-group-/)).toHaveCount(1);
  await page.getByTestId("shop-clear").click();
  const sorted = lines.sort(
    (a, b) => text.indexOf(b.text) - text.indexOf(a.text),
  );
  for (const target of sorted) {
    const card = page.getByTestId(`shop-product-${target.item}`);
    for (let i = 0; i < target.count; i++) await card.click();
  }
  await goods.first().click();
  await page.getByTestId("shop-serve").click();
  await expect(next(page)).toHaveCount(0);
  await page.getByTestId("shop-undo").click();
  await page.setViewportSize(desktop);
  await fits(page);
  await page.getByTestId("shop-serve").click();
  await expect(hint(page)).toContainText(lines[0].he);
  await next(page).click();
  await expect(page.getByTestId(/^shop-group-/)).toHaveCount(0);
  await expect(page.getByTestId("shop-serve")).toBeDisabled();
});
