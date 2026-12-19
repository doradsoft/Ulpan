"""Prepare the offline iOS bundle from the same artwork, fonts, model and notices as Android."""
import json
from pathlib import Path
import shutil
import subprocess
import sys
import xml.etree.ElementTree as ET

MAIN = Path("android/app/src/main")
DRAWABLE = MAIN / "res/drawable"
ANDROID = "{http://schemas.android.com/apk/res/android}"
RASTERIZE = """
const fs = require('node:fs')
const path = require('node:path')
const sharp = require(path.resolve('ios/.build/node_modules/sharp'))
async function main() {
  const {destination, vectors, icon} = JSON.parse(fs.readFileSync(0, 'utf8'))
  for (const [stem, document] of Object.entries(vectors)) {
    await sharp(Buffer.from(document)).webp({lossless: true})
      .toFile(path.join(destination, stem + '.webp'))
  }
  const foreground = await sharp(path.join(destination, 'ulpan.webp'))
    .resize(940, 940, {fit: 'contain', background: '#00000000'}).png().toBuffer()
  const merged = await sharp({create: {width: 1024, height: 1024, channels: 3, background: '#fffaf1'}})
    .composite([{input: foreground, gravity: 'centre'}]).png().toBuffer()
  await sharp(merged).removeAlpha().png().toFile(icon)
  const metadata = await sharp(icon).metadata()
  if (metadata.width !== 1024 || metadata.height !== 1024 || metadata.hasAlpha) {
    throw new Error('The iOS app icon must be opaque and 1024 pixels square')
  }
}
main().catch(error => { console.error(error); process.exitCode = 1 })
"""


def svg(xml):
    vector = ET.parse(xml).getroot()
    width = vector.attrib[ANDROID + "viewportWidth"]
    height = vector.attrib[ANDROID + "viewportHeight"]
    result = ET.Element("svg", {"xmlns": "http://www.w3.org/2000/svg", "width": "384",
                               "height": "384", "viewBox": f"0 0 {width} {height}"})
    for path in vector:
        if path.tag != "path" or set(path.attrib) != {ANDROID + "pathData", ANDROID + "fillColor"}:
            raise ValueError(f"Unsupported vector attributes in {xml}")
        ET.SubElement(result, "path", d=path.attrib[ANDROID + "pathData"],
                      fill=path.attrib[ANDROID + "fillColor"])
    return ET.tostring(result, encoding="unicode")


def prepare(output):
    output.mkdir(parents=True, exist_ok=True)
    assets = list((MAIN / "assets").rglob("*"))
    assets.extend((MAIN / "res/drawable-nodpi").glob("*.webp"))
    assets.extend((MAIN / "res/font").glob("*.ttf"))
    assets.append(Path("docs/index.html"))
    names = set()
    for file in assets:
        if file.is_file():
            if file.name.casefold() in names:
                raise ValueError(f"Duplicate iOS bundle filename {file.name}")
            names.add(file.name.casefold())
            shutil.copyfile(file, output / file.name)
    vectors = {file.stem: svg(file) for file in sorted(DRAWABLE.glob("logo_*.xml"))}
    catalog = output / "Art.xcassets"
    icons = catalog / "AppIcon.appiconset"
    icons.mkdir(parents=True, exist_ok=True)
    info = {"author": "xcode", "version": 1}
    image = {"filename": "AppIcon.png", "idiom": "universal", "platform": "ios", "size": "1024x1024"}
    (catalog / "Contents.json").write_text(json.dumps({"info": info}), encoding="utf-8")
    (icons / "Contents.json").write_text(json.dumps({"images": [image], "info": info}), encoding="utf-8")
    data = {"destination": str(output), "vectors": vectors, "icon": str(icons / image["filename"])}
    subprocess.run(["node", "-e", RASTERIZE], input=json.dumps(data), text=True, check=True)


if __name__ == "__main__":
    prepare(Path(sys.argv[1]))
