import { expect, test } from "./test";

test("An interrupted download can be retried, played offline and removed from Home", async ({
  page,
  context,
}) => {
  // Download the actual export, including the voice model and every game route.
  test.setTimeout(120_000);
  await page.goto("/");
  await page.waitForFunction(() => navigator.serviceWorker.controller !== null);
  await page.getByTestId("open-offline").click();
  const dialog = page.getByRole("dialog", { name: "שמירה למשחק אופליין" });
  const download = dialog.getByRole("button", {
    name: "הורדת כל המשחקים והקול",
  });
  const clear = dialog.getByRole("button", { name: "ניקוי מטמון אופליין" });

  await context.setOffline(true);
  await download.click();
  await expect(dialog).toContainText("ההורדה לא הושלמה");
  await expect(download).toBeEnabled();
  await context.setOffline(false);
  await download.click();
  await expect(download).toBeDisabled();
  await expect(clear).toBeDisabled();
  await expect(dialog).toContainText("זמינים אופליין", { timeout: 90_000 });
  await dialog.getByRole("button", { name: "סגירה" }).click();

  // No game has been opened online. Its first load must come from the pack.
  await context.setOffline(true);
  await page.goto("/game/addition/");
  const operand = page.getByTestId("addend-0");
  await operand.click();
  await expect(operand).toHaveText(/^\d+$/);
  const saved = (path: string) =>
    page.evaluate(async (url) => !!(await caches.match(url)), path);
  expect(await saved("/generated/audio/noa.onnx")).toBe(true);
  expect(await saved("/game/addition/index.html")).toBe(true);

  // Both the lazy reader chunk and its Hebrew text must be available on first use.
  await page.goto("/game/prayer_order/");
  await page.getByTestId("difficulty-button").click();
  await page.getByTestId("level-stop-2").click();
  await page.getByTestId("siddur-open").click();
  await expect(page.getByTestId("siddur-text")).toContainText("מוֹדֶה אֲנִי");
  await page.getByTestId("siddur-close").click();

  await page.goto("/");
  await page.getByTestId("open-offline").click();
  await clear.click();
  await expect(dialog).toContainText("המטמון המקומי נוקה בהצלחה");
  expect(await saved("/generated/audio/noa.onnx")).toBe(false);
  expect(await saved("/game/addition/index.html")).toBe(false);
});

test("A returning player keeps saved games and sees the expanded library offline", async ({
  page,
  context,
}) => {
  // A static page lets us seed the previous release before app registration.
  await page.goto("/robots.txt");
  const version = await (await page.request.get("/version.json")).json();
  expect(version).toEqual({
    version: expect.stringMatching(/^\d+\.\d+\.\d+$/),
    build: expect.any(Number),
  });
  const [major, minor, patch] = version.version.split(".").map(Number);
  expect(version.build).toBe(major * 10_000 + minor * 100 + patch);
  await page.evaluate(async () => {
    const meta = await caches.open("ulpan-meta");
    await meta.put(
      "/__hashes__",
      new Response(
        JSON.stringify({
          "/index.html": "old",
          "/version.json": "old",
          "/game/addition/index.html": "old",
          "/game/tour/index.html": "old",
          "/generated/data/catalog.json": "old",
          "/generated/data/world.json": "old",
          "/generated/data/hebrew.json": "old",
          "/noa-worker.mjs": "old",
        }),
      ),
    );
    const shell = await caches.open("ulpan-shell");
    await shell.put("/", new Response("old home"));
    await shell.put("/index.html", new Response("old index"));
    const routes = await caches.open("ulpan-routes");
    await routes.put("/version.json", new Response("old version"));
    await routes.put("/noa-worker.mjs", new Response("old Hebrew-only worker"));
    await routes.put("/game/addition/index.html", new Response("old game"));
    const media = await caches.open("ulpan-media");
    const catalog = await (await fetch("/generated/data/catalog.json")).json();
    catalog.cards = catalog.cards.filter(
      (card: { id: string }) => !card.id.startsWith("LANG_"),
    );
    await media.put("/generated/data/catalog.json", Response.json(catalog));
    await media.put("/generated/data/hebrew.json", new Response("old data"));
    await media.put("/generated/data/world.json", new Response("old bank"));

    await navigator.serviceWorker.register("/sw.js");
    await navigator.serviceWorker.ready;
    if (!navigator.serviceWorker.controller) {
      await new Promise<void>((resolve) =>
        navigator.serviceWorker.addEventListener(
          "controllerchange",
          () => resolve(),
          { once: true },
        ),
      );
    }
  });
  await context.setOffline(true);
  expect(
    await page.evaluate(async () => (await fetch("/version.json")).json()),
  ).toEqual(version);
  expect(
    await page.evaluate(async () => {
      const catalog = await (
        await fetch("/generated/data/catalog.json")
      ).json();
      return catalog.cards.some(
        (card: { id: string }) => card.id === "LANG_TALK",
      );
    }),
  ).toBe(true);
  expect(
    await page.evaluate(async () => {
      const bank = await (await fetch("/generated/data/world.json")).json();
      const worker = await fetch("/noa-worker.mjs");
      return (
        Object.keys(bank).length > 0 &&
        worker.ok &&
        (await worker.text()).includes("speaker_id_map")
      );
    }),
  ).toBe(true);
  await page.goto("/");
  await expect(page.getByTestId("game-card-LANG_DAILY").first()).toBeVisible();
  await expect(page.getByTestId("game-card-ADDITION")).toBeVisible();
  await expect(page.locator('a[href*="id6849685047"]')).toHaveCount(1);
  await page.goto("/game/addition/");
  await expect(page.getByTestId("addend-0")).toBeVisible();
});
