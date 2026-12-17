"""Upload a signed Ulpan bundle to Google Play internal testing only."""

import argparse
import hashlib
import json
import os
import sys
from pathlib import Path
from time import sleep
from urllib.error import HTTPError
from urllib.parse import quote
from urllib.request import Request, urlopen

HOST = "https://androidpublisher.googleapis.com"
APP = "/androidpublisher/v3/applications/com.doradsoft.ulpan"
EXTERNAL_CHANGE = "A change was made to the application outside of this Edit, please create a new edit."
MAX_ATTEMPTS = 3


class EditInvalidated(RuntimeError):
    """A concurrent Play Console change invalidated the open edit."""


def request(method, path, body=None):
    media = isinstance(body, bytes)
    if body is not None and not media:
        body = json.dumps(body).encode()
    url = HOST + ("/upload" if media else "") + APP + path
    req = Request(url, data=body, method=method)
    req.add_unredirected_header("Authorization", "Bearer " + os.environ["PLAY_ACCESS_TOKEN"])
    if body is not None:
        req.add_header("Content-Type", "application/octet-stream" if media else "application/json")
    try:
        with urlopen(req, timeout=300) as response:
            return json.loads(response.read() or b"{}")
    except HTTPError as error:
        try:
            with error:
                message = json.load(error)["error"]["message"]
        except (ValueError, KeyError, TypeError):
            message = error.reason
        detail = f"Play {method} {path} failed (HTTP {error.code}): {message}"
        if path.startswith("/edits/") and error.code == 400 and message == EXTERNAL_CHANGE:
            raise EditInvalidated(detail) from None
        raise RuntimeError(detail) from None


def report_release(track, code):
    # A completed rollout in an edit does not establish publication.
    result = request("GET", f"/tracks/{track}/releases")
    for release in result.get("releases", []):
        if any(int(a["versionCode"]) == code for a in release.get("activeArtifacts", [])):
            state = release["releaseLifecycleState"]
            print(f"Play internal versionCode {code}: {state}")
            if state == "RELEASE_LIFECYCLE_STATE_PUBLISHED":
                print("Published to internal testers.")
            elif state == "RELEASE_LIFECYCLE_STATE_IN_REVIEW":
                print("Submitted for review. Publication is pending.")
            else:
                print("Publication is unconfirmed. Check the release in Play Console.")
            return
    print(f"No internal release yet visible for versionCode {code}. Publication is unconfirmed.")


def upload(bundle, code):
    if not os.environ.get("PLAY_ACCESS_TOKEN"):
        raise RuntimeError("Set PLAY_ACCESS_TOKEN to a short-lived Google Play access token.")
    if code <= 0 or bundle.suffix.lower() != ".aab":
        raise ValueError("Expected a signed .aab and a positive versionCode.")
    data = bundle.read_bytes()
    digest = hashlib.sha256(data).hexdigest()
    for attempt in range(1, MAX_ATTEMPTS + 1):
        try:
            return upload_once(data, digest, code)
        except EditInvalidated:
            if attempt == MAX_ATTEMPTS:
                raise
            print(f"Play changed outside this edit. Retrying with fresh tracks ({attempt + 1}/{MAX_ATTEMPTS}).")
            sleep(3)


def upload_once(data, digest, code):
    edit = "/edits/" + quote(request("POST", "/edits", {})["id"], safe="")
    committed = False
    try:
        tracks = request("GET", edit + "/tracks")["tracks"]
        internal = [t["track"] for t in tracks if t["track"] in ("internal", "qa")]
        if len(internal) != 1:
            raise RuntimeError("Expected exactly one internal testing track (internal or qa).")
        track = internal[0]
        assigned = {(int(v), t["track"]) for t in tracks for r in t.get("releases", [])
                    for v in r.get("versionCodes", [])}
        latest = max((v for v, _ in assigned), default=0)
        if latest >= code:
            print(f"Skipping versionCode {code}. Play already has versionCode {latest}.")
            if latest == code and (code, track) in assigned:
                report_release(track, code)
            return

        uploaded = request("POST", edit + "/bundles?uploadType=media", data)
        if int(uploaded["versionCode"]) != code or uploaded["sha256"].lower() != digest:
            raise RuntimeError("Play returned a different versionCode or SHA-256 for the bundle.")
        release = {"versionCodes": [str(code)], "status": "completed"}
        request("PUT", f"{edit}/tracks/{track}", {"track": track, "releases": [release]})
        request("POST", edit + ":commit?changesInReviewBehavior=ERROR_IF_IN_REVIEW")
        committed = True
    finally:
        if not committed:
            try:
                request("DELETE", edit)
            except (OSError, RuntimeError, ValueError) as error:
                print(f"Could not discard Play edit {edit}: {error}", file=sys.stderr)

    print(f"Play committed internal versionCode {code} (SHA-256 {digest}).")
    report_release(track, code)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("bundle", type=Path)
    parser.add_argument("versionCode", type=int)
    args = parser.parse_args()
    try:
        upload(args.bundle, args.versionCode)
    except (OSError, RuntimeError, ValueError, KeyError) as error:
        sys.exit(str(error))
