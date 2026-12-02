There is no official JLPT list. These pages use Jonathan Waller's non-cumulative lists from Tanos.co.uk (CC BY).

# JLPT-study

Study notes for the Japanese Language Proficiency Test: grammar, kanji and vocabulary for N5 to N1, in Japanese and thirteen other languages. The pattern lists are Jonathan Waller's Tanos.co.uk lists. Explainers in this repository are original study notes.

This is a standalone project. It does not feed SquirrelGo or squirrel-lang-data.

| Folder | What it is |
| --- | --- |
| [`data/`](data/README.md) | The study material (documents only): the Japanese masters, one folder per language, the grammar schema, errata for the Tanos lists, and the historical Markdown archive. Start with [`data/README.md`](data/README.md). |
| [`app/`](app/README.md) | The native study app. Not built yet; it will be built on `data/`. See [issue #34](https://github.com/squirelworks/JLPT-study/issues/34). |
| [`tools/`](tools/README.md) | Scripts that build, validate and check the data, and generate the PDFs. |
| `tests/` | Tests for the tools, with small fixtures. |

PDFs and app builds are generated and are never committed; they are published as GitHub Releases, one per language.

## Attribution and licence

The lists are from Jonathan Waller's Tanos.co.uk (JLPT Resources), used under CC BY, via archived copies (Wayback Machine). Kanji and vocabulary entries, including the on-yomi and kun-yomi marks, follow the Tanos lists as published; known problems in them are recorded in [`data/errata/`](data/errata/README.md) and not silently repaired.

This repository is licensed under [CC BY 4.0](LICENSE). Attribute Jonathan Waller / Tanos.co.uk for the lists and this repository for the explainers.
