#!/usr/bin/env python3
"""Marks in the PDF number column, computed from the errata files."""

from __future__ import annotations

import shutil
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
DATA = ROOT / "data"
FIXTURES = ROOT / "tests" / "fixtures"
sys.path.insert(0, str(ROOT / "tools"))

from check_errata import check as check_errata
from errata_marks import (
    FILLED,
    OWN_TRANSLATION,
    STAR,
    TRANSLATION,
    ErrataMarks,
    check_structure,
    read_tsv,
)
from jlptbuild import ERRATA_URL, LANG_FOLDERS, LANGUAGES, LEGEND, NUMBER_FONT, csv_html, html_document

HEADER = "row\theadword\tcolumn\tcategory\ttanos_value\trepo_value\tnote\tstatus\n"


class FixtureMarkTests(unittest.TestCase):
    def test_source_marks_apply_to_every_language(self):
        marks = ErrataMarks(FIXTURES)
        # 日: an as-published row and a filled-by-us row. 人: only a line-wrap join, no mark.
        for lang in ("japanese", "english", "russian", "arabic"):
            self.assertEqual(marks.marks("N5", "kanji", lang), {"1": STAR + FILLED}, lang)

    def test_kana_only_convention_and_summary_lines_get_no_dagger(self):
        marks = ErrataMarks(FIXTURES)
        # 水: kana-only convention row (no mark) plus a reviewer note (*). The "-" line is ignored.
        self.assertEqual(marks.marks("N5", "vocabulary", "english"), {"1": FILLED, "2": STAR})

    def test_translation_marks_only_in_that_language(self):
        marks = ErrataMarks(FIXTURES)
        self.assertEqual(
            marks.marks("N5", "vocabulary", "russian"),
            {"1": FILLED + TRANSLATION, "2": STAR + TRANSLATION},
        )
        self.assertNotIn(TRANSLATION, "".join(marks.marks("N5", "vocabulary", "german").values()))
        # The grammar row of the fixture notes is not turned into a mark.
        self.assertEqual(marks.marks("N5", "grammar", "russian"), {})

    def test_legend_marks_follow_the_language(self):
        marks = ErrataMarks(FIXTURES)
        self.assertEqual(marks.legend_marks("english"), STAR + FILLED)
        self.assertEqual(marks.legend_marks("russian"), STAR + FILLED + TRANSLATION)

    def test_traditional_chinese_conversion_notes_give_no_double_dagger(self):
        # translation-notes-chinese-traditional.tsv logs orthography and wording choices, not wrong
        # Tanos English glosses, so the number column must not claim the latter.
        marks = ErrataMarks(DATA)
        for level in ("N5", "N4", "N3", "N2", "N1"):
            for section in ("kanji", "vocabulary"):
                self.assertNotIn(TRANSLATION, "".join(marks.marks(level, section, "chinese-traditional").values()))
        self.assertEqual(marks.legend_marks("chinese-traditional"), STAR + FILLED)
        self.assertEqual(marks.legend_marks("chinese"), STAR + FILLED + TRANSLATION)

    def test_no_errata_folder_means_no_marks(self):
        with tempfile.TemporaryDirectory() as tmp:
            marks = ErrataMarks(Path(tmp))
            self.assertEqual(marks.marks("N5", "kanji", "english"), {})

    def test_own_translation_error_mark_is_reserved(self):
        marks = ErrataMarks(DATA)
        for level in ("N5", "N4", "N3", "N2", "N1"):
            for section in ("kanji", "vocabulary"):
                for lang in LANGUAGES:
                    self.assertNotIn(OWN_TRANSLATION, "".join(marks.marks(level, section, lang).values()))
        self.assertNotIn(OWN_TRANSLATION, marks.legend_marks("russian"))


