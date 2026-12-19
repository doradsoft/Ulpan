#!/usr/bin/env bash
# One disposable phone on a GitHub-hosted Linux runner. Keep the same profile
# across jobs so unchanged tests can reuse their per-device coverage tree.
set -euo pipefail
image='system-images;android-36;google_apis;x86_64'
serial=emulator-5554
export PATH="$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/emulator:$ANDROID_HOME/platform-tools:$PATH"
sdkmanager --install emulator platform-tools "$image"
printf 'no\n' | avdmanager create avd --force --name ulpan --package "$image" --device pixel_6
sudo chown "$USER" /dev/kvm
adb start-server
emulator -avd ulpan -port 5554 -no-window -no-audio -no-snapshot -no-boot-anim \
  -gpu swiftshader -accel on -memory 3072 -cores 2 > "$RUNNER_TEMP/emulator.log" 2>&1 &
pid=$!
trap 'kill "$pid" 2>/dev/null || true' EXIT
if ! timeout 240 bash -c 'until [[ "$(adb -s emulator-5554 shell getprop sys.boot_completed 2>/dev/null | tr -d "\r")" == 1 ]]; do sleep 2; done'; then
  tail -100 "$RUNNER_TEMP/emulator.log"
  exit 1
fi
adb -s "$serial" shell input keyevent KEYCODE_WAKEUP
adb -s "$serial" shell wm dismiss-keyguard
python tools/dirty_tests.py --device "$serial" "$@"
