# app

The native study app for the material in [`data/`](../data/README.md). It is a Kotlin and Compose Multiplatform project: a shared module, plus a thin Android app and a thin desktop app (Linux, Windows, macOS). It is not a WebView. It works offline, with no account and no network.

The source is on `main` under `app/native/`. Desktop packaging is configured and is not run from a normal build. Nothing is published to Play. A signed test APK is in the [app-v1.0.0 release](https://github.com/squirelworks/JLPT-study/releases/tag/app-v1.0.0) and can also be built by hand; see below. The [privacy policy](PRIVACY.md) is in this folder.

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

The study files stay in [`data/`](../data/README.md). They are not copied into git. The `copyStudyData` task copies `manifest.json`, `references.json`, `errata/`, and `N5`–`N1` into `shared/build/generated/jlpt-data`, which is gitignored, and the app reads those files as classpath resources. From `app/native` that directory is `../../data`. `references.json` is the References screen: external pages named in the README and in `data/README.md`. Opening one uses the system browser. The app does not request the INTERNET permission.

The app uses `data/manifest.json` for the languages (including right-to-left and which ones are complete), the native names, and the entry counts. Incomplete languages are not offered. Vocabulary and kanji keep the Tanos `no`, which restarts at 1 in each level. Cumulative mode lists the chosen level first, then the easier levels, each still in Tanos order. Grammar text comes from the selected language and falls back to Japanese, then English, when a field is blank. On-yomi and kun-yomi are shown as written, including the dots and dashes. Errata marks (`*`, `†`, `‡`) are shown in the kanji and vocabulary lists, with the same legend as the PDFs. `+` is reserved and does not appear. Traditional Chinese conversion notes do not get `‡`.

## Build

JDK 17 or newer. The Android module also needs an Android SDK (compile SDK 37, minimum 24). Desktop run and the unit tests do not need the SDK, but configuring the project does, because the Android plugin is applied.

```bash
cd app/native
./gradlew :shared:jvmTest
./gradlew :desktop:run
```

`:desktop:run` opens the app on this computer. `packageDistributionForCurrentOS` is set up for a dmg, msi, or deb and is not part of the commands above. Do not commit anything under `build/`, and do not commit the APK.

### Android test APK

The release build is signed with the committed debug keystore at `app/native/android/debug.keystore` (`storePassword` `android`, `keyAlias` `androiddebugkey`, `keyPassword` `android`). It is the same debug key LanguageStudentDesk uses for its test APKs, so a build of this app can be installed over an LSD-signed test build. It is not a Play upload key. The application id is `com.squirelworks.jlpt` and `versionName` is `1.0.0`. Minify is off.

```bash
cd app/native
./gradlew :android:assembleRelease
```

The APK is `app/native/android/build/outputs/apk/release/`. That directory is gitignored.

A local `assembleRelease` was checked with `apksigner verify --print-certs` and `aapt dump badging`. The signing certificate SHA-256 is `cdec9f5cd92ed1608c0c9457699a25ad2101bd1e52accd11197beaf672ddb369`, the same certificate as the LanguageStudentDesk debug keystore (the keystore file is a byte-for-byte copy). The package is `com.squirelworks.jlpt`, `versionName` is `1.0.0`, and `minSdk` is 24. The study files (`manifest.json`, `references.json`, `errata/`, `N5`–`N1`) are inside the APK. The Noto fonts are not: Android uses the system fonts, and the font files ship only in the desktop build. It has not been installed or launched on a device or an emulator.

GitHub Actions workflow [`.github/workflows/app-apk.yml`](../.github/workflows/app-apk.yml) builds the same APK when someone starts it by hand (`workflow_dispatch` only: Actions → JLPT study test APK → Run workflow). It does not run on push, pull request, or a schedule. It runs the unit tests, then `assembleRelease`, names the file `jlpt-study-test-<short sha>.apk`, prints the SHA-256 in the job summary, and uploads the APK as an artifact kept for 7 days. It does not create a release and it uses no secrets.

Settings are saved on desktop in `~/.jlpt-study/settings.json`, and on Android in the app's private preferences.

Fonts and their licence are listed in [`THIRD-PARTY.md`](THIRD-PARTY.md). They ship only in the desktop build.