class HtmlTests(unittest.TestCase):
    def test_number_cell_has_digits_and_marks_in_one_ltr_run(self):
        html = csv_html(FIXTURES, "N5", "russian", "vocabulary")
        self.assertIn(f'<td class="no"><bdi dir="ltr">1{FILLED}{TRANSLATION}</bdi></td>', html)
        self.assertIn(f'<td class="no"><bdi dir="ltr">2{STAR}{TRANSLATION}</bdi></td>', html)
        plain = csv_html(FIXTURES, "N5", "english", "kanji")
        self.assertIn(f'<td class="no"><bdi dir="ltr">1{STAR}{FILLED}</bdi></td>', plain)
        self.assertIn('<td class="no"><bdi dir="ltr">2</bdi></td>', plain)

    def test_number_column_uses_its_own_unicode_font(self):
        self.assertIn(NUMBER_FONT, html_document("t", "<p>x</p>", "arabic"))
        html = html_document("t", "<p>x</p>", "hindi")
        css = html.split("th.no, td.no", 1)[1].split("}", 1)[0]
        self.assertIn("Noto Sans", css)
        self.assertNotIn("Devanagari", css)

    def test_legend_is_localized_and_ends_the_page(self):
        english = csv_html(FIXTURES, "N5", "english", "kanji")
        self.assertIn(LEGEND["english"]["star"], english)
        self.assertIn(LEGEND["english"]["filled"], english)
        self.assertNotIn(LEGEND["english"]["translation"], english)
        self.assertIn(ERRATA_URL, english)
        self.assertGreater(english.index('class="legend"'), english.index("</table>"))
        russian = csv_html(FIXTURES, "N5", "russian", "kanji")
        self.assertIn(LEGEND["russian"]["translation"], russian)
        arabic = csv_html(FIXTURES, "N5", "arabic", "vocabulary")
        self.assertIn('dir="rtl"', arabic)
        self.assertIn(LEGEND["arabic"]["title"], arabic)

    def test_every_language_has_every_legend_label(self):
        self.assertEqual(set(LEGEND), set(LANGUAGES))
        for lang, labels in LEGEND.items():
            self.assertEqual(set(labels), {"title", "star", "filled", "translation", "details"}, lang)
            for text in labels.values():
                self.assertTrue(text.strip(), lang)

    def test_the_marks_are_in_the_number_font(self):
        # Every mark must exist in the dedicated font: check the local Noto Sans or DejaVu Sans file.
        from fontTools.ttLib import TTFont  # installed with weasyprint
        import subprocess

        listing = subprocess.run(
            ["fc-list", "Noto Sans:style=Regular", "file"], capture_output=True, text=True
        ).stdout
        files = [
            line.split(":")[0]
            for line in listing.splitlines()
            if "CJK" not in line and "Arabic" not in line and "Devanagari" not in line and "Symbols" not in line
        ]
        if not files:
            self.skipTest("Noto Sans not installed")
        cmap = TTFont(files[0], fontNumber=0).getBestCmap()
        for char in "0123456789" + STAR + FILLED + TRANSLATION + OWN_TRANSLATION:
            self.assertIn(ord(char), cmap, char)


class PdfTests(unittest.TestCase):
    def test_pdf_shows_marks_and_the_legend_on_the_last_page(self):
        from jlptbuild import write_pdf
        from pypdf import PdfReader

        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "russian.pdf"
            write_pdf(csv_html(FIXTURES, "N5", "russian", "vocabulary"), path)
            pages = PdfReader(str(path)).pages
            text = " ".join((pages[-1].extract_text() or "").split())
            self.assertIn(f"2{STAR}{TRANSLATION}", text)
            self.assertIn(f"1{FILLED}{TRANSLATION}", text)
            self.assertIn(LEGEND["russian"]["title"], text)
            self.assertIn(ERRATA_URL, text)


class StructureTests(unittest.TestCase):
    def test_repository_errata_have_a_known_structure(self):
        self.assertEqual(check_structure(DATA, LANG_FOLDERS), [])
        self.assertEqual(check_errata(DATA), [])
        self.assertEqual(check_errata(FIXTURES), [])

    def test_review_notes_all_become_stars_in_every_language(self):
        rows = read_tsv(DATA / "errata" / "review-notes-japanese.tsv")
        self.assertEqual(len(rows), 293)
        marks = ErrataMarks(DATA)
        for lang in ("japanese", "english", "arabic"):
            for row in rows:
                if row["section"] in ("kanji", "vocabulary"):
                    self.assertIn(STAR, marks.marks(row["level"], row["section"], lang)[row["row"]])

    def test_structure_check_flags_bad_files(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            shutil.copytree(FIXTURES / "errata", root / "errata")
            self.assertEqual(check_structure(root, LANG_FOLDERS), [])
            path = root / "errata" / "N5-vocabulary.tsv"
            path.write_text(
                HEADER + "1\t学生\tvocab\ttypo\ta\tb\tn\tcorrected\nx\t学生\tvocab\ttypo\ta\tb\tn\tas-published\n",
                encoding="utf-8",
            )
            errors = check_structure(root, LANG_FOLDERS)
            self.assertTrue(any("unknown status" in error for error in errors), errors)
            self.assertTrue(any("not an entry number" in error for error in errors), errors)
            path.write_text(HEADER, encoding="utf-8")
            (root / "errata" / "translation-notes-klingon.tsv").write_text(
                "level\tsection\trow\theadword\tenglish\ttranslated\treason\n", encoding="utf-8"
            )
            errors = check_structure(root, LANG_FOLDERS)
            self.assertTrue(any("not a translation language" in error for error in errors), errors)


if __name__ == "__main__":
    unittest.main()
