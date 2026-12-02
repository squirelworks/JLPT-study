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
                ScriptFace.Cjk to "日本語",
                ScriptFace.Common to " ",
                ScriptFace.Arabic to "العربية",
                ScriptFace.Common to " ",
                ScriptFace.Devanagari to "हिन्दी",
            ),
            runs,
        )
    }

    @Test
    fun keepsKanaWithTheCjkFace() {
        assertEquals(ScriptFace.Cjk, scriptFace('あ'))
        assertEquals(ScriptFace.Cjk, scriptFace('カ'))
        assertEquals(ScriptFace.Cjk, scriptFace('漢'))
        assertEquals(ScriptFace.Cjk, scriptFace('한'))
        assertEquals(ScriptFace.Common, scriptFace('-'))
        assertEquals(ScriptFace.Common, scriptFace('.'))
    }
}
