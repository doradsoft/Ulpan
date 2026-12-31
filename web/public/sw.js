/* The static export gives this worker a new revision with every release.
 * Refresh the shell and any saved games, retaining unchanged artwork and voice.
 * Until that finishes, every page that opens online already shows the new
 * release: a saved file is used only if the site still has the same one. */
const SHELL_CACHE = "ulpan-shell";
const ROUTES_CACHE = "ulpan-routes";
const VOICE_CACHE = "ulpan-voice";
const MEDIA_CACHE = "ulpan-media";
const HASH_META_CACHE = "ulpan-meta";
const STAGING_CACHE = "ulpan-updating";
// A page waits this long to learn the current release, then opens what is saved.
const RELEASE_CHECK_MS = 4000;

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

// The same short hash that postbuild.mjs and prepare.mjs write.
async function sha8(buffer) {
  const digest = new Uint8Array(await crypto.subtle.digest("SHA-256", buffer));
  return Array.from(digest.subarray(0, 4), (b) => b.toString(16).padStart(2, "0")).join("");
}

async function savedHashes() {
  const saved = await (await caches.open(HASH_META_CACHE)).match("/__hashes__");
  return saved ? saved.json() : {};
}

async function publishedFiles() {
  const [manifest, assets] = await Promise.all(
    ["/sw-manifest.json", "/generated/asset-manifest.json"].map(async (url) =>
      (await fresh(url)).json(),
    ),
  );
  const hashes = { ...manifest.shell, ...manifest.routes };
  for (const [rel, hash] of Object.entries(assets)) hashes[`/generated/${rel}`] = hash;
  return { shell: Object.keys(manifest.shell), hashes };
}

// Set while the site is ahead of the saved files: its version, and the saved
// paths that did not change. Null when the saved files are the ones to use.
let ahead;

async function knownRelease() {
  if (ahead === undefined) {
    const stored = await (await caches.open(HASH_META_CACHE)).match("/__ahead__");
    const release = stored ? await stored.json() : null;
    if (ahead === undefined) {
      ahead = release && { version: release.version, same: new Set(release.same) };
    }
  }
  return ahead;
}

async function publishedRelease() {
  const response = await fetch("/version.json", { cache: "no-store" });
  if (!response.ok) throw new Error("The current release is unknown");
  const version = await sha8(await response.arrayBuffer());
  const saved = await savedHashes();
  if (saved["/version.json"] === version) return null;
  const known = await knownRelease();
  if (known?.version === version) return known;
  const { hashes } = await publishedFiles();
  const same = Object.keys(hashes).filter((url) => hashes[url] === saved[url]);
  return { version, same: new Set(same) };
}

async function checkRelease() {
  let timer;
  const timeout = new Promise((resolve) => {
    timer = setTimeout(resolve, RELEASE_CHECK_MS, null);
  });
  // Without an answer, keep the page and its data on the same saved release.
  const release = await Promise.race([publishedRelease().catch(() => null), timeout]);
  clearTimeout(timer);
  if (release && release === ahead) return release;
  ahead = release;
  const meta = await caches.open(HASH_META_CACHE);
  if (release) {
    await meta.put("/__ahead__", Response.json({ version: release.version, same: [...release.same] }));
  } else {
    await meta.delete("/__ahead__");
  }
  return release;
}

async function syncShellAndDiffCaches() {
  const { shell, hashes: next } = await publishedFiles();
  const meta = await caches.open(HASH_META_CACHE);
  const previous = await savedHashes();

  const buckets = new Map();
  const saved = new Set();
  const wanted = new Set(shell);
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
  const changed = new Set([...wanted].filter((url) => !saved.has(url) || previous[url] !== next[url]));
  // Earlier workers could save an outdated copy from the browser's HTTP
  // cache under the current hash. Compare what they saved with the hash, once.
  const legacy = Object.keys(previous).length > 0 && !(await meta.match("/__verified__"));
  if (legacy) {
    for (const url of wanted) {
      if (changed.has(url)) continue;
      const response = await buckets.get(bucketForPath(url)).match(url);
      if (!response || (await sha8(await response.arrayBuffer())) !== next[url]) changed.add(url);
    }
  }
  const changes = [...changed];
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
    await meta.delete("/__ahead__");
    await meta.put("/__verified__", new Response("yes"));
    if (legacy) await meta.put("/__replace_home__", new Response("yes"));
  } finally {
    await caches.delete(STAGING_CACHE);
  }
}

self.addEventListener("install", (event) => {
  event.waitUntil(syncShellAndDiffCaches().then(() => self.skipWaiting()));
});

self.addEventListener("activate", (event) => {
  event.waitUntil((async () => {
    await self.clients.claim();
    // Earlier workers also opened Home from the previous release. Replace it now
    // rather than on the next visit, and leave an open game alone.
    const meta = await caches.open(HASH_META_CACHE);
    if (!(await meta.delete("/__replace_home__"))) return;
    for (const client of await self.clients.matchAll({ type: "window" })) {
      // Its request waits for this event, so do not wait for it here.
      if (new URL(client.url).pathname === "/") client.navigate(client.url).catch(() => {});
    }
  })());
});

self.addEventListener("fetch", (event) => {
  const req = event.request;
  if (req.method !== "GET") return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin) return;
  if (url.pathname === "/sw.js" || url.pathname === "/sw-manifest.json" ||
      url.pathname === "/generated/asset-manifest.json" ||
      (url.pathname === "/version.json" && req.cache === "no-store")) return;

  event.respondWith((async () => {
    const path = canonicalPath(url.pathname);
    const navigating = req.mode === "navigate";
    const release = navigating ? await checkRelease() : await knownRelease();
    const cache = await caches.open(bucketForPath(path));
    const cached = await cache.match(path);
    if (cached && (!release || release.same.has(path))) return cached;
    try {
      // The browser may hold an older copy of a stable /generated/ address.
      const resp = await (navigating ? fetch(req) : fetch(req, { cache: "no-cache" }));
      if (cached && resp.status >= 500) return cached;
      // Replacing a saved file is up to the next worker, which updates them all.
      if (resp.status === 200 && !cached) await cache.put(path, resp.clone());
      return resp;
    } catch (err) {
      if (cached) return cached;
      if (navigating) {
        const fallback = await (await caches.open(SHELL_CACHE)).match("/index.html");
        if (fallback) return fallback;
      }
      throw err;
    }
  })());
});
