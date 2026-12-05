package com.squirelworks.jlpt.data

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * Reads the study files for one language and builds a section page.
 *
 * Kanji, vocabulary headwords and readings always come from the Japanese
 * master, so the on-yomi and kun-yomi marks stay as published. Only the
 * explainer (and, for grammar, the translated fields) comes from the
 * selected language, with Japanese then English as fallback when a field
 * is missing or blank.
 */
class StudyRepository(private val source: StudySource) {
    private val gate = Mutex()
    val manifest: Manifest = ManifestParser.parse(source.requireText("manifest.json"))
    private val errata: ErrataIndex = ErrataIndex.load(
        source,
        manifest.languages.mapNotNull { it.folder },
    )

    private val vocabularyMasters = HashMap<Level, List<VocabularyRow>>()
    private val kanjiMasters = HashMap<Level, List<KanjiRow>>()
    private val grammarMasters = HashMap<Level, List<GrammarEntry>>()
    private val vocabularyText = HashMap<Pair<Level, String>, Map<Int, String>>()
    private val kanjiText = HashMap<Pair<Level, String>, Map<Int, String>>()
    private val grammarText = HashMap<Pair<Level, String>, Map<String, GrammarEntry>>()

    fun language(code: String): Language =
        manifest.language(code) ?: error("Unknown language '$code'")

    fun readText(path: String): String? = source.text(path)

    /** Whether this language's lists include the `‡` mark. */
    fun showsTranslationMark(languageCode: String): Boolean {
        val folder = manifest.language(languageCode)?.folder ?: return false
        return errata.showsTranslationMark(folder)
    }

    suspend fun page(
        section: Section,
        chosen: Level,
        languageCode: String,
        cumulative: Boolean,
        easiestFirst: Boolean,
    ): StudyPage = gate.withLock {
        val language = language(languageCode)
        val levels = levelsFor(chosen, cumulative, easiestFirst)
        val entries = when (section) {
            Section.Vocabulary -> levels.flatMap { vocabularyLevel(it, language, cumulative) }
            Section.Kanji -> levels.flatMap { kanjiLevel(it, language, cumulative) }
            Section.Grammar -> levels.flatMap { grammarLevel(it, language) }
        }
        return StudyPage(
            section = section,
            chosen = chosen,
            cumulative = cumulative,
            easiestFirst = easiestFirst,
            entries = entries,
        )
    }

    suspend fun entry(languageCode: String, key: String): StudyEntry? = gate.withLock {
        val language = language(languageCode)
        val parts = key.split('/')
        return when (parts.firstOrNull()) {
            Section.Vocabulary.wire -> {
                if (parts.size != 3) return null
                val level = runCatching { Level.fromWire(parts[1]) }.getOrNull() ?: return null
                val no = parts[2].toIntOrNull() ?: return null
                vocabularyLevel(level, language, cumulative = true).firstOrNull { it.no == no }
            }
            Section.Kanji.wire -> {
                if (parts.size != 3) return null
                val level = runCatching { Level.fromWire(parts[1]) }.getOrNull() ?: return null
                val no = parts[2].toIntOrNull() ?: return null
                kanjiLevel(level, language, cumulative = true).firstOrNull { it.no == no }
            }
            Section.Grammar.wire -> {
                val id = parts.getOrNull(1) ?: return null
                val level = runCatching { levelOfGrammarId(id) }.getOrNull() ?: return null
                grammarLevel(level, language).firstOrNull { it.grammarId == id }
            }
            else -> null
        }
    }

    private fun vocabularyLevel(level: Level, language: Language, cumulative: Boolean): List<StudyEntry> {
        val master = vocabularyMaster(level)
        val explainers = explainers(level, language, Section.Vocabulary)
        val english = if (language.folder != null && language.folder != "english") {
            explainers(level, language.copy(folder = "english"), Section.Vocabulary)
        } else {
            null
        }
        return master.map { row ->
            val body = explainerFor(row.no, row.explainer, explainers, english)
            val marks = errata.marks(level, Section.Vocabulary, row.no, language.folder)
            StudyEntry(
                key = "vocabulary/${level.name}/${row.no}",
                section = Section.Vocabulary,
                level = level,
                no = row.no,
                grammarId = null,
                numberLabel = displayNumber(level, row.no, cumulative),
                title = row.vocab,
                reading = row.reading,
                onYomi = "",
                kunYomi = "",
                body = body,
                marks = marks,
                grammar = null,
                searchText = listOf(row.no.toString(), row.vocab, row.reading, body).joinToString("\n"),
            )
        }
    }

