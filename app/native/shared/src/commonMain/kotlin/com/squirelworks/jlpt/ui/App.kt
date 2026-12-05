package com.squirelworks.jlpt.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.squirelworks.jlpt.data.Level
import com.squirelworks.jlpt.data.ScriptDirection
import com.squirelworks.jlpt.data.Section
import com.squirelworks.jlpt.data.StudyEntry
import com.squirelworks.jlpt.data.StudyPage
import com.squirelworks.jlpt.data.StudyRepository
import com.squirelworks.jlpt.data.StudySource
import com.squirelworks.jlpt.data.matchingQuery
import com.squirelworks.jlpt.platform.PlatformBackHandler
import com.squirelworks.jlpt.settings.SettingsStore
import com.squirelworks.jlpt.settings.StudySettings

enum class ListFilter { All, Known, Unknown }

sealed interface Route {
    data object Language : Route
    data object Levels : Route
    data class LevelHome(val level: Level) : Route
    data class Setup(val level: Level, val section: Section) : Route
    data class Browse(val level: Level, val section: Section, val cumulative: Boolean) : Route
    data class Entry(val key: String, val item: Int, val total: Int) : Route
    data class Cards(val level: Level, val section: Section, val cumulative: Boolean) : Route
    data object Settings : Route
    data object About : Route
    data object References : Route
}

class StudyAppModel(
    private val repository: StudyRepository,
    private val store: SettingsStore,
) {
    var settings by mutableStateOf(store.load())
        private set
    var route by mutableStateOf<Route>(if (settings.languageChosen) Route.Levels else Route.Language)
        private set
    private val stack = ArrayDeque<Route>()
    var page by mutableStateOf<StudyPage?>(null)
    var loading by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
    var query by mutableStateOf("")
    var listFilter by mutableStateOf(ListFilter.All)
    var cardIndex by mutableStateOf(0)
    var cardRevealed by mutableStateOf(false)
    var unknownOnly by mutableStateOf(true)

    val manifest get() = repository.manifest

    val language get() = manifest.language(settings.languageCode)
        ?: manifest.languagesForPicker().firstOrNull()
        ?: manifest.languages.first()

    fun showsTranslationMark(): Boolean = repository.showsTranslationMark(settings.languageCode)

    fun update(block: (StudySettings) -> StudySettings) {
        settings = block(settings)
        store.save(settings)
    }

    fun canBack(): Boolean = stack.isNotEmpty()

    fun open(next: Route) {
        stack.addLast(route)
        route = next
    }

    fun back() {
        if (stack.isEmpty()) return
        route = stack.removeLast()
    }

    fun chooseLanguage(code: String) {
        val firstRun = !settings.languageChosen
        update { it.copy(languageCode = code, languageChosen = true) }
        page = null
        if (firstRun) {
            stack.clear()
            route = Route.Levels
        } else {
            back()
        }
    }

    fun openSection(level: Level, section: Section) {
        val saved = settings.cumulative(section.wire)
        if (saved == null) open(Route.Setup(level, section)) else open(Route.Browse(level, section, saved))
    }

    fun confirmSetup(level: Level, section: Section, cumulative: Boolean, save: Boolean) {
        if (save) rememberChoice(section, cumulative, true)
        open(Route.Browse(level, section, cumulative))
    }

    fun setCumulative(cumulative: Boolean) {
        val browse = route as? Route.Browse ?: return
        if (browse.section.wire in settings.savedCumulative) rememberChoice(browse.section, cumulative, true)
        route = browse.copy(cumulative = cumulative)
    }

    fun setSaveChoice(save: Boolean) {
        val browse = route as? Route.Browse ?: return
        rememberChoice(browse.section, browse.cumulative, save)
    }

    fun toggleEasiest(value: Boolean) = update { it.copy(easiestFirst = value) }

    private fun rememberChoice(section: Section, cumulative: Boolean, save: Boolean) {
        update { current ->
            val map = current.savedCumulative.toMutableMap()
            if (save) map[section.wire] = cumulative else map.remove(section.wire)
            current.copy(savedCumulative = map)
        }
    }

    suspend fun ensurePage(browse: Route.Browse) {
        val current = page
        if (current != null &&
            current.section == browse.section &&
            current.chosen == browse.level &&
            current.cumulative == browse.cumulative &&
            current.easiestFirst == settings.easiestFirst &&
            error == null
        ) {
            return
        }
        loading = true
        error = null
        val result = withContext(Dispatchers.Default) {
            runCatching {
                repository.page(
                    browse.section,
                    browse.level,
                    settings.languageCode,
                    browse.cumulative,
                    settings.easiestFirst,
                )
            }
        }
        result.onSuccess { page = it }
        result.onFailure {
            error = it.message ?: it.toString()
            page = null
        }
        loading = false
    }

    fun displayed(): List<StudyEntry> {
        val entries = page?.entries.orEmpty()
        val filtered = when (listFilter) {
            ListFilter.All -> entries
            ListFilter.Known -> entries.filter { it.key in settings.knownKeys }
            ListFilter.Unknown -> entries.filter { it.key !in settings.knownKeys }
        }
        return filtered.matchingQuery(query)
    }

    fun mark(key: String, known: Boolean) = update { it.withKnown(key, known) }

    fun readText(path: String): String? = repository.readText(path)

    suspend fun resolve(key: String): StudyEntry? {
        page?.entries?.firstOrNull { it.key == key }?.let { return it }
        return repository.entry(settings.languageCode, key)
    }

    fun deck(): List<StudyEntry> {
        val entries = page?.entries.orEmpty()
        return if (unknownOnly) entries.filter { it.key !in settings.knownKeys } else entries
    }

    fun openCards() {
        val browse = route as? Route.Browse ?: return
        cardIndex = 0
        cardRevealed = false
        open(Route.Cards(browse.level, browse.section, browse.cumulative))
    }
}

@Composable
fun App(source: StudySource, settings: SettingsStore) {
    val startup = remember { runCatching { StudyRepository(source) } }
    val repository = startup.getOrNull()
    if (repository == null) {
        MaterialTheme {
            Box(Modifier.fillMaxSize().padding(24.dp)) {
                Text(startup.exceptionOrNull()?.message ?: "Could not read the study data.")
            }
        }
        return
    }
    val model = remember { StudyAppModel(repository, settings) }
    val direction = if (model.language.direction == ScriptDirection.Rtl) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }
    StudyTheme(dark = model.settings.darkTheme) {
        CompositionLocalProvider(
            LocalLayoutDirection provides direction,
            LocalHanRegion provides hanRegionFor(model.language.code),
            LocalTextLanguage provides model.language.code,
        ) {
            PlatformBackHandler(enabled = model.canBack(), onBack = model::back)
            when (val route = model.route) {
                Route.Language -> LanguageScreen(model, showDisclaimer = !model.settings.languageChosen)
                Route.Levels -> LevelsScreen(model)
                is Route.LevelHome -> LevelScreen(model, route.level)
                is Route.Setup -> SetupScreen(model, route)
                is Route.Browse -> BrowseScreen(model, route)
                is Route.Entry -> DetailScreen(model, route)
                is Route.Cards -> FlashcardScreen(model, route)
                Route.Settings -> SettingsScreen(model)
                Route.About -> AboutScreen(model)
                Route.References -> ReferencesScreen(model)
            }
        }
    }
}
