#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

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
python3 ios/tools/onnx.py
cd ios
xcodegen generate
pod install
