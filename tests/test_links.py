#!/usr/bin/env python3
"""The Markdown link checker finds broken links and bad anchors, and the repository has none."""

from __future__ import annotations

import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

from check_links import check


class LinkTests(unittest.TestCase):
    def test_repository_links_resolve(self):
        self.assertEqual(check(ROOT), [])

    def test_broken_links_and_anchors_are_found(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "a.md").write_text(
                "# Top\n\n[ok](b.md#second-part) [gone](c.md) [bad](b.md#nope) [web](https://example.com/x.md)\n"
                "`[code](nothing.md)`\n\n```\n[block](nothing.md)\n```\n",
                encoding="utf-8",
            )
            (root / "b.md").write_text("# B\n\n## Second part\n", encoding="utf-8")
            errors = check(root)
            self.assertEqual(len(errors), 2, errors)


if __name__ == "__main__":
    unittest.main()
