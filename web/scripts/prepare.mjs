import crypto from "node:crypto";
import fs from "node:fs";
import path from "node:path";
import { execFileSync } from "node:child_process";
import { fileURLToPath } from "node:url";

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const webRoot = path.resolve(__dirname, "..");
const repoRoot = path.resolve(webRoot, "..");
const generatedDir = path.join(webRoot, "public", "generated");

function sha8(buf) {
  return crypto.createHash("sha256").update(buf).digest("hex").slice(0, 8);
}

async function generateIcons() {
  const sharpMod = await import("sharp");
  const sharp = sharpMod.default;
  const srcLogo = path.join(generatedDir, "art", "ulpan.webp");
  const iconsDir = path.join(generatedDir, "icons");
  fs.mkdirSync(iconsDir, { recursive: true });

  for (const [filename, size, padRatio] of [
    ["apple-touch-icon.png", 180, 0.88],
    ["icon-192.png", 192, 0.9],
    ["icon-512.png", 512, 0.9],
    ["icon-maskable-512.png", 512, 0.76],
  ]) {
    const inner = Math.round(size * padRatio);
    const fg = await sharp(srcLogo)
      .resize(inner, inner, { fit: "contain", background: "#00000000" })
      .png()
      .toBuffer();
    await sharp({
      create: { width: size, height: size, channels: 3, background: "#fffaf1" },
    })
      .composite([{ input: fg, gravity: "centre" }])
      .removeAlpha()
      .png()
      .toFile(path.join(iconsDir, filename));
  }
}

function stageOnnxRuntime() {
  const ortDist = path.join(webRoot, "node_modules", "onnxruntime-web", "dist");
  const ortDest = path.join(generatedDir, "ort");
  fs.mkdirSync(ortDest, { recursive: true });
  if (fs.existsSync(ortDist)) {
    for (const file of fs.readdirSync(ortDist)) {
      if (
        (file.startsWith("ort-wasm") && (file.endsWith(".wasm") || file.endsWith(".mjs"))) ||
        file === "ort.wasm.min.mjs"
      ) {
        fs.copyFileSync(path.join(ortDist, file), path.join(ortDest, file));
      }
    }
  }
  const ortPkg = path.join(webRoot, "node_modules", "onnxruntime-web");
  const licDest = path.join(generatedDir, "licenses");
  for (const licName of ["LICENSE", "ThirdPartyNotices.txt"]) {
    const candidate = path.join(ortPkg, licName);
    if (fs.existsSync(candidate)) {
      fs.copyFileSync(candidate, path.join(licDest, `onnxruntime-web-${licName}`));
    }
  }
}

function refreshManifest(dir) {
  const manifest = {};
  function walk(curr) {
    for (const entry of fs.readdirSync(curr, { withFileTypes: true })) {
      const full = path.join(curr, entry.name);
      if (entry.isDirectory()) {
        walk(full);
      } else if (entry.name !== "asset-manifest.json") {
        const rel = path.relative(dir, full).split(path.sep).join("/");
        manifest[rel] = sha8(fs.readFileSync(full));
      }
    }
  }
  walk(dir);
  fs.writeFileSync(
    path.join(dir, "asset-manifest.json"),
    JSON.stringify(manifest),
    "utf8",
  );
}

async function main() {
  const py = process.platform === "win32" ? "python" : "python3";
  const { version, build } = JSON.parse(
    execFileSync(py, [path.join(repoRoot, "tools", "app_version.py"), "--json"], {
      cwd: repoRoot,
      encoding: "utf8",
    }),
  );
  if (typeof version !== "string" || !version || !Number.isSafeInteger(build)) {
    throw new Error("Expected a version string and numeric build from app_version.py");
  }
  fs.writeFileSync(
    path.join(webRoot, "public", "version.json"),
    JSON.stringify({ version, build }),
  );
  execFileSync(py, [path.join(repoRoot, "tools", "web_export.py"), generatedDir], {
    cwd: repoRoot,
    stdio: "inherit",
  });
  // Home needs the available packs and routes, not every lesson and pronunciation.
  const data = path.join(generatedDir, "data");
  const { languages } = JSON.parse(fs.readFileSync(path.join(data, "languages.json"), "utf8"));
  const adventures = JSON.parse(fs.readFileSync(path.join(data, "adventures.json"), "utf8")).languages;
  const index = languages.map(({ id, label, cards }) => ({
    id, label, cards,
    adventures: adventures.find((pack) => pack.id === id)?.cards,
  }));
  if (adventures.some((pack) => !index.some(({ id }) => id === pack.id))) {
    throw new Error("An adventure pack has no matching language");
  }
  fs.writeFileSync(path.join(data, "language-index.json"), JSON.stringify(index));
  stageOnnxRuntime();
  await generateIcons();
  refreshManifest(generatedDir);
}

main().catch((err) => {
  console.error(err);
  process.exit(1);
});
