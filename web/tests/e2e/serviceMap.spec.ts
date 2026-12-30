import { readFileSync } from "node:fs";
import type { RegionBoard, ServiceMap } from "@/games/engines/serviceMap";
import { monitorSpeech } from "./speechMonitor";
import { type Page, expect, test } from "./test";

const maps: Record<string, ServiceMap> = JSON.parse(
  readFileSync("public/generated/data/service_regions.json", "utf8"),
);
const world: ServiceMap = JSON.parse(
  readFileSync("public/generated/data/world_regions.json", "utf8"),
).CONTINENTS;

async function open(page: Page, game: string, level: number) {
  await page.goto(`/game/${game}/`);
  const map = page.getByTestId("service-map");
  await expect(map).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId(`level-stop-${level}`).click();
  await expect(map).toBeVisible();
  return map;
}

/** Where a region of the small map is on the screen. */
async function spot(page: Page, board: RegionBoard, name: string) {
  const box = (await page
    .locator("[data-testid=service-map] svg")
    .first()
    .boundingBox())!;
  const [x, y] = board.pieces.find((p) => p.name === name)!.label;
  const [w, h] = board.size ?? [360, 490];
  return {
    x: box.x + (x * box.width) / w,
    y: box.y + (y * box.height) / h,
  };
}

async function drag(page: Page, to: { x: number; y: number }) {
  const card = page.getByTestId("map-card").first();
  const box = (await card.boundingBox())!;
  await page.mouse.move(box.x + box.width / 2, box.y + box.height / 2);
  await page.mouse.down();
  await page.mouse.move(box.x, box.y - 20, { steps: 3 });
  await page.mouse.move(to.x, to.y, { steps: 5 });
  await expect(page.locator("[data-drag-preview]")).toHaveCount(1);
  await page.mouse.up();
}

for (const [width, height] of [
  [390, 844],
  [1366, 768],
]) {
  test(`Dragged regions build the map and stations follow at ${width}x${height}`, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height });
    const map = await open(page, "mda_map", 1);
    const board = maps.MDA.country;
    await expect(map).toHaveAttribute("data-kind", "puzzle");
    await expect(map.locator('[data-region][data-placed="true"]')).toHaveCount(
      board.pieces.length - 6,
    );
    const cards = page.getByTestId("map-card");
    for (let left = 6; left > 0; left--) {
      const name = (await cards.first().getAttribute("aria-label"))!;
      await drag(page, await spot(page, board, name));
      // The last piece ends the round, and the next one starts by itself.
      if (left > 1)
        await expect(map.locator(`[data-region="${name}"]`)).toHaveAttribute(
          "data-placed",
          "true",
        );
    }
    await expect(map).toHaveAttribute("data-kind", "stations", {
      timeout: 15_000,
    });
    await expect(map.locator("[data-station]")).toHaveCount(4);
    for (let left = 4; left > 0; left--) {
      await expect(cards).toHaveCount(left);
      const name = (await cards.first().getAttribute("aria-label"))!;
      const home = board.pieces.find((p) =>
        p.stations.some((s) => s.name === name),
      )!;
      await drag(page, await spot(page, board, home.name));
    }
    await expect(cards).toHaveCount(0);
  });
}

test("A wrong region is a miss, the sea is not, and the hint shows the place", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const map = await open(page, "police_map", 2);
  const board = maps.POLICE.country;
  const feedback = page.getByTestId("feedback-footer");
  const name = (await page
    .getByTestId("map-card")
    .first()
    .getAttribute("aria-label"))!;
  const south = await spot(page, board, "דרום");
  await drag(page, { x: south.x - 120, y: south.y + 60 });
  await expect(feedback).not.toContainText("נסו שוב");
  await drag(page, await spot(page, board, name === "דרום" ? "צפון" : "דרום"));
  await expect(feedback).toContainText("נסו שוב");
  await expect(map.locator('[data-region][data-placed="true"]')).toHaveCount(0);
  await page.getByTestId("hint-button").click();
  await expect(map.locator("path[data-hint]")).toHaveCount(1);
});

test("The keyboard builds the country and goes on to one district", async ({
  page,
}) => {
  const map = await open(page, "fire_rescue_map", 2);
  const cards = page.getByTestId("map-card");
  const build = async (last: boolean) => {
    const name = (await cards.first().getAttribute("aria-label"))!;
    await cards.first().focus();
    await page.keyboard.press("Enter");
    await map.locator(`[data-region="${name}"]`).focus();
    await page.keyboard.press("Enter");
    if (last) return;
    await expect(map.locator(`[data-region="${name}"]`)).toHaveAttribute(
      "data-placed",
      "true",
    );
  };
  const { length } = maps.FIRE_RESCUE.country.pieces;
  for (let i = 1; i <= length; i++) await build(i === length);
  await expect(page.getByTestId("game-question")).toContainText(
    "הרכיבו את מחוז",
    { timeout: 15_000 },
  );
  await expect(map.locator('[data-region][data-placed="true"]')).toHaveCount(0);
});

