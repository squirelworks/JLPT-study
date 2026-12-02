#!/usr/bin/env python3
"""Check that the errata files point at real rows of the master CSVs.

Every errata row carries the entry number `no` (the 1-based Tanos position in
its level; the `row` column in `N#-<section>.tsv` and `review-notes-japanese.tsv`,
`row` in `translation-notes-<lang>.tsv`).  This script verifies that the number
exists in `N#/<section>/<section>.csv` and that the quoted headword is the
headword of that row.  Lines whose row is `-` (per-level summary lines) are skipped.  It also checks the
parts of the files that the PDF marks depend on (see errata_marks.py): known status values,
columns, numeric rows, and that `translation-notes-<language>.tsv` names a real language.

usage: check_errata.py [DATA_ROOT]   (default: data/)
"""
from __future__ import annotations

import csv
import json
import sys
from pathlib import Path

LEVELS = ("N5", "N4", "N3", "N2", "N1")
SECTIONS = {"kanji": "kanji", "vocabulary": "vocab"}
CATEGORIES = (
    "truncated", "garbled", "wrong-gloss", "wrong-reading", "typo", "duplicate",
    "missing-filled", "missing-empty", "page-break-artifact-fixed", "spacing-fixed", "unverified-glyph", "other",
)
# Cells an errata row may flag (review notes may name two, joined by "/").
COLUMNS = ("vocab", "reading", "kanji", "on-yomi", "kun-yomi", "explainer")
TABLE_FILE = {"kanji": "kanji.csv", "vocabulary": "vocabulary.csv"}
# Grammar notes (translation notes only) use the 1-based position of the entry in
# N#/grammar/grammar.json, which is also the numeric part of its id (n5-001).


def load_master(root: Path, level: str, section: str) -> dict[str, str]:
    path = root / level / section / f"{section}.csv"
    with path.open(encoding="utf-8", newline="") as handle:
        return {row["no"]: row[SECTIONS[section]] for row in csv.DictReader(handle)}


def read_tsv(path: Path) -> list[dict[str, str]]:
    with path.open(encoding="utf-8", newline="") as handle:
        return list(csv.DictReader(handle, delimiter="\t", quoting=csv.QUOTE_NONE))


def load_rows(root: Path, level: str, section: str, folder: str = "") -> dict[str, dict[str, str]]:
    path = root / level / section / folder / f"{section}.csv"
    with path.open(encoding="utf-8", newline="") as handle:
        return {row["no"]: row for row in csv.DictReader(handle)}


def check_content(root: Path, masters: dict) -> list[str]:
    """Consistency of the errata files with the data and with themselves."""
    errors: list[str] = []
    errata = root / "errata"
    for level in LEVELS:
        for section in SECTIONS:
            path = errata / f"{level}-{section}.tsv"
            if not path.is_file() or (level, section) not in masters:
                continue
            master = load_rows(root, level, section)
            english = load_rows(root, level, section, "english") if (root / level / section / "english").is_dir() else {}
            seen: set[tuple[str, str, str]] = set()
            for line, row in enumerate(read_tsv(path), start=2):
                where = f"{path.name}:{line}"
                if row["category"] not in CATEGORIES:
                    errors.append(f"{where}: unknown category {row['category']!r}")
                if row["column"] not in COLUMNS:
                    errors.append(f"{where}: unknown column {row['column']!r}")
                if row["row"].strip() == "-":
                    continue
                key = (row["row"], row["column"], row["category"])
                if key in seen:
                    errors.append(f"{where}: duplicate errata row {key}")
                seen.add(key)
                source = english if row["column"] == "explainer" else master
                cell = source.get(row["row"], {}).get(row["column"])
                if cell is not None and cell != row["repo_value"]:
                    errors.append(
                        f"{where}: repo_value {row['repo_value']!r} is not what the repository holds now ({cell!r})"
                    )
    notes = errata / "review-notes-japanese.tsv"
    if notes.is_file():
        seen = set()
        for line, row in enumerate(read_tsv(notes), start=2):
            where = f"{notes.name}:{line}"
            for part in row["column"].split("/"):
                if part not in COLUMNS:
                    errors.append(f"{where}: unknown column {row['column']!r}")
            key = (row["level"], row["section"], row["row"], row["column"])
            if key in seen:
                errors.append(f"{where}: duplicate review note {key}")
            seen.add(key)
    for path in sorted(errata.glob("translation-notes-*.tsv")):
        seen = set()
        for line, row in enumerate(read_tsv(path), start=2):
            key = (row["level"], row["section"], row["row"])
            if key in seen:
                errors.append(f"{path.name}:{line}: duplicate translation note {key}")
            seen.add(key)
    return errors


def check(root: Path) -> list[str]:
    errors: list[str] = []
    masters = {
        (level, section): load_master(root, level, section)
        for level in LEVELS
        for section in SECTIONS
        if (root / level / section / f"{section}.csv").is_file()
    }
    for level in LEVELS:
        grammar = root / level / "grammar" / "grammar.json"
        if grammar.is_file():
            entries = json.loads(grammar.read_text(encoding="utf-8"))
            masters[(level, "grammar")] = {
                str(index): entry["pattern"] for index, entry in enumerate(entries, start=1)
            }
    errata = root / "errata"

    def verify(source: Path, level: str, section: str, row: str, headword: str, line: int) -> None:
        if row.strip() == "-":
            return
        master = masters.get((level, section))
        if master is None:
            errors.append(f"{source.name}:{line}: no master for {level} {section}")
        elif row not in master:
            errors.append(f"{source.name}:{line}: {level} {section} has no entry no={row}")
        elif master[row] != headword:
            errors.append(
                f"{source.name}:{line}: {level} {section} no={row} is {master[row]!r}, errata say {headword!r}"
            )

    for level in LEVELS:
        for section in SECTIONS:
            path = errata / f"{level}-{section}.tsv"
            if path.is_file():
                for line, row in enumerate(read_tsv(path), start=2):
                    verify(path, level, section, row["row"], row["headword"], line)
    notes = errata / "review-notes-japanese.tsv"
    if notes.is_file():
        for line, row in enumerate(read_tsv(notes), start=2):
            verify(notes, row["level"], row["section"], row["row"], row["headword"], line)
    for path in sorted(errata.glob("translation-notes-*.tsv")):
        for line, row in enumerate(read_tsv(path), start=2):
            verify(path, row["level"], row["section"], row["row"], row["headword"], line)
    errors.extend(check_content(root, masters))
    from errata_marks import check_structure
    from jlptbuild import LANG_FOLDERS

    errors.extend(check_structure(root, LANG_FOLDERS))
    return errors


def main(argv: list[str] | None = None) -> int:
    root = Path(argv[0] if argv else Path(__file__).resolve().parents[1] / "data")
    errors = check(root)
    for error in errors[:50]:
        print(f"error: {error}", file=sys.stderr)
    if len(errors) > 50:
        print(f"... {len(errors) - 50} more", file=sys.stderr)
    if errors:
        return 1
    print(f"{root}: errata rows match the master entry numbers")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
