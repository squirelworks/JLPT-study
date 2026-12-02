# Errata for the Tanos source data

Level folders such as `N5/` are relative to `data/`; the `tools/` commands are run from the repository root.

The vocabulary and kanji lists in this repository follow the Tanos JLPT resource lists as published. Where the published data contains an error, the repository keeps the published value and the error is flagged here, so that a person can find it and decide on a correction. Nothing in these files has been silently repaired. The project-wide notice about the lists not being official JLPT lists is in the root README and is not repeated in these files.

## Files

| File | Content |
|---|---|
| `N<level>-vocabulary.tsv` | Flagged rows of `N<level>/vocabulary/vocabulary.csv` |
| `N<level>-kanji.tsv` | Flagged rows of `N<level>/kanji/kanji.csv` |
| `summary.tsv` | Counts per level, section, category and status, plus a `TOTAL` line per file |

A file exists only if it has rows. Grammar is not covered (it does not come from these lists).

## Columns

All files are UTF-8, tab-separated, with this header:

`row  headword  column  category  tanos_value  repo_value  note  status`

- **row**: the entry number `no` of that row: its 1-based position in the Tanos list for its level (the `no` column of the section CSV, which is the first line after the CSV header counted from 1). The same number holds the same entry in the master and in every language copy (`english/`, `chinese/`, and so on). The only row with `-` is a per-level summary line. `python3 tools/check_errata.py` checks that every `row` exists and that its headword is the headword of that entry.
- **headword**: the `vocab` or `kanji` cell of that row in the master CSV. It is checked against the master when these files are generated.
- **column**: the cell that is flagged: `vocab`, `reading`, `kanji`, `on-yomi`, `kun-yomi`, or `explainer`. For `explainer` the Tanos value is the English gloss, and `repo_value` is the cell in the English copy. The Japanese master and the other language copies hold our own text in `explainer`.
- **category**: see below.
- **tanos_value**: what the Tanos list prints for that cell. For line-wrap repairs this is the text as a naive extraction would give it (with the stray space). For an empty Tanos cell it is empty.
- **repo_value**: what the repository holds for that cell now (the master CSV for `vocab`, `reading`, `kanji`, `on-yomi`, `kun-yomi`; the English CSV for `explainer`).
- **note**: what is wrong or odd, and the likely correction where this is clear. Statements about "the usual reading" are a pointer for the reviewer, not a verified correction.
- **status**:
  - `as-published`: the repository holds the Tanos value unchanged.
  - `filled-by-us`: Tanos has no usable value (empty, `#NAME?`, a note in the reading cell, or an empty headword cell) and the repository holds text we supplied. For `explainer` rows the text was written by us from the headword; check it.
  - `fixed-by-us`: a PDF line wrap split a word and we joined it. The printed word is whole.

## Categories

| Category | Meaning |
|---|---|
| `truncated` | The cell is cut off in the Tanos list (mid-word or mid-phrase, or the last kana of a reading is missing). |
| `garbled` | The cell has broken content: unrendered markup (`10**44`), lost fractions, a spreadsheet error (`#NAME?`), stray fragments. |
| `wrong-gloss` | The gloss is for a different word or does not fit the headword. |
| `wrong-reading` | The reading does not fit the headword, or a note or radical name stands where a reading belongs. |
| `typo` | A spelling error in the headword, reading or gloss. |
| `duplicate` | The same headword and reading appear twice, or two entries share an identical gloss. Often harmless. |
| `missing-filled` | Tanos prints an empty cell and we filled it (English glosses). |
| `missing-empty` | Tanos prints an empty cell and the repository leaves it empty (on-yomi of kanji). |
| `page-break-artifact-fixed` | A PDF line wrap split a word and we joined it. |
| `unverified-glyph` | The PDF prints a missing-glyph box, so the character could not be read. |
| `other` | Anything else worth a look: dated spellings, raw dictionary tags in a gloss, bare kanji used as vocabulary, unusual readings, headwords that Tanos leaves blank. |

## Conventions that apply to every level

- **Empty headword cell.** For kana-only words Tanos prints an empty headword cell, and the master CSV repeats the reading in the `vocab` column. N1 lists every such row (status `filled-by-us`). N2 to N5 have one summary line each.
- **Empty on-yomi.** Many kanji, mostly names, have no on-yomi in the list. They are listed as `missing-empty`. Empty kun-yomi cells are normal for kanji and are not listed.
- **Not listed row by row:** inconsistent capitalisation of glosses, missing spaces after commas inside glosses, and glosses that contain raw dictionary language tags (listed only where a verifier flagged the row). Long glosses that Tanos cut off are listed as `truncated`.

## How to correct a row

1. Decide the correct value.
2. Edit the cell in the master CSV (`N<level>/<section>/<section>.csv`) and in the entry with the same `no` in each language copy (one folder per language next to the master). Only edit the column that was flagged (for `explainer`, the text in each language).
3. Keep the row order, the row count and the `no` column unchanged, because the entry number is the key between languages.
4. Update or delete the line in the matching errata file. Use a new `status` such as `corrected` when you keep the line as a record.
5. Run `python3 tools/validate_csv.py` and `python3 tools/check_errata.py`.

## Reviewer notes (Japanese polish pass)

`review-notes-japanese.tsv` lists further suspected problems in the Tanos headwords, readings and English glosses that were found while reviewing every Japanese explainer. Columns: `level  section  row  headword  column  problem` (`row` is again the entry number `no`). These are pointers for a human reviewer, not verified corrections; the repository still holds the published value unless an existing errata file says otherwise.

## Translation notes

`translation-notes-<language>.tsv` records places where the Tanos English gloss was wrong or odd and the translator followed the Japanese explainer or dropped something. Columns: `level  section  row  headword  english  translated  reason`. For `kanji` and `vocabulary`, `row` is the entry number `no`; for `grammar` it is the 1-based position of the entry in `N<level>/grammar/grammar.json` (the number in its id, `n4-005` is row 5).
