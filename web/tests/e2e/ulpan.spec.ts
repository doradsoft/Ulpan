import { GAME_ENGINE_REGISTRY } from "../../src/games/registry";
import { type Page, expect, test } from "./test";

function attachStrictGuards(page: Page) {
  const errors: string[] = [];
  const externalRequests: string[] = [];

  page.on("pageerror", (err) => {
    errors.push(`PageError: ${err.message}`);
  });

  page.on("console", (msg) => {
    if (msg.type() === "error") {
      errors.push(`ConsoleError: ${msg.text()}`);
    }
  });

  page.on("response", (resp) => {
    if (resp.status() >= 400) {
      errors.push(`HTTP ${resp.status()}: ${resp.url()}`);
    }
  });

  page.on("request", (req) => {
    const url = req.url();
    if (
      !url.startsWith("http://127.0.0.1:") &&
      !url.startsWith("http://localhost:") &&
      !url.startsWith("data:") &&
      !url.startsWith("blob:")
    ) {
      externalRequests.push(url);
    }
  });

  return {
    assertClean() {
      expect(
        externalRequests,
        "Zero external third-party requests allowed",
      ).toEqual([]);
      expect(errors, "Zero console or page/CSP errors allowed").toEqual([]);
    },
  };
}

async function assertZeroHorizontalOverflow(page: Page, contextLabel: string) {
  const overflow = await page.evaluate(() => {
    const doc = document.documentElement;
    return doc.scrollWidth - doc.clientWidth;
  });
  expect(
    overflow,
    `Horizontal overflow on ${contextLabel}`,
  ).toBeLessThanOrEqual(1);
}

const FORM_FACTORS = [
  { name: "Foldable Cover (280x653)", width: 280, height: 653 },
  { name: "Mobile Portrait (390x844)", width: 390, height: 844 },
  { name: "Mobile Landscape (844x390)", width: 844, height: 390 },
  { name: "Foldable Near-Square (717x512)", width: 717, height: 512 },
  { name: "Tablet (1024x768)", width: 1024, height: 768 },
  { name: "Desktop (1440x900)", width: 1440, height: 900 },
];

for (const [date, years] of [
  ["2027-10-01T09:00:00Z", "תשפ״ז"],
  ["2027-10-02T09:00:00Z", "תשפ״ז - תשפ״ח"],
]) {
  test(`Copyright years on ${date.slice(0, 10)}`, async ({ page }) => {
    const guards = attachStrictGuards(page);
    await page.clock.setFixedTime(new Date(date));
    await page.setViewportSize({ width: 280, height: 653 });
    await page.goto("/");
    await expect(page.locator("footer small")).toHaveText(
      `© ${years} DoradSoft · GitHub`,
    );
    await assertZeroHorizontalOverflow(page, date);
    guards.assertClean();
  });
}

test.describe("Multi-form-factor Home, Cross-Origin Isolation & Filters", () => {
  for (const vp of FORM_FACTORS) {
    test(`Home renders cleanly with zero overflow & COOP/COEP isolation on ${vp.name}`, async ({
      page,
    }) => {
      const guards = attachStrictGuards(page);
      await page.setViewportSize({ width: vp.width, height: vp.height });
      await page.goto("/");

      await expect(page.locator("html")).toHaveAttribute("dir", "rtl");
      await expect(page.locator("html")).toHaveAttribute("lang", "he");

      const isolated = await page.evaluate(() => window.crossOriginIsolated);
      expect(isolated).toBe(true);

      await expect(page.locator("h1")).toContainText("אולפן");
      const cardCount = await page.locator(".library-card").count();
      expect(cardCount).toBeGreaterThan(20);

      const credit = page.locator("footer").getByRole("link", {
        name: "DoradSoft",
        exact: true,
      });
      await expect(credit).toHaveAttribute("href", "https://dorad.fyi/");
      const notice = page.locator("footer small");
      await expect(notice).toHaveText(
        /^© תשפ״ז( - תש\S+)? DoradSoft · GitHub$/,
      );
      const github = notice.getByRole("link", { name: "GitHub", exact: true });
      await expect(github).toHaveAttribute(
        "href",
        "https://github.com/doradsoft/Ulpan",
      );
      await expect(notice).toHaveCSS("direction", "ltr");
      await page.getByTestId("open-offline").focus();
      await page.keyboard.press("Tab");
      await expect(credit).toBeFocused();
      await expect(credit).toBeInViewport();
      await page.keyboard.press("Tab");
      await expect(github).toBeFocused();
      await expect(github).toBeInViewport();
      await assertZeroHorizontalOverflow(page, vp.name);
      guards.assertClean();
    });
  }

  test("Seasonal filter, age filter, series page, privacy & credits routes work without errors", async ({
    page,
  }) => {
    const guards = attachStrictGuards(page);
    await page.setViewportSize({ width: 1280, height: 800 });
    await page.goto("/");

    // Toggle seasonal filter (מעגל השנה)
    const seasonBtn = page.getByTestId("filter-seasonal");
    await seasonBtn.click();
    await expect(seasonBtn).toBeChecked();
    await expect(page.getByTestId("calendar-summary")).toBeVisible();
    await seasonBtn.click();
    await expect(seasonBtn).not.toBeChecked();

    // Navigate to a Series SSG page
    await page.goto("/series/fractions_journey/");
    await expect(page.locator("h1")).toBeVisible();
    expect(await page.locator(".library-card").count()).toBeGreaterThanOrEqual(
      2,
    );
    await assertZeroHorizontalOverflow(page, "Series fractions_journey");

    // Verify SSG Privacy & Credits pages and SEO endpoints
    await page.goto("/privacy/");
    await expect(page.locator("body")).toContainText("פרטיות");
    await expect(page.locator("main")).toContainText("Google Analytics");
    await expect(page.locator('main a[href^="mailto:"]')).toBeVisible();
    await page.goto("/credits/");
    await expect(page.locator("body")).toContainText("מקורות");

    const llmsResp = await page.request.get("/llms.txt");
    expect(llmsResp.status()).toBe(200);
    expect(await llmsResp.text()).toContain("אולפן");

    const sitemapResp = await page.request.get("/sitemap.xml");
    expect(sitemapResp.status()).toBe(200);
    expect(await sitemapResp.text()).toContain("/game/gates/");

    guards.assertClean();
  });
});

