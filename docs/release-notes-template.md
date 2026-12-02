<!-- Template for the notes of one release. tools/make_release.py fills in the dollar-sign fields and
writes the result to RELEASE-NOTES.md next to the PDFs. Do not repeat the project notice
here; it is in the README and on the first page of every PDF. -->
# JLPT study: $language ($native_name), $edition

Grammar, kanji and vocabulary for JLPT N5 to N1 in $language: 15 PDFs (one per level and section) and one zip with all of them.

| Section | Entries (N5 to N1) |
| --- | --- |
| ぶんぽう (grammar) | $grammar |
| かんじ (kanji) | $kanji |
| ごい (vocabulary) | $vocabulary |

## Files

- `N5-grammar-$lang_id.pdf` to `N1-grammar-$lang_id.pdf`: grammar (ぶんぽう)
- `N5-kanji-$lang_id.pdf` to `N1-kanji-$lang_id.pdf`: kanji (かんじ)
- `N5-vocabulary-$lang_id.pdf` to `N1-vocabulary-$lang_id.pdf`: vocabulary (ごい)
- `JLPT-study-$lang_id.zip`: all 15 PDFs and `ATTRIBUTION.txt`
- `SHA256SUMS.txt`: check the download with `sha256sum -c SHA256SUMS.txt`

## What is in the PDFs

- Kanji and vocabulary tables start with an entry number in Tanos order, restarting at 1 in each level. The same entry has the same number in every language.
- Marks next to a number: `*` an error in the Tanos source list, `†` text we supplied where Tanos had none, `‡` (translations only) the Tanos English gloss is wrong and this translation follows the correct Japanese meaning. The last page of each PDF explains the marks; the details are in [`data/errata/`](https://github.com/squirelworks/JLPT-study/tree/main/data/errata).

## Source and licence

Source lists: Jonathan Waller, https://www.tanos.co.uk/jlpt/ . Licensed by the author under Creative Commons "BY" ("Use my data!", http://www.tanos.co.uk/jlpt/sharing/, archived: https://web.archive.org/web/20111014034403/http://www.tanos.co.uk/jlpt/sharing/ ). The author states only "BY", without a version number; 3.0 was the current version when the page was last updated in October 2011.

The English glosses are reproduced as published by Tanos; the source of those glosses is not stated by the author.

Our own additions (translations, errata, numbering, PDFs, layout) are licensed under Creative Commons Attribution 4.0 International (CC BY 4.0), https://creativecommons.org/licenses/by/4.0/ . Please credit Jonathan Waller for the source lists and this project for our additions.

Release `$tag`, built from commit `$commit` of `main` on $date. Source: https://github.com/squirelworks/JLPT-study
