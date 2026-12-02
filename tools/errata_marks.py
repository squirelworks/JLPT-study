#!/usr/bin/env python3
"""Entry-number marks for the PDF number column, computed from the errata files.

The data CSVs keep `no` as a plain number. When a PDF is built, the number of an
entry gets marks that tell the reader where the source or a translation needs care:

| Mark | Meaning | Source |
|---|---|---|
| `*` | Error in the Tanos source list | `N<level>-<section>.tsv` rows with status `as-published`; every row of `review-notes-japanese.tsv`. Shown in every language. |
| `†` | Cell empty or unusable in Tanos; text supplied by this project | `N<level>-<section>.tsv` rows with status `filled-by-us`, except the kana-only-headword convention rows. Shown in every language. |
| `‡` | The Tanos English gloss is wrong; the translation follows the correct Japanese meaning | `translation-notes-<language>.tsv`. Shown only in that language. Not for `chinese-traditional` (see `NOTES_WITHOUT_MARK`): its notes are conversion choices. |
| `+` | Error in our own translation | Reserved. No data source marks it yet, so it never appears. |

`fixed-by-us` rows (line-wrap joins) get no mark. An entry can carry several marks, always
written in the order `*†‡+`. Grammar entries are not marked (grammar has numbered boxes, not a
number column).

usage: errata_marks.py [DATA_ROOT]    prints the number of marked entries per level and section
"""
from __future__ import annotations

import csv
import sys
from collections import Counter
from pathlib import Path

LEVELS = ("N5", "N4", "N3", "N2", "N1")
TABLE_SECTIONS = ("kanji", "vocabulary")  # the sections whose PDFs have a number column

STAR = "*"
FILLED = "\u2020"  # †
TRANSLATION = "\u2021"  # ‡
OWN_TRANSLATION = "+"  # reserved: no data source marks it yet
MARK_ORDER = STAR + FILLED + TRANSLATION + OWN_TRANSLATION

# Languages whose `translation-notes-<language>.tsv` records conversion choices (orthography and
# regional wording), not wrong Tanos English glosses. The file is still checked by check_errata,
# but its rows give no `‡` and the legend of that language does not list `‡`.
NOTES_WITHOUT_MARK = frozenset({"chinese-traditional"})

# Errata rows with this note start are the kana-only-headword convention, not a flaw to mark.
KANA_ONLY_NOTE = "Tanos prints an empty headword cell for this kana-only word"

STATUSES = ("as-published", "filled-by-us", "fixed-by-us")
SOURCE_FIELDS = ("row", "headword", "column", "category", "tanos_value", "repo_value", "note", "status")
REVIEW_FIELDS = ("level", "section", "row", "headword", "column", "problem")
TRANSLATION_FIELDS = ("level", "section", "row", "headword", "english", "translated", "reason")


def read_tsv(path: Path) -> list[dict[str, str]]:
    with path.open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE))


def sort_marks(marks: set[str]) -> str:
    return "".join(mark for mark in MARK_ORDER if mark in marks)


def is_kana_only_convention(row: dict[str, str]) -> bool:
    return row.get("note", "").startswith(KANA_ONLY_NOTE)


def source_mark(row: dict[str, str]) -> str | None:
    """The mark one `N<level>-<section>.tsv` row gives its entry (None for no mark)."""
    status = row.get("status", "")
    if status == "as-published":
        return STAR
    if status == "filled-by-us" and not is_kana_only_convention(row):
        return FILLED
    return None


class ErrataMarks:
    """All marks of a data root, loaded once.

    `marks(level, section, lang)` returns `{no: "*†"}` for the entries of that PDF that carry
    a mark. A root without an `errata/` folder (the test fixtures) has no marks.
    """

    def __init__(self, root: Path):
        self.root = Path(root)
        self._source: dict[tuple[str, str], dict[str, set[str]]] = {}
        self._translation: dict[tuple[str, str, str], dict[str, set[str]]] = {}
        self.languages_with_translation_marks: set[str] = set()
        errata = self.root / "errata"
        if not errata.is_dir():
            return
        for level in LEVELS:
            for section in TABLE_SECTIONS:
                path = errata / f"{level}-{section}.tsv"
                if not path.is_file():
                    continue
                entries = self._source.setdefault((level, section), {})
                for row in read_tsv(path):
                    mark = source_mark(row)
                    if mark and row["row"].strip() != "-":
                        entries.setdefault(row["row"].strip(), set()).add(mark)
        review = errata / "review-notes-japanese.tsv"
        if review.is_file():
            for row in read_tsv(review):
                if row["section"] in TABLE_SECTIONS:
                    entries = self._source.setdefault((row["level"], row["section"]), {})
                    entries.setdefault(row["row"].strip(), set()).add(STAR)
        for path in sorted(errata.glob("translation-notes-*.tsv")):
            lang = path.stem.removeprefix("translation-notes-")
            if lang in NOTES_WITHOUT_MARK:
                continue
            for row in read_tsv(path):
                if row["section"] in TABLE_SECTIONS:
                    entries = self._translation.setdefault((row["level"], row["section"], lang), {})
                    entries.setdefault(row["row"].strip(), set()).add(TRANSLATION)
                    self.languages_with_translation_marks.add(lang)

    def marks(self, level: str, section: str, lang: str) -> dict[str, str]:
        combined: dict[str, set[str]] = {}
        for entries in (
            self._source.get((level, section), {}),
            self._translation.get((level, section, lang), {}),
        ):
            for no, marks in entries.items():
                combined.setdefault(no, set()).update(marks)
        return {no: sort_marks(marks) for no, marks in combined.items()}

    def legend_marks(self, lang: str) -> str:
        """Marks explained in the legend of every table PDF of `lang`."""
        marks = STAR + FILLED
        if lang in self.languages_with_translation_marks:
            marks += TRANSLATION
        return marks


