# Releases

PDFs are never committed. They are published as GitHub Releases, one per language, built from `main` with `tools/make_release.py`. This is the plan; no release exists yet.

## What a release holds

For one language: the 15 PDFs (`N#-grammar-<id>.pdf`, `N#-kanji-<id>.pdf`, `N#-vocabulary-<id>.pdf`, N5 to N1), `JLPT-study-<id>.zip` (the same 15 PDFs plus `ATTRIBUTION.txt`) and `SHA256SUMS.txt`. `<id>` is the language folder name (`japanese`, `english`, `chinese-traditional`, ...). The release text is `RELEASE-NOTES.md`, generated from [`release-notes-template.md`](release-notes-template.md). The notes carry the Tanos credit and the licence wording of the README.

Asset names are plain ASCII with no spaces or parentheses, because GitHub rewrites those characters. They use the language id; the display name ("Traditional Chinese (Taiwan)") stays in the release title and notes. The PDFs that `generate_pdfs.py` writes for local checking keep the older names with the Japanese section name and the display label (`N5-ぶんぽう-English.pdf`); `make_release.py` renames them.

## Naming and tags

| | Rule | Example |
| --- | --- | --- |
| Tag | `<edition>-<language folder>` | `v1-japanese`, `v1-english`, `v1-arabic` |
| Title | `JLPT study: <Language> (<edition>)` (display name) | `JLPT study: Traditional Chinese (Taiwan) (v1)` |
| Edition | `v1` is the first publication of all 14 languages. A fix that touches every language starts the next edition (`v2`). | |
| Re-release of one language | `<edition>.<n>-<language>` | `v1.1-german` |

A release is per language, so one language can be corrected and re-published without touching the others. The release notes say which commit of `main` it was built from.

## Which release is "latest"

Japanese is marked latest until the study app exists (it is deferred indefinitely, see `app/README.md`). `make_release.py all` prints the commands in publication order, Japanese last, and passes `--latest` only for Japanese and `--latest=false` for the others, so GitHub's "latest" is the Japanese release however the others were published.

## Steps (after the merge to `main`)

1. On a clean checkout of `main`, install the fonts and Python packages listed in [`data/README.md`](../data/README.md#generating-the-pdfs).
2. Run the checks in [`tools/README.md`](../tools/README.md) (`validate_csv`, `check_errata`, and so on).
3. `python tools/make_release.py all --output ~/jlpt-release` (or one language). The output folder must be outside the repository.
4. Open a few PDFs from each script (the font check procedure is in `tools/README.md`).
5. Run the printed `gh release create ...` commands, other languages first, Japanese last.
6. Verify that the Japanese release is shown as latest and that the links in the PDF legend (`data/errata/` on `main`) work.

An optional later step is a GitHub Action that builds the PDFs when a tag is pushed.
