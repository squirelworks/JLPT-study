package com.squirelworks.jlpt.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object GrammarParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): List<GrammarEntry> =
        json.decodeFromString<List<GrammarDto>>(text).map { it.toEntry() }
}

/**
 * A language file is used wherever it has text. A blank field falls back to
 * the Japanese master, then to English. Readings, patterns and example
 * sentences are not rewritten; a missing translation does not invent one.
 */
internal fun mergeGrammar(
    selected: GrammarEntry?,
    japanese: GrammarEntry,
    english: GrammarEntry?,
): GrammarEntry {
    val en = english ?: japanese
    val sel = selected
    return GrammarEntry(
        id = japanese.id,
        pattern = pick(sel?.pattern, japanese.pattern, en.pattern),
        reading = pick(sel?.reading, japanese.reading, en.reading),
        meaning = pick(sel?.meaning, japanese.meaning, en.meaning),
        formation = pick(sel?.formation, japanese.formation, en.formation),
        notes = pickNotes(sel?.notes, japanese.notes, en.notes),
        examples = mergeExamples(sel?.examples, japanese.examples, en.examples),
        related = pickNotes(sel?.related, japanese.related, en.related),
    )
}

private fun pick(selected: String?, japanese: String, english: String): String =
    when {
        !selected.isNullOrBlank() -> selected
        japanese.isNotBlank() -> japanese
        else -> english
    }

private fun pickNotes(selected: List<String>?, japanese: List<String>, english: List<String>): List<String> =
    when {
        !selected.isNullOrEmpty() && selected.any { it.isNotBlank() } -> selected
        japanese.any { it.isNotBlank() } -> japanese
        else -> english
    }

private fun mergeExamples(
    selected: List<GrammarExample>?,
    japanese: List<GrammarExample>,
    english: List<GrammarExample>,
): List<GrammarExample> {
    val count = maxOf(japanese.size, english.size, selected?.size ?: 0)
    return (0 until count).map { index ->
        val ja = japanese.getOrNull(index)
        val en = english.getOrNull(index)
        val sel = selected?.getOrNull(index)
        GrammarExample(
            ja = pick(sel?.ja, ja?.ja.orEmpty(), en?.ja.orEmpty()),
            reading = pick(sel?.reading, ja?.reading.orEmpty(), en?.reading.orEmpty()),
            translation = pick(sel?.translation, ja?.translation.orEmpty(), en?.translation.orEmpty()),
        )
    }
}

@Serializable
private data class GrammarDto(
    val id: String,
    val pattern: String = "",
    val reading: String = "",
    val meaning: String = "",
    val formation: String = "",
    val notes: List<String> = emptyList(),
    val examples: List<ExampleDto> = emptyList(),
    val related: List<String> = emptyList(),
) {
    fun toEntry() = GrammarEntry(
        id = id,
        pattern = pattern,
        reading = reading,
        meaning = meaning,
        formation = formation,
        notes = notes,
        examples = examples.map { it.toExample() },
        related = related,
    )
}

@Serializable
private data class ExampleDto(
    val ja: String = "",
    val reading: String = "",
    val translation: String = "",
) {
    fun toExample() = GrammarExample(ja = ja, reading = reading, translation = translation)
}
