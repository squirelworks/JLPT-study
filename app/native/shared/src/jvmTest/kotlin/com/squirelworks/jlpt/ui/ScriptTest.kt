package com.squirelworks.jlpt.ui

import kotlin.test.Test
import kotlin.test.assertEquals

class ScriptTest {
    @Test
    fun splitsMixedScripts() {
        val runs = scriptRuns("N4 Hello 日本語 العربية हिन्दी")
        assertEquals(
            listOf(
                ScriptFace.Common to "N4 Hello ",
                ScriptFace.Han to "日本語",
                ScriptFace.Common to " ",
                ScriptFace.Arabic to "العربية",
                ScriptFace.Common to " ",
                ScriptFace.Devanagari to "हिन्दी",
            ),
            runs,
        )
    }

    @Test
    fun separatesKanaHangulAndHan() {
        assertEquals(ScriptFace.Kana, scriptFace('あ'))
        assertEquals(ScriptFace.Kana, scriptFace('カ'))
        assertEquals(ScriptFace.Han, scriptFace('漢'))
        assertEquals(ScriptFace.Han, scriptFace('角'))
        assertEquals(ScriptFace.Hangul, scriptFace('한'))
        assertEquals(ScriptFace.Common, scriptFace('-'))
        assertEquals(ScriptFace.Common, scriptFace('.'))
    }

    @Test
    fun chineseAndKoreanContentUseTheirHanFace() {
        assertEquals(HanRegion.Simplified, hanRegionFor("zh-Hans"))
        assertEquals(HanRegion.Traditional, hanRegionFor("zh-Hant-TW"))
        assertEquals(HanRegion.Korean, hanRegionFor("ko"))
        assertEquals(HanRegion.Japanese, hanRegionFor("ja"))
        assertEquals(HanRegion.Japanese, hanRegionFor("en"))
        assertEquals(HanRegion.Japanese, hanRegionFor("ar"))
    }

    @Test
    fun japaneseFieldsStayJapaneseEvenWhenTheLanguageIsChinese() {
        assertEquals(CjkFace.Japanese, cjkFace(ScriptFace.Han, HanRegion.Japanese))
        assertEquals(CjkFace.Japanese, cjkFace(ScriptFace.Kana, HanRegion.Simplified))
        assertEquals(CjkFace.Japanese, cjkFace(ScriptFace.Kana, HanRegion.Korean))
        assertEquals(CjkFace.Simplified, cjkFace(ScriptFace.Han, HanRegion.Simplified))
        assertEquals(CjkFace.Traditional, cjkFace(ScriptFace.Han, HanRegion.Traditional))
        assertEquals(CjkFace.Korean, cjkFace(ScriptFace.Han, HanRegion.Korean))
        assertEquals(CjkFace.Korean, cjkFace(ScriptFace.Hangul, HanRegion.Japanese))
        assertEquals(CjkFace.Korean, cjkFace(ScriptFace.Hangul, HanRegion.Simplified))
        assertEquals(null, cjkFace(ScriptFace.Arabic, HanRegion.Simplified))
        assertEquals(null, cjkFace(ScriptFace.Devanagari, HanRegion.Korean))
        // A Chinese explainer that quotes kana still sends the kana to the Japanese face.
        val runs = scriptRuns("拐角（かど）")
        val han = runs.first { it.first == ScriptFace.Han }
        val kana = runs.first { it.first == ScriptFace.Kana }
        assertEquals("かど", kana.second)
        assertEquals(CjkFace.Simplified, cjkFace(han.first, HanRegion.Simplified))
        assertEquals(CjkFace.Japanese, cjkFace(kana.first, HanRegion.Simplified))
    }

    @Test
    fun localeTagSelectsTheRegionalLanguage() {
        assertEquals("ja", localeTagFor(ScriptFace.Han, HanRegion.Japanese, "en"))
        assertEquals("ja", localeTagFor(ScriptFace.Kana, HanRegion.Simplified, "zh-Hans"))
        assertEquals("ja", localeTagFor(ScriptFace.Kana, HanRegion.Korean, "ko"))
        assertEquals("zh-Hans", localeTagFor(ScriptFace.Han, HanRegion.Simplified, "zh-Hans"))
        assertEquals("zh-Hant-TW", localeTagFor(ScriptFace.Han, HanRegion.Traditional, "zh-Hant-TW"))
        assertEquals("ko", localeTagFor(ScriptFace.Han, HanRegion.Korean, "ko"))
        assertEquals("ko", localeTagFor(ScriptFace.Hangul, HanRegion.Japanese, "ja"))
        assertEquals("ar", localeTagFor(ScriptFace.Arabic, HanRegion.Japanese, "ar"))
        assertEquals("hi", localeTagFor(ScriptFace.Devanagari, HanRegion.Japanese, "hi"))
        listOf("ru", "mn", "kk", "el", "vi", "de", "la", "en").forEach { code ->
            assertEquals(code, localeTagFor(ScriptFace.Common, HanRegion.Japanese, code))
        }
        // 骨 直 誤 are Han. Japanese text is tagged ja so the system font uses Japanese shapes.
        val shapes = scriptRuns("骨直誤").map { localeTagFor(it.first, HanRegion.Japanese, "ja") }
        assertEquals(listOf("ja"), shapes)
        val quoted = scriptRuns("拐角（かど）")
        assertEquals("zh-Hans", localeTagFor(quoted.first { it.first == ScriptFace.Han }.first, HanRegion.Simplified, "zh-Hans"))
        assertEquals("ja", localeTagFor(quoted.first { it.first == ScriptFace.Kana }.first, HanRegion.Simplified, "zh-Hans"))
    }
}
