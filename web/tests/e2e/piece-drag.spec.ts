import type { Locator } from "@playwright/test";
import { type Page, expect, test } from "./test";

const tray = (page: Page) => page.locator("[data-drag-piece]");
const openSlots = (page: Page) => page.locator("[data-destination]");

async function start(page: Page, name: string) {
  await page.goto(`/game/${name}/`);
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  await expect(tray(page).first()).toBeVisible();
}

async function center(node: Locator) {
  const r = await node.boundingBox();
  if (!r) throw new Error("missing card");
  return { x: r.x + r.width / 2, y: r.y + r.height / 2 };
}

async function findShadow(page: Page, source: Locator) {
  const image = await source.locator("img").getAttribute("src");
  return openSlots(page).filter({ has: page.locator(`img[src="${image}"]`) });
}

test("dragging the animal itself overrides an earlier selection and leaves a locked shadow alone", async ({
  page,
}) => {
  await start(page, "animal_silhouettes");
  const animals = tray(page);
  const before = await animals.count();
  const source = animals.nth(1);
  const target = await findShadow(page, source);
  const wrong = await findShadow(page, animals.first());
  await animals.first().click();
  const from = await center(source);
  const end = await center(target);
  await page.mouse.move(from.x, from.y);
  await page.mouse.down();
  await page.mouse.move(end.x, end.y, { steps: 6 });
  await expect(page.locator("img[data-drag-preview]")).toBeVisible();
  await expect(target).toHaveAttribute("data-over", "true");
  await page.mouse.up();
  await expect(animals).toHaveCount(before - 1);
  await expect(page.locator("[data-over],[data-drag-preview]")).toHaveCount(0);
  await expect(target).toHaveCount(0);
  await expect(wrong).toHaveCount(1);
  const locked = page.locator(
    "[data-drop-tolerance] button:not([data-destination])",
  );
  await animals.first().dragTo(locked);
  await expect(animals).toHaveCount(before - 1);
  await animals.first().click();
  await wrong.click();
  await expect(animals).toHaveCount(before - 2);
});

for (const [name, waiting] of [
  ["animal_silhouettes", "[data-drag-piece]"],
  ["animal_homes", "[data-drag-piece], [data-destination]"],
])
  test(`nothing moves by itself after a drop in ${name}`, async ({ page }) => {
    await start(page, name);
    const places = () =>
      page.locator(waiting).evaluateAll((all) =>
        all.map((e) => {
          const { x, y } = e.getBoundingClientRect();
          return [e.innerHTML, `${Math.round(x)},${Math.round(y)}`] as const;
        }),
      );
    const count = await tray(page).count();
    for (let i = 0; (await tray(page).count()) === count; i++) {
      const before = new Map(await places());
      await tray(page).first().dragTo(openSlots(page).nth(i));
      await page.waitForTimeout(250);
      let same = 0;
      for (const [face, at] of await places()) {
        if (!before.has(face)) continue;
        expect(at).toBe(before.get(face));
        same++;
      }
      expect(same).toBeGreaterThan(1);
    }
  });

test("a missed drop highlights the attempted shadow, then accepts the right animal without a prior tap", async ({
  page,
}) => {
  await start(page, "animal_silhouettes");
  const source = tray(page).first();
  const wrong = await findShadow(page, tray(page).nth(1));
  const count = await tray(page).count();
  await source.dragTo(wrong);
  await expect(wrong).toHaveCSS("border-top-color", "rgb(198, 40, 40)");
  await expect(tray(page)).toHaveCount(count);
  await source.dragTo(await findShadow(page, source));
  await expect(tray(page)).toHaveCount(count - 1);
});

test.describe("finger dragging", () => {
  test.use({ hasTouch: true, viewport: { width: 390, height: 844 } });
  test("a cancelled touch leaves the tray intact and another touch drops the animal once", async ({
    page,
  }) => {
    await start(page, "animal_silhouettes");
    const source = tray(page).first();
    const target = await findShadow(page, source);
    const before = await tray(page).count();
    const touch = await page.context().newCDPSession(page);
    for (const type of ["touchCancel", "touchEnd"] as const) {
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchStart",
        touchPoints: [await center(source)],
      });
      await touch.send("Input.dispatchTouchEvent", {
        type: "touchMove",
        touchPoints: [await center(target)],
      });
      await expect(page.locator("img[data-drag-preview]")).toBeVisible();
      await touch.send("Input.dispatchTouchEvent", { type, touchPoints: [] });
      await expect(page.locator("[data-drag-preview],[data-over]")).toHaveCount(
        0,
      );
      await expect(tray(page)).toHaveCount(
        before - (type === "touchEnd" ? 1 : 0),
      );
    }
  });
});

for (const game of ["jigsaw", "skeleton", "compass", "refuge"]) {
  test(`${game} takes a piece straight from the tray`, async ({ page }) => {
    await page.setViewportSize({ width: 1280, height: 1024 });
    await start(page, game);
    const before = await tray(page).count();
    const piece = tray(page).last();
    let target: Locator;
    if (game === "jigsaw") {
      const slot =
        Number((await piece.getAttribute("aria-label"))!.split(" ")[1]) - 1;
      target = page.locator(`[data-destination="${slot}"]`);
    } else if (game === "skeleton") {
      target = await findShadow(page, piece);
    } else {
      const slot = (await piece.getAttribute("data-testid"))!.slice(
        "spatial-piece-".length,
      );
      target = page.getByTestId(`spatial-slot-${slot}`);
    }
    await piece.dragTo(target);
    await expect(tray(page)).toHaveCount(before - 1);
  });
}
