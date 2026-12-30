#!/usr/bin/env bash
# Compare the stock and reduced iOS libraries. Use a fresh work directory per run.
# The device executable is linked for size measurement. Only simulator binaries run here.
set -euo pipefail
cd "$(dirname "$0")/../.."
work=${1:?Usage: apple_compare.sh /absolute/work/dir [ios-arm64] [sim-arm64] [sim-x86_64]}
shift
if [[ $# == 0 ]]; then set -- ios-arm64 sim-arm64 sim-x86_64; fi
mkdir -p "$work"
work=$(cd "$work" && pwd)

python3 tools/voice/fixtures.py "$work"
python3 - "$work" "$@" <<'PY'
import base64
import hashlib
import io
from pathlib import Path
import sys
import zipfile

from ios.tools.onnx import SLICES, VERSION, checked_manifest, download, unpack_framework

work = Path(sys.argv[1])
checked_manifest()
package = f"microsoft.ml.onnxruntime.{VERSION}.nupkg"
cache = work / package
if not cache.exists():
    source = "https://api.nuget.org/v3-flatcontainer/microsoft.ml.onnxruntime"
    cache.write_bytes(download(f"{source}/{VERSION}/{package}"))
expected = "xTgo+P2WWI1BrKQb91+G8YR1s/SFH07xZuc42kdgS2I6GLGOAKnMVhFqCk7nmce6L6ajho8wAcqixYAiwfE79g=="
if hashlib.sha512(cache.read_bytes()).digest() != base64.b64decode(expected):
    raise ValueError("Unexpected stock ONNX Runtime package")
with zipfile.ZipFile(cache) as nuget:
    sdk = nuget.read("runtimes/ios/native/onnxruntime.xcframework.zip")
with zipfile.ZipFile(io.BytesIO(sdk)) as stock:
    for name in sys.argv[2:]:
        if name not in SLICES:
            raise ValueError(f"Unknown Apple slice {name}")
        identifier = "ios-arm64" if name == "ios-arm64" else "ios-arm64_x86_64-simulator"
        prefix = f"onnxruntime.xcframework/{identifier}/"
        for entry in stock.namelist():
            if entry.startswith(prefix) and not entry.endswith("/"):
                target = work / "stock" / name / entry.removeprefix(prefix)
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(stock.read(entry))
        unpack_framework(name, work / "reduced")
PY

for slice in "$@"; do
  arch=${slice#*-}
  if [[ $slice == ios-arm64 ]]; then
    sdk=iphoneos
    target=arm64-apple-ios17.0
  else
    sdk=iphonesimulator
    target="$arch-apple-ios17.0-simulator"
  fi
  folder="$work/$slice"
  mkdir "$folder"
  for variant in stock reduced; do
    framework="$work/$variant/$slice/onnxruntime.framework"
    binary="$folder/$variant"
    xcrun --sdk "$sdk" clang++ -std=c++17 -O3 -DNDEBUG -DULPAN_ORT_STATIC \
      -target "$target" -isysroot "$(xcrun --sdk "$sdk" --show-sdk-path)" \
      -I"$framework/Headers" tools/voice/compare.cc "$framework/onnxruntime" \
      -framework CoreFoundation -framework Foundation -framework Network -framework Security \
      -framework SystemConfiguration -framework UIKit -weak_framework CoreML \
      -Wl,-dead_strip -Wl,-x -o "$binary"
    xcrun lipo "$binary" -verify_arch "$arch"
    wc -c "$binary"
  done
  if [[ $slice == ios-arm64 ]]; then
    echo "Linked both device benchmarks. Execution requires a signed device test host."
    continue
  fi

  # Pick the latest installed iPhone runtime that supports this architecture.
  udid=$(python3 - "$arch" <<'PY'
import json
import platform
import subprocess
import sys

inventory = json.loads(subprocess.check_output(["xcrun", "simctl", "list", "-j"]))
matches = []
for runtime in inventory["runtimes"]:
    key = runtime["identifier"]
    if not runtime["isAvailable"] or ".iOS-" not in key:
        continue
    if sys.argv[1] not in runtime.get("supportedArchitectures", [platform.machine()]):
        continue
    version = tuple(map(int, runtime["version"].split(".")))
    for device in inventory["devices"].get(key, []):
        if device["isAvailable"] and device["name"].startswith("iPhone") and version >= (17,):
            matches.append((version, device["name"], device["udid"]))
if not matches:
    raise SystemExit(f"No iOS 17+ simulator for {sys.argv[1]}")
version, name, udid = max(matches)
print(f"{name} on iOS {version} ({sys.argv[1]})", file=sys.stderr)
print(udid)
PY
)
  xcrun simctl bootstatus "$udid" -b
  for mode in compare timing; do
    model="$work/seeded.onnx"
    if [[ $mode == timing ]]; then model="$PWD/android/app/src/main/assets/noa.onnx"; fi
    # Alternate the starting binary to balance cold launch and cache effects.
    for run in 1 2 3 4 5 6; do
      order=(stock reduced)
      if (( run % 2 == 0 )); then order=(reduced stock); fi
      for variant in "${order[@]}"; do
        xcrun simctl spawn "$udid" "$folder/$variant" - "$model" "$work/fixtures.tsv" \
          "$folder/$mode/$variant/$run" 3
      done
    done
    python3 tools/voice/fixtures.py "--$mode" "$folder/$mode/stock" "$folder/$mode/reduced" \
      | tee "$folder/$mode.txt"
  done
done
