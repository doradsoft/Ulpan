#!/usr/bin/env bash
# Cross-compile the CPU runtime, retaining the exports used by the official AAR's JNI shim.
set -euo pipefail
source_dir="$(cd "$1" && pwd)"
ops="$(realpath "$2")"
abi="$3"
mkdir -p "$4"
output="$(cd "$4" && pwd)"
# Match the upstream ARM compiler. The r27d builds synthesized faster on both Intel ABIs.
case "$abi" in
  arm64-v8a|armeabi-v7a) revision=28.0.13004108 ;;
  x86|x86_64) revision=27.3.13750724 ;;
  *) echo "Unknown Android ABI $abi" >&2; exit 2 ;;
esac
ndk="$ANDROID_HOME/ndk/$revision"
if [[ ! -f "$ndk/build/cmake/android.toolchain.cmake" ]]; then
  "$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" "ndk;$revision"
fi
cd "$source_dir"
git submodule update --init --depth 1 cmake/external/onnx
# The JNI library imports the NNAPI registration symbol even when only the CPU is used.
./build.sh --update --build --config Release --build_dir "$output/build" \
  --android --android_abi "$abi" --android_api 24 --build_shared_lib --use_nnapi \
  --android_ndk_path "$ndk" --android_sdk_path "$ANDROID_HOME" \
  --cmake_generator Ninja --compile_no_warning_as_error --parallel 4 \
  --enable_lto --skip_tests --skip_submodule_sync --disable_ml_ops --disable_rtti \
  --include_ops_by_config "$ops" \
  --cmake_extra_defines ANDROID_SUPPORT_FLEXIBLE_PAGE_SIZES=ON onnxruntime_BUILD_UNIT_TESTS=OFF
lib="$output/libonnxruntime.so"
"$ndk/toolchains/llvm/prebuilt/linux-x86_64/bin/llvm-strip" --strip-unneeded \
  "$output/build/Release/libonnxruntime.so" -o "$lib"
readelf -lW "$lib" | grep LOAD
readelf -Ws "$lib" > "$output/symbols"
for symbol in OrtGetApiBase OrtSessionOptionsAppendExecutionProvider_CPU OrtSessionOptionsAppendExecutionProvider_Nnapi; do
  grep -E "GLOBAL +DEFAULT +[0-9]+ +$symbol(@|$)" "$output/symbols"
done
xz -9 -k -T1 "$lib"
wc -c "$lib" "$lib.xz"
sha256sum "$lib.xz"
