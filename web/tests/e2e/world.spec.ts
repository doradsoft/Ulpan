import { type Page, expect, test } from "./test";

async function start(page: Page, game: string) {
  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto(`/game/${game}/`);
  await expect(page.locator(".world")).toBeVisible();
  const sound = page.getByTestId("sound-toggle");
  if ((await sound.getAttribute("aria-pressed")) === "true")
    await sound.click();
  return page.getByTestId("hint-button");
}

test("Face parts accept either side and advance only after the right feature", async ({
  page,
}) => {
  const hint = await start(page, "face_parts");
  await hint.click();
  const target = page.locator(".world-face button[data-lit=true]");
  const name = await target.last().getAttribute("aria-label");
  expect(
    (await page.getByTestId("game-question").textContent())?.replaceAll(
      /\s/g,
      "",
    ),
  ).toContain(name);
  await page.locator(".world-face button[data-lit=false]").first().click();
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await page.getByRole("button", { name: name!, exact: true }).last().click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("Animal homes keep placed animals through a retry and a portrait to landscape change", async ({
  page,
}) => {
  const hint = await start(page, "animal_homes");
  const tiles = page.locator(".world-row [aria-pressed]");
  const count = await tiles.count();
  await hint.click();
  await tiles.first().dragTo(page.locator(".world-yard [data-lit=true]"));
  await expect(tiles).toHaveCount(count - 1);
  await page.setViewportSize({ width: 820, height: 600 });
  await tiles.first().click();
  await hint.click();
  await page.locator(".world-yard [data-lit=false]").first().click();
  await expect(page.locator(".world-error")).toHaveText("זה לא הבית שלי");
  await expect(tiles).toHaveCount(count - 1);
  for (let i = count - 1; i > 0; i--) {
    await tiles.first().click();
    await hint.click();
    await page.locator(".world-yard [data-lit=true]").click();
    await expect(tiles).toHaveCount(i - 1);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("the weekdays wheel sends the ordinal pronunciation to the voice on both retries and placements", async ({
  page,
}) => {
  await page.addInitScript(() => {
    const monday: string[] = [];
    Object.assign(window, { monday });
    const send = Worker.prototype.postMessage;
    Worker.prototype.postMessage = function (this: Worker, ...args: unknown[]) {
      const request = args[0] as { type: string; text: string; ipa: string };
      if (request?.type === "synthesize" && request.text === "שני")
        monday.push(request.ipa);
      Reflect.apply(send, this, args);
    };
  });
  for (const misplaced of [true, false]) {
    // Fresh page and clip cache so both paths have to request synthesis.
    await page.goto("/game/weekdays/");
    const sound = page.getByTestId("sound-toggle");
    if ((await sound.getAttribute("aria-pressed")) !== "true")
      await sound.click();
    const tray = page.locator(".world-cabins");
    if (!misplaced) await tray.getByRole("button", { name: "ראשון" }).click();
    await tray.getByRole("button", { name: "שני" }).click();
    await expect(tray.locator("[data-drag-piece]")).toHaveCount(
      misplaced ? 7 : 5,
    );
    await expect
      .poll(() =>
        page.evaluate(() => (window as unknown as { monday: string[] }).monday),
      )
      .toEqual(["ʃenˈi"]);
  }
});

test("Weekdays wheel rejects a misplaced day and then accepts the complete week in Hebrew order", async ({
  page,
}) => {
  await start(page, "weekdays");
  const tray = page.locator(".world-cabins");
  await tray.getByRole("button", { name: "שני" }).click();
  await expect(tray.locator("button")).toHaveCount(7);
  for (const day of [
    "ראשון",
    "שני",
    "שלישי",
    "רביעי",
    "חמישי",
    "שישי",
    "שבת",
  ]) {
    await tray.getByRole("button", { name: day, exact: true }).click();
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});

test("The toy phone stays in the game and requires the dispatcher to hear both details", async ({
  page,
}) => {
  const hint = await start(page, "emergency");
  const phone = page.locator(".world-phone");
  const address = page.url();
  await phone.getByRole("button", { name: "0", exact: true }).click();
  await phone.getByRole("button", { name: "מתקשרים" }).click();
  await expect(page.locator(".world-error")).toBeVisible();
  await hint.click();
  for (let i = 0; i < 4; i++) await phone.locator("[data-lit=true]").click();
  await expect(phone).toHaveCount(0);
  expect(page.url()).toBe(address);
  await hint.click();
  await page.locator(".world-column [data-lit=true]").first().click();
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await hint.click();
  await page.locator(".world-column [data-lit=true]").click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("Recycling splits a composite and both parts have a real destination", async ({
  page,
}) => {
  const hint = await start(page, "recycling");
  const tiles = page.locator(".world-row [aria-pressed]");
  const before = await tiles.count();
  const whole = tiles.filter({ hasText: /^(צנצנת|קופסת פיצה|קופסה עם שקית)$/ });
  await whole.click();
  await page.locator("[data-destination=helper]").click();
  await expect(tiles).toHaveCount(before + 1);
  for (let i = before + 1; i > 0; i--) {
    await tiles.first().click();
    await hint.click();
    await page.locator("[data-destination][data-lit=true]").click();
    await expect(tiles).toHaveCount(i - 1);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("Thermometer allows exploration and solves at the requested degree", async ({
  page,
}) => {
  await start(page, "weather");
  const slider = page.getByRole("slider", { name: "מדחום" });
  const guide = page.getByTestId("numeric-guide");
  await expect(guide).toHaveCount(0);
  const target = Number(
    (await page.locator(".world > bdi").innerText()).split("°")[0],
  );
  await slider.press("Home");
  await expect(guide).toContainText("נמוך מדי");
  await slider.press("End");
  await expect(guide).toContainText("גבוה מדי");
  await slider.press("Home");
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await expect(page.locator(".world-error")).toHaveCount(0);
  for (let i = -15; i < target; i++) await slider.press("ArrowUp");
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("Traffic signs require both the correct shape and symbol", async ({
  page,
}) => {
  const hint = await start(page, "road_safety");
  await hint.click();
  await page.locator(".world-row").first().locator("[data-lit=true]").click();
  await expect(page.getByTestId("advance-button")).toHaveCount(0);
  await page.locator(".world-row").last().locator("[data-lit=true]").click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("A toddler changes the whole face by tapping", async ({ page }) => {
  await start(page, "emotions");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-0").click();
  const face = page.locator(".world-face button");
  await expect(face).toHaveCount(1);
  for (
    let i = 0;
    i < 3 && !(await page.getByTestId("advance-button").isVisible());
    i++
  )
    await face.click();
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("The moon can complete all four quarters without an incorrect-answer state", async ({
  page,
}) => {
  await start(page, "moon_phases");
  const sky = page.locator(".world-sky");
  const coords: Record<string, [number, number]> = {
    מולד: [0.81, 0.5],
    "רבע ראשון": [0.5, 0.19],
    "ירח מלא": [0.19, 0.5],
    "רבע אחרון": [0.5, 0.81],
  };
  const seen = new Set<string>();
  for (let i = 0; i < 4; i++) {
    const q = page.getByTestId("game-question");
    await expect(q).toHaveText(/^(מולד|רבע ראשון|ירח מלא|רבע אחרון)$/);
    const text = (await q.innerText()).trim();
    const [x, y] = coords[text];
    seen.add(text);
    const box = await sky.boundingBox();
    await sky.click({ position: { x: box!.width * x, y: box!.height * y } });
    if (i < 3) await expect(q).not.toHaveText(text);
  }
  expect(seen.size).toBe(4);
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
test("Feeding seats all six guests without losing earlier meals", async ({
  page,
}) => {
  const hint = await start(page, "animal_diet");
  const guests = page.locator(".world-row [aria-pressed]");
  await expect(guests).toHaveCount(6);
  for (let i = 0; i < 6; i++) {
    await guests.first().click();
    await hint.click();
    await page.locator(".world-yard [data-lit=true]").click();
    await expect(page.locator(".world-guests img")).toHaveCount(i + 1);
  }
  await expect(page.getByTestId("advance-button")).toBeVisible();
});
