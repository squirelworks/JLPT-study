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
DATA = ROOT / "data"
sys.path.insert(0, str(ROOT / "tools"))

from check_disclaimer import scan
from check_errata import check as check_errata
from check_grammar_names import check as check_names
from jlptbuild import PDF_INTRO, build_tree, check_grammar_json, csv_html, html_document, validate_tree


class GrammarTests(unittest.TestCase):
    def test_repository_names_and_disclaimer(self):
        self.assertEqual(check_names(DATA), [])
        self.assertEqual(scan(ROOT), [])

    def test_errata_rows_match_the_entry_numbers(self):
        self.assertEqual(check_errata(DATA), [])

    def test_errata_check_flags_a_wrong_headword_or_number(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "N5" / "vocabulary").mkdir(parents=True)
            (root / "N5" / "vocabulary" / "vocabulary.csv").write_text(
                "no,vocab,reading,explainer\n1,学生,がくせい,x\n2,水,みず,x\n", encoding="utf-8"
            )
            (root / "errata").mkdir()
            header = "row\theadword\tcolumn\tcategory\ttanos_value\trepo_value\tnote\tstatus\n"
            good = "-\t(summary)\tvocab\tother\t\t\tn\tfilled-by-us\n2\t水\treading\ttypo\ta\tみず\tn\tas-published\n"
            (root / "errata" / "N5-vocabulary.tsv").write_text(header + good, encoding="utf-8")
            self.assertEqual(check_errata(root), [])
            bad = good + "1\t水\treading\ttypo\ta\tがくせい\tn\tas-published\n3\t水\treading\ttypo\ta\tみず\tn\tas-published\n"
            (root / "errata" / "N5-vocabulary.tsv").write_text(header + bad, encoding="utf-8")
            errors = check_errata(root)
            self.assertEqual(len(errors), 2, errors)

    def test_errata_content_checks(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            (root / "N5" / "vocabulary" / "english").mkdir(parents=True)
            text = "no,vocab,reading,explainer\n1,学生,がくせい,x\n2,水,みず,water\n"
            (root / "N5" / "vocabulary" / "vocabulary.csv").write_text(text, encoding="utf-8")
            (root / "N5" / "vocabulary" / "english" / "vocabulary.csv").write_text(text, encoding="utf-8")
            (root / "errata").mkdir()
            header = "row\theadword\tcolumn\tcategory\ttanos_value\trepo_value\tnote\tstatus\n"
            good = "2\t水\texplainer\ttypo\twater\twater\tn\tas-published\n"
            path = root / "errata" / "N5-vocabulary.tsv"
            path.write_text(header + good, encoding="utf-8")
            self.assertEqual(check_errata(root), [])
            for bad, count in (
                (good.replace("typo", "oops"), 1),  # unknown category
                (good.replace("explainer", "gloss"), 1),  # unknown column
                (good + good, 1),  # duplicate row
                (good.replace("\twater\tn", "\twaterr\tn"), 1),  # repo_value differs from the data
            ):
                path.write_text(header + bad, encoding="utf-8")
                self.assertEqual(len(check_errata(root)), count, bad)

    def test_errata_summary_is_up_to_date(self):
        from build_errata_summary import build

        self.assertEqual(build(DATA), (DATA / "errata" / "summary.tsv").read_text(encoding="utf-8"))

    def test_table_layout_fonts_and_page_furniture(self):
        fixtures = ROOT / "tests" / "fixtures"
        for lang in ("english", "arabic", "chinese"):
            html = csv_html(fixtures, "N5", lang, "kanji")
            if html is None:
                continue
            self.assertIn("<colgroup>", html)
            # Japanese cells are tagged as Japanese so the Chinese and Korean PDFs use the Japanese font
            self.assertIn('<bdi dir="ltr" lang="ja">', html)
            # the English cover sentence stays left to right inside the right-to-left Arabic PDF
            self.assertIn('<p class="intro" dir="ltr" lang="en">', html)
            self.assertIn("counter(page)", html)
            self.assertIn("string(doctitle)", html)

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
                ("chinese-traditional", "禮貌"),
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

    def test_traditional_chinese_uses_the_taiwan_font(self):
        html = html_document("標題", "<p>文</p>", "chinese-traditional")
        self.assertIn("Noto Sans CJK TC", html)
        self.assertIn('lang="zh-Hant-TW"', html)
        self.assertIn('dir="ltr"', html)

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
                    ("kanji", ["no", "kanji", "on-yomi", "kun-yomi", "explainer"], ["1", "日", "ニチ", "ひ", "x"]),
                    ("vocabulary", ["no", "vocab", "reading", "explainer"], ["1", "水", "みず", "x"]),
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
                        "chinese-traditional",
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
            target.write_text("no,vocab,reading,explainer\n1,水,みずず,other\n", encoding="utf-8")
            bad = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertNotEqual(bad.returncode, 0)
            self.assertIn("differ", bad.stdout + bad.stderr)

    def test_csv_validator_checks_entry_numbers(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            for level in ("N5", "N4", "N3", "N2", "N1"):
                shutil.copytree(ROOT / "tests" / "fixtures" / "N5", root / level, ignore=shutil.ignore_patterns("grammar"))
            script = ROOT / "tools" / "validate_csv.py"
            master = root / "N5" / "vocabulary" / "vocabulary.csv"
            english = root / "N5" / "vocabulary" / "english" / "vocabulary.csv"
            original = master.read_text(encoding="utf-8")
            english_original = english.read_text(encoding="utf-8")
            lines = original.splitlines()
            self.assertGreaterEqual(len(lines), 3, "fixture needs at least two rows")
            self.assertTrue(lines[1].startswith("1,") and lines[2].startswith("2,"))

            # A master whose numbers skip is rejected.
            master.write_text("\n".join([lines[0], "1," + lines[1].split(",", 1)[1], "3," + lines[2].split(",", 1)[1], *lines[3:]]) + "\n", encoding="utf-8")
            bad = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertNotEqual(bad.returncode, 0)
            self.assertIn("expected 2", bad.stdout + bad.stderr)
            master.write_text(original, encoding="utf-8")

            # A language copy that numbers a row differently from the master is rejected.
            copy_lines = english_original.splitlines()
            copy_lines[1] = "7," + copy_lines[1].split(",", 1)[1]
            english.write_text("\n".join(copy_lines) + "\n", encoding="utf-8")
            bad = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertNotEqual(bad.returncode, 0)
            self.assertIn("no is '7'", bad.stdout + bad.stderr)
            english.write_text(english_original, encoding="utf-8")

            good = subprocess.run([sys.executable, str(script), str(root)], capture_output=True, text=True)
            self.assertEqual(good.returncode, 0, good.stdout + good.stderr)

    def test_fixtures_are_numbered_and_pass_the_package_validator(self):
        errors, _warnings = validate_tree(ROOT / "tests" / "fixtures", strict=True)
        self.assertEqual(errors, [])

    def test_pdf_tables_show_the_entry_number(self):
        from jlptbuild import csv_html

        html = csv_html(ROOT / "tests" / "fixtures", "N5", "english", "kanji")
        self.assertIn('<th class="no">#</th>', html)
        # Entry 1 carries marks in the fixture errata (see tests/test_errata_marks.py); entry 2 none.
        self.assertIn('<td class="no"><bdi dir="ltr">1*\u2020</bdi></td>', html)
        self.assertIn('<td class="no"><bdi dir="ltr">2</bdi></td>', html)
        vocab = csv_html(ROOT / "tests" / "fixtures", "N5", "arabic", "vocabulary")
        self.assertIn('<td class="no"><bdi dir="ltr">1\u2020</bdi></td>', vocab)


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
        "chinese-traditional": "Traditional Chinese (Taiwan)",
    }[lang]


def pdf_text(path: Path) -> str:
    from pypdf import PdfReader

    return "\n".join(page.extract_text() or "" for page in PdfReader(str(path)).pages)


def flat(text: str) -> str:
    return " ".join(text.split())


if __name__ == "__main__":
    unittest.main()
