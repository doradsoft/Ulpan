"""Export shared Ulpan curriculum, SVG vector logos, artwork, fonts, and voice assets for the Web client.

Reuses tools/spec_sync.py and ios/tools/{visual,math,hebrew,sacred,resources}.py directly
so Android, iOS, and Web share a single source of truth with zero duplicated curriculum parsing.
"""
from __future__ import annotations

import hashlib
import importlib.util
import json
import os
from pathlib import Path
import shutil
import sys

ROOT = Path(__file__).resolve().parents[1]
MAIN = ROOT / "android/app/src/main"


def load_module(name: str, rel_path: str):
    path = ROOT / rel_path
    spec = importlib.util.spec_from_file_location(name, path)
    if spec is None or spec.loader is None:
        raise RuntimeError(f"Could not load {path}")
    mod = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(mod)
    return mod


def sha8(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()[:8]


def export_web(out_dir: Path) -> None:
    prev_cwd = Path.cwd()
    os.chdir(ROOT)
    try:
        out_dir.mkdir(parents=True, exist_ok=True)
        data_dir = out_dir / "data"
        art_dir = out_dir / "art"
        audio_dir = out_dir / "audio"
        fonts_dir = out_dir / "fonts"
        licenses_dir = out_dir / "licenses"
        for d in (data_dir, art_dir, audio_dir, fonts_dir, licenses_dir):
            d.mkdir(parents=True, exist_ok=True)

        spec_sync = load_module("spec_sync", "tools/spec_sync.py")
        ios_visual = load_module("ios_visual", "ios/tools/visual.py")
        ios_math = load_module("ios_math", "ios/tools/math.py")
        ios_hebrew = load_module("ios_hebrew", "ios/tools/hebrew.py")
        ios_sacred = load_module("ios_sacred", "ios/tools/sacred.py")
        ios_resources = load_module("ios_resources", "ios/tools/resources.py")

        # 1. Canonical JSON exports
        catalog = spec_sync.validate()
        (data_dir / "catalog.json").write_text(
            json.dumps(catalog, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )
        (data_dir / "visual.json").write_text(
            json.dumps(ios_visual.library(), ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )
        (data_dir / "math.json").write_text(
            json.dumps(ios_math.lessons(), ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )
        hebrew = ios_hebrew.data()
        (data_dir / "hebrew.json").write_text(
            json.dumps(hebrew, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )
        (data_dir / "sacred.json").write_text(
            json.dumps(ios_sacred.data(), ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )

        # Native mini-games keep their illustrated scene and question banks in Swift.
        for bank in ("words", "world"):
            module = load_module(f"web_{bank}", f"tools/web_{bank}.py")
            lessons = module.data()
            if bank == "words":
                lessons["twilight"] = hebrew["twilight"]
            (data_dir / f"{bank}.json").write_text(
                json.dumps(lessons, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
            )

        # 2. Direct shared JSON / TSV / TXT curriculum & pattern banks
        assets = MAIN / "assets"
        for ext in ("*.json", "*.tsv", "*.txt"):
            for file in sorted(assets.glob(ext)):
                shutil.copyfile(file, data_dir / file.name)

        # Legal & credits
        shutil.copyfile(ROOT / "docs/index.html", data_dir / "privacy.html")
        for lic in sorted((assets / "licenses").glob("*")):
            if lic.is_file():
                shutil.copyfile(lic, licenses_dir / lic.name)

        # 3. Convert Android VectorDrawable XML logos directly to crisp SVGs
        drawable = MAIN / "res/drawable"
        svg_count = 0
        for xml_file in sorted(drawable.glob("logo_*.xml")):
            svg_markup = ios_resources.svg(xml_file)
            (art_dir / f"{xml_file.stem}.svg").write_text(svg_markup, encoding="utf-8")
            svg_count += 1

        # 4. Copy WebP artwork (drawable-nodpi + assets/**/*.webp including objects, organisms, portraits, world)
        webp_count = 0
        for webp in sorted((MAIN / "res/drawable-nodpi").glob("*.webp")):
            shutil.copyfile(webp, art_dir / webp.name)
            webp_count += 1
        for webp in sorted(assets.rglob("*.webp")):
            shutil.copyfile(webp, art_dir / webp.name)
            webp_count += 1

        # samples.json uses paths relative to the shared asset root.
        samples_dir = out_dir / "samples"
        samples_dir.mkdir(exist_ok=True)
        for sample in sorted((assets / "samples").glob("*.png")):
            shutil.copyfile(sample, samples_dir / sample.name)

        # 5. Copy offline Hebrew voice model & sound cues
        for button in range(6):
            effect = f"light_{button}.wav"
            shutil.copyfile(assets / effect, audio_dir / effect)
        for effect in ("gragger.wav", "splash.wav"):
            shutil.copyfile(assets / effect, audio_dir / effect)
        for sound in ("noa.onnx", "noa.json", "applause.pcm", "uh_oh.pcm", "shofar.wav"):
            src_file = assets / sound
            if src_file.is_file():
                shutil.copyfile(src_file, audio_dir / sound)
        for m4a in sorted(assets.glob("*.m4a")):
            shutil.copyfile(m4a, audio_dir / m4a.name)

        # 6. Copy the handwriting font of דפוס וכתב יד. The site's own lettering is in web/src/app/fonts.
        shutil.copyfile(MAIN / "res/font/gveretlevin.ttf", fonts_dir / "gveretlevin.ttf")

        # 7. Write content-addressed manifest for manifest-diffing Service Worker caching
        manifest: dict[str, str] = {}
        for file in sorted(out_dir.rglob("*")):
            if file.is_file() and file.name != "asset-manifest.json":
                rel = file.relative_to(out_dir).as_posix()
                manifest[rel] = sha8(file.read_bytes())
        (out_dir / "asset-manifest.json").write_text(
            json.dumps(manifest, ensure_ascii=False, separators=(",", ":")), encoding="utf-8"
        )
        print(
            f"Exported {len(catalog['cards'])} lessons, {len(catalog['topics'])} topics, "
            f"{len(catalog['series'])} series, {svg_count} SVG logos, {webp_count} WebPs, "
            f"and {len(manifest)} hashed assets to {out_dir}"
        )
    finally:
        os.chdir(prev_cwd)


if __name__ == "__main__":
    target = Path(sys.argv[1]) if len(sys.argv) > 1 else ROOT / "web/public/generated"
    export_web(target.resolve())
