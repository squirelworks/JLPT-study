#!/usr/bin/env python3
"""Checks for grammar JSON, CSV language copies, the disclaimer and PDFs."""

from __future__ import annotations

import csv
import json
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
sys.path.insert(0, str(ROOT / "tools"))

from check_disclaimer import scan
from check_grammar_names import check as check_names
from jlptbuild import PDF_INTRO, build_tree, check_grammar_json, html_document


class GrammarTests(unittest.TestCase):
    def test_repository_names_and_disclaimer(self):
        self.assertEqual(check_names(ROOT), [])
        self.assertEqual(scan(ROOT), [])

    def test_fixture_grammar_matches_schema_and_master(self):
        self.assertEqual(check_grammar_json(ROOT / "tests" / "fixtures"), [])

    def test_placeholder_slug_is_rejected(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            folder = root / "N5" / "grammar"
            folder.mkdir(parents=True)
            (folder / "01-it" / "em.md").parent.mkdir(parents=True)
            bad = folder / ("01-" + "item" + ".md")
            bad.write_text("x", encoding="utf-8")
            errors = check_names(root)
            self.assertTrue(any("filename" in error for error in errors))

    def test_pdfs_cover_scripts_once(self):
        with tempfile.TemporaryDirectory() as tmp:
            output = Path(tmp)
            result = build_tree(
                ROOT / "tests" / "fixtures",
                output,
                bundle=True,
                strict=True,
            )
            self.assertEqual(result.errors, [])
            from pypdf import PdfReader

            english = output / "english" / "N5-ぶんぽう-English.pdf"
            self.assertTrue(english.is_file())
            for lang, snippet in (
                ("japanese", "丁寧"),
                ("english", "Polite"),
                ("chinese", "礼貌"),
                ("korean", "정중"),
                ("german", "Höflich"),
                ("latin", "urbana"),
                ("russian", "Вежлив"),
                ("vietnamese", "lịch sự"),
                ("greek", "Ευγεν"),
                ("hindi", "विनम्र"),
                ("arabic", "مؤدب"),
                ("kazakh", "Сыпайы"),
                ("mongolian", "Эелдэг"),
            ):
                path = output / lang / f"N5-ぶんぽう-{lang_label(lang)}.pdf"
                text = flat(pdf_text(path))
                self.assertEqual(text.count(PDF_INTRO), 1, lang)
                self.assertIn(snippet, text)
                self.assertIn("です", text)
            kanji = flat(pdf_text(output / "korean" / "N5-かんじ-Korean.pdf"))
            self.assertEqual(kanji.count(PDF_INTRO), 1)
            self.assertIn("날", kanji)
            self.assertNotIn("目次", kanji)
            latin_kanji = flat(pdf_text(output / "latin" / "N5-かんじ-Latin.pdf"))
            self.assertIn("diēs", latin_kanji)
            german = flat(pdf_text(output / "german" / "N5-かんじ-German.pdf"))
            self.assertIn("für", german)
            archive = output / "english.zip"
            self.assertTrue(archive.is_file())

    def test_arabic_document_is_right_to_left(self):
        arabic = html_document("عنوان", "<p>نص</p>", "arabic")
        russian = html_document("Заголовок", "<p>текст</p>", "russian")
        self.assertIn('dir="rtl"', arabic)
        self.assertIn("Noto Sans Arabic", arabic)
        self.assertIn('dir="ltr"', russian)
        self.assertNotIn('dir="rtl"', russian)

    def test_csv_validator_flags_a_changed_reading(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for level in ("N5", "N4", "N3", "N2", "N1"):
                for section, header, row in (
                    ("kanji", ["kanji", "on-yomi", "kun-yomi", "explainer"], ["日", "ニチ", "ひ", "x"]),
                    ("vocabulary", ["vocab", "reading", "explainer"], ["水", "みず", "x"]),
                ):
                    for lang in (
                        None,
                        "english",
                        "chinese",
                        "korean",
                        "german",
                        "latin",
                        "russian",
                        "vietnamese",
                        "greek",
                        "hindi",
                        "arabic",
                        "kazakh",
                        "mongolian",
                    ):
                        folder = root / level / section if lang is None else root / level / section / lang
                        folder.mkdir(parents=True, exist_ok=True)
                        with (folder / f"{section}.csv").open("w", encoding="utf-8", newline="") as handle:
                            writer = csv.writer(handle, lineterminator="\n")
                            writer.writerow(header)
                            writer.writerow(row)
            script = ROOT / "tools" / "validate_csv.py"
            ok = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertEqual(ok.returncode, 0, ok.stdout + ok.stderr)
            target = root / "N5" / "vocabulary" / "english" / "vocabulary.csv"
            target.write_text("vocab,reading,explainer\n水,みずず,other\n", encoding="utf-8")
            bad = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertNotEqual(bad.returncode, 0)
            self.assertIn("differ", bad.stdout + bad.stderr)


def lang_label(lang: str) -> str:
    return {
        "japanese": "Japanese",
        "english": "English",
        "chinese": "Chinese",
        "korean": "Korean",
        "german": "German",
        "latin": "Latin",
        "russian": "Russian",
        "vietnamese": "Vietnamese",
        "greek": "Greek",
        "hindi": "Hindi",
        "arabic": "Arabic",
        "kazakh": "Kazakh",
        "mongolian": "Mongolian",
    }[lang]


def pdf_text(path: Path) -> str:
    from pypdf import PdfReader

    return "\n".join(page.extract_text() or "" for page in PdfReader(str(path)).pages)


def flat(text: str) -> str:
    return " ".join(text.split())


if __name__ == "__main__":
    unittest.main()