    private fun kanjiLevel(level: Level, language: Language, cumulative: Boolean): List<StudyEntry> {
        val master = kanjiMaster(level)
        val explainers = explainers(level, language, Section.Kanji)
        val english = if (language.folder != null && language.folder != "english") {
            explainers(level, language.copy(folder = "english"), Section.Kanji)
        } else {
            null
        }
        return master.map { row ->
            val body = explainerFor(row.no, row.explainer, explainers, english)
            val marks = errata.marks(level, Section.Kanji, row.no, language.folder)
            StudyEntry(
                key = "kanji/${level.name}/${row.no}",
                section = Section.Kanji,
                level = level,
                no = row.no,
                grammarId = null,
                numberLabel = displayNumber(level, row.no, cumulative),
                title = row.kanji,
                reading = "",
                onYomi = row.onYomi,
                kunYomi = row.kunYomi,
                body = body,
                marks = marks,
                grammar = null,
                searchText = listOf(row.no.toString(), row.kanji, row.onYomi, row.kunYomi, body).joinToString("\n"),
            )
        }
    }

    private fun grammarLevel(level: Level, language: Language): List<StudyEntry> {
        val master = grammarMaster(level)
        val english = grammarMap(level, "english")
        val selected = language.folder?.let { grammarMap(level, it) }
        return master.map { japanese ->
            val merged = mergeGrammar(selected?.get(japanese.id), japanese, english?.get(japanese.id))
            StudyEntry(
                key = "grammar/${merged.id}",
                section = Section.Grammar,
                level = level,
                no = merged.no,
                grammarId = merged.id,
                numberLabel = merged.id,
                title = merged.pattern,
                reading = merged.reading,
                onYomi = "",
                kunYomi = "",
                body = merged.meaning,
                marks = "",
                grammar = merged,
                searchText = listOf(
                    merged.id,
                    merged.pattern,
                    merged.reading,
                    merged.meaning,
                    merged.formation,
                    merged.notes.joinToString("\n"),
                    merged.examples.joinToString("\n") { "${it.ja}\n${it.translation}" },
                ).joinToString("\n"),
            )
        }
    }

    private fun explainerFor(
        no: Int,
        japanese: String,
        selected: Map<Int, String>?,
        english: Map<Int, String>?,
    ): String {
        val own = selected?.get(no)
        if (!own.isNullOrBlank()) return own
        if (japanese.isNotBlank()) return japanese
        val en = english?.get(no)
        if (!en.isNullOrBlank()) return en
        return japanese
    }

    /** Explainer map for one language folder. Japanese uses the master instead. */
    private fun explainers(level: Level, language: Language, section: Section): Map<Int, String>? {
        val folder = language.folder ?: return null
        return when (section) {
            Section.Vocabulary -> vocabularyExplainers(level, folder)
            Section.Kanji -> kanjiExplainers(level, folder)
            Section.Grammar -> null
        }
    }

    private fun vocabularyMaster(level: Level): List<VocabularyRow> =
        vocabularyMasters.getOrPut(level) {
            Tables.vocabulary(source.requireText(path(level, Section.Vocabulary, null)), path(level, Section.Vocabulary, null))
        }

    private fun kanjiMaster(level: Level): List<KanjiRow> =
        kanjiMasters.getOrPut(level) {
            Tables.kanji(source.requireText(path(level, Section.Kanji, null)), path(level, Section.Kanji, null))
        }

    private fun grammarMaster(level: Level): List<GrammarEntry> =
        grammarMasters.getOrPut(level) {
            GrammarParser.parse(source.requireText(path(level, Section.Grammar, null)))
        }

    private fun vocabularyExplainers(level: Level, folder: String): Map<Int, String>? =
        vocabularyText.getOrPut(level to folder) {
            val file = path(level, Section.Vocabulary, folder)
            val text = source.text(file) ?: return@getOrPut emptyMap()
            Tables.vocabulary(text, file).associate { it.no to it.explainer }
        }.ifEmpty { null }

    private fun kanjiExplainers(level: Level, folder: String): Map<Int, String>? =
        kanjiText.getOrPut(level to folder) {
            val file = path(level, Section.Kanji, folder)
            val text = source.text(file) ?: return@getOrPut emptyMap()
            Tables.kanji(text, file).associate { it.no to it.explainer }
        }.ifEmpty { null }

    private fun grammarMap(level: Level, folder: String): Map<String, GrammarEntry>? =
        grammarText.getOrPut(level to folder) {
            val file = path(level, Section.Grammar, folder)
            val text = source.text(file) ?: return@getOrPut emptyMap()
            GrammarParser.parse(text).associateBy { it.id }
        }.ifEmpty { null }

    private fun path(level: Level, section: Section, folder: String?): String {
        val file = when (section) {
            Section.Vocabulary -> "vocabulary.csv"
            Section.Kanji -> "kanji.csv"
            Section.Grammar -> "grammar.json"
        }
        return if (folder == null) {
            "${level.name}/${section.wire}/$file"
        } else {
            "${level.name}/${section.wire}/$folder/$file"
        }
    }
}

fun List<StudyEntry>.matchingQuery(query: String): List<StudyEntry> {
    val needle = query.trim()
    if (needle.isEmpty()) return this
    return filter { it.searchText.contains(needle, ignoreCase = true) }
}

fun StudyPage.matching(query: String): List<StudyEntry> = entries.matchingQuery(query)
