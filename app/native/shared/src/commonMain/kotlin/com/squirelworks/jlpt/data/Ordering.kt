package com.squirelworks.jlpt.data

/**
 * Which levels a section shows, and in which order.
 *
 * Cumulative mode pulls in every easier level. The chosen level comes first
 * (N3, then N4, then N5). [easiestFirst] reverses that (N5, then N4, then N3).
 * A single level is unchanged. Entry numbers are not part of this function:
 * each level keeps the Tanos order of the file it was read from.
 */
fun levelsFor(
    chosen: Level,
    cumulative: Boolean,
    easiestFirst: Boolean,
): List<Level> {
    if (!cumulative) return listOf(chosen)
    val included = Level.entries.filter { it.difficulty <= chosen.difficulty }
    return if (easiestFirst) {
        included.sortedBy { it.difficulty }
    } else {
        included.sortedByDescending { it.difficulty }
    }
}

/** Kanji and vocabulary label. The Tanos [no] is never replaced with a running count. */
fun displayNumber(level: Level, no: Int, cumulative: Boolean): String =
    if (cumulative) "${level.name} · $no" else no.toString()

fun <T> assembleByLevel(
    chosen: Level,
    cumulative: Boolean,
    easiestFirst: Boolean,
    groups: Map<Level, List<T>>,
): List<T> {
    val ordered = ArrayList<T>()
    for (level in levelsFor(chosen, cumulative, easiestFirst)) {
        ordered.addAll(groups[level].orEmpty())
    }
    return ordered
}
