"""Bring a newer Al HaPerek font release into the repository.

The compiled fonts come from releases of the private font repository, as in Bible On Site.
heperek_font.json records the installed release and where this branch keeps each file.
"""
import argparse
import hashlib
import json
import os
import re
import subprocess
import tempfile
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MANIFEST = "tools/heperek_font.json"
FAMILY = "Al Heperek Font UI"


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def version(tag):
    if not re.fullmatch(r"v(0|[1-9]\d*)(\.(0|[1-9]\d*)){2}", tag):
        raise SystemExit(f"Expected a stable tag such as v1.2.3, not {tag!r}")
    return tuple(int(part) for part in tag[1:].split("."))


def archive_name(tag):
    return f"AlHeperekFont-{tag}.zip"


def read_manifest(root):
    return json.loads((root / MANIFEST).read_text(encoding="utf-8"))


def changed_files(root):
    """List the installed files that differ from their release."""
    return [entry["path"] for entry in read_manifest(root)["files"].values()
            if not (root / entry["path"]).is_file() or sha256((root / entry["path"]).read_bytes()) != entry["sha256"]]


def newer(release, installed):
    """Return the tag and archive hash of a release that should replace the installed one."""
    tag = release["tag_name"]
    if release["draft"] or release["prerelease"] or version(tag) <= version(installed):
        return None
    name = archive_name(tag)
    digest = next((asset.get("digest") or "" for asset in release["assets"] if asset["name"] == name), "")
    if not re.fullmatch(r"sha256:[0-9a-f]{64}", digest):
        raise SystemExit(f"GitHub gives no SHA-256 digest for {name}")
    return tag, digest.removeprefix("sha256:")


def install(root, archive, tag, archive_hash, revision):
    """Verify the whole archive before replacing any file."""
    if sha256(archive.read_bytes()) != archive_hash:
        raise SystemExit(f"{archive.name} does not match its GitHub digest")
    installed = read_manifest(root)
    with zipfile.ZipFile(archive) as bundle:
        release = json.loads(bundle.read("manifest.json"))
        if release["tag"] != tag or release["sourceRepository"] != installed["repository"] or release["family"] != FAMILY:
            raise SystemExit("The release manifest describes another font or version")
        listed = {}
        for entry in release["files"]:
            listed.setdefault(entry["file"], []).append(entry["sha256"])
        # Only the names already in our manifest are read, and only to the paths it gives.
        contents = {name: bundle.read(name) for name in installed["files"]}
    for name, data in contents.items():
        if listed.get(name) != [sha256(data)]:
            raise SystemExit(f"{name} does not match the release manifest")
    for name, data in contents.items():
        entry = installed["files"][name]
        (root / entry["path"]).write_bytes(data)
        entry["sha256"] = sha256(data)
    installed.update(tag=tag, revision=revision, archiveSha256=archive_hash)
    (root / MANIFEST).write_text(json.dumps(installed, ensure_ascii=False, indent=2) + "\n", encoding="utf-8")


def gh(*args):
    return subprocess.check_output(["gh", *args], text=True)


def update(root):
    installed = read_manifest(root)
    repository = installed["repository"]
    found = newer(json.loads(gh("api", f"repos/{repository}/releases/latest")), installed["tag"])
    if not found:
        print(f"Al HaPerek {installed['tag']} is current.")
        return
    tag, archive_hash = found
    revision = json.loads(gh("api", f"repos/{repository}/commits/{tag}"))["sha"]
    with tempfile.TemporaryDirectory() as temp:
        gh("release", "download", tag, "--repo", repository, "--pattern", archive_name(tag), "--dir", temp)
        install(root, Path(temp) / archive_name(tag), tag, archive_hash, revision)
    print(f"Verified and installed Al HaPerek {tag}.")
    if output := os.environ.get("GITHUB_OUTPUT"):
        with open(output, "a", encoding="utf-8") as file:
            file.write(f"tag={tag}\n")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("command", choices=["check", "update"])
    if parser.parse_args().command == "update":
        update(ROOT)
    elif changed := changed_files(ROOT):
        raise SystemExit("These files differ from the installed Al HaPerek release: " + ", ".join(changed))
