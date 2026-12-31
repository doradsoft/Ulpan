import { createHash } from "node:crypto";
import fs from "node:fs";
import http from "node:http";
import type { AddressInfo } from "node:net";
import path from "node:path";
import type { Page } from "@playwright/test";
import { expect, test } from "./test";

const outDir = path.resolve(__dirname, "..", "..", "out");
const DATA = "/generated/data/world.json";
const TYPES: Record<string, string> = {
  ".css": "text/css",
  ".html": "text/html; charset=utf-8",
  ".js": "application/javascript",
  ".json": "application/json",
  ".mjs": "application/javascript",
  ".svg": "image/svg+xml",
  ".txt": "text/plain; charset=utf-8",
};

const read = (url: string) => fs.readFileSync(path.join(outDir, url));
const sha8 = (body: Buffer) =>
  createHash("sha256").update(body).digest("hex").slice(0, 8);

/** The exported site with some files replaced, and manifests that match them. */
function release(name: string, files: Record<string, string>) {
  const bodies = new Map<string, Buffer>(
    Object.entries(files).map(([url, body]) => [url, Buffer.from(body)]),
  );
  const site = JSON.parse(read("/sw-manifest.json").toString());
  const assets = JSON.parse(read("/generated/asset-manifest.json").toString());
  for (const [url, body] of bodies) {
    if (url.startsWith("/generated/")) {
      assets[url.slice("/generated/".length)] = sha8(body);
    } else {
      site.shell[url] = sha8(body);
    }
  }
  bodies.set("/sw-manifest.json", Buffer.from(JSON.stringify(site)));
  bodies.set(
    "/generated/asset-manifest.json",
    Buffer.from(JSON.stringify(assets)),
  );
  bodies.set("/sw.js", Buffer.from(`// ${name}\n${read("/sw.js")}`));
  return bodies;
}

/** Serves releases with the cache headers of web/deploy/nginx-ulpan.conf. */
async function startSite(first: Map<string, Buffer>) {
  const site = { files: first, url: "", close: () => {} };
  const server = http.createServer((req, res) => {
    let url = new URL(req.url ?? "/", "http://localhost").pathname;
    if (url.endsWith("/")) url += "index.html";
    const file = path.join(outDir, url);
    const body =
      site.files.get(url) ?? (fs.existsSync(file) && fs.readFileSync(file));
    res.writeHead(body ? 200 : 404, {
      "Content-Type": TYPES[path.extname(url)] ?? "application/octet-stream",
      "Cache-Control": /^\/(_next\/static|generated)\//.test(url)
        ? "public, max-age=31536000, immutable"
        : "public, max-age=0, must-revalidate",
    });
    res.end(body || "Not found");
  });
  await new Promise<void>((resolve) =>
    server.listen(0, "127.0.0.1", () => resolve()),
  );
  site.url = `http://127.0.0.1:${(server.address() as AddressInfo).port}`;
  site.close = () => {
    server.closeAllConnections();
    server.close();
  };
  return site;
}

const home = (name: string) =>
  read("/index.html")
    .toString()
    .replace("<head>", `<head><meta name="release" content="${name}">`);
const files = (name: string) => ({
  "/index.html": home(name),
  "/version.json": JSON.stringify({ version: name }),
  [DATA]: JSON.stringify({ release: name }),
});
const shown = (page: Page) =>
  page.locator('meta[name="release"]').getAttribute("content");
const data = (page: Page) =>
  page.evaluate(async (url) => (await (await fetch(url)).json()).release, DATA);
const controlled = (page: Page) =>
  page.waitForFunction(() => navigator.serviceWorker.controller !== null);

test("A new release opens at once, before its worker has updated the saved copy", async ({
  page,
  context,
}) => {
  const first = release("first", files("first"));
  const site = await startSite(first);
  try {
    await page.goto(site.url);
    await controlled(page);
    expect(await shown(page)).toBe("first");
    expect(await data(page)).toBe("first");

    // The old worker stays, as when its successor cannot be installed.
    const second = release("second", files("second"));
    const worker = second.get("/sw.js") as Buffer;
    second.set("/sw.js", first.get("/sw.js") as Buffer);
    site.files = second;
    await page.goto(site.url);
    expect(await shown(page)).toBe("second");
    expect(await data(page)).toBe("second");

    // Offline, the page and its data both come from the saved release.
    await context.setOffline(true);
    await page.goto(site.url);
    expect(await shown(page)).toBe("first");
    expect(await data(page)).toBe("first");
    await context.setOffline(false);

    second.set("/sw.js", worker);
    await page.goto(site.url);
    expect(await shown(page)).toBe("second");
    await expect
      .poll(() =>
        page.evaluate(async () =>
          (await (await caches.match("/index.html"))?.text())?.includes(
            'content="second"',
          ),
        ),
      )
      .toBe(true);
    await expect
      .poll(() =>
        page.evaluate(
          async () =>
            (await navigator.serviceWorker.getRegistration())?.installing ??
            null,
        ),
      )
      .toBe(null);
    await context.setOffline(true);
    await page.goto(site.url);
    expect(await shown(page)).toBe("second");
    expect(await data(page)).toBe("second");
  } finally {
    site.close();
  }
});

test("A site that does not answer the release check still opens from the saved copy", async ({
  page,
}) => {
  const site = await startSite(release("first", files("first")));
  try {
    await page.goto(site.url);
    await controlled(page);
    const hanging = http.createServer(() => {});
    const { port } = new URL(site.url);
    site.close();
    await new Promise<void>((resolve) =>
      hanging.listen(Number(port), "127.0.0.1", () => resolve()),
    );
    try {
      await page.goto(site.url, { waitUntil: "commit" });
      await expect(page.locator('meta[name="release"]')).toHaveAttribute(
        "content",
        "first",
      );
    } finally {
      hanging.closeAllConnections();
      hanging.close();
    }
  } finally {
    site.close();
  }
});

test("Returning to an old Home replaces it once, but never during a search", async ({
  page,
}) => {
  const site = await startSite(release("first", files("first")));
  const comeBack = () =>
    page.evaluate(() => document.dispatchEvent(new Event("visibilitychange")));
  const mark = () => page.evaluate(() => document.body.setAttribute("old", ""));
  const old = page.locator("body[old]");
  try {
    await page.goto(site.url);
    await controlled(page);
    site.files = release("second", files("second"));
    await mark();

    await page.getByRole("button", { name: "חיפוש משחק" }).click();
    await comeBack();
    await page.waitForTimeout(500);
    await expect(old).toHaveCount(1);
    await page.keyboard.press("Escape");

    await comeBack();
    await expect(old).toHaveCount(0);
    await expect(page.locator('meta[name="release"]')).toHaveAttribute(
      "content",
      "second",
    );

    // These pages all carry the real version, so a second check still differs.
    await page.getByTestId("library").waitFor();
    await controlled(page);
    await mark();
    await comeBack();
    await page.waitForTimeout(500);
    await expect(old).toHaveCount(1);
  } finally {
    site.close();
  }
});