test("The puzzle can be skipped after one success, until the game is opened again", async ({
  page,
}) => {
  await page.setViewportSize({ width: 390, height: 844 });
  const map = await open(page, "judea_samaria_map", 1);
  const board = maps.JUDEA_SAMARIA.country;
  const cards = page.getByTestId("map-card");
  const skip = page.getByTestId("skip-button");
  const finish = async (count: number) => {
    for (let left = count; left > 0; left--) {
      const name = (await cards.first().getAttribute("aria-label"))!;
      const home = board.pieces.find(
        (p) => p.name === name || p.stations.some((s) => s.name === name),
      )!;
      await cards.first().click();
      await map.locator(`[data-region="${home.name}"]`).focus();
      await page.keyboard.press("Enter");
      // The last card of the puzzle starts the next stage by itself.
      if (left > 1)
        await expect(
          map.getByLabel(name, { exact: true }).and(cards),
        ).toHaveCount(0);
    }
  };
  await expect(skip).toHaveCount(0);
  await finish(board.pieces.length);
  await expect(map).toHaveAttribute("data-kind", "stations", {
    timeout: 15_000,
  });
  // Stations are not a foundation.
  await expect(skip).toHaveCount(0);
  await finish(4);
  // The next deal starts by itself as well.
  await expect(map).toHaveAttribute("data-kind", "puzzle", {
    timeout: 15_000,
  });
  await skip.click();
  await expect(map).toHaveAttribute("data-kind", "stations");
  // Another level is the same visit, and a new visit starts over.
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-2").click();
  await expect(skip).toBeVisible();
  await page.goto("/game/judea_samaria_map/");
  await expect(map).toHaveAttribute("data-kind", "puzzle");
  await expect(skip).toHaveCount(0);
});

for (const [width, height] of [
  [390, 844],
  [1366, 768],
]) {
  test(`Continents build the world, and countries go on them at ${width}x${height}`, async ({
    page,
  }) => {
    await page.setViewportSize({ width, height });
    const map = await open(page, "continents", 1);
    const cards = page.getByTestId("map-card");
    for (let left = 6; left > 0; left--) {
      const name = (await cards.first().getAttribute("aria-label"))!;
      const second = left > 1 && (await cards.nth(1).boundingBox())!;
      await drag(page, await spot(page, world.country, name));
      if (!second) continue;
      await expect(map.locator(`[data-region="${name}"]`)).toHaveAttribute(
        "data-placed",
        "true",
      );
      // The other cards stay where they are.
      const boxes = await Promise.all(
        (await cards.all()).map((c) => c.boundingBox()),
      );
      expect(
        boxes.some(
          (b) => Math.abs(b!.x - second.x) < 2 && Math.abs(b!.y - second.y) < 2,
        ),
      ).toBe(true);
    }
    await expect(map).toHaveAttribute("data-kind", "stations", {
      timeout: 15_000,
    });
    for (let left = 4; left > 0; left--) {
      await expect(cards).toHaveCount(left);
      const name = (await cards.first().getAttribute("aria-label"))!;
      const home = world.country.pieces.find((p) =>
        p.stations.some((s) => s.name === name),
      )!;
      await drag(page, await spot(page, world.country, home.name));
    }
    await expect(cards).toHaveCount(0);
  });
}

test("A dragged region says its name once, and the drop lets it finish", async ({
  page,
}) => {
  const { trace } = await monitorSpeech(page);
  const map = await open(page, "mda_map", 1);
  await page.getByTestId("sound-toggle").click();
  const board = maps.MDA.country;
  const card = page.getByTestId("map-card").first();
  const name = (await card.getAttribute("aria-label"))!;
  const ends = async () => (await trace()).playback.filter((p) => !p.stopped);
  // A long press loads the voice, so the drag below is quicker than the name.
  await card.click({ delay: 600 });
  await expect.poll(ends, { timeout: 40_000 }).toHaveLength(1);
  await page.waitForTimeout(1500);
  const before = (await trace()).playback.length;
  await drag(page, await spot(page, board, name));
  await expect(map.locator(`[data-region="${name}"]`)).toHaveAttribute(
    "data-placed",
    "true",
  );
  await page.waitForTimeout(2500);
  const after = (await trace()).playback.slice(before);
  expect(after.map((p) => p.stopped)).toEqual([false]);
});