const ALL_IMPLEMENTED_SLUGS = Object.keys(GAME_ENGINE_REGISTRY).map((id) =>
  id.toLowerCase(),
);

const SHARD_COUNT = 4;

test.describe(`All ${ALL_IMPLEMENTED_SLUGS.length} Implemented Games Launch, StudyUnit & Foldable Resize Preservation`, () => {
  for (let shard = 0; shard < SHARD_COUNT; shard++) {
    const slugs = ALL_IMPLEMENTED_SLUGS.filter(
      (_, idx) => idx % SHARD_COUNT === shard,
    );
    test(`Implemented games shard ${shard + 1}/${SHARD_COUNT} (${slugs.length} games) launch with nonempty Hebrew question, zero 404s & zero overflow`, async ({
      page,
    }) => {
      test.setTimeout(120_000);
      const guards = attachStrictGuards(page);
      await page.setViewportSize({ width: 1024, height: 768 });

      for (const slug of slugs) {
        await page.goto(`/game/${slug}/`);
        const q = page.getByTestId("game-question");
        await expect(q, `Question visible for ${slug}`).toBeVisible({
          timeout: 10_000,
        });
        const text = (await q.innerText()).trim();
        expect(
          text.length,
          `Nonempty Hebrew prompt for ${slug}`,
        ).toBeGreaterThan(2);
        await expect(
          page.locator(".game-board-area > *").first(),
          `Board for ${slug}`,
        ).toBeVisible();
        await assertZeroHorizontalOverflow(page, `/game/${slug}/`);
        await page.setViewportSize({ width: 390, height: 844 });
        await expect(q).toBeVisible();
        await assertZeroHorizontalOverflow(page, `phone /game/${slug}/`);
        await page.setViewportSize({ width: 1024, height: 768 });
      }

      guards.assertClean();
    });
  }

  test("Dynamic fold/unfold resize preserves active game deal & StudyUnit modal opens cleanly", async ({
    page,
  }) => {
    const guards = attachStrictGuards(page);
    // Start on Foldable Cover (280x653)
    await page.setViewportSize({ width: 280, height: 653 });
    await page.goto("/game/gates/");

    const q = page.getByTestId("game-question");
    await expect(q).toBeVisible();
    const promptBeforeUnfold = await q.innerText();
    await assertZeroHorizontalOverflow(page, "gates on Foldable Cover 280x653");

    // Unfold to Foldable Inner / Tablet width (840x840) — active deal & prompt must not reset
    await page.setViewportSize({ width: 840, height: 840 });
    await expect(q).toHaveText(promptBeforeUnfold);
    await assertZeroHorizontalOverflow(page, "gates unfolded 840x840");

    // Open StudyUnit (`לימוד`) modal if present on GATES
    const studyBtn = page.getByRole("button", { name: /לימוד/ });
    if ((await studyBtn.count()) > 0) {
      await studyBtn.first().click();
      const dialog = page.getByRole("dialog");
      await expect(dialog).toBeVisible();
      await page.keyboard.press("Escape");
      await expect(dialog).toBeHidden();
    }

    guards.assertClean();
  });

  test("Local Hebrew neural voice worker (/noa-worker.mjs + noa.onnx WASM) synthesizes waveform & syllable spans under strict CSP + COOP/COEP", async ({
    page,
  }) => {
    const guards = attachStrictGuards(page);
    await page.goto("/");

    const result = await page.evaluate(async () => {
      return await new Promise<{
        sampleCount: number;
        spanCount: number;
        error?: string;
      }>((resolve) => {
        const w = new Worker("/noa-worker.mjs", { type: "module" });
        w.onmessage = (ev) => {
          const d = ev.data;
          w.terminate();
          resolve({
            sampleCount: d.samples ? d.samples.length : 0,
            spanCount: Array.isArray(d.spans) ? d.spans.length : 0,
            error: d.error,
          });
        };
        w.onerror = (err) => {
          w.terminate();
          resolve({
            sampleCount: 0,
            spanCount: 0,
            error: err.message || "Worker error",
          });
        };
        w.postMessage({
          type: "synthesize",
          requestId: 1,
          text: "שלום",
          ipa: "ʃalˈom",
          syllables: [
            { start: 0, end: 2 },
            { start: 2, end: 4 },
          ],
          sounds: [
            { start: 0, end: 2 },
            { start: 2, end: 6 },
          ],
        });
      });
    });

    expect(result.error).toBeUndefined();
    expect(result.sampleCount).toBeGreaterThan(5000);
    expect(result.spanCount).toBe(2);
    guards.assertClean();
  });
});

test("A lesson joins its pictures with signs and numbers", async ({ page }) => {
  await page.goto("/game/addition/");
  await page.getByTestId("study-button").click();
  const diagram = page.getByTestId("study-diagram");
  await expect(diagram.getByText("+", { exact: true }).first()).toBeVisible();
  const picture = diagram.locator("img").first();
  await expect(picture).toBeVisible();
  await expect
    .poll(() => picture.evaluate((img: HTMLImageElement) => img.naturalWidth))
    .toBeGreaterThan(0);
});
