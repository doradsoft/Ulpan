import json
import tempfile
import unittest
import zipfile
from pathlib import Path

import heperek_font as font

REPO = "bible-on-site/al-heperek-font"


class HeperekFontTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        (self.root / "tools").mkdir()
        (self.root / "bold.ttf").write_bytes(b"old")
        (self.root / font.MANIFEST).write_text(json.dumps({
            "repository": REPO, "tag": "v1.0.2", "revision": "a", "archiveSha256": "b",
            "files": {"fonts/ttf/Bold.ttf": {"path": "bold.ttf", "sha256": font.sha256(b"old")}}}))

    def archive(self, tag="v1.1.0", listed=b"new"):
        path = self.root / font.archive_name(tag)
        with zipfile.ZipFile(path, "w") as bundle:
            bundle.writestr("fonts/ttf/Bold.ttf", b"new")
            bundle.writestr("../outside.ttf", b"new")
            bundle.writestr("manifest.json", json.dumps({
                "tag": tag, "sourceRepository": REPO, "family": font.FAMILY,
                "files": [{"file": "fonts/ttf/Bold.ttf", "sha256": font.sha256(listed)}]}))
        return path, font.sha256(path.read_bytes())

    def test_the_repository_holds_the_files_of_its_release(self):
        self.assertEqual(font.changed_files(font.ROOT), [])

    def test_only_a_newer_stable_release_is_installed(self):
        def release(tag, **changes):
            return {"tag_name": tag, "draft": False, "prerelease": False,
                    "assets": [{"name": font.archive_name(tag), "digest": "sha256:" + "0" * 64}], **changes}

        self.assertEqual(font.newer(release("v1.0.10"), "v1.0.2"), ("v1.0.10", "0" * 64))
        self.assertIsNone(font.newer(release("v1.0.2"), "v1.0.2"))
        self.assertIsNone(font.newer(release("v0.9.9"), "v1.0.2"))
        self.assertIsNone(font.newer(release("v2.0.0", prerelease=True), "v1.0.2"))
        with self.assertRaises(SystemExit):
            font.newer(release("v2.0.0", assets=[]), "v1.0.2")
        with self.assertRaises(SystemExit):
            font.newer(release("v2.0.0-beta"), "v1.0.2")

    def test_a_verified_release_replaces_the_files_and_the_record(self):
        archive, digest = self.archive()
        font.install(self.root, archive, "v1.1.0", digest, "c")
        self.assertEqual((self.root / "bold.ttf").read_bytes(), b"new")
        self.assertFalse((self.root.parent / "outside.ttf").exists())
        self.assertEqual(font.read_manifest(self.root)["tag"], "v1.1.0")
        self.assertEqual(font.changed_files(self.root), [])

    def test_a_mismatch_leaves_the_installed_font_alone(self):
        archive, digest = self.archive(listed=b"tampered")
        for expected in (digest, "0" * 64):
            with self.assertRaises(SystemExit):
                font.install(self.root, archive, "v1.1.0", expected, "c")
        archive, digest = self.archive()
        with self.assertRaises(SystemExit):
            font.install(self.root, archive, "v1.2.0", digest, "c")
        self.assertEqual((self.root / "bold.ttf").read_bytes(), b"old")
        self.assertEqual(font.read_manifest(self.root)["tag"], "v1.0.2")


if __name__ == "__main__":
    unittest.main()
