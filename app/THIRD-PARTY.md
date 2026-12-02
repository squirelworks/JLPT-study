# Third-party notices

The study lists themselves are Jonathan Waller's Tanos JLPT resources, used under CC BY. That attribution is shown in the app. This file covers the fonts bundled with the app.

All of the fonts below are licensed under the [SIL Open Font License 1.1](native/licenses/OFL-1.1.txt). The license is included next to the app. The fonts are not sold on their own, and the reserved font names are unchanged.

| Font | Files | Where it is used |
| --- | --- | --- |
| Noto Sans CJK JP | `notosanscjkjp_regular.otf`, `notosanscjkjp_bold.otf` | Japanese kana and kanji, and the Han and hangul that appear in these lists. Glyphs follow the Japanese region of the font. |
| Noto Sans | `notosans_regular.ttf`, `notosans_bold.ttf` | Latin, Cyrillic (Russian, Kazakh, Mongolian), Greek, and Vietnamese. |
| Noto Sans Arabic | `notosansarabic_regular.ttf`, `notosansarabic_bold.ttf` | Arabic. |
| Noto Sans Devanagari | `notosansdevanagari_regular.ttf`, `notosansdevanagari_bold.ttf` | Hindi. |

Noto Sans CJK JP is version 2.004 (release `Sans2.004`, files dated 2021-04-30) from [notofonts/noto-cjk](https://github.com/notofonts/noto-cjk/releases/tag/Sans2.004), taken from `06_NotoSansCJKjp.zip`. Copyright of Noto CJK belongs to Google and Adobe, as stated in that release.

Noto Sans, Noto Sans Arabic, and Noto Sans Devanagari are the Regular and Bold faces from the Noto project by Google. The copies here are the files shipped in Debian `fonts-noto-core` 20201225-2, which packages upstream Noto under the same OFL terms.

The app does not download fonts at runtime. They live under `app/native/shared/src/commonMain/composeResources/font/`.
