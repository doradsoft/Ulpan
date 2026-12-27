"""Read the public store listings in Israel and describe them as README badges."""

import argparse
import json
import re
import sys
import urllib.request
from pathlib import Path

PLAY = "https://play.google.com/store/apps/details?id=com.doradsoft.ulpan&hl=en&gl=IL"
APP_STORE = "https://itunes.apple.com/lookup?id=6849685047&country=il"
VERSION = re.compile(r"\d+(\.\d+)+")


def play_listing(html):
    """Return the version and rating of the app itself. The page also shows ratings of the developer's other apps."""
    # The version is followed by the target and minimum Android versions.
    version = re.search(r'\[\[\["([\d.]+)"\]\],\[\[\[\d+\]\],\[\[\[\d+,"', html)
    data = re.search(r'<script type="application/ld\+json"[^>]*>(.*?)</script>', html, re.DOTALL)
    rating = json.loads(data[1]).get("aggregateRating", {}).get("ratingValue") if data else None
    return version[1] if version else None, float(rating) if rating else None


def app_store_listing(text):
    results = json.loads(text)["results"]
    if not results:
        return None, None
    rating = results[0].get("averageUserRating") if results[0].get("userRatingCount") else None
    return results[0].get("version"), rating


def badges(version, rating, store, logo):
    """Return the version and rating badges, or raise if the listing has no version."""
    if not version or not VERSION.fullmatch(version):
        raise ValueError(f"No version in the {store} listing")
    base = {"schemaVersion": 1, "namedLogo": logo}
    return {
        "version": {**base, "label": store, "message": version, "color": "blue"},
        "rating": {**base, "label": f"{store} rating", "message": f"{rating:.1f}/5" if rating else "none yet",
                   "color": "blue" if rating else "lightgrey"},
    }


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "Mozilla/5.0 store-metadata"})
    with urllib.request.urlopen(request, timeout=20) as response:
        return response.read().decode("utf-8")


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("output", type=Path)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=True)
    failed = False
    for name, url, parse, store, logo in (
            ("google-play", PLAY, play_listing, "Google Play", "googleplay"),
            ("app-store", APP_STORE, app_store_listing, "App Store", "apple")):
        try:
            found = badges(*parse(fetch(url)), store, logo)
        except (OSError, ValueError, KeyError) as error:
            # The badge keeps the last value that was published.
            print(f"::error::{store}: {error}")
            failed = True
            continue
        for kind, badge in found.items():
            print(f"{badge['label']}: {badge['message']}")
            (args.output / f"{name}-{kind}.json").write_text(json.dumps(badge) + "\n", encoding="utf-8")
    sys.exit(failed)


if __name__ == "__main__":
    main()
