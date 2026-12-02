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
}
