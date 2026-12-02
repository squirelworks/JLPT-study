#!/usr/bin/env python3
"""Checks for tools/make_release.py that do not build PDFs."""

from __future__ import annotations

import sys
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

import make_release
from check_disclaimer import scan
from jlptbuild import LANGUAGES


class ReleaseTests(unittest.TestCase):
    def test_japanese_is_published_last_and_every_language_is_listed(self):
        self.assertEqual(make_release.PUBLISH_ORDER[-1], "japanese")
        self.assertEqual(sorted(make_release.PUBLISH_ORDER), sorted(LANGUAGES))

    def test_notes_are_filled_in_for_every_language(self):
        for lang in LANGUAGES:
            text = make_release.notes_text(lang, "v1", ROOT / "data", "2026-01-01")
            self.assertNotIn("$", text, lang)
            self.assertTrue(text.startswith("# JLPT study"), lang)
            self.assertIn(make_release.tag_for("v1", lang), text)
            self.assertIn(f"N5-ぶんぽう-{make_release.LANG_LABEL[lang]}.pdf", text)

    def test_release_command_marks_only_japanese_latest(self):
        folder = Path("/tmp/x")
        self.assertTrue(make_release.release_command("japanese", "v1", folder).endswith("--latest"))
        self.assertTrue(make_release.release_command("english", "v1", folder).endswith("--latest=false"))

    def test_output_inside_the_repository_is_refused(self):
        self.assertEqual(make_release.main(["english", "--output", str(ROOT / "dist")]), 2)

    def test_release_texts_do_not_repeat_the_project_notice(self):
        self.assertEqual(scan(ROOT), [])
        from jlptbuild import attribution_text

        self.assertNotIn("official", attribution_text("english", release=True).lower())


if __name__ == "__main__":
    unittest.main()
