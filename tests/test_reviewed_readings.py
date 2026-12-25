"""Protect review fixtures even when the Android build is skipped."""

import json
import subprocess
import sys
import unittest
from pathlib import Path
from urllib.parse import urlsplit

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "app/src/main/assets"


class ReviewedReadings(unittest.TestCase):
    def test_reviewed_passages_and_mutations(self):
        subprocess.run(
            [sys.executable, str(ROOT / "scripts/verify_wisdom.py"), "--self-test"],
            check=True,
            cwd=ROOT,
        )

    def test_reviewed_mornings(self):
        hosts = {
            "NASA": "science.nasa.gov",
            "UNESCO": ("ich.unesco.org", "www.unesco.org"),
            "BirdWatch Ireland": "birdwatchireland.ie",
            "IUCN": "iucn.org",
            "ESA": "www.cosmos.esa.int",
        }
        stories = json.loads((ASSETS / "mornings.json").read_text(encoding="utf-8"))
        self.assertEqual(
            [f"2027-01-0{i}" for i in range(1, 8)], [s["date"] for s in stories]
        )
        self.assertEqual(7, len({s["id"] for s in stories}))
        for story in stories:
            url = urlsplit(story["url"])
            self.assertEqual("https", url.scheme)
            host = hosts[story["source"]]
            self.assertIn(url.netloc, host if isinstance(host, tuple) else (host,))
            self.assertNotIn("quote", story)
            self.assertIn(story["interest"], ("people", "science", "nature"))
