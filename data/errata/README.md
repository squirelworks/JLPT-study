# Errata for the Tanos source data

Level folders such as `N5/` are relative to `data/`; the `tools/` commands are run from the repository root.

The vocabulary and kanji lists in this repository follow the Tanos JLPT resource lists as published. Where the published data contains an error, the repository keeps the published value and the error is flagged here, so that a person can find it and decide on a correction. Nothing in these files has been silently repaired. The project-wide notice about the lists not being official JLPT lists is in the root README and is not repeated in these files.

## Files

| File | Content |
|---|---|
| `N<level>-vocabulary.tsv` | Flagged rows of `N<level>/vocabulary/vocabulary.csv` (and of its English copy for `explainer`) |
| `N<level>-kanji.tsv` | Flagged rows of `N<level>/kanji/kanji.csv` (and of its English copy for `explainer`) |
| `summary.tsv` | Counts per level, section, category and status, plus a `TOTAL` line per file. Generated: `python3 tools/build_errata_summary.py` (CI runs it with `--check`) |
| `review-notes-japanese.tsv` | Further suspected Tanos problems found in the Japanese review (see below) |
| `translation-notes-<language>.tsv` | Where a translation follows the Japanese meaning instead of a wrong Tanos English gloss (see below) |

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
  - `fixed-by-us`: a mechanical repair by this project, never a change of meaning: a PDF line wrap split a word and we joined it, or whitespace around punctuation was normalised (see `spacing-fixed`). `tanos_value` is the text before the repair and `repo_value` the text now.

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
| `spacing-fixed` | Whitespace in an English gloss was normalised: a space added after a comma, or a stray space inside a parenthesis removed. One row per changed cell (English copy only), so the change is not silent. No mark in the PDFs. |
| `unverified-glyph` | The PDF prints a missing-glyph box, so the character could not be read. |
| `other` | Anything else worth a look: dated spellings, raw dictionary tags in a gloss, bare kanji used as vocabulary, unusual readings, headwords that Tanos leaves blank. |

## Conventions that apply to every level

- **Empty headword cell.** For kana-only words Tanos prints an empty headword cell, and the master CSV repeats the reading in the `vocab` column. N1 lists every such row (status `filled-by-us`). N2 to N5 have one summary line each.
- **Empty on-yomi.** Many kanji, mostly names, have no on-yomi in the list. They are listed as `missing-empty`. Empty kun-yomi cells are normal for kanji and are not listed.
- **English gloss spacing.** The N2, N3, N4 and N5 lists print many glosses with no space after a comma (`to be,to have`), the N1 list with one. The English copy now has `, ` everywhere (`spacing-fixed` rows, one per changed cell). Where an `explainer` row of another category covers the same cell, its `repo_value` shows the spaced text and `tanos_value` the published one. Nothing else in a gloss was touched: typos, truncations, trailing commas, ellipses and tags stay as published.
- **Not listed row by row:** inconsistent capitalisation of glosses and glosses that contain raw dictionary language tags (listed only where a verifier flagged the row). Long glosses that Tanos cut off are listed as `truncated`.

## How to correct a row

1. Decide the correct value.
2. Edit the cell in the master CSV (`N<level>/<section>/<section>.csv`) and in the entry with the same `no` in each language copy (one folder per language next to the master). Only edit the column that was flagged (for `explainer`, the text in each language).
3. Keep the row order, the row count and the `no` column unchanged, because the entry number is the key between languages.
4. Update the line in the matching errata file: set `repo_value` to the new cell, set `status` to `fixed-by-us` and say in `note` what you decided. (`check_errata.py` only accepts the three statuses above, and it checks that `repo_value` is what the repository holds.)
5. Run `python3 tools/build_errata_summary.py`, then `python3 tools/validate_csv.py` and `python3 tools/check_errata.py`.

## Reviewer notes (Japanese polish pass)

`review-notes-japanese.tsv` lists further suspected problems in the Tanos headwords, readings and English glosses that were found while reviewing every Japanese explainer. Columns: `level  section  row  headword  column  problem` (`row` is again the entry number `no`). These are pointers for a human reviewer, not verified corrections; the repository still holds the published value unless an existing errata file says otherwise. All 293 are judgement calls (non-standard headwords such as 明い, readings that do not fit, glosses that belong to another word, kanji with a missing or odd on-yomi), so none has been applied; each one gives its entry the `*` mark in the PDFs. By level and section: N5 vocabulary 5, N4 vocabulary 5, N3 vocabulary 35, N3 kanji 127, N2 vocabulary 12, N2 kanji 13, N1 vocabulary 52, N1 kanji 44. `column` is the flagged cell (`explainer` means the Tanos English gloss); `reading/explainer` marks two rows where both are affected.

