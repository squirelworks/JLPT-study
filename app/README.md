# app

The native study app for the material in [`data/`](../data/README.md). It is a Kotlin and Compose Multiplatform project: a shared module, plus a thin Android app and a thin desktop app (Linux, Windows, macOS). It is not a WebView. It works offline, with no account and no network.

This is the draft on `app-dev`. There is no CI workflow and no release for this app. Packaging is configured and is not run from a normal build.

## Layout

```
app/native/          Gradle project (Kotlin DSL)
  shared/            parsers, settings, Compose UI
  android/           Android activity
  desktop/           desktop window
  licenses/          SIL Open Font License for the bundled fonts
```

`shared` is the program. `android` and `desktop` only open a window and hand the shared UI a place to read the study files and a place to save settings.

## Data

The study files stay in [`data/`](../data/README.md). They are not copied into git. The `copyStudyData` task copies `manifest.json`, `errata/`, and `N5`–`N1` into `shared/build/generated/jlpt-data`, which is gitignored, and the app reads those files as classpath resources. From `app/native` that directory is `../../data`.

The app uses `data/manifest.json` for the languages (including right-to-left and which ones are complete), the native names, and the entry counts. Incomplete languages are not offered. Vocabulary and kanji keep the Tanos `no`, which restarts at 1 in each level. Cumulative mode lists the chosen level first, then the easier levels, each still in Tanos order. Grammar text comes from the selected language and falls back to Japanese, then English, when a field is blank. On-yomi and kun-yomi are shown as written, including the dots and dashes. Errata marks (`*`, `†`, `‡`) are shown in the kanji and vocabulary lists, with the same legend as the PDFs. `+` is reserved and does not appear. Traditional Chinese conversion notes do not get `‡`.

## Build

JDK 17 or newer. The Android module also needs an Android SDK (compile SDK 37, minimum 24). Desktop run and the unit tests do not need the SDK, but configuring the project does, because the Android plugin is applied.

```bash
cd app/native
./gradlew :shared:jvmTest
./gradlew :desktop:run
```

`:desktop:run` opens the app on this computer. `packageDistributionForCurrentOS` is set up for a dmg, msi, or deb and is not part of the commands above. Do not commit anything under `build/`.

Settings are saved on desktop in `~/.jlpt-study/settings.json`, and on Android in the app's private preferences.

Fonts and their licence are listed in [`THIRD-PARTY.md`](THIRD-PARTY.md).
