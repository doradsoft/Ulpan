import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import zlib from "node:zlib";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const outDir = path.resolve(__dirname, "..", "out");
const mapsDir = path.resolve(__dirname, "..", ".coverage", "maps");

const COMPRESSIBLE_EXTS = new Set([
  ".html",
  ".txt",
  ".js",
  ".mjs",
  ".css",
  ".json",
  ".tsv",
  ".svg",
  ".wasm",
  ".xml",
  ".webmanifest",
]);

function sha8(buf) {
  return crypto.createHash("sha256").update(buf).digest("hex").slice(0, 8);
}

function walk(dir, out = []) {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) walk(full, out);
    else out.push(full);
  }
  return out;
}

function flattenNextSegmentPrefetchFiles(rootDir) {
  const initialFiles = walk(rootDir).filter(
    (f) => !f.endsWith(".gz") && !f.endsWith(".br"),
  );
  let flattened = 0;
  for (const file of initialFiles) {
    const relParts = path.relative(rootDir, file).split(path.sep);
    const segIdx = relParts.findIndex(
      (part, i) => i < relParts.length - 1 && part.startsWith("__next."),
    );
    if (segIdx === -1) continue;
    const parentDir = path.join(rootDir, ...relParts.slice(0, segIdx));
    const flatName = relParts.slice(segIdx).join(".");
    const dest = path.join(parentDir, flatName);
    if (!fs.existsSync(dest)) {
      fs.copyFileSync(file, dest);
      flattened += 1;
    }
  }
  return flattened;
}

// A coverage build publishes the same files as any other build. Its source maps
// go to .coverage/maps, each named after the script it describes.
function moveSourceMaps(rootDir) {
  fs.rmSync(mapsDir, { recursive: true, force: true });
  const files = walk(rootDir);
  for (const file of files.filter((f) => /\.(js|css)$/.test(f))) {
    const code = fs.readFileSync(file, "utf8");
    const comment = /\n?(?:\/\/|\/\*)# sourceMappingURL=([^\s*]+)(?:\*\/)?\s*$/.exec(code);
    if (!comment) continue;
    const map = path.resolve(path.dirname(file), decodeURIComponent(comment[1]));
    const target = path.join(mapsDir, `${path.relative(rootDir, file)}.map`);
    fs.mkdirSync(path.dirname(target), { recursive: true });
    fs.copyFileSync(map, target);
    fs.writeFileSync(file, code.slice(0, comment.index));
  }
  for (const file of files.filter((f) => f.endsWith(".map"))) fs.rmSync(file);
}

function main() {
  if (!fs.existsSync(outDir)) {
    console.warn("out/ directory does not exist yet; skipping postbuild.");
    return;
  }
  if (process.env.COVERAGE === "1") moveSourceMaps(outDir);
  const flattenedCount = flattenNextSegmentPrefetchFiles(outDir);
  const files = walk(outDir).filter(
    (f) => !f.endsWith(".gz") && !f.endsWith(".br") && path.basename(f) !== "sw-manifest.json",
  );

  // A changed export must also change the worker script. Otherwise browsers
  // retain the previous game's HTML and never discover new catalog routes.
  const revision = sha8(Buffer.concat([
    fs.readFileSync(path.join(outDir, "index.html")),
    fs.readFileSync(path.join(outDir, "version.json")),
    fs.readFileSync(path.join(outDir, "noa-worker.mjs")),
    fs.readFileSync(path.join(outDir, "generated", "asset-manifest.json")),
    fs.readFileSync(path.join(outDir, "sitemap.xml")),
  ]));
  const worker = fs.readFileSync(path.join(__dirname, "..", "public", "sw.js"), "utf8");
  fs.writeFileSync(path.join(outDir, "sw.js"), `// Ulpan export ${revision}\n${worker}`);

  const shell = {};
  const routes = {};
  let compressedCount = 0;

  for (const file of files) {
    const rel = "/" + path.relative(outDir, file).split(path.sep).join("/");
    const buf = fs.readFileSync(file);
    const hash = sha8(buf);

    if (
      rel === "/index.html" ||
      rel === "/version.json" ||
      rel === "/index.txt" ||
      rel === "/noa-worker.mjs" ||
      rel.startsWith("/__next.") ||
      rel === "/manifest.webmanifest" ||
      rel.startsWith("/_next/static/") ||
      rel.startsWith("/generated/art/logo_") ||
      rel === "/generated/art/ulpan.webp" ||
      rel === "/generated/art/landscape.webp" ||
      rel === "/generated/audio/applause.pcm" ||
      rel === "/generated/audio/uh_oh.pcm" ||
      rel === "/generated/data/catalog.json"
    ) {
      shell[rel] = hash;
    } else if (
      (rel.startsWith("/game/") || rel.startsWith("/series/") || rel.startsWith("/privacy/") || rel.startsWith("/credits/")) &&
      (rel.endsWith(".html") || rel.endsWith(".txt"))
    ) {
      routes[rel] = hash;
    }

    const ext = path.extname(file).toLowerCase();
    if (COMPRESSIBLE_EXTS.has(ext) && buf.length >= 512) {
      const gz = zlib.gzipSync(buf, { level: 9 });
      if (gz.length < buf.length) fs.writeFileSync(`${file}.gz`, gz);
      // Use Brotli quality 6 on WASM (>1MB) for fast CI builds, quality 11 on smaller text/JS/JSON
      const quality = buf.length > 1_000_000 ? 6 : 11;
      const br = zlib.brotliCompressSync(buf, {
        params: { [zlib.constants.BROTLI_PARAM_QUALITY]: quality },
      });
      if (br.length < buf.length) fs.writeFileSync(`${file}.br`, br);
      compressedCount += 1;
    }
  }

  const swManifest = {
    generatedAt: new Date().toISOString(),
    shell,
    routes,
  };
  const swBuf = Buffer.from(JSON.stringify(swManifest), "utf8");
  const swPath = path.join(outDir, "sw-manifest.json");
  fs.writeFileSync(swPath, swBuf);
  fs.writeFileSync(`${swPath}.gz`, zlib.gzipSync(swBuf, { level: 9 }));
  fs.writeFileSync(
    `${swPath}.br`,
    zlib.brotliCompressSync(swBuf, {
      params: { [zlib.constants.BROTLI_PARAM_QUALITY]: 11 },
    }),
  );

  console.log(
    `Postbuild complete: ${flattenedCount} RSC segment files flattened, ` +
      `${Object.keys(shell).length} shell entries, ` +
      `${Object.keys(routes).length} static route files, ` +
      `${compressedCount} files pre-compressed (.gz + .br).`,
  );
}

main();
