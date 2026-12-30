#!/usr/bin/env bash
# Run NDK binaries on a native Linux host with Android 14's loader and C libraries.
# The host supplies its own CPU and kernel. This measures native synthesis only.
set -euo pipefail

bench=$(realpath "${1:?Pass the directory containing compare, liboriginal.so and libcandidate.so}")
abi=${2:-arm64-v8a}
lscpu

# AOSP's 64-bit runtime APEXes include matching 32-bit binaries and libraries.
case "$(uname -m)/$abi" in
  aarch64/arm64-v8a|aarch64/armeabi-v7a)
    apex=arm64
    apex_sha=ff417b36a48f2bd25dfcc99a576959dd70b625c958ca9cfffe8e417118738625 ;;
  x86_64/x86_64|x86_64/x86)
    apex=x86_64
    apex_sha=f5c29f27b3d0cd0fe297e6f46dcbfba89485549086599348d90ca075f2eab3fa ;;
  *) echo "Expected a native Linux host for $abi" >&2; exit 1 ;;
esac
arch=$abi
lib=lib64
linker=linker64
case "$abi" in
  arm64-v8a)
    arch=arm64
    log_sha=e4f7e28f38a3b8a817d69fc69b831ba26252547e56711b8ed2a673c2bf236b0d ;;
  armeabi-v7a)
    # Not every ARM64 VM exposes AArch32 EL0.
    if ! setarch armv7l true; then
      echo "Host cannot run native AArch32 processes" >&2
      exit 1
    fi
    arch=arm
    log_sha=c82d758d4b20580a388afb92825b3f7a1b8b561636311cafa5b6aaa33d7d59c7 ;;
  x86_64) log_sha=cbadce2a174bdbe9745ba1a08b3025b9f348464314f66abb67a4236ddab79f76 ;;
  x86) log_sha=c1c4805aaa407850254c374c416307e5424c36f2e21916fbc6b58a4a15f7c4de ;;
esac
if [[ $arch == arm || $arch == x86 ]]; then lib=lib; linker=linker; fi

# liblog lives in the platform prebuilts at the same revision.
base=https://android.googlesource.com/platform/prebuilts/runtime/+/73ae8d42dd9d5845d7ff5d48cec1fa2baf64f108/mainline
runtime=$(mktemp -d)
trap 'rm -rf -- "$runtime"' EXIT
fetch() {
  curl -fsSL --proto '=https' --retry 5 "$base/$1?format=TEXT" -o download.txt
  base64 -d download.txt > "$2"
  echo "$3  $2" | sha256sum -c -
}
(
  cd "$runtime"
  mkdir libs
  fetch "runtime/apex/com.android.runtime-$apex.apex" runtime.apex "$apex_sha"
  fetch "platform/impl/$arch/liblog.so" libs/liblog.so "$log_sha"
  unzip -p runtime.apex apex_payload.img > payload.img
  debugfs -R "dump /bin/$linker $linker" payload.img
  for name in libc libdl libm; do
    debugfs -R "dump /$lib/bionic/$name.so libs/$name.so" payload.img
  done
  debugfs -R "dump /$lib/libc++.so libs/libc++.so" payload.img
  chmod +x "$linker" "$bench/compare"
  LD_LIBRARY_PATH="$runtime/libs" "$runtime/$linker" --list "$bench/compare"
)

results="$bench/results"
model="$PWD/android/app/src/main/assets/noa.onnx"
python3 tools/voice/fixtures.py "$runtime"
run_probe() {
  LD_LIBRARY_PATH="$runtime/libs" "$runtime/$linker" "$bench/compare" \
    "$bench/lib$1.so" "$2" "$runtime/fixtures.tsv" "$results/$3/$1/$4" 4 &
  local pid=$!
  # A native process is the Bionic loader. User-mode emulation instead shows
  # the host interpreter in /proc, even if binfmt_misc launches it transparently.
  # Wait for the child shell to call exec before inspecting its executable.
  for _ in {1..50}; do
    [[ /proc/$pid/exe -ef "$runtime/$linker" ]] && break
    kill -0 "$pid" 2>/dev/null || break
    sleep 0.01
  done
  if [[ ! /proc/$pid/exe -ef "$runtime/$linker" ]]; then
    echo "Probe did not start under the native $abi loader" >&2
    wait "$pid" || true
    exit 1
  fi
  wait "$pid"
}

for mode in seeded timing; do
  if [[ $mode == seeded ]]; then
    input="$runtime/seeded.onnx"
    check=--compare
  else
    input="$model"
    check=--timing
  fi
  # Alternate order to distribute warm page cache and CPU frequency effects.
  for trial in {1..6}; do
    order=(original candidate)
    if ((trial % 2 == 0)); then order=(candidate original); fi
    for name in "${order[@]}"; do
      run_probe "$name" "$input" "$mode" "$trial"
    done
  done
  python3 tools/voice/fixtures.py "$check" "$results/$mode/original" "$results/$mode/candidate" \
    | tee "$results/$mode.txt"
done