## Repairs to our own text

Mechanical repairs to translations (our text, not Tanos text) are not errata rows; they are recorded in the git history and in the pull request. The only ones so far (#16 second pass): two zero-width spaces removed from Kazakh N2 kanji 90, and a double space removed from Korean N1 kanji 975. The Japanese master was checked for outer or double spaces, invisible and broken characters, full-width letters in headwords and readings, non-kana in readings and on-yomi/kun-yomi cells, and markup; nothing needed repair (the Tanos dashes and dots are untouched).

## Translation notes

`translation-notes-<language>.tsv` records places where the Tanos English gloss was wrong or odd and the translator followed the Japanese explainer or dropped something. Columns: `level  section  row  headword  english  translated  reason`. For `kanji` and `vocabulary`, `row` is the entry number `no`; for `grammar` it is the 1-based position of the entry in `N<level>/grammar/grammar.json` (the number in its id, `n4-005` is row 5).

`translation-notes-chinese-traditional.tsv` uses that same shape for a different kind of decision. `english` is the Simplified explainer (or the Simplified grammar strings, joined with ` ‖ ` when more than one field of the entry was judged) and `translated` is the Traditional text. A row is written where a person chose among OpenCC's one-to-many characters (for example 发→發/髮, 干→幹/乾/干, 钟→鍾/鐘, 划→划/劃), or where Taiwan wording differs from the mainland wording of the Simplified text (for example 软件→軟體, 质量→品質, 语法→文法, 公共汽车→公車), including phrase-list substitutions that were refused because they would change the meaning (連接 not 連線, 通過 not 透過, 文件 not 檔案). Mechanical glyph variants from OpenCC `s2tw` (為, 著, 裡, 麵, 眾, and so on) are not listed one by one. These rows are conversion choices, not wrong Tanos English glosses, so they do **not** get the `‡` mark in the PDF and the Traditional Chinese legend does not list `‡` (`NOTES_WITHOUT_MARK` in `tools/errata_marks.py`). The file is still checked by `tools/check_errata.py`. No native speaker has reviewed this conversion.

## Marks in the PDFs

The number column of every kanji and vocabulary PDF marks the entries that have errata, so a reader who only holds the PDF sees where the source needs care. The marks are computed when the PDF is built (`tools/errata_marks.py`); the `no` column in the CSV files stays a plain number. An entry can carry several marks, written in this order, for example `12*†`. A legend on the last page of each PDF explains them and links to this folder (the link points to `main`, which gets `data/` when the publication branch is merged).

| Mark | Meaning | Where it comes from | Shown in |
|---|---|---|---|
| `*` | Error in the Tanos source list | Every row with status `as-published` in `N<level>-<section>.tsv`, and every row of `review-notes-japanese.tsv` | every language, Japanese included |
| `†` | Cell empty or unusable in Tanos; the text was supplied by this project, please check | Rows with status `filled-by-us` in `N<level>-<section>.tsv`, except the kana-only-headword convention rows (see above), which get no mark | every language |
| `‡` | The Tanos English gloss is wrong; this translation follows the correct Japanese meaning | Rows of `translation-notes-<language>.tsv`, except `chinese-traditional` (its notes are conversion choices, see above) | that language only |
| `+` | Error in our own translation | Reserved. No file marks it yet, so it never appears in a PDF or in the legend | none |

No mark: `fixed-by-us` rows (line-wrap joins, already repaired), the per-level summary lines (`row` is `-`), and grammar rows (grammar is shown in numbered boxes, not in a number column; grammar rows of the translation notes are not marked). The legend of a language lists `‡` only if that language has a translation-notes file that gives the mark (not `chinese-traditional`).

The whole number column (digits and marks) is set in Noto Sans, independent of the script font, so the marks look the same in every language; DejaVu Sans is the fallback. In Arabic the column stays on the right and the mark follows the digits.

`python3 tools/errata_marks.py` prints the number of marked entries per level and section. `python3 tools/check_errata.py` also fails on an unknown `status`, an unexpected column header, a non-numeric `row`, or a `translation-notes-<language>.tsv` whose language does not exist, since any of these would give a wrong mark or drop one silently.
