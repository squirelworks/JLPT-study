# app

A native study app for JLPT grammar, kanji and vocabulary, built only on the material in [`data/`](../data/README.md). It is **not built yet**: it is the last stage of the project, after the data is finished and published.

- **Native, not a WebView app**, in line with the SquirrelGo and Squirrelsoft apps. Works fully offline, no server and no account.
- Flow: choose a language (default Japanese; the choice is saved), then the levels N5 to N1, then Grammar, Kanji or Vocabulary, with a non-cumulative or cumulative choice (cumulative pulls in the lower levels) that can be saved.
- The app reads the files under `data/` as they are. The entry numbers (`no`), the grammar ids and, later, `data/manifest.json` are what it will use.
- Standalone: it does not feed SquirrelGo or squirrel-lang-data.

The plan, open questions and checklist are in [issue #34](https://github.com/squirelworks/JLPT-study/issues/34); the folder layout is in [issue #36](https://github.com/squirelworks/JLPT-study/issues/36). App source and build files will go in this folder, and app builds will be published as Releases, not committed.
