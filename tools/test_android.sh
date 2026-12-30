#!/usr/bin/env bash
# One disposable phone on a GitHub-hosted Linux runner. Keep the same profile
# across jobs so unchanged tests can reuse their per-device coverage tree.
set -euo pipefail
image='system-images;android-36;google_apis;x86_64'
serial=emulator-5554
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
cleanup() {
  if [[ -n "${logger:-}" ]]; then kill "$logger" 2>/dev/null || true; fi
  if [[ -n "${pid:-}" ]]; then kill "$pid" 2>/dev/null || true; fi
  if [[ -n "${assembly:-}" ]]; then kill "$assembly" 2>/dev/null || true; fi
}
trap cleanup EXIT
# The workflow has installed the compile SDK. APK assembly does not need a running emulator.
if [[ -n "${SHARD_NUMBER:-}" ]]; then
  python tools/ci_shards.py assemble &
  assembly=$!
elif [[ -n "${PERF:-}" ]]; then
  python tools/perf_check.py assemble --base "${PERF_BASE:-}" &
  assembly=$!
fi
sdkmanager --install emulator platform-tools "$image"
export ANDROID_USER_HOME="$RUNNER_TEMP/ulpan-android"
export ANDROID_EMULATOR_HOME="$ANDROID_USER_HOME"
export ANDROID_AVD_HOME="$ANDROID_USER_HOME/avd"
mkdir -p "$ANDROID_AVD_HOME"
avd="$ANDROID_AVD_HOME/ulpan.avd"
printf 'no\n' | avdmanager create avd --force --name ulpan --package "$image" --device pixel_6 --path "$avd"
test -s "$avd/config.ini"
# Keep a 411 x 914 dp phone viewport with a small software framebuffer.
sed -i -E '/^hw\.lcd\.(width|height|density) *=/d' "$avd/config.ini"
printf '\nhw.lcd.width=540\nhw.lcd.height=1200\nhw.lcd.density=210\n' >> "$avd/config.ini"
# SDK tools and the emulator can choose different default paths for the index.
if [[ ! -s "$ANDROID_AVD_HOME/ulpan.ini" ]]; then
  printf 'avd.ini.encoding=UTF-8\npath=%s\ntarget=android-36\n' "$avd" > "$ANDROID_AVD_HOME/ulpan.ini"
fi
emulator -list-avds | grep -Fx ulpan
sudo chown "$USER" /dev/kvm
adb start-server
# SwiftShader in emulator 37.3.10 crashes during sustained rendering on the hosted Linux VMs.
emulator -avd ulpan -port 5554 -no-window -no-audio -no-snapshot -no-boot-anim \
  -gpu lavapipe -feature -Vulkan -accel on -memory 3072 -cores 2 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
if ! timeout 240 bash -c 'until [[ "$(adb -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d "\r")" == 1 ]]; do kill -0 "$1" || exit 1; sleep 2; done' boot "$pid"; then
  tail -100 "$RUNNER_TEMP/emulator.log"
  exit 1
fi
adb -s "$serial" shell input keyevent KEYCODE_WAKEUP
adb -s "$serial" shell wm dismiss-keyguard
adb -s "$serial" shell wm size
adb -s "$serial" shell wm density
adb -s "$serial" logcat -T 1 -v time TestRunner:I AndroidRuntime:E '*:S' &
logger=$!
runner=(tools/dirty_tests.py --device "$serial" "$@")
if [[ -n "${SHARD_NUMBER:-}" ]]; then
  wait "$assembly"
  unset assembly
  runner=(tools/ci_shards.py run --device "$serial")
elif [[ -n "${PERF:-}" ]]; then
  wait "$assembly"
  unset assembly
  runner=(tools/perf_check.py run --device "$serial")
fi
# The Android system can crash and restart while the build loads the runner. Until it has unlocked
# the user again, an installed app has no data folder and its tests can't start.
if ! timeout 180 bash -c 'until [[ "$(timeout 10 adb -s "$1" shell am get-started-user-state 0 2>/dev/null)" == *RUNNING_UNLOCKED* ]]; do sleep 2; done' ready "$serial"; then
  echo "The Android system on $serial is not ready." >&2
  tail -60 "$RUNNER_TEMP/emulator.log"
  exit 1
fi
if ! python "${runner[@]}"; then
  tail -60 "$RUNNER_TEMP/emulator.log"
  # A resumed activity can still be waiting for an input window. Correlate these
  # system events with the TestRunner timestamps on this disposable device.
  timeout 10 adb -s "$serial" logcat -d -b events -v time input_focus:I wm_set_resumed_activity:I '*:S' || true
  timeout 10 adb -s "$serial" logcat -d -t 150 TestRunner:I AndroidRuntime:E '*:S' || true
  exit 1
fi
