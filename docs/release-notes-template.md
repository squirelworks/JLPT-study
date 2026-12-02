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

- `N5-ぶんぽう-$language.pdf` to `N1-ぶんぽう-$language.pdf`: grammar
- `N5-かんじ-$language.pdf` to `N1-かんじ-$language.pdf`: kanji
- `N5-ごい-$language.pdf` to `N1-ごい-$language.pdf`: vocabulary
- `JLPT-study-$language.zip`: all 15 PDFs and `ATTRIBUTION.txt`
- `SHA256SUMS.txt`: check the download with `sha256sum -c SHA256SUMS.txt`

## What is in the PDFs

- Kanji and vocabulary tables start with an entry number in Tanos order, restarting at 1 in each level. The same entry has the same number in every language.
- Marks next to a number: `*` an error in the Tanos source list, `†` text we supplied where Tanos had none, `‡` (translations only) the Tanos English gloss is wrong and this translation follows the correct Japanese meaning. The last page of each PDF explains the marks; the details are in [`data/errata/`](https://github.com/squirelworks/JLPT-study/tree/main/data/errata).

## Source and licence

The lists are Jonathan Waller's Tanos.co.uk JLPT lists (CC BY), converted from the published PDFs; the explainers and the translations are this project's own. The repository and these PDFs are licensed CC BY 4.0. Please credit Jonathan Waller / Tanos.co.uk for the lists.

Release `$tag`, built from commit `$commit` of `main` on $date. Source: https://github.com/squirelworks/JLPT-study
