"""Check the device archive itself before uploading to App Store Connect."""

import plistlib
import re
import sys
from pathlib import Path


def verify(app: Path) -> None:
    with (app / "Info.plist").open("rb") as f:
        info = plistlib.load(f)
    sdk = info.get("DTSDKName", "")
    minimum = info.get("MinimumOSVersion")
    print(f"{app.name} built with {sdk}, minimum iOS {minimum}")
    device = re.fullmatch(r"iphoneos([0-9]+)(?:\.[0-9]+)*", sdk)
    if not device or int(device[1]) < 27:
        raise SystemExit("App Store Connect requires an iOS 27 or newer device SDK (ITMS-90725).")
    if minimum != "17.0":
        raise SystemExit("Ulpan must retain its iOS 17.0 deployment target.")


if __name__ == "__main__":
    verify(Path(sys.argv[1]))
