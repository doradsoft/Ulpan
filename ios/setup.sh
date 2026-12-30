#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

release=$(python3 tools/app_version.py)
read -r version build <<< "$release"
if [[ ! "$version" =~ ^[0-9]+\.[0-9]+\.[0-9]+$ || ! "$build" =~ ^[1-9][0-9]*$ ]]; then
  echo "Expected a product version and a positive build number from tools/app_version.py" >&2
  exit 1
fi

# Install the rasterizer only in the project's ignored build directory.
sharp_version=0.34.5
if [[ "$(node -p "try{require('./ios/.build/node_modules/sharp/package.json').version}catch{}" 2>/dev/null || true)" != "$sharp_version" ]]; then
  npm install --prefix ios/.build --no-save --no-audit --no-fund --no-package-lock "sharp@$sharp_version"
fi
python3 ios/tools/resources.py ios/Resources
python3 tools/spec_sync.py --output ios/Resources/catalog.json
for name in visual math hebrew sacred; do
  python3 "ios/tools/$name.py" ios/Resources
done
# Keep the lesson exporter math.py out of the installer's standard-library imports.
python3 -I ios/tools/onnx.py
cd ios
ULPAN_VERSION="$version" ULPAN_BUILD="$build" xcodegen generate
pod install
