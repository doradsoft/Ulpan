#!/usr/bin/env bash
# Build one CPU-only ONNX Runtime slice for the iOS device or simulator.
set -euo pipefail

if [[ $# != 4 || $1 != /* || $2 != /* || $4 != /* ]]; then
  echo "Usage: $0 /path/to/onnxruntime /path/to/operators.config {ios-arm64|sim-arm64|sim-x86_64} /path/to/output" >&2
  exit 2
fi
ort=$1
ops=$2
slice=$3
output=$4
case "$slice" in
  ios-arm64) sdk=iphoneos ;;
  sim-arm64|sim-x86_64) sdk=iphonesimulator ;;
  *) echo "Unknown Apple slice $slice" >&2; exit 2 ;;
esac
arch=${slice#*-}
build="$ort/build/ulpan-$slice"

# Use the same Xcode static framework target as Microsoft's Apple package.
# Noa needs the full ONNX loader and runtime optimizations to unpack its
# weights. Only filter kernels and omit traditional ML (e.g. tree ensembles).
cd "$ort"
python3 tools/ci_build/build.py \
  --update --build --config Release --parallel --target onnxruntime \
  --skip_submodule_sync --skip_tests --compile_no_warning_as_error \
  --ios --use_xcode --build_apple_framework --apple_deploy_target 17.0 \
  --apple_sysroot "$sdk" --osx_arch "$arch" --build_dir "$build" \
  --include_ops_by_config "$ops" --disable_ml_ops --no_telemetry --no_kleidiai \
  --cmake_extra_defines onnxruntime_BUILD_UNIT_TESTS=OFF

source_framework="$build/Release/Release-$sdk/static_framework/onnxruntime.framework"
framework="$output/onnxruntime.framework"
mkdir -p "$framework"
cp "$source_framework/onnxruntime" "$source_framework/Info.plist" "$framework/"
cp -R "$source_framework/Headers" "$framework/"
cp "$build/Release/framework_info.json" "$output/"

# Keep the external C symbols in the static library for CocoaPods. The app's
# Release link strips unused code after it links the Objective-C bindings.
xcrun lipo "$framework/onnxruntime" -verify_arch "$arch"
xcrun nm -gU "$framework/onnxruntime" | grep ' _OrtGetApiBase$'
test -s "$framework/Headers/onnxruntime_c_api.h"
test -s "$framework/Headers/onnxruntime_cxx_api.h"
wc -c "$framework/onnxruntime"
