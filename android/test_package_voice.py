"""Run with :app:testVoicePackaging against the real Microsoft and generated AARs."""

import hashlib
import lzma
import struct
import sys
import tempfile
import unittest
from pathlib import Path
from zipfile import ZipFile

from package_voice import ABIS, ENGINE, check_engine, engines


class VoicePackagingTest(unittest.TestCase):
    def test_only_the_four_engines_change(self):
        with ZipFile(stock) as source, ZipFile(output) as packaged:
            self.assertEqual(source.namelist(), packaged.namelist())
            changed = {name for name in source.namelist() if source.read(name) != packaged.read(name)}
            self.assertEqual(changed, {f"jni/{abi}/{ENGINE}" for abi in ABIS})
            for abi in ABIS:
                data = lzma.decompress((root / abi / f"{ENGINE}.xz").read_bytes())
                self.assertEqual(hashlib.sha256(data).digest(),
                                 hashlib.sha256(packaged.read(f"jni/{abi}/{ENGINE}")).digest())

    def test_incomplete_manifest_and_tampered_archive_are_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            manifest = Path(tmp) / "SHA256SUMS"
            rows = (root / "SHA256SUMS").read_text(encoding="ascii").splitlines()
            manifest.write_text("\n".join(rows[1:]), encoding="ascii")
            with self.assertRaisesRegex(ValueError, "one ONNX Runtime"):
                dict(engines(manifest.parent))
            manifest.write_text("\n".join(rows), encoding="ascii")
            path = manifest.parent / next(iter(ABIS)) / f"{ENGINE}.xz"
            path.parent.mkdir()
            path.write_bytes(b"damaged")
            with self.assertRaisesRegex(ValueError, "SHA-256 mismatch"):
                dict(engines(manifest.parent))

    def test_swapped_abi_and_4k_load_alignment_are_rejected(self):
        with ZipFile(output) as packaged:
            data = bytearray(packaged.read(f"jni/arm64-v8a/{ENGINE}"))
        with self.assertRaisesRegex(ValueError, "ABI"):
            check_engine("x86_64", data)
        offset = struct.unpack_from("<Q", data, 32)[0]
        size, count = struct.unpack_from("<HH", data, 54)
        for start in range(offset, offset + size * count, size):
            if struct.unpack_from("<I", data, start)[0] == 1:
                struct.pack_into("<Q", data, start + 48, 4096)
                break
        with self.assertRaisesRegex(ValueError, "16 KiB"):
            check_engine("arm64-v8a", data)


if __name__ == "__main__":
    root, output, stock = map(Path, sys.argv[1:])
    unittest.main(argv=sys.argv[:1])