def check_structure(root: Path, languages: tuple[str, ...]) -> list[str]:
    """Problems in the errata files that would make a mark wrong or silently drop one.

    Whether a row points at a real entry with the right headword is checked by check_errata.
    """
    errors: list[str] = []
    errata = Path(root) / "errata"
    if not errata.is_dir():
        return errors

    def row_ok(name: str, line: int, row: str) -> None:
        if not row.strip().isdigit():
            errors.append(f"{name}:{line}: row {row!r} is not an entry number")

    for level in LEVELS:
        for section in TABLE_SECTIONS + ("grammar",):
            path = errata / f"{level}-{section}.tsv"
            if not path.is_file():
                continue
            rows = read_tsv(path)
            if rows and tuple(rows[0]) != SOURCE_FIELDS:
                errors.append(f"{path.name}: unexpected columns {tuple(rows[0])}")
                continue
            for line, row in enumerate(rows, start=2):
                if row["status"] not in STATUSES:
                    errors.append(f"{path.name}:{line}: unknown status {row['status']!r}")
                if row["row"].strip() != "-":
                    row_ok(path.name, line, row["row"])
    review = errata / "review-notes-japanese.tsv"
    if review.is_file():
        rows = read_tsv(review)
        if rows and tuple(rows[0]) != REVIEW_FIELDS:
            errors.append(f"{review.name}: unexpected columns {tuple(rows[0])}")
        else:
            for line, row in enumerate(rows, start=2):
                if row["level"] not in LEVELS or row["section"] not in TABLE_SECTIONS + ("grammar",):
                    errors.append(f"{review.name}:{line}: unknown level/section {row['level']} {row['section']}")
                row_ok(review.name, line, row["row"])
    for path in sorted(errata.glob("translation-notes-*.tsv")):
        lang = path.stem.removeprefix("translation-notes-")
        if lang not in languages or lang == "japanese":
            errors.append(f"{path.name}: {lang!r} is not a translation language")
        rows = read_tsv(path)
        if rows and tuple(rows[0]) != TRANSLATION_FIELDS:
            errors.append(f"{path.name}: unexpected columns {tuple(rows[0])}")
            continue
        for line, row in enumerate(rows, start=2):
            if row["level"] not in LEVELS or row["section"] not in TABLE_SECTIONS + ("grammar",):
                errors.append(f"{path.name}:{line}: unknown level/section {row['level']} {row['section']}")
            row_ok(path.name, line, row["row"])
    return errors


def count_marks(root: Path, languages: tuple[str, ...]) -> Counter:
    """Marked entries per (level, section, mark), over all languages' PDFs.

    `*` and `†` are counted once per entry; `‡` is counted per language entry in the key
    ``(level, section, "‡")`` summed over languages (see `count_translation`)."""
    marks = ErrataMarks(root)
    counts: Counter = Counter()
    for level in LEVELS:
        for section in TABLE_SECTIONS:
            for entry_marks in marks._source.get((level, section), {}).values():
                for mark in entry_marks:
                    counts[(level, section, mark)] += 1
            for lang in languages:
                for entry_marks in marks._translation.get((level, section, lang), {}).values():
                    for mark in entry_marks:
                        counts[(level, section, mark)] += 1
    return counts


def main(argv: list[str] | None = None) -> int:
    from jlptbuild import DATA_ROOT, LANG_FOLDERS

    root = Path(argv[0]) if argv else DATA_ROOT
    counts = count_marks(root, LANG_FOLDERS)
    print("level section      " + "  ".join(MARK_ORDER[:3]))
    for level in LEVELS:
        for section in TABLE_SECTIONS:
            cells = "  ".join(f"{counts[(level, section, mark)]:>4}" for mark in MARK_ORDER[:3])
            print(f"{level:<5} {section:<12} {cells}")
    print(f"(‡ is summed over the {len(LANG_FOLDERS)} translation languages)")
    return 0


if __name__ == "__main__":
    sys.path.insert(0, str(Path(__file__).resolve().parent))
    sys.exit(main(sys.argv[1:]))
