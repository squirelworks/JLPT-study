There is no official JLPT list. These pages use Jonathan Waller's non-cumulative lists from Tanos.co.uk (CC BY).

# JLPT-study

Study notes for the Japanese Language Proficiency Test. The pattern lists are Jonathan Waller's Tanos.co.uk lists. Explainers in this repository are original study notes.

This repository is licensed under [CC BY 4.0](LICENSE). Attribute Jonathan Waller / Tanos.co.uk for the lists and this repository for the explainers.

## Grammar

Japanese is the grammar root. Each level has one JSON array, in Tanos order:

- `N5/grammar/grammar.json` through `N1/grammar/grammar.json`

Other languages use the same ids, order, patterns, formation, example sentences and `related` ids. Only `meaning`, `notes` and example `translation` change:

- `N#/grammar/english/grammar.json`
- `N#/grammar/chinese/grammar.json`
- `N#/grammar/korean/grammar.json`
- `N#/grammar/german/grammar.json`
- `N#/grammar/latin/grammar.json`
- `N#/grammar/russian/grammar.json`
- `N#/grammar/vietnamese/grammar.json`
- `N#/grammar/greek/grammar.json`
- `N#/grammar/hindi/grammar.json`
- `N#/grammar/arabic/grammar.json`
- `N#/grammar/kazakh/grammar.json`
- `N#/grammar/mongolian/grammar.json`

There is no `japanese/` folder. The schema is `schema/grammar.schema.json`.

Each object has `id` (stable, shared, `n5-001` style), `pattern`, optional `reading`, `meaning`, `formation`, `notes`, `examples` (`ja`, optional `reading`, optional `translation`) and `related` (ids). The id follows the two-digit prefix of the archived filename, so `historical/N1/grammar/02-katawara.md` is `n1-002`.

| Level | Patterns |
| --- | --- |
| N5 | 40 |
| N4 | 50 |
| N3 | 63 |
| N2 | 63 |
| N1 | 70 |

`historical/N#/grammar/` keeps the earlier per-pattern Markdown, including its repeated list notes, as the conversion source. `historical/N5/grammar/01-desu-da.md` is an unlisted duplicate of です and is not a JSON entry. N5, N4 and N3 were checked for placeholder names; the only blunt slug was N3 どうしても, now `54-dou-shite-mo.md`.

## Kanji and vocabulary

Japanese masters, written by the kanji/vocabulary work on `language-branches`:

- `N#/kanji/kanji.csv` with columns `no`, `kanji`, `on-yomi`, `kun-yomi`, `explainer`
- `N#/vocabulary/vocabulary.csv` with columns `no`, `vocab`, `reading`, `explainer`

`no` is the entry number: the row's position in the Tanos list for its level, from the basic entries to the advanced ones, counting from 1 in each level (N5 to N1 each restart). The order is Tanos' own and is not a ranking made here. The same entry has the same `no` in every language copy, and the errata files refer to entries by it. Grammar entries keep their ids (`n5-001`).

Language copies live in `english/`, `chinese/`, `korean/`, `german/`, `latin/`, `russian/`, `vietnamese/`, `greek/`, `hindi/`, `arabic/`, `kazakh/` and `mongolian/` under the same section. They must keep the same row count and the same non-explainer columns (including `no`), in order. Only `explainer` changes. `tools/validate_csv.py` checks that, checks that `no` runs 1 to N, and reports empty explainers without failing on them.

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

## Source

Grammar lists compiled from the latest available Tanos.co.uk GrammarList.N*.pdf files (Wayback Machine captures from 2025–2026). A capture of the N5 grammar list is [GrammarList.N5.pdf on the Wayback Machine](https://web.archive.org/web/20250621051542/https://www.tanos.co.uk/jlpt/jlpt5/grammar/GrammarList.N5.pdf).

## Regenerating the PDFs

PDFs are a build product. They go to `dist/` (gitignored) and are not committed. Continuous integration compiles and validates only; it does not publish a release.

The generator needs Python 3 and a CJK font so Japanese, Chinese and Korean render. Noto Sans, from `fonts-noto-core`, covers German, Latin, Vietnamese, Cyrillic and Greek, and the same package supplies Noto Sans Devanagari and Noto Sans Arabic. Arabic pages are right to left; Japanese patterns and example sentences stay left to right. On Debian or Ubuntu:

```bash
sudo apt-get install fonts-noto-cjk fonts-noto-core
python3 -m pip install -r tools/requirements.txt
python3 tools/generate_pdfs.py --output dist
```

Noto Sans CJK JP is the default face for Japanese, Noto Sans CJK SC for Chinese and Noto Sans CJK KR for Korean. The package `fonts-noto-cjk` provides all three.

One PDF per language, level and section. Japanese counts as a language. Filenames look like `N5-ぶんぽう-English.pdf`, `N5-かんじ-Korean.pdf` and `N5-ごい-Latin.pdf` (`ぶんぽう` grammar, `かんじ` kanji, `ごい` vocabulary). Grammar PDFs open with one cover note, then a Tanos-style table of contents taken from the Japanese master, then that language's explainers. Kanji and vocabulary PDFs have the same cover note and then rows only: number, kanji, on-yomi, kun-yomi, explainer, or number, vocab, reading, explainer. The number is the entry number `no`, in a narrow first column.

Files land in `dist/<language>/`. The same command also writes `dist/<language>.zip` containing that language's N5–N1 PDFs plus `ATTRIBUTION.txt`, which is the shape of a per-language release bundle. This repository does not create the release.
