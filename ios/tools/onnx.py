"""Assemble the three reduced iOS runtime slices with Microsoft's matching Objective-C bindings."""
from concurrent.futures import ThreadPoolExecutor
import hashlib
import json
from pathlib import Path
import shutil
import subprocess
import tarfile
from tempfile import TemporaryDirectory

ROOT = Path("ios/.build")
APPLE = Path("native/voice/apple")
SLICES = ("ios-arm64", "sim-arm64", "sim-x86_64")
ARCHIVE = "onnxruntime.framework.tar.xz"
VERSION = "1.30.0"
REVISION = "f2c39fe2f838cf35ce7da92824f5a5e3ee6e88a7"
NOTICES_SHA256 = "143764b952fdb1a7c69ce653bfba74a7744d6a8a573bfb73e235fba356c83de3"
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


def checked_manifest():
    # Check the inputs even when an XCFramework has been cached by CI.
    manifest = (APPLE / "SHA256SUMS").read_text(encoding="ascii")
    expected = []
    for name in SLICES:
        path = f"{name}/{ARCHIVE}"
        digest = hashlib.sha256((APPLE / path).read_bytes()).hexdigest()
        expected.append(f"{digest}  {path}")
    if sorted(manifest.splitlines()) != sorted(expected):
        raise ValueError("Check the three iOS ONNX Runtime archives against SHA256SUMS")
    return manifest


def unpack_framework(name, root):
    folder = root / name
    with tarfile.open(APPLE / name / ARCHIVE, "r:xz") as archive:
        archive.extractall(folder, filter="data")
    framework = folder / "onnxruntime.framework"
    subprocess.run(["xcrun", "lipo", framework / "onnxruntime", "-verify_arch", name.split("-")[1]], check=True)
    return framework


def install_c(output):
    with TemporaryDirectory() as temp:
        device, simulator, intel = [unpack_framework(name, Path(temp)) for name in SLICES]
        simulator_lib = simulator / "onnxruntime"
        subprocess.run(["xcrun", "lipo", "-create", simulator_lib, intel / "onnxruntime",
                        "-output", Path(temp) / "universal"], check=True)
        (Path(temp) / "universal").replace(simulator_lib)
        xcframework = output / "onnxruntime.xcframework"
        if xcframework.exists():
            shutil.rmtree(xcframework)
        subprocess.run(["xcrun", "xcodebuild", "-create-xcframework", "-framework", device,
                        "-framework", simulator, "-output", xcframework.resolve()], check=True)
        # The Objective-C bindings detect available execution providers by header.
        shutil.copytree(device / "Headers", output / "Headers", dirs_exist_ok=True)
    (output / "LICENSE").write_bytes(source_file("LICENSE"))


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
    manifest = checked_manifest()
    for name in SPEC_HASHES:
        native = name == "onnxruntime-c"
        output = ROOT / "voice" / name if native else ROOT / name
        marker = output / f".installed-{VERSION}-{REVISION}"
        stamp = manifest if native else ""
        if marker.exists() and marker.read_text(encoding="ascii") == stamp:
            continue
        marker.unlink(missing_ok=True)
        output.mkdir(parents=True, exist_ok=True)
        spec = specification(name)
        if native:
            install_c(output)
            spec.pop("weak_frameworks", None)  # No CoreML provider in the CPU-only build.
            spec["platforms"]["ios"] = "17.0"
        else:
            install_objc(output, spec)
        spec["source"] = {"git": "https://github.com/microsoft/onnxruntime.git", "commit": REVISION}
        (output / (name + ".podspec.json")).write_text(json.dumps(spec), encoding="utf-8")
        marker.write_text(stamp, encoding="ascii")

    # resources.py copies Android's notices on every run, even when both iOS pods are cached.
    install_notices(Path("ios/Resources"))


if __name__ == "__main__":
    main()
