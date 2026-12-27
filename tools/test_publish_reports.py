import json
import subprocess
import tempfile
import unittest
from pathlib import Path

from publish_reports import BRANCH, publish


class PublishReportsTest(unittest.TestCase):
    def test_platforms_keep_each_others_reports_and_share_a_total(self):
        with tempfile.TemporaryDirectory() as temporary:
            root = Path(temporary)
            remote = root / "remote.git"
            subprocess.run(["git", "init", "--quiet", "--bare", remote], check=True)

            def add(folder, hit, count):
                source = root / "source"
                source.mkdir(exist_ok=True)
                (source / "lcov.info").write_text(f"SF:x\nLF:{count}\nLH:{hit}\nend_of_record\n")
                publish(source, folder, str(remote), "Coverage")

            def message(name):
                text = subprocess.check_output(
                    ["git", "-C", remote, "show", f"{BRANCH}:badges/coverage-{name}.json"], text=True)
                return json.loads(text)["message"]

            add(".", 9, 10)
            add("ios", 30, 40)
            add("web", 21, 50)
            self.assertEqual(["90.0%", "75.0%", "42.0%", "60.0%"],
                             [message(name) for name in ("android", "ios", "web", "all")])
            add(".", 10, 10)
            self.assertEqual(["100.0%", "75.0%", "61.0%"], [message(name) for name in ("android", "ios", "all")])


if __name__ == "__main__":
    unittest.main()
