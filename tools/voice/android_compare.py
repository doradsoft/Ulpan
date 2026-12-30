"""Run A/B probes in fresh processes on an explicitly selected Android device.

Requires SDK platform/build tools 36, NDK r27d, Java 21, adb and Python with onnx.
No permissions or access to the installed game. Run once for each supported ABI.
"""
import argparse
import hashlib
import io
import os
from pathlib import Path
import platform
import subprocess
import sys
import tarfile
from zipfile import ZipFile

import fixtures

sys.path.insert(0, str(Path(__file__).resolve().parents[2] / "android"))
import package_voice

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]

SDK = Path(os.environ["ANDROID_HOME"])
TOOLS = SDK / "build-tools/36.0.0"
JAR = SDK / "platforms/android-36/android.jar"
HOST = {"Windows": "windows", "Darwin": "darwin", "Linux": "linux"}[platform.system()]
LLVM = SDK / "ndk/27.3.13750724/toolchains/llvm/prebuilt" / (HOST + "-x86_64") / "bin"
TARGETS = {"arm64-v8a": "aarch64", "armeabi-v7a": "armv7a", "x86": "i686", "x86_64": "x86_64"}
PACKAGE = "games.ulpan.voiceprobe"


def run(*args):
    subprocess.run([str(a) for a in args], check=True)


def tool(name):
    if HOST == "windows":
        name += ".bat" if name in ("d8", "apksigner") else ".exe"
    return TOOLS / name


def build(folder, abi, stock, candidate):
    arch = TARGETS[abi]
    target = arch + "-linux-android" + ("eabi" if arch == "armv7a" else "") + "26"
    if hashlib.sha256(stock.read_bytes()).hexdigest() != package_voice.STOCK_SHA256:
        raise ValueError("Unexpected original AAR")
    with ZipFile(stock) as aar:
        for entry in aar.namelist():
            if entry.startswith("headers/"):
                aar.extract(entry, folder)
        classes = aar.extract("classes.jar", folder)
        jni = aar.read(f"jni/{abi}/libonnxruntime4j_jni.so")
        original = aar.read(f"jni/{abi}/libonnxruntime.so")
    fixtures.generate(folder)
    bridge = folder / "libprobe.so"
    run(LLVM / ("clang++.exe" if HOST == "windows" else "clang++"),
        "--target=" + target, "-std=c++17", "-O3", "-fPIC", "-shared", "-static-libstdc++",
        "-Wl,-z,max-page-size=16384", "-I", folder / "headers", HERE / "probe.cc", "-ldl", "-o", bridge)
    manifest = folder / "AndroidManifest.xml"
    manifest.write_text(f"""<manifest xmlns:android="http://schemas.android.com/apk/res/android"
      package="{PACKAGE}">
      <uses-sdk android:minSdkVersion="26" android:targetSdkVersion="36"/>
      <application android:debuggable="true" android:extractNativeLibs="true"/>
      <instrumentation android:name=".Probe" android:targetPackage="{PACKAGE}"/>
    </manifest>""", encoding="utf-8")
    raw = folder / "raw.apk"
    apk = folder / "probe.apk"
    run(tool("aapt2"), "link", "-I", JAR, "--manifest", manifest, "-o", raw)
    run("javac", "--release", 8, "-classpath", os.pathsep.join((str(JAR), classes)), "-d", folder, HERE / "Probe.java")
    run(tool("d8"), "--min-api", 26, "--lib", JAR, "--output", folder, classes,
        folder / "games/ulpan/voiceprobe/Probe.class")
    with ZipFile(raw, "a") as out:
        out.write(folder / "classes.dex", "classes.dex")
        out.write(bridge, f"lib/{abi}/libprobe.so")
        out.writestr(f"lib/{abi}/liboriginal.so", original)
        out.writestr(f"lib/{abi}/libonnxruntime.so", candidate)
        out.writestr(f"lib/{abi}/libonnxruntime4j_jni.so", jni)
        out.write(fixtures.ASSETS / "noa.onnx", "assets/noa.onnx")
        for name in ("fixtures.tsv", "seeded.onnx"):
            out.write(folder / name, "assets/" + name)
    run(tool("zipalign"), "-P", 16, "4", raw, apk)
    key = folder / "test.keystore"
    run("keytool", "-genkeypair", "-keyalg", "RSA", "-alias", "test", "-dname", "CN=VoiceProbe",
        "-validity", 2, "-keystore", key, "-storepass", "android", "-keypass", "android")
    run(tool("apksigner"), "sign", "--ks", key, "--ks-pass", "pass:android", apk)
    return apk


def measure(serial, abi, folder, apk, pairs, rounds):
    adb = ["adb", "-s", serial]
    shell = adb + ["shell"]

    def instrument(engine, *extras):
        run(*shell, "am", "force-stop", "--user", "0", PACKAGE)
        result = subprocess.check_output([
            *shell, "am", "instrument", "--user", "0", "-w", "-e", "engine", engine, *extras, PACKAGE + "/.Probe"
        ], text=True)
        if "INSTRUMENTATION_CODE: -1" not in result:
            raise RuntimeError(result)
        return result

    if abi not in subprocess.check_output([*shell, "getprop", "ro.product.cpu.abilist"], text=True).strip().split(","):
        raise ValueError(f"{serial} does not advertise {abi}")
    packages = subprocess.check_output([*shell, "pm", "list", "packages", "--user", "0", PACKAGE], text=True)
    if "package:" + PACKAGE in packages.splitlines():
        raise RuntimeError("Probe is already installed, refusing to replace it")
    run(*adb, "install", "--user", "0", "--abi", abi, apk)
    try:
        binding = instrument("binding", "-e", "abi", abi)
        if "INSTRUMENTATION_RESULT: binding=" not in binding:
            raise RuntimeError(binding)
        print(abi, binding.strip(), flush=True)
        for model in ("seeded", "noa"):
            order = ["original", "candidate"]
            for pair in range(pairs):
                for engine in order:
                    print(abi, model, pair, engine, flush=True)
                    instrument(engine, "-e", "model", model, "-e", "pair", str(pair), "-e", "count", str(rounds))
                order.reverse()
            blob = subprocess.check_output([*adb, "exec-out", "run-as", PACKAGE, "tar", "-cf", "-", "files/" + model])
            with tarfile.open(fileobj=io.BytesIO(blob)) as tar:
                tar.extractall(folder, filter="data")
            base = folder / "files" / model
            fixtures.compare(base / "original", base / "candidate", model == "seeded")
    finally:
        run(*adb, "uninstall", "--user", "0", PACKAGE)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("serial")
    parser.add_argument("abi", choices=TARGETS)
    parser.add_argument("aar", type=Path)
    parser.add_argument("output", type=Path)
    parser.add_argument("--pairs", type=int, default=6)
    parser.add_argument("--rounds", type=int, default=4)
    args = parser.parse_args()
    args.output.mkdir(parents=True, exist_ok=False)
    engines = dict(package_voice.engines(ROOT / "native/voice/android"))
    lib = engines[f"jni/{args.abi}/libonnxruntime.so"]
    probe = build(args.output.resolve(), args.abi, args.aar, lib)
    measure(args.serial, args.abi, args.output, probe, args.pairs, args.rounds)
