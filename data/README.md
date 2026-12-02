# data

The study material for JLPT-study. Everything here is a document (CSV, JSON, Markdown, TSV); PDFs are generated from it by the scripts in [`tools/`](../tools/README.md) and are never committed. The "this is not an official list" notice is in the [root README](../README.md) and on the first page of each generated PDF, and nowhere else.

## Layout

```
data/
  N5/ N4/ N3/ N2/ N1/      one folder per level (non-cumulative: N4 does not repeat N5)
    grammar/
      grammar.json            Japanese master
      <language>/grammar.json translated copy
    kanji/
      kanji.csv               Japanese master
      <language>/kanji.csv    translated copy
    vocabulary/
      vocabulary.csv          Japanese master
      <language>/vocabulary.csv
  schema/                  JSON schemas (grammar.schema.json)
  errata/                  errors in the Tanos lists and translation notes (see errata/README.md)
  historical/              the earlier per-pattern Markdown, kept as the conversion source
```

The Japanese master sits at the root of each section; there is no `japanese/` folder. Every other language has a folder next to it holding the same file with only the explainer text translated.

## Languages

Thirteen languages: Japanese (the master) and twelve translations, each a folder name used in every level and section.

| Folder | Language | Direction |
| --- | --- | --- |
| (section root) | Japanese | left to right |
| `english` | English | left to right |
| `chinese` | Chinese (Simplified) | left to right |
| `korean` | Korean | left to right |
| `german` | German | left to right |
| `latin` | Latin | left to right |
| `russian` | Russian | left to right |
| `vietnamese` | Vietnamese | left to right |
| `greek` | Greek (Modern) | left to right |
| `hindi` | Hindi | left to right |
| `arabic` | Arabic | right to left |
| `kazakh` | Kazakh (Cyrillic) | left to right |
| `mongolian` | Mongolian (Cyrillic) | left to right |

## Kanji and vocabulary

Japanese masters:

- `N#/kanji/kanji.csv` with columns `no`, `kanji`, `on-yomi`, `kun-yomi`, `explainer`
- `N#/vocabulary/vocabulary.csv` with columns `no`, `vocab`, `reading`, `explainer`

`no` is the entry number: the row's position in the Tanos list for its level, from the basic entries to the advanced ones, counting from 1 in each level (N5 to N1 each restart). The order is Tanos' own and is not a ranking made here. The same entry has the same `no` in every language copy, and the errata files refer to entries by it. Grammar entries keep their ids (`n5-001`).

Language copies live in `english/`, `chinese/`, `korean/`, `german/`, `latin/`, `russian/`, `vietnamese/`, `greek/`, `hindi/`, `arabic/`, `kazakh/` and `mongolian/` under the same section. They must keep the same row count and the same non-explainer columns (including `no`), in order. Only `explainer` changes. `tools/validate_csv.py` checks that, checks that `no` runs 1 to N, and reports empty explainers without failing on them.

## Errata policy

The lists are kept as Tanos published them, including quirks such as the `.` okurigana marks and `-` affix marks in the on-yomi and kun-yomi cells, which show where a reading starts and ends. Problems found in them are listed in [`errata/`](errata/README.md), one row per problem, keyed by the entry number `no`, and a person decides on each correction. Nothing there has been silently repaired. Explainer text is ours; the Tanos English glosses are not stored in the repository.

## Adding a language

1. Pick a folder name in lower case English (`french`).
2. For each level and section, add `<language>/grammar.json`, `<language>/kanji.csv`, `<language>/vocabulary.csv` next to the master. Keep every id, number, headword and reading identical to the master and change only the text (`meaning`, `notes`, example `translation`; the `explainer` column). Write the explainers for all rows of a file; `tools/build_masters.py --lang <folder>` builds a copy from a directory of explainers.
3. Register the language in `tools/jlptbuild.py` (folder list, labels, font stack, PDF headings, right-to-left set if needed) and `tools/validate_csv.py`, and add it to the fixtures and tests.
4. Run the checks listed in [`tools/README.md`](../tools/README.md) from the repository root.

