import { expect, test } from "./test";

test("Every page in the sitemap has its own title, canonical address, preview picture and valid structured data", async ({
  request,
}) => {
  const sitemap = await (await request.get("/sitemap.xml")).text();
  const urls = [...sitemap.matchAll(/<loc>(.*?)<\/loc>/g)].map((m) => m[1]);
  expect(urls).toContain("https://ulpan.games/about/");
  const titles = new Set<string>();
  for (const url of urls) {
    const html = await (await request.get(new URL(url).pathname)).text();
    titles.add(html.match(/<title>(.*?)<\/title>/)![1]);
    expect(html).toContain(`<link rel="canonical" href="${url}"/>`);
    expect(html).toMatch(/<meta name="description" content="[^"]{20,}"/);
    const image = html.match(/property="og:image" content="(.*?)"/)![1];
    const preview = await request.head(new URL(image).pathname);
    expect(preview.ok(), `${image} for ${url}`).toBe(true);
    for (const [, json] of html.matchAll(
      /<script type="application\/ld\+json">(.*?)<\/script>/g,
    )) {
      expect(JSON.parse(json)["@context"]).toBe("https://schema.org");
    }
  }
  expect(titles.size).toBe(urls.length);
});

test("The lesson text is in the exported page, closed below the board until a parent opens it", async ({
  page,
  request,
}) => {
  const html = await (await request.get("/game/shelf_add/")).text();
  expect(html).toContain("כשמחברים, אפשר לעצור בעשר בדרך");

  await page.setViewportSize({ width: 390, height: 844 });
  await page.goto("/game/shelf_add/");
  const panel = page.getByTestId("game-about");
  const lesson = panel.getByText("כשמחברים, אפשר לעצור בעשר בדרך");
  await expect(lesson).toBeHidden();
  await panel.getByText("על המשחק").click();
  await expect(lesson).toBeVisible();
  await panel.getByRole("link", { name: /כל הסדרה/ }).click();
  await expect(page.getByTestId("series-screen-SHELF_MATH")).toBeVisible();
});

test("Home leads to a page about Ulpan that links to every game", async ({
  page,
}) => {
  await page.setViewportSize({ width: 280, height: 653 });
  await page.goto("/");
  await page.getByRole("link", { name: "על אולפן" }).click();
  await expect(
    page.getByRole("heading", { level: 1, name: "על אולפן" }),
  ).toBeVisible();
  const games = page.locator('a[href^="/game/"]');
  const { cards } = await (
    await page.request.get("/generated/data/catalog.json")
  ).json();
  await expect(games).toHaveCount(cards.length);
  const overflow = await page.evaluate(
    () =>
      document.documentElement.scrollWidth -
      document.documentElement.clientWidth,
  );
  expect(overflow).toBeLessThanOrEqual(1);
});

test("Home keeps the tag that Google Search Console checks", async ({
  request,
}) => {
  const html = await (await request.get("/")).text();
  expect(html).toMatch(
    /<meta name="google-site-verification" content="MV_[^"]+"/,
  );
});
