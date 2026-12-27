"""Bring a newer Al HaPerek font release into the repository.

The font repository is private, so the files come from the public repository of Bible On Site,
which keeps the compiled fonts of the release it uses and a manifest of their hashes.
heperek_font.json records the installed release and where Ulpan keeps each file.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = "tools/heperek_font.json"
FAMILY = "Al Heperek Font UI"
SOURCE_MANIFEST = "docs/branding/font-manifest.json"
SOURCE_FILES = "web/shared/branding/fonts"
LICENSE = "AlHeperek-license.txt"


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def version(tag):
    if not re.fullmatch(r"v(0|[1-9]\d*)(\.(0|[1-9]\d*)){2}", tag):
        raise SystemExit(f"Expected a stable tag such as v1.2.3, not {tag!r}")
    return tuple(int(part) for part in tag[1:].split("."))


def read_manifest(root):
    return json.loads((root / MANIFEST).read_text(encoding="utf-8"))


def changed_files(root):
    """List the installed files that differ from their release."""
    return [entry["path"] for entry in read_manifest(root)["files"].values()
            if not (root / entry["path"]).is_file() or sha256((root / entry["path"]).read_bytes()) != entry["sha256"]]


def install(root, fetch):
    """Install the release that Bible On Site uses, if it is newer. Return its tag.

    Every file is verified before any is replaced, and fetch reads all of them from one commit.
    """
    installed = read_manifest(root)
    release = json.loads(fetch(SOURCE_MANIFEST))
    tag = release["tag"]
    if release["family"] != FAMILY:
        raise SystemExit("The manifest of Bible On Site describes another font")
    if version(tag) <= version(installed["tag"]):
        return None
    listed = {}
    for entry in release["files"]:
        listed.setdefault(entry["file"], []).append(entry["sha256"])
    # Only the names already in our manifest are read, and only to the paths it gives.
    contents = {name: fetch(f"{SOURCE_FILES}/{name}") for name in installed["files"]}
    for name, data in contents.items():
        # The manifest lists the fonts alone, so the license is reviewed in the pull request.
        if name != LICENSE and listed.get(name) != [sha256(data)]:
            raise SystemExit(f"{name} does not match the manifest of Bible On Site")
    for name, data in contents.items():
        entry = installed["files"][name]
        (root / entry["path"]).write_bytes(data)
        entry["sha256"] = sha256(data)
    installed.update(tag=tag, revision=release["sourceRevision"])
    (root / MANIFEST).write_text(json.dumps(installed, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")
    return tag


def update(root):
    installed = read_manifest(root)
    repository = installed["repository"]
    head = subprocess.check_output(["git", "ls-remote", f"https://github.com/{repository}", "HEAD"], text=True, timeout=60)
    commit = head.split()[0]

    def fetch(path):
        with urllib.request.urlopen(f"https://raw.githubusercontent.com/{repository}/{commit}/{path}", timeout=60) as response:
            return response.read()

    tag = install(root, fetch)
    if not tag:
        print(f"Al HaPerek {installed['tag']} is the release that Bible On Site uses.")
        return
    print(f"Verified and installed Al HaPerek {tag}.")
    if output := os.environ.get("GITHUB_OUTPUT"):
        with open(output, "a", encoding="utf-8") as file:
            file.write(f"tag={tag}\ncommit={commit}\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["check", "update"])
    if parser.parse_args().command == "update":
        update(ROOT)
    elif changed := changed_files(ROOT):
        raise SystemExit("These files differ from the installed Al HaPerek release: " + ", ".join(changed))
