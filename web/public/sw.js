/* Content-addressed manifest-diffing Service Worker for Ulpan Web (PWA).
 * Preserves unchanged noa.onnx (~20 MB) and WebP artwork across app deploys
 * to eliminate redundant AWS bandwidth while keeping full offline playability.
 */
const SHELL_CACHE = "ulpan-shell";
const ROUTES_CACHE = "ulpan-routes";
const VOICE_CACHE = "ulpan-voice";
const MEDIA_CACHE = "ulpan-media";
const HASH_META_CACHE = "ulpan-meta";

async function syncShellAndDiffCaches() {
  try {
    const [swRes, assetRes] = await Promise.all([
      fetch("/sw-manifest.json", { cache: "no-cache" }),
      fetch("/generated/asset-manifest.json", { cache: "no-cache" }),
    ]);
    if (!swRes.ok || !assetRes.ok) return;
    const swManifest = await swRes.json();
    const assetManifest = await assetRes.json();

    const metaCache = await caches.open(HASH_META_CACHE);
    const prevRes = await metaCache.match("/__hashes__");
    const prevHashes = prevRes ? await prevRes.json() : {};
    const nextHashes = {
      ...swManifest.shell,
      ...swManifest.routes,
    };
    for (const [rel, hash] of Object.entries(assetManifest)) {
      nextHashes[`/generated/${rel}`] = hash;
    }

    // 1. Precache only new or changed App Shell URLs
    const shellCache = await caches.open(SHELL_CACHE);
    const shellUrls = Object.keys(swManifest.shell || {});
    await Promise.all(
      shellUrls.map(async (url) => {
        const hit = await shellCache.match(url);
        if (!hit || prevHashes[url] !== nextHashes[url]) {
          const resp = await fetch(url, { cache: "no-cache" });
          if (!resp.ok) throw new Error(`Missing shell resource: ${url}`);
          await shellCache.put(url, resp);
        }
      }),
    );

    // 2. Evict ONLY obsolete or changed entries across caches (never wipe unchanged noa.onnx / WebPs!)
    for (const cacheName of [SHELL_CACHE, ROUTES_CACHE, VOICE_CACHE, MEDIA_CACHE]) {
      const cache = await caches.open(cacheName);
      const requests = await cache.keys();
      for (const req of requests) {
        const pathname = new URL(req.url).pathname;
        // Changed shell entries have already been replaced above.
        if (cacheName === SHELL_CACHE && swManifest.shell[pathname]) continue;
        const expected = nextHashes[pathname];
        if (!expected || (prevHashes[pathname] && prevHashes[pathname] !== expected)) {
          await cache.delete(req);
        }
      }
    }

    await metaCache.put(
      "/__hashes__",
      new Response(JSON.stringify(nextHashes), {
        headers: { "content-type": "application/json" },
      }),
    );
  } catch {
    // Offline or first dev run without sw-manifest.json
  }
}

self.addEventListener("install", (event) => {
  event.waitUntil(syncShellAndDiffCaches().then(() => self.skipWaiting()));
});

self.addEventListener("activate", (event) => {
  event.waitUntil(syncShellAndDiffCaches().then(() => self.clients.claim()));
});

function bucketForPath(pathname) {
  if (pathname.includes("/audio/noa.") || pathname.includes("/generated/ort/")) {
    return VOICE_CACHE;
  }
  if (pathname.startsWith("/generated/")) {
    return MEDIA_CACHE;
  }
  if (pathname.startsWith("/_next/static/") || pathname === "/" || pathname === "/index.html") {
    return SHELL_CACHE;
  }
  return ROUTES_CACHE;
}

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname === "/sw.js" || url.pathname === "/sw-manifest.json" ||
      url.pathname === "/generated/asset-manifest.json") return;

  event.respondWith(
    (async () => {
      const bucket = bucketForPath(url.pathname);
      const cache = await caches.open(bucket);
      const cached = await cache.match(url.pathname);
      if (cached) return cached;

      // Also check trailing-slash index.html equivalent for static SSG routes
      if (req.mode === "navigate" && !url.pathname.endsWith(".html")) {
        const indexUrl = url.pathname.endsWith("/")
          ? `${url.pathname}index.html`
          : `${url.pathname}/index.html`;
        const navHit =
          (await cache.match(indexUrl)) || (await (await caches.open(SHELL_CACHE)).match(indexUrl));
        if (navHit) return navHit;
      }

      try {
        const resp = await fetch(req);
        if (resp.ok) {
          await cache.put(url.pathname, resp.clone());
        }
        return resp;
      } catch (err) {
        if (req.mode === "navigate") {
          const shell = await caches.open(SHELL_CACHE);
          const homeFallback = (await shell.match("/index.html")) || (await shell.match("/"));
          if (homeFallback) return homeFallback;
        }
        throw err;
      }
    })(),
  );
});
