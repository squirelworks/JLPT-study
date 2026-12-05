package com.squirelworks.jlpt.ui

/**
 * Which script a character belongs to. Han, kana, and hangul are separate
 * because they do not share one regional face.
 */
enum class ScriptFace {
    Common,
    Arabic,
    Devanagari,
    Kana,
    Hangul,
    Han,
}

/** Regional form for Han. Kana is always Japanese. Hangul is always Korean. */
enum class HanRegion {
    Japanese,
    Simplified,
    Traditional,
    Korean,
}

enum class CjkFace {
    Japanese,
    Simplified,
    Traditional,
    Korean,
}

/**
 * Chinese in this repository is simplified (`data/README.md`, folder `chinese`).
 * Korean content uses the Korean face so hangul and hanja take Korean forms.
 * Every other language keeps Han in the Japanese face.
 */
fun hanRegionFor(languageCode: String): HanRegion = when (languageCode) {
    "zh-Hans" -> HanRegion.Simplified
    "zh-Hant-TW" -> HanRegion.Traditional
    "ko" -> HanRegion.Korean
    else -> HanRegion.Japanese
}

fun scriptFace(ch: Char): ScriptFace {
    val c = ch.code
    if (c in 0x0600..0x06FF || c in 0x0750..0x077F || c in 0x08A0..0x08FF ||
        c in 0xFB50..0xFDFF || c in 0xFE70..0xFEFF
    ) {
        return ScriptFace.Arabic
    }
    if (c in 0x0900..0x097F || c in 0xA8E0..0xA8FF || c in 0x1CD0..0x1CFF) {
        return ScriptFace.Devanagari
    }
    if (c in 0x3040..0x30FF || c in 0x31F0..0x31FF || c in 0xFF65..0xFF9F) {
        return ScriptFace.Kana
    }
    if (c in 0x1100..0x11FF || c in 0x3130..0x318F || c in 0xAC00..0xD7AF) {
        return ScriptFace.Hangul
    }
    if (c in 0x2E80..0x2FFF || c in 0x3000..0x303F || c in 0x31C0..0x31EF ||
        c in 0x3400..0x9FFF || c in 0xF900..0xFAFF || c in 0xFF00..0xFF64
    ) {
        return ScriptFace.Han
    }
    return ScriptFace.Common
}

/**
 * BCP 47 tag for one script run, so a system font draws the right regional shapes.
 *
 * Japanese text is `ja`, including kana quoted inside another language.
 * Simplified Chinese Han is `zh-Hans`. Traditional Chinese (Taiwan) Han is
 * `zh-Hant-TW`. Korean hangul and hanja are `ko`. Every other run uses
 * [languageCode], the gloss language from the manifest (`ar`, `hi`, `ru`,
 * `mn`, `kk`, `el`, `vi`, and the rest). Japanese master fields pass `ja`
 * as [languageCode] as well as [HanRegion.Japanese].
 */
fun localeTagFor(face: ScriptFace, han: HanRegion, languageCode: String): String = when (cjkFace(face, han)) {
    CjkFace.Japanese -> "ja"
    CjkFace.Simplified -> "zh-Hans"
    CjkFace.Traditional -> "zh-Hant-TW"
    CjkFace.Korean -> "ko"
    null -> languageCode
}

/**
 * Kana stays on the Japanese face even inside a Chinese or Korean sentence.
 * Hangul stays on the Korean face. Han follows [han], which is Japanese for
 * master fields and the language's region for explainers and translations.
 */
fun cjkFace(script: ScriptFace, han: HanRegion): CjkFace? = when (script) {
    ScriptFace.Kana -> CjkFace.Japanese
    ScriptFace.Hangul -> CjkFace.Korean
    ScriptFace.Han -> when (han) {
        HanRegion.Japanese -> CjkFace.Japanese
        HanRegion.Simplified -> CjkFace.Simplified
        HanRegion.Traditional -> CjkFace.Traditional
        HanRegion.Korean -> CjkFace.Korean
    }
    else -> null
}

fun scriptRuns(text: String): List<Pair<ScriptFace, String>> {
    if (text.isEmpty()) return emptyList()
    val runs = ArrayList<Pair<ScriptFace, String>>()
    val buffer = StringBuilder()
    var face = scriptFace(text[0])
    for (ch in text) {
        val next = scriptFace(ch)
        if (next != face) {
            runs.add(face to buffer.toString())
            buffer.clear()
            face = next
        }
        buffer.append(ch)
    }
    if (buffer.isNotEmpty()) runs.add(face to buffer.toString())
    return runs
}
