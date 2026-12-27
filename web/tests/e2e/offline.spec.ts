import { expect, test } from "@playwright/test";

test("A returning player keeps saved games and sees the expanded library offline", async ({
  page,
  context,
}) => {
  // A static page lets us seed the previous release before app registration.
  await page.goto("/robots.txt");
  await page.evaluate(async () => {
    const meta = await caches.open("ulpan-meta");
    await meta.put(
      "/__hashes__",
      new Response(
        JSON.stringify({
          "/index.html": "old",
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
