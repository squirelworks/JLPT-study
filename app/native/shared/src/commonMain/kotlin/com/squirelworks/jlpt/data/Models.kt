package com.squirelworks.jlpt.data

/**
 * Levels in Tanos order, easiest first. N5 is the lowest level; N1 is the highest.
 * "Lower than N3" means N4 and N5.
 */
enum class Level {
    N5,
    N4,
    N3,
    N2,
    N1,
    ;

    val difficulty: Int
        get() = ordinal

    companion object {
        fun fromWire(value: String): Level =
            entries.firstOrNull { it.name == value }
                ?: error("Unknown level '$value'")
    }
}

enum class Section(val wire: String) {
    Grammar("grammar"),
    Kanji("kanji"),
    Vocabulary("vocabulary"),
    ;

    companion object {
        fun fromWire(value: String): Section =
            entries.firstOrNull { it.wire == value }
                ?: error("Unknown section '$value'")
    }
}

enum class ScriptDirection {
    Ltr,
    Rtl,
}

data class LevelCount(
    val entries: Int,
    val complete: Boolean,
)

data class Language(
    val code: String,
    val folder: String?,
    val name: String,
    val nativeName: String,
    val direction: ScriptDirection,
    val complete: Boolean,
    val sections: Map<Section, Map<Level, LevelCount>>,
) {
    fun count(section: Section, level: Level): Int =
        sections[section]?.get(level)?.entries ?: 0
}

data class Manifest(
    val schemaVersion: Int,
    val levels: List<Level>,
    val sections: List<Section>,
    val entries: Map<Section, Map<Level, Int>>,
    val languages: List<Language>,
) {
    fun language(code: String): Language? = languages.firstOrNull { it.code == code }

    /** English name, A to Z. Japanese is the default selection, not a pinned row. */
    /** Complete languages only, A to Z by English name. Japanese is the default, not a pinned row. */
    fun languagesForPicker(): List<Language> =
        languages.filter { it.complete }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
}

data class VocabularyRow(
    val no: Int,
    val vocab: String,
    val reading: String,
    val explainer: String,
)

data class KanjiRow(
    val no: Int,
    val kanji: String,
    val onYomi: String,
    val kunYomi: String,
    val explainer: String,
)

data class GrammarExample(
    val ja: String,
    val reading: String,
    val translation: String,
)

data class GrammarEntry(
    val id: String,
    val pattern: String,
    val reading: String,
    val meaning: String,
    val formation: String,
    val notes: List<String>,
    val examples: List<GrammarExample>,
    val related: List<String>,
) {
    val level: Level
        get() = levelOfGrammarId(id)

    val no: Int
        get() = numberOfGrammarId(id)
}

data class StudyEntry(
    val key: String,
    val section: Section,
    val level: Level,
    val no: Int,
    val grammarId: String?,
    /** Tanos number, or the grammar id. In cumulative mode a level prefix is added for kanji and vocabulary. */
    val numberLabel: String,
    val title: String,
    val reading: String,
    val onYomi: String,
    val kunYomi: String,
    val body: String,
    val marks: String,
    val grammar: GrammarEntry?,
    val searchText: String,
)

data class StudyPage(
    val section: Section,
    val chosen: Level,
    val cumulative: Boolean,
    val easiestFirst: Boolean,
    val entries: List<StudyEntry>,
)

fun levelOfGrammarId(id: String): Level {
    val match = GRAMMAR_ID.matchEntire(id) ?: error("Bad grammar id '$id'")
    return Level.fromWire("N${match.groupValues[1]}")
}

fun numberOfGrammarId(id: String): Int {
    val match = GRAMMAR_ID.matchEntire(id) ?: error("Bad grammar id '$id'")
    return match.groupValues[2].toInt()
}

private val GRAMMAR_ID = Regex("^n([1-5])-([0-9]{3})$")
