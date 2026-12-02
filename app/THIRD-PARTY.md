# Third-party notices

The study lists themselves are Jonathan Waller's Tanos JLPT resources, used under CC BY. That attribution is shown in the app. This file covers the fonts bundled with the app.

All of the fonts below are licensed under the [SIL Open Font License 1.1](native/licenses/OFL-1.1.txt). The license is included next to the app. The fonts are not sold on their own, and the reserved font names are unchanged.

| Font | Files | Where it is used |
| --- | --- | --- |
| Noto Sans CJK JP | `notosanscjkjp_regular.otf`, `notosanscjkjp_bold.otf` | Japanese headwords, kana, on-yomi, and kun-yomi. Glyphs follow the Japanese region. |
| Noto Sans CJK SC | `notosanscjksc_regular.otf`, `notosanscjksc_bold.otf` | Simplified Chinese explanations, glosses, and grammar text. |
| Noto Sans CJK TC | `notosanscjktc_regular.otf`, `notosanscjktc_bold.otf` | Traditional Chinese explanations (`chinese-traditional`, Taiwan forms). |
| Noto Sans CJK KR | `notosanscjkkr_regular.otf`, `notosanscjkkr_bold.otf` | Korean explanations, including hangul and hanja in Korean forms. |
| Noto Sans | `notosans_regular.ttf`, `notosans_bold.ttf` | Latin, Cyrillic (Russian, Kazakh, Mongolian), Greek, and Vietnamese. |
| Noto Sans Arabic | `notosansarabic_regular.ttf`, `notosansarabic_bold.ttf` | Arabic. |
| Noto Sans Devanagari | `notosansdevanagari_regular.ttf`, `notosansdevanagari_bold.ttf` | Hindi. |

Noto Sans CJK JP, KR, SC, and TC are version 2.004 (release `Sans2.004`, files dated 2021-04-30) from [notofonts/noto-cjk](https://github.com/notofonts/noto-cjk/releases/tag/Sans2.004). JP is from `06_NotoSansCJKjp.zip`, KR from `07_NotoSansCJKkr.zip`, SC from `08_NotoSansCJKsc.zip`, and TC from `09_NotoSansCJKtc.zip`. The `chinese` copy is simplified and uses SC. The `chinese-traditional` copy is Traditional Chinese (Taiwan) and uses TC. Copyright of Noto CJK belongs to Google and Adobe, as stated in that release.

A line of study text can use more than one of these faces. The Japanese master fields stay on JP. The selected language's own sentences use that language's face. If a glyph is missing from the first face, drawing falls through Noto Sans, then JP, SC, TC, and KR, then Arabic and Devanagari.

Noto Sans, Noto Sans Arabic, and Noto Sans Devanagari are the Regular and Bold faces from the Noto project by Google. The copies here are the files shipped in Debian `fonts-noto-core` 20201225-2, which packages upstream Noto under the same OFL terms.

The app does not download fonts at runtime. They live under `app/native/shared/src/commonMain/composeResources/font/`.
