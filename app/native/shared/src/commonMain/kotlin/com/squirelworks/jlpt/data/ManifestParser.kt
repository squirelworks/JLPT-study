package com.squirelworks.jlpt.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

internal object ManifestParser {
    private val json = Json { ignoreUnknownKeys = true }

    fun parse(text: String): Manifest {
        val dto = json.decodeFromString(ManifestDto.serializer(), text)
        return Manifest(
            schemaVersion = dto.schemaVersion,
            levels = dto.levels.map { Level.fromWire(it) },
            sections = dto.sections.map { Section.fromWire(it) },
            entries = dto.entries.mapKeys { Section.fromWire(it.key) }.mapValues { (_, byLevel) ->
                byLevel.mapKeys { Level.fromWire(it.key) }
            },
            languages = dto.languages.map { it.toLanguage() },
        )
    }
}

@Serializable
private data class ManifestDto(
    @SerialName("schema_version") val schemaVersion: Int,
    val levels: List<String>,
    val sections: List<String>,
    val entries: Map<String, Map<String, Int>>,
    val languages: List<LanguageDto>,
)

@Serializable
private data class LanguageDto(
    val code: String,
    val folder: String? = null,
    val name: String,
    @SerialName("native_name") val nativeName: String,
    val direction: String,
    val complete: Boolean = false,
    val sections: Map<String, Map<String, CellDto>> = emptyMap(),
) {
    fun toLanguage(): Language = Language(
        code = code,
        folder = folder,
        name = name,
        nativeName = nativeName,
        direction = when (direction) {
            "rtl" -> ScriptDirection.Rtl
            "ltr" -> ScriptDirection.Ltr
            else -> error("Unknown direction '$direction' for $code")
        },
        complete = complete,
        sections = sections.mapKeys { Section.fromWire(it.key) }.mapValues { (_, byLevel) ->
            byLevel.mapKeys { Level.fromWire(it.key) }.mapValues { it.value.toCount() }
        },
    )
}

@Serializable
private data class CellDto(
    val entries: Int = 0,
    val complete: Boolean = false,
) {
    fun toCount() = LevelCount(entries, complete)
}
