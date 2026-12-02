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
from jlptbuild import LANGUAGES, LEVELS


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
            self.assertIn(f"N5-grammar-{lang}.pdf", text)
            self.assertIn(f"JLPT-study-{lang}.zip", text)

    def test_release_command_marks_only_japanese_latest(self):
        folder = Path("/tmp/x")
        self.assertTrue(make_release.release_command("japanese", "v1", folder).endswith("--latest"))
        self.assertTrue(make_release.release_command("english", "v1", folder).endswith("--latest=false"))

    def test_asset_names_are_plain_ascii_without_spaces_or_parentheses(self):
        import re

        for lang in LANGUAGES:
            names = [make_release.release_zip_name(lang)] + [
                make_release.release_pdf_name(level, section, lang)
                for level in LEVELS
                for section in ("grammar", "kanji", "vocabulary")
            ]
            for name in names:
                self.assertRegex(name, r"\A[A-Za-z0-9._-]+\Z", name)
            self.assertEqual(len(set(names)), 16, lang)
        self.assertEqual(
            make_release.release_pdf_name("N5", "grammar", "chinese-traditional"), "N5-grammar-chinese-traditional.pdf"
        )
        command = make_release.release_command("chinese-traditional", "v1", Path("/tmp/x"))
        self.assertIn("/tmp/x/JLPT-study-chinese-traditional.zip", command)
        self.assertNotIn("(", command.split("--title")[0])
        self.assertIn("Traditional Chinese (Taiwan)", command.split("--title")[1])  # display name stays in the title

    def test_attribution_and_notes_carry_the_licence_wording(self):
        from jlptbuild import GLOSS_NOTE, OUR_LICENCE, SOURCE_CREDIT, attribution_text

        for text in (
            attribution_text("english", release=True),
            make_release.notes_text("english", "v1", ROOT / "data", "2026-01-01"),
            (ROOT / "README.md").read_text(encoding="utf-8").replace("[", "").replace("]", ""),
            (ROOT / "LICENSE").read_text(encoding="utf-8"),
        ):
            self.assertIn("Jonathan Waller", text)
            self.assertIn("Use my data!", text)
            self.assertIn("web.archive.org/web/20111014034403", text)
        for text in (attribution_text("english", release=True), (ROOT / "LICENSE").read_text(encoding="utf-8")):
            for sentence in (SOURCE_CREDIT, GLOSS_NOTE, OUR_LICENCE):
                self.assertIn(sentence, text)

    def test_output_inside_the_repository_is_refused(self):
        self.assertEqual(make_release.main(["english", "--output", str(ROOT / "dist")]), 2)

    def test_release_texts_do_not_repeat_the_project_notice(self):
        self.assertEqual(scan(ROOT), [])
        from jlptbuild import attribution_text

        self.assertNotIn("official", attribution_text("english", release=True).lower())


if __name__ == "__main__":
    unittest.main()
