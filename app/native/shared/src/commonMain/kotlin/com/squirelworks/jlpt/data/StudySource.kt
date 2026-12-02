package com.squirelworks.jlpt.data

/** Bytes of one file under the repository `data/` tree, using a path such as `N5/kanji/kanji.csv`. */
interface StudySource {
    fun read(path: String): ByteArray?
}

internal fun StudySource.text(path: String): String? = read(path)?.decodeToString()

internal fun StudySource.requireText(path: String): String =
    text(path) ?: error("Missing study file $path")
