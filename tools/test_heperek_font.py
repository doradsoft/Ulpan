import json
import tempfile
import unittest
from pathlib import Path

import heperek_font as font


class HeperekFontTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        (self.root / "tools").mkdir()
        files = {}
        for name in ("Bold.ttf", font.LICENSE):
            (self.root / name).write_bytes(b"old")
            files[name] = {"path": name, "sha256": font.sha256(b"old")}
        (self.root / font.MANIFEST).write_text(json.dumps(
            {"repository": "owner/name", "tag": "v1.0.2", "revision": "a", "files": files}))

    def source(self, tag="v1.0.10", listed=b"new", family=font.FAMILY):
        """The files of Bible On Site, by path."""
        return {
            font.SOURCE_MANIFEST: json.dumps({
                "family": family, "tag": tag, "sourceRevision": "c",
                "files": [{"file": "Bold.ttf", "sha256": font.sha256(listed)},
                          {"file": "../outside.ttf", "sha256": font.sha256(b"new")}]}).encode(),
            f"{font.SOURCE_FILES}/Bold.ttf": b"new",
            f"{font.SOURCE_FILES}/{font.LICENSE}": b"new terms",
        }.__getitem__

    def assert_untouched(self):
        self.assertEqual((self.root / "Bold.ttf").read_bytes(), b"old")
        self.assertEqual((self.root / font.LICENSE).read_bytes(), b"old")
        self.assertEqual(font.read_manifest(self.root)["tag"], "v1.0.2")

    def test_the_repository_holds_the_files_of_its_release(self):
        self.assertEqual(font.changed_files(font.ROOT), [])

    def test_a_newer_release_replaces_the_files_and_the_record(self):
        self.assertEqual(font.install(self.root, self.source()), "v1.0.10")
        self.assertEqual((self.root / "Bold.ttf").read_bytes(), b"new")
        self.assertEqual((self.root / font.LICENSE).read_bytes(), b"new terms")
        self.assertFalse((self.root.parent / "outside.ttf").exists())
        self.assertEqual(font.read_manifest(self.root)["revision"], "c")
        self.assertEqual(font.changed_files(self.root), [])

    def test_the_same_or_an_older_release_changes_nothing(self):
        for tag in ("v1.0.2", "v0.9.9"):
            self.assertIsNone(font.install(self.root, self.source(tag)))
        self.assert_untouched()

    def test_an_unexpected_release_is_refused(self):
        for source in (self.source(listed=b"tampered"), self.source("v2.0.0-beta"), self.source(family="Other")):
            with self.assertRaises(SystemExit):
                font.install(self.root, source)
        self.assert_untouched()


if __name__ == "__main__":
    unittest.main()
