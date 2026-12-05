package com.squirelworks.jlpt.data

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One external source the app links to and does not host. */
@Serializable
data class ReferenceEntry(
    val title: String,
    val publisher: String,
    val description: String,
    val url: String,
    val licence: String,
)

@Serializable
data class ReferenceFile(
    val note: String = "",
    val entries: List<ReferenceEntry> = emptyList(),
)

object References {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String?): List<ReferenceEntry> {
        if (text.isNullOrBlank()) return emptyList()
        return json.decodeFromString(ReferenceFile.serializer(), text).entries
    }
}
