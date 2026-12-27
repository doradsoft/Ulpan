/* The static export gives this worker a new revision when the catalog changes.
 * Refresh the shell and any saved games, retaining unchanged artwork and voice. */
const SHELL_CACHE = "ulpan-shell";
const ROUTES_CACHE = "ulpan-routes";
const VOICE_CACHE = "ulpan-voice";
const MEDIA_CACHE = "ulpan-media";
const HASH_META_CACHE = "ulpan-meta";
const STAGING_CACHE = "ulpan-updating";

function bucketForPath(pathname) {
  if (pathname.includes("/audio/noa.") || pathname.includes("/generated/ort/")) {
    return VOICE_CACHE;
  }
  if (pathname.startsWith("/generated/")) return MEDIA_CACHE;
  if (pathname.startsWith("/_next/static/") || pathname === "/index.html" || pathname === "/noa-worker.mjs") return SHELL_CACHE;
  return ROUTES_CACHE;
}

function canonicalPath(pathname) {
  return pathname.endsWith("/") ? pathname + "index.html" : pathname;
}

async function fresh(url) {
  // Stable generated URLs can still be immutable in the browser HTTP cache.
  const response = await fetch(url, { cache: "reload" });
  if (!response.ok) throw new Error(`Missing offline resource: ${url}`);
  return response;
}

async function syncShellAndDiffCaches() {
  const [manifest, assets] = await Promise.all(
    ["/sw-manifest.json", "/generated/asset-manifest.json"].map(async (url) =>
      (await fresh(url)).json(),
    ),
  );
  const meta = await caches.open(HASH_META_CACHE);
  const prev = await meta.match("/__hashes__");
  const previous = prev ? await prev.json() : {};
  const next = { ...manifest.shell, ...manifest.routes };
  for (const [rel, hash] of Object.entries(assets)) next[`/generated/${rel}`] = hash;

  const buckets = new Map();
  const saved = new Set();
  const wanted = new Set(Object.keys(manifest.shell));
  const obsolete = [];
  for (const name of [SHELL_CACHE, ROUTES_CACHE, VOICE_CACHE, MEDIA_CACHE]) {
    const cache = await caches.open(name);
    buckets.set(name, cache);
    for (const request of await cache.keys()) {
      const pathname = new URL(request.url).pathname;
      const url = canonicalPath(pathname);
      if (next[url]) wanted.add(url);
      if (!next[url] || url !== pathname || bucketForPath(url) !== name) {
        obsolete.push([cache, request]);
      } else {
        saved.add(url);
      }
    }
  }

  // Older complete packs predate the explicit download marker.
  const games = Object.keys(previous).filter((url) =>
    url.startsWith("/game/") && url.endsWith("/index.html"),
  );
  if (await meta.match("/__offline_pack__") ||
      (games.length > 0 && games.every((url) => saved.has(url)))) {
    for (const url of Object.keys(next)) wanted.add(url);
  }

  // A failed install must leave the last working export intact. Stage changed
  // responses first and let the browser retry this worker on the next visit.
  const changes = [...wanted].filter((url) => !saved.has(url) || previous[url] !== next[url]);
  await caches.delete(STAGING_CACHE);
  const staging = await caches.open(STAGING_CACHE);
  try {
    for (let i = 0; i < changes.length; i += 8) {
      await Promise.all(changes.slice(i, i + 8).map(async (url) =>
        staging.put(url, await fresh(url)),
      ));
    }
    for (const url of changes) {
      await buckets.get(bucketForPath(url)).put(url, await staging.match(url));
    }
    for (const [cache, req] of obsolete) await cache.delete(req);
    await meta.put("/__hashes__", new Response(JSON.stringify(next)));
  } finally {
    await caches.delete(STAGING_CACHE);
  }
}

self.addEventListener("install", (event) => {
  event.waitUntil(syncShellAndDiffCaches().then(() => self.skipWaiting()));
});

self.addEventListener("activate", (event) => {
  event.waitUntil(self.clients.claim());
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname === "/sw.js" || url.pathname === "/sw-manifest.json" ||
      url.pathname === "/generated/asset-manifest.json") return;

  event.respondWith((async () => {
    const path = canonicalPath(url.pathname);
    const cache = await caches.open(bucketForPath(path));
    const cached = await cache.match(path);
    if (cached) return cached;
    try {
      const resp = await fetch(req);
      if (resp.ok) await cache.put(path, resp.clone());
      return resp;
    } catch (err) {
      if (req.mode === "navigate") {
        const fallback = await (await caches.open(SHELL_CACHE)).match("/index.html");
        if (fallback) return fallback;
      }
      throw err;
    }
  })());
});
