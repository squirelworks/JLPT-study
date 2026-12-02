# app

**A draft native app exists on the `app-dev` branch ([PR #47](https://github.com/squirelworks/JLPT-study/pull/47), still a draft). It is not finished, not built for release, and not published. It is not part of the merge of `language-branches` into `main`.** The project's focus is the data and the published PDFs (see the [root README](../README.md) and [`docs/releases.md`](../docs/releases.md)); the app comes later, and its schedule is open.

This folder holds only this note on `language-branches`; the app's source is on `app-dev` (under `app/native`) and stays there until the owner decides.

The idea: a native study app (not a WebView app, in line with the SquirrelGo and Squirrelsoft apps) for JLPT grammar, kanji and vocabulary, built only on the material in [`data/`](../data/README.md), offline, with no server and no account.

- Flow: choose a language (default Japanese; the choice is saved), then the level (N5 to N1), then Grammar, Kanji or Vocabulary, with a non-cumulative or cumulative choice (cumulative also pulls in the lower levels) that can be saved.
- It reads the files under `data/` as they are. The entry numbers (`no`), the grammar ids and [`data/manifest.json`](../data/manifest.json) are what it uses.
- Standalone: it does not feed SquirrelGo or squirrel-lang-data.

The plan, open questions and checklist are in [issue #34](https://github.com/squirelworks/JLPT-study/issues/34); the folder layout is in [issue #36](https://github.com/squirelworks/JLPT-study/issues/36). When the app is released, its builds are published as Releases and are never committed.
