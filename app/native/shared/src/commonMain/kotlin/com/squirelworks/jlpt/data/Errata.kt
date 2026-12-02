package com.squirelworks.jlpt.data

/**
 * The same marks the PDFs print next to an entry number.
 *
 * `*` an error still as Tanos published it, or a review note.
 * `†` a cell Tanos left empty or unusable, filled in by this project.
 * `‡` this language's translation follows the Japanese meaning because the Tanos English gloss is wrong.
 * `+` is reserved and no file produces it.
 *
 * `fixed-by-us` rows and the kana-only headword convention are not marked.
 * Grammar entries are not marked.
 */
internal object ErrataMarks {
    const val STAR = "*"
    const val FILLED = "\u2020"
    const val TRANSLATION = "\u2021"
    const val OWN = "+"
    const val ORDER = "*\u2020\u2021+"
    const val KANA_ONLY_PREFIX = "Tanos prints an empty headword cell for this kana-only word"

    /** `translation-notes-<folder>.tsv` files that do not produce `‡`. */
    val NOTES_WITHOUT_MARK = setOf("chinese-traditional")
}

internal class ErrataIndex(
    private val source: Map<Pair<Level, Section>, Map<Int, Set<String>>>,
    private val translation: Map<Triple<Level, Section, String>, Map<Int, Set<String>>>,
    private val translationFolders: Set<String>,
) {
    /** `‡` is shown for this language folder. Traditional Chinese notes are conversion choices, not this mark. */
    fun showsTranslationMark(folder: String?): Boolean = folder != null && folder in translationFolders

    fun marks(level: Level, section: Section, no: Int, languageFolder: String?): String {
        if (section == Section.Grammar) return ""
        val found = LinkedHashSet<String>()
        source[level to section]?.get(no)?.let { found.addAll(it) }
        if (languageFolder != null) {
            translation[Triple(level, section, languageFolder)]?.get(no)?.let { found.addAll(it) }
        }
        return ErrataMarks.ORDER.filter { it.toString() in found }
    }

    companion object {
        fun load(source: StudySource, folders: List<String>): ErrataIndex {
            val marks = HashMap<Pair<Level, Section>, MutableMap<Int, MutableSet<String>>>()
            val translated = HashMap<Triple<Level, Section, String>, MutableMap<Int, MutableSet<String>>>()
            val translationFolders = HashSet<String>()
            for (level in Level.entries) {
                for (section in listOf(Section.Kanji, Section.Vocabulary)) {
                    val text = source.text("errata/${level.name}-${section.wire}.tsv") ?: continue
                    val bucket = marks.getOrPut(level to section) { HashMap() }
                    for (row in Tsv.parse(text)) {
                        val mark = sourceMark(row) ?: continue
                        val no = row["row"]?.trim()?.toIntOrNull() ?: continue
                        bucket.getOrPut(no) { LinkedHashSet() }.add(mark)
                    }
                }
            }
            source.text("errata/review-notes-japanese.tsv")?.let { text ->
                for (row in Tsv.parse(text)) {
                    val sectionWire = row["section"] ?: continue
                    val section = runCatching { Section.fromWire(sectionWire) }.getOrNull() ?: continue
                    if (section == Section.Grammar) continue
                    val level = runCatching { Level.fromWire(row["level"] ?: "") }.getOrNull() ?: continue
                    val no = row["row"]?.trim()?.toIntOrNull() ?: continue
                    marks.getOrPut(level to section) { HashMap() }
                        .getOrPut(no) { LinkedHashSet() }
                        .add(ErrataMarks.STAR)
                }
            }
            for (folder in folders) {
                if (folder in ErrataMarks.NOTES_WITHOUT_MARK) continue
                val text = source.text("errata/translation-notes-$folder.tsv") ?: continue
                for (row in Tsv.parse(text)) {
                    val section = runCatching { Section.fromWire(row["section"] ?: "") }.getOrNull() ?: continue
                    if (section == Section.Grammar) continue
                    val level = runCatching { Level.fromWire(row["level"] ?: "") }.getOrNull() ?: continue
                    val no = row["row"]?.trim()?.toIntOrNull() ?: continue
                    translated.getOrPut(Triple(level, section, folder)) { HashMap() }
                        .getOrPut(no) { LinkedHashSet() }
                        .add(ErrataMarks.TRANSLATION)
                    translationFolders.add(folder)
                }
            }
            return ErrataIndex(marks, translated, translationFolders)
        }

        private fun sourceMark(row: Map<String, String>): String? {
            val status = row["status"].orEmpty()
            if (status == "as-published") return ErrataMarks.STAR
            if (status == "filled-by-us" && !row["note"].orEmpty().startsWith(ErrataMarks.KANA_ONLY_PREFIX)) {
                return ErrataMarks.FILLED
            }
            return null
        }
    }
}

internal object Tsv {
    fun parse(text: String): List<Map<String, String>> {
        val src = if (text.startsWith("\uFEFF")) text.substring(1) else text
        val lines = src.split('\n')
        if (lines.isEmpty()) return emptyList()
        val header = lines.first().trimEnd('\r').split('\t').map { it.trim() }
        if (header.isEmpty() || header.all { it.isEmpty() }) return emptyList()
        return lines.drop(1).mapNotNull { raw ->
            val line = raw.trimEnd('\r')
            if (line.isBlank()) return@mapNotNull null
            val cells = line.split('\t')
            header.mapIndexed { index, name -> name to cells.getOrElse(index) { "" } }.toMap()
        }
    }
}
