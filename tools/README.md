# tools

Scripts for the study data in [`../data/`](../data/README.md) (not part of the study material). Run them from the repository root. The checking and building scripts default to `data/` as their root; pass another root (for example `tests/fixtures`) as the argument or `--root`.

- `extract_tanos.py` reads the archived Tanos `KanjiList.N#.pdf` / `VocabList.N#.pdf` with `pdftotext -bbox` and writes one TSV per level.
- `kanji_from_html.py` parses the Wayback capture of the Tanos kanji pages. It is the same table as the kanji PDF but with real row boundaries; the PDF extraction is used to check it (the two agree).
- `build_masters.py` writes the Japanese master CSVs (`data/N#/kanji/kanji.csv`, `data/N#/vocabulary/vocabulary.csv`), or with `--lang` a language copy. Every CSV starts with a `no` column, the 1-based Tanos position of the row within its level.
- `validate_csv.py` checks that `no` runs 1 to N in order in every file, that every language copy matches its master (row count and non-explainer columns, `no` included) and reports explainer completion.
- `build_manifest.py` writes `data/manifest.json`, the index of levels, sections, languages (code, names, direction) and per-section, per-level entry counts and completeness; `--check` fails when the file is out of date. See `data/README.md`.
- `check_errata.py` checks that every `row` in the errata files exists and carries the headword of that entry number, that categories, columns and statuses are known, that `repo_value` is what the repository holds now, and that no row is listed twice.
- `build_errata_summary.py` writes `data/errata/summary.tsv` from the errata files; `--check` fails when the committed summary is out of date.
- `errata_marks.py` turns the errata files into the marks (`*` `†` `‡`) that the PDF number column shows next to `no`, and checks the errata files' structure (see `data/errata/README.md`). Run it without arguments for the count of marked entries per level and section.
- `generate_pdfs.py` writes the PDFs (kanji and vocabulary tables show `no`, with its marks, in a narrow first column set in its own Unicode font, and a legend on the last page).

## Data notes

The lists are Jonathan Waller's Tanos.co.uk non-cumulative JLPT lists (the 2010 PDFs). They are kept as published, so some of their quirks remain:

- Kanji on-yomi / kun-yomi cells are copied verbatim, including Tanos' `.` okurigana marks, `-` affix marks and a few truncated or empty cells.
- Vocabulary: `vocab` is the kanji form when Tanos has one, otherwise the kana word; `reading` is the kana. Tanos' English glosses are not stored here; they were only used as a reference for writing the explainers.
- Where Tanos' second column holds only an annotation such as `（感）` instead of a reading, the reading is the kana headword.

## Checks (what CI runs)

```bash
python tools/validate_csv.py
python tools/validate_grammar.py
python tools/check_grammar_names.py
python tools/check_errata.py              # also checks the errata structure the PDF marks rely on
python tools/build_errata_summary.py --check
python tools/build_manifest.py --check
python tools/check_disclaimer.py          # scans the whole repository
python tools/generate_pdfs.py --root tests/fixtures --output dist/fixtures --strict
python -m unittest tests/test_build.py tests/test_manifest.py tests/test_errata_marks.py
```

Generated files go to `dist/` (gitignored) and are never committed.
