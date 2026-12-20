"""Restore the pinned iOS runtime from Microsoft's alternate release channels.

https://github.com/microsoft/onnxruntime/issues/34408 tracks the TLS failure
on the download host used in the upstream CocoaPods specifications.
"""
import base64
from concurrent.futures import ThreadPoolExecutor
import hashlib
import io
import json
from pathlib import Path
import shutil
import subprocess
import zipfile

ROOT = Path("ios/.build")
VERSION = "1.30.0"
REVISION = "f2c39fe2f838cf35ce7da92824f5a5e3ee6e88a7"
NOTICES_SHA256 = "143764b952fdb1a7c69ce653bfba74a7744d6a8a573bfb73e235fba356c83de3"
NUGET = f"https://api.nuget.org/v3-flatcontainer/microsoft.ml.onnxruntime/{VERSION}/microsoft.ml.onnxruntime.{VERSION}.nupkg"
SHA512 = "xTgo+P2WWI1BrKQb91+G8YR1s/SFH07xZuc42kdgS2I6GLGOAKnMVhFqCk7nmce6L6ajho8wAcqixYAiwfE79g=="
SPEC_HASHES = {
    "onnxruntime-c": "e8ede7ac7f5c1ab9e5bf1e46216454cb16892e69d7c58094bfe8a30e3e1f353d",
    "onnxruntime-objc": "192377867d3a3427d6e586e426ec46b6549917c8c23c7070265625abc1212d41",
}


def download(url):
    return subprocess.check_output(["curl", "--fail", "--silent", "--show-error", "--location",
                                    "--retry", "3", "--proto", "=https", url])


def specification(name):
    raw = download(f"https://trunk.cocoapods.org/api/v1/pods/{name}/specs/{VERSION}")
    if hashlib.sha256(raw).hexdigest() != SPEC_HASHES[name]:
        raise ValueError(f"Unexpected podspec for {name} {VERSION}")
    return json.loads(raw)


def source_file(path):
    return download(f"https://raw.githubusercontent.com/microsoft/onnxruntime/{REVISION}/{path}")


def install_notices(resources):
    cache = ROOT / "onnxruntime-ThirdPartyNotices.txt"
    data = cache.read_bytes() if cache.is_file() else b""
    if hashlib.sha256(data).hexdigest() != NOTICES_SHA256:
        data = source_file("ThirdPartyNotices.txt")
        if hashlib.sha256(data).hexdigest() != NOTICES_SHA256:
            raise ValueError(f"Unexpected ONNX Runtime {VERSION} third-party notices")
        cache.write_bytes(data)
    resources.mkdir(parents=True, exist_ok=True)
    (resources / cache.name).write_bytes(data)


def install_c(output):
    blob = download(NUGET)
    if hashlib.sha512(blob).digest() != base64.b64decode(SHA512):
        raise ValueError("Unexpected Microsoft.ML.OnnxRuntime package")
    with zipfile.ZipFile(io.BytesIO(blob)) as package:
        package.extract("LICENSE", output)
        archive = package.read("runtimes/ios/native/onnxruntime.xcframework.zip")
    with zipfile.ZipFile(io.BytesIO(archive)) as framework:
        framework.extractall(output)
    include = output / "onnxruntime.xcframework/ios-arm64/onnxruntime.framework/Headers"
    shutil.copytree(include, output / "Headers", dirs_exist_ok=True)


def install_objc(output, spec):
    core = spec["subspecs"][0]
    core.pop("testspecs", None)
    sources = sorted(set(core["source_files"] + core["public_header_files"] + ["LICENSE"]))
    with ThreadPoolExecutor(max_workers=5) as pool:
        for path, data in zip(sources, pool.map(source_file, sources)):
            target = output / path
            target.parent.mkdir(parents=True, exist_ok=True)
            target.write_bytes(data)


def main():
    for name in SPEC_HASHES:
        output = ROOT / name
        marker = output / f".installed-{VERSION}-{REVISION}"
        if marker.exists():
            continue
        output.mkdir(parents=True, exist_ok=True)
        spec = specification(name)
        if name == "onnxruntime-c":
            install_c(output)
            spec["source"] = {"http": NUGET}
        else:
            install_objc(output, spec)
            spec["source"] = {"git": "https://github.com/microsoft/onnxruntime.git", "commit": REVISION}
        (output / (name + ".podspec.json")).write_text(json.dumps(spec), encoding="utf-8")
        marker.touch()

    # resources.py copies Android's notices on every run, even when both iOS pods are cached.
    install_notices(Path("ios/Resources"))


if __name__ == "__main__":
    main()