## Source

Grammar lists compiled from the latest available Tanos.co.uk GrammarList.N*.pdf files (Wayback Machine captures from 2025–2026). A capture of the N5 grammar list is [GrammarList.N5.pdf on the Wayback Machine](https://web.archive.org/web/20250621051542/https://www.tanos.co.uk/jlpt/jlpt5/grammar/GrammarList.N5.pdf).
## Kanji lists

The community kanji lists from Jonathan Waller's Tanos.co.uk (the lists that match the pre-2010 content and the post-2010 estimates):

- N5: KanjiList.N5.pdf (archived)
- N4: KanjiList.N4.pdf (archived)
- N3: KanjiList.N3.pdf (archived)
- N2: KanjiList.N2.pdf (archived)
- N1: KanjiList.N1.pdf (archived)

These PDFs were retrieved from the Internet Archive (Wayback Machine) captures of tanos.co.uk (original creation dates around May–June 2010). The live site was unavailable at the time of archival. They are the non-cumulative lists (N1 does not include lower levels, etc.). One capture of the N5 file is [KanjiList.N5.pdf on the Wayback Machine](https://web.archive.org/web/20101214080324/https://www.tanos.co.uk/jlpt/jlpt5/kanji/KanjiList.N5.pdf).
## Vocabulary lists

The community vocabulary lists from Jonathan Waller's Tanos.co.uk:

- N5: VocabList.N5.pdf (archived, ~800 words)
- N4: VocabList.N4.pdf (archived, non-cumulative)
- N3: VocabList.N3.pdf (archived, non-cumulative)
- N2: VocabList.N2.pdf (archived, non-cumulative)
- N1: VocabList.N1.pdf (archived, non-cumulative, ~10,000 words)

These PDFs were retrieved from the Internet Archive (Wayback Machine) captures of tanos.co.uk (original creation dates around 2010). The live site was unavailable at the time of archival. They are the non-cumulative lists.

Source: https://www.tanos.co.uk/jlpt/ (via Wayback Machine).
## Generating the PDFs

PDFs are a build product. They go to `dist/` at the repository root (gitignored) and are not committed. Continuous integration compiles and validates only; it does not publish a release.

The generator needs Python 3 and a CJK font so Japanese, Chinese and Korean render. Noto Sans, from `fonts-noto-core`, covers German, Latin, Vietnamese, Cyrillic and Greek, and the same package supplies Noto Sans Devanagari and Noto Sans Arabic. Arabic pages are right to left; Japanese patterns and example sentences stay left to right. On Debian or Ubuntu:

```bash
sudo apt-get install fonts-noto-cjk fonts-noto-core
python3 -m pip install -r tools/requirements.txt   # run from the repository root
python3 tools/generate_pdfs.py --output dist
```

Noto Sans CJK JP is the default face for Japanese, Noto Sans CJK SC for Chinese and Noto Sans CJK KR for Korean. The package `fonts-noto-cjk` provides all three.

One PDF per language, level and section. Japanese counts as a language. Filenames look like `N5-ぶんぽう-English.pdf`, `N5-かんじ-Korean.pdf` and `N5-ごい-Latin.pdf` (`ぶんぽう` grammar, `かんじ` kanji, `ごい` vocabulary). Grammar PDFs open with one cover note, then a Tanos-style table of contents taken from the Japanese master, then that language's explainers. Kanji and vocabulary PDFs have the same cover note and then rows only: number, kanji, on-yomi, kun-yomi, explainer, or number, vocab, reading, explainer. The number is the entry number `no`, in a narrow first column.

Files land in `dist/<language>/`. The same command also writes `dist/<language>.zip` containing that language's N5–N1 PDFs plus `ATTRIBUTION.txt`, which is the shape of a per-language release bundle. This repository does not create the release.
