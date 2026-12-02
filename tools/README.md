# tools

Scripts for the kanji and vocabulary data (not part of the study material).

- `extract_tanos.py` reads the archived Tanos `KanjiList.N#.pdf` / `VocabList.N#.pdf` with `pdftotext -bbox` and writes one TSV per level.
- `kanji_from_html.py` parses the Wayback capture of the Tanos kanji pages. It is the same table as the kanji PDF but with real row boundaries; the PDF extraction is used to check it (the two agree).
- `build_masters.py` writes the Japanese master CSVs (`N#/kanji/kanji.csv`, `N#/vocabulary/vocabulary.csv`).
- `validate_csv.py` checks that every language copy matches its master (row count and non-explainer columns) and reports explainer completion.

## Data notes

The lists are Jonathan Waller's Tanos.co.uk non-cumulative JLPT lists (the 2010 PDFs). They are kept as published, so some of their quirks remain:

- Kanji on-yomi / kun-yomi cells are copied verbatim, including Tanos' `.` okurigana marks, `-` affix marks and a few truncated or empty cells.
- Vocabulary: `vocab` is the kanji form when Tanos has one, otherwise the kana word; `reading` is the kana. Tanos' English glosses are not stored here; they were only used as a reference for writing the explainers.
- Where Tanos' second column holds only an annotation such as `（感）` instead of a reading, the reading is the kana headword.
