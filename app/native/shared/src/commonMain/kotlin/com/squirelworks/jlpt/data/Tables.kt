package com.squirelworks.jlpt.data

internal object Tables {
    private val vocabularyHeader = listOf("no", "vocab", "reading", "explainer")
    private val kanjiHeader = listOf("no", "kanji", "on-yomi", "kun-yomi", "explainer")

    fun vocabulary(text: String, file: String): List<VocabularyRow> {
        val rows = Csv.parse(text)
        require(rows.isNotEmpty()) { "$file is empty" }
        requireHeader(rows.first(), vocabularyHeader, file)
        return rows.drop(1).mapIndexed { index, cells ->
            val line = index + 2
            require(cells.size >= 4) { "$file:$line: expected 4 columns, found ${cells.size}" }
            VocabularyRow(
                no = parseNo(cells[0], file, line),
                vocab = cells[1],
                reading = cells[2],
                explainer = cells[3],
            )
        }
    }

    fun kanji(text: String, file: String): List<KanjiRow> {
        val rows = Csv.parse(text)
        require(rows.isNotEmpty()) { "$file is empty" }
        requireHeader(rows.first(), kanjiHeader, file)
        return rows.drop(1).mapIndexed { index, cells ->
            val line = index + 2
            require(cells.size >= 5) { "$file:$line: expected 5 columns, found ${cells.size}" }
            KanjiRow(
                no = parseNo(cells[0], file, line),
                kanji = cells[1],
                onYomi = cells[2],
                kunYomi = cells[3],
                explainer = cells[4],
            )
        }
    }

    private fun requireHeader(row: List<String>, expected: List<String>, file: String) {
        val header = row.map { it.trim() }
        require(header.take(expected.size) == expected) {
            "$file: expected header ${expected.joinToString(",")} but found ${header.joinToString(",")}"
        }
    }

    private fun parseNo(value: String, file: String, line: Int): Int =
        value.trim().toIntOrNull()
            ?: error("$file:$line: bad entry number '$value'")
}
