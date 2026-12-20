#!/usr/bin/env bash
# Reuse the simulator product that just passed the test suite.
set -euo pipefail
app="$RUNNER_TEMP/DerivedData/Build/Products/Debug-iphonesimulator/Ulpan.app"
bundle=com.doradsoft.ulpan
out="$RUNNER_TEMP/store"
mkdir -p "$out"
xcrun simctl bootstatus "$UDID" -b
xcrun simctl install "$UDID" "$app"
xcrun simctl status_bar "$UDID" override --time 9:41 --batteryState charged --batteryLevel 100
trap 'xcrun simctl status_bar "$UDID" clear' EXIT
marker="$(xcrun simctl get_app_container "$UDID" "$bundle" data)/tmp/ulpan-ready"

screenshot() {
  local png="$1" display
  if [[ "$FAMILY" != "iPhone Duo" ]]; then
    xcrun simctl io "$UDID" screenshot --type=png "$png"
    return
  fi
  # Xcode 27.2 requires a display on Duo. The inactive panel can return a black PNG.
  for display in 1 3; do
    if xcrun simctl io "$UDID" screenshot --display="$display" --type=png "$png" &&
      node -e 'require("./ios/.build/node_modules/sharp")(process.argv[1]).stats()
        .then(({channels}) => { if (channels.slice(0, 3).every(c => c.max === c.min)) process.exitCode = 1 })' "$png"
    then
      return
    fi
  done
  echo "::error::No active iPhone Duo display for $png" >&2
  return 1
}

capture() {
  local screen="$1" delay="$2" png="$out/$1.png"
  SIMCTL_CHILD_ULPAN_CAPTURE="$screen" xcrun simctl launch --terminate-running-process \
    "$UDID" "$bundle" -AppleLanguages '(he)' -AppleLocale he_IL
  for ((attempt=0; attempt<45; attempt++)); do
    if [[ -f "$marker" && "$(<"$marker")" == "$screen" ]]; then
      sleep "$delay" # Let the question, spelling and entry animations finish.
      screenshot "$png"
      return
    fi
    sleep 1
  done
  echo "::error::Timed out waiting for $screen on $FAMILY" >&2
  exit 1
}

capture HOME 2
capture TOUR 6
capture FRACTIONS 6
capture TRACE 12
capture NIQQUD_WORDS 7
capture ARTICULATION 7

# Read the native PNG headers without re-encoding or changing the captures.
python3 - "$out" "$FAMILY" <<'PY'
import pathlib, struct, sys
sizes = {
    "iPhone": {(1320, 2868), (1290, 2796)},
    "iPhone Duo": {(1398, 2034), (2034, 1398), (2007, 2853), (2853, 2007)},
    "iPad": {(2064, 2752), (2048, 2732)},
}
for image in sorted(pathlib.Path(sys.argv[1]).glob("*.png")):
    with image.open("rb") as f:
        size = struct.unpack(">II", f.read(24)[16:24])
    print(image.name, size)
    if size not in sizes[sys.argv[2]]:
        raise SystemExit(f"Unexpected App Store screenshot dimensions {size} for {sys.argv[2]}")
PY
