"""Keep the pinned Android AAR intact except for the four ONNX Runtime engines."""

import hashlib
import lzma
import struct
import sys
from pathlib import Path
from zipfile import ZipFile, ZipInfo

# Microsoft onnxruntime-android 1.23.2 from Maven Central, including the JNI bridge.
STOCK_SHA256 = "82048d1f462218adae4ba76477089ab0ba76093d84f733540066db1a8ba6b827"
ENGINE = "libonnxruntime.so"
# ELF class and e_machine for each supported ABI.
ABIS = {"armeabi-v7a": (1, 40), "arm64-v8a": (2, 183), "x86": (1, 3), "x86_64": (2, 62)}


def check_engine(abi, data):
    """Verify the ABI and 16 KiB page support before packaging for direct APK loading."""
    elf_class, machine = ABIS[abi]
    if data[:6] != b"\x7fELF" + bytes([elf_class, 1]) or struct.unpack_from("<HH", data, 16) != (3, machine):
        raise ValueError(f"{abi}: expected a little-endian shared library for this ABI")
    # Extract p_type, p_offset, p_vaddr and p_align from each ELF program header.
    if elf_class == 2:
        offset = struct.unpack_from("<Q", data, 32)[0]
        size, count = struct.unpack_from("<HH", data, 54)
        fmt = "<I4xQQ24xQ"
    else:
        offset = struct.unpack_from("<I", data, 28)[0]
        size, count = struct.unpack_from("<HH", data, 42)
        fmt = "<III16xI"
    loads = 0
    for i in range(count):
        kind, file_offset, address, alignment = struct.unpack_from(fmt, data, offset + size * i)
        if kind == 1:  # PT_LOAD
            loads += 1
            if alignment < 16384 or (file_offset - address) % 16384:
                raise ValueError(f"{abi}: LOAD segment incompatible with 16 KiB pages")
    if not loads:
        raise ValueError(f"{abi}: no LOAD segments")


def engines(root):
    expected = {f"{abi}/{ENGINE}.xz" for abi in ABIS}
    rows = (root / "SHA256SUMS").read_text(encoding="ascii").splitlines()
    hashes = {path: digest for digest, path in (row.split() for row in rows)}
    if len(rows) != len(expected) or hashes.keys() != expected:
        raise ValueError("SHA256SUMS must list one ONNX Runtime archive per Android ABI")
    for abi in ABIS:
        name = f"{abi}/{ENGINE}.xz"
        archive = (root / name).read_bytes()
        if hashlib.sha256(archive).hexdigest() != hashes[name]:
            raise ValueError(f"{name}: SHA-256 mismatch")
        data = lzma.decompress(archive, format=lzma.FORMAT_XZ)
        check_engine(abi, data)
        yield f"jni/{abi}/{ENGINE}", data


def package(root, output, stock):
    if hashlib.sha256(stock.read_bytes()).hexdigest() != STOCK_SHA256:
        raise ValueError("Unexpected Microsoft ONNX Runtime AAR")
    replacements = dict(engines(root))
    output.parent.mkdir(parents=True, exist_ok=True)
    with ZipFile(stock) as source, ZipFile(output, "w") as target:
        for name in source.namelist():
            data = replacements[name] if name in replacements else source.read(name)
            # A fixed timestamp keeps the intermediate AAR reproducible.
            target.writestr(ZipInfo(name), data)


if __name__ == "__main__":
    package(*map(Path, sys.argv[1:]))
