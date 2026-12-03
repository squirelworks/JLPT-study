There is no official JLPT list. These pages use Jonathan Waller's non-cumulative lists from Tanos.co.uk (CC BY).

# JLPT-study

Study material for the Japanese Language Proficiency Test: grammar, kanji and vocabulary for N5 to N1, in Japanese and thirteen other languages (English, Chinese, Traditional Chinese (Taiwan), Korean, German, Latin, Russian, Vietnamese, Greek, Hindi, Arabic, Kazakh and Mongolian). The kanji and vocabulary lists and the grammar patterns come from Jonathan Waller's Tanos.co.uk lists; the explainers, grammar notes and translations are this project's own.

This is a standalone project. It does not feed SquirrelGo, LanguageStudentDesk or squirrel-lang-data.

| Folder | What it is |
| --- | --- |
| [`data/`](data/README.md) | The study material (documents only): the Japanese masters, one folder per language, the manifest, the errata for the Tanos lists, and the historical Markdown archive. Start with [`data/README.md`](data/README.md). |
| [`app/`](app/README.md) | A native study app on `main` under [`app/native/`](app/native/). The [Android test APK](https://github.com/squirelworks/JLPT-study/releases/tag/app-v1.0.0) is published as a release; nothing is on Play. See the [privacy policy](app/PRIVACY.md). |
| [`tools/`](tools/README.md) | Scripts that build, validate and check the data, and generate the PDFs and the release files. |
| [`docs/`](docs/releases.md) | The release plan and the release notes template. |
| `tests/` | Tests for the tools, with small fixtures. |

## Releases and downloads

The study material will be published as PDFs, one [GitHub Release](https://github.com/squirelworks/JLPT-study/releases) per language, each with the 15 PDFs (grammar, kanji and vocabulary for N5 to N1), a zip and checksums. **No release exists yet**; the first ones will follow the merge of the publication branch into `main`. PDFs and app builds are generated and are never committed. See [`docs/releases.md`](docs/releases.md) for the plan and [`tools/README.md`](tools/README.md) to build them yourself.

## Attribution and licence

Source lists: Jonathan Waller, [https://www.tanos.co.uk/jlpt/](https://www.tanos.co.uk/jlpt/) . Licensed by the author under Creative Commons "BY" ("Use my data!", [http://www.tanos.co.uk/jlpt/sharing/](http://www.tanos.co.uk/jlpt/sharing/), archived: [https://web.archive.org/web/20111014034403/http://www.tanos.co.uk/jlpt/sharing/](https://web.archive.org/web/20111014034403/http://www.tanos.co.uk/jlpt/sharing/) ). The author states only "BY", without a version number; 3.0 was the current version when the page was last updated in October 2011. We used archived copies of his PDFs (Wayback Machine).

The English glosses are reproduced as published by Tanos; the source of those glosses is not stated by the author.

What this project changed in the Tanos material (CC BY asks us to say so):

- converted the published PDFs to CSV and JSON, one row per entry, and added an entry number `no` (the Tanos order within each level);
- for kana-only words, where Tanos prints an empty headword cell, repeated the reading in the headword column; filled the few other empty or unusable cells with our own text;
- in the English copy (the Tanos glosses), only fixed whitespace around commas and parentheses; nothing else was repaired, and every such change is logged;
- added explainers (kanji, vocabulary) and notes with example sentences (grammar) in Japanese, and translations of them into thirteen languages (our own text, not Tanos text; the English copy of kanji and vocabulary holds the Tanos glosses instead).

Errors in the Tanos lists are not silently corrected: they are recorded in [`data/errata/`](data/errata/README.md) and marked in the PDFs.

Our own additions (translations, errata, numbering, PDFs, layout) are licensed under Creative Commons Attribution 4.0 International (CC BY 4.0), [https://creativecommons.org/licenses/by/4.0/](https://creativecommons.org/licenses/by/4.0/) . See [LICENSE](LICENSE). Credit Jonathan Waller for the source lists and this project for our additions.

The code in `tools/` has no licence of its own in this repository. It stays under the licence statement the repository already had (CC BY 4.0 for the repository as a whole); no separate code licence has been added.
