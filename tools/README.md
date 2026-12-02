# tools

Scripts for the study data in [`../data/`](../data/README.md) (not part of the study material). Run them from the repository root. The checking and building scripts default to `data/` as their root; pass another root (for example `tests/fixtures`) as the argument or `--root`.

- `extract_tanos.py` reads the archived Tanos `KanjiList.N#.pdf` / `VocabList.N#.pdf` with `pdftotext -bbox` and writes one TSV per level.
- `kanji_from_html.py` parses the Wayback capture of the Tanos kanji pages. It is the same table as the kanji PDF but with real row boundaries; the PDF extraction is used to check it (the two agree).
- `build_masters.py` writes the Japanese master CSVs (`data/N#/kanji/kanji.csv`, `data/N#/vocabulary/vocabulary.csv`), or with `--lang` a language copy. Every CSV starts with a `no` column, the 1-based Tanos position of the row within its level.
- `validate_grammar.py` checks every `grammar.json` against `data/schema/grammar.schema.json` and the Japanese master; `check_grammar_names.py` rejects placeholder grammar names.
- `check_links.py` checks that the relative links (and `#anchors`) in the Markdown files resolve.
- `check_disclaimer.py` checks that the project notice appears only in the root README and on the first page of the PDFs.
- `jlptbuild.py` is the library behind the PDF generator (languages, labels, fonts, layout); `requirements.txt` lists the Python packages (weasyprint, jsonschema, pypdf).
- `validate_csv.py` checks that `no` runs 1 to N in order in every file, that every language copy matches its master (row count and non-explainer columns, `no` included) and reports explainer completion.
- `build_manifest.py` writes `data/manifest.json`, the index of levels, sections, languages (code, names, direction) and per-section, per-level entry counts and completeness; `--check` fails when the file is out of date. See `data/README.md`.
- `check_errata.py` checks that every `row` in the errata files exists and carries the headword of that entry number, that categories, columns and statuses are known, that `repo_value` is what the repository holds now, and that no row is listed twice.
- `build_errata_summary.py` writes `data/errata/summary.tsv` from the errata files; `--check` fails when the committed summary is out of date.
- `errata_marks.py` turns the errata files into the marks (`*` `†` `‡`) that the PDF number column shows next to `no`, and checks the errata files' structure (see `data/errata/README.md`). Run it without arguments for the count of marked entries per level and section.
- `make_release.py` builds what one release holds, for one language or all: the 15 PDFs (`N5-grammar-<id>.pdf`, ... with the language folder name as `<id>`: plain ASCII, no spaces or parentheses), `JLPT-study-<id>.zip` (PDFs and `ATTRIBUTION.txt`), `SHA256SUMS.txt` and `RELEASE-NOTES.md`, into a folder outside the repository. It checks that the data validates and that the language is complete in `data/manifest.json`, and prints the `gh release create` commands (Japanese last and `--latest`); it never creates a release. See Releases below.
- `generate_pdfs.py` writes the PDFs (kanji and vocabulary tables show `no`, with its marks, in a narrow first column set in its own Unicode font, and a legend on the last page).

## Licence of the code

The code in this folder has no licence of its own in this repository; it stays under the licence statement the repository already had (see the [root README](../README.md#attribution-and-licence)). The licence and attribution wording for the data and the PDFs is in `jlptbuild.py` (`SOURCE_CREDIT`, `GLOSS_NOTE`, `OUR_LICENCE`, `PDF_CREDIT`), the root README, `LICENSE`, `data/README.md` and the release notes template; keep them the same.

## PDF font and layout check

The PDFs use Noto fonts only (`fonts-noto-cjk` and `fonts-noto-core`, as CI installs): Noto Sans CJK JP, SC, TC or KR for the language's own CJK text (Japanese words and sentences are always set in the JP face, also in the Chinese and Korean PDFs), Noto Sans for Latin, Vietnamese, Cyrillic and Greek, Noto Sans Devanagari for Hindi, Noto Sans Arabic for Arabic, and Noto Sans (DejaVu Sans as fallback) for the number column and its marks. Traditional Chinese uses Noto Sans CJK TC, from the same `fonts-noto-cjk` package as the other CJK faces (SIL Open Font License). The font is not bundled. Every page has a running header with the title (not on page 1) and "page / pages" in the footer. To check a build by hand:

```bash
python tools/generate_pdfs.py --output /tmp/pdfcheck --no-bundle
pdffonts "/tmp/pdfcheck/hindi/N1-かんじ-Hindi.pdf"       # every font embedded, only Noto (a NanumGothic or DejaVu entry means a fallback)
pdftoppm -r 80 -png -f 1 -l 1 "/tmp/pdfcheck/arabic/N5-かんじ-Arabic.pdf" /tmp/page   # then look at the PNG
```

Look at the first, a middle and the last page of at least N5 and N1 in each section and language: no missing-glyph boxes, marks `*` `†` `‡` next to the numbers, the legend on the last page, Arabic right to left with the number column on the right, and the project notice on page 1 only.

## Releases

PDFs are published as GitHub Releases, one per language, after PR #2 is merged to `main`. The plan (tags `v1-<language>`, Japanese latest, steps) is in [`../docs/releases.md`](../docs/releases.md) and the notes template in [`../docs/release-notes-template.md`](../docs/release-notes-template.md).

```bash
python tools/make_release.py german --output ~/jlpt-release   # one language: <output>/german/ gets 15 PDFs, zip, SHA256SUMS.txt, RELEASE-NOTES.md
python tools/make_release.py all --output ~/jlpt-release      # all 14, Japanese last
(cd ~/jlpt-release/german && sha256sum -c SHA256SUMS.txt)     # verify
```

One language takes a few minutes (N1 vocabulary is the slow file). `--edition v2` changes the tag prefix; `--output` must be outside the repository.

## Data notes

The lists are Jonathan Waller's Tanos.co.uk non-cumulative JLPT lists (the 2010 PDFs). They are kept as published, so some of their quirks remain:

- Kanji on-yomi / kun-yomi cells are copied verbatim, including Tanos' `.` okurigana marks, `-` affix marks and a few truncated or empty cells.
- Vocabulary: `vocab` is the kanji form when Tanos has one, otherwise the kana word; `reading` is the kana. The English copy (`english/`) holds the Tanos English glosses as published, with only whitespace around commas and parentheses normalised (logged in the errata); the Japanese explainers and the other translations are our own text.
- Where Tanos' second column holds only an annotation such as `（感）` instead of a reading, the reading is the kana headword.

## Checks (what CI runs)

```bash
python tools/validate_csv.py
python tools/validate_grammar.py
python tools/check_grammar_names.py
python tools/check_errata.py              # also checks the errata structure the PDF marks rely on
python tools/build_errata_summary.py --check
python tools/build_manifest.py --check
python tools/check_links.py
python tools/check_disclaimer.py          # scans the whole repository
python tools/generate_pdfs.py --root tests/fixtures --output dist/fixtures --strict
python -m unittest tests/test_build.py tests/test_manifest.py tests/test_errata_marks.py tests/test_release.py tests/test_links.py
```

Generated files go to `dist/` (gitignored) and are never committed.
