"""Check the files Kiosk reads before installation. Run with unittest discover."""
import json
from pathlib import Path
import re
import unittest

ROOT = Path(__file__).resolve().parents[1]
README = (ROOT / "README.md").read_text()
MANIFEST = json.loads((ROOT / "kiosk-satellite-plugin.json").read_text())


class ReleaseTest(unittest.TestCase):
    def test_installation(self):
        self.assertLessEqual(len(README.encode()), 128 * 1024)
        self.assertIn("## Installation", README)
        self.assertIn("[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)]"
                      "(https://kiosksatellite.com/redirect/plugin/?repository=potseeslc/ks-stream-player)", README)
        self.assertIn(MANIFEST["minAppVersion"], README)
        if "-beta." in MANIFEST["version"]:
            package = f"{MANIFEST['id']}-{MANIFEST['version']}.zip"
            self.assertIn(package, README)
            self.assertIn(package + ".sha256", (ROOT / "docs/BETA.md").read_text())
        else:
            self.assertNotIn("Private beta", README)
            self.assertNotIn("all rights reserved", MANIFEST["license"].lower())
            self.assertNotIn("no license for redistribution", (ROOT / "LICENSE").read_text().lower())

    def test_local_links(self):
        for page in [ROOT / "README.md", *sorted((ROOT / "docs").glob("*.md"))]:
            for link in re.findall(r"\]\(([^)]+)\)", page.read_text()):
                if "://" in link:
                    continue
                path, _, anchor = link.partition("#")
                target = page.parent / path if path else page
                with self.subTest(page=page.name, link=link):
                    self.assertTrue(target.is_file())
                    if anchor:
                        headings = re.findall(r"^#+ (.+)$", target.read_text(), re.M)
                        self.assertIn(anchor, [re.sub(r"[^\w -]", "", h.lower()).replace(" ", "-")
                                               for h in headings])
