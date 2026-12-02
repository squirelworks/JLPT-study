package com.squirelworks.jlpt.settings

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class StudySettings(
    val version: Int = 1,
    val languageChosen: Boolean = false,
    val languageCode: String = "ja",
    /** Section wire name (`grammar`, `kanji`, `vocabulary`) to the saved cumulative choice. */
    val savedCumulative: Map<String, Boolean> = emptyMap(),
    val easiestFirst: Boolean = false,
    val showErrataMarks: Boolean = true,
    val knownKeys: Set<String> = emptySet(),
    val darkTheme: Boolean = false,
) {
    fun cumulative(section: String): Boolean? = if (section in savedCumulative) savedCumulative[section] else null

    fun withKnown(key: String, known: Boolean): StudySettings {
        val next = if (known) knownKeys + key else knownKeys - key
        return copy(knownKeys = next)
    }
}

interface SettingsStore {
    fun load(): StudySettings
    fun save(settings: StudySettings)
}

class MemorySettingsStore(initial: StudySettings = StudySettings()) : SettingsStore {
    var current: StudySettings = initial
        private set

    override fun load(): StudySettings = current

    override fun save(settings: StudySettings) {
        current = settings
    }
}

object SettingsJson {
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    fun encode(settings: StudySettings): String = json.encodeToString(SettingsDto.serializer(), settings.toDto())

    fun decode(text: String): StudySettings = json.decodeFromString(SettingsDto.serializer(), text).toSettings()
}

@Serializable
private data class SettingsDto(
    val version: Int = 1,
    val languageChosen: Boolean = false,
    val languageCode: String = "ja",
    val savedCumulative: Map<String, Boolean> = emptyMap(),
    val easiestFirst: Boolean = false,
    val showErrataMarks: Boolean = true,
    val knownKeys: List<String> = emptyList(),
    val darkTheme: Boolean = false,
)

private fun StudySettings.toDto() = SettingsDto(
    version = version,
    languageChosen = languageChosen,
    languageCode = languageCode,
    savedCumulative = savedCumulative,
    easiestFirst = easiestFirst,
    showErrataMarks = showErrataMarks,
    knownKeys = knownKeys.sorted(),
    darkTheme = darkTheme,
)

private fun SettingsDto.toSettings() = StudySettings(
    version = version,
    languageChosen = languageChosen,
    languageCode = languageCode,
    savedCumulative = savedCumulative,
    easiestFirst = easiestFirst,
    showErrataMarks = showErrataMarks,
    knownKeys = knownKeys.toSet(),
    darkTheme = darkTheme,
)
