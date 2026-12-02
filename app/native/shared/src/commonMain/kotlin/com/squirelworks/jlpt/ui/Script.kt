package com.squirelworks.jlpt.ui

/** Which bundled face can draw this character. */
enum class ScriptFace {
    Common,
    Arabic,
    Devanagari,
    Cjk,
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
    if (c in 0x1100..0x11FF || c in 0x2E80..0x2FFF || c in 0x3000..0x30FF ||
        c in 0x31F0..0x31FF || c in 0x3400..0x9FFF || c in 0xAC00..0xD7AF ||
        c in 0xF900..0xFAFF || c in 0xFF00..0xFFEF
    ) {
        return ScriptFace.Cjk
    }
    return ScriptFace.Common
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
