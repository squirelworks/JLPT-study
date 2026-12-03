package com.squirelworks.jlpt.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.squirelworks.jlpt.data.Section
import com.squirelworks.jlpt.data.StudyEntry

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrowseScreen(model: StudyAppModel, route: Route.Browse) {
    val text = uiText(model.settings.languageCode)
    var showMarks by remember { mutableStateOf(false) }
    LaunchedEffect(route, model.settings.languageCode, model.settings.easiestFirst) {
        model.ensurePage(route)
    }
    val displayed = model.displayed()
    val total = model.page?.entries?.size ?: 0
    val known = model.page?.entries?.count { it.key in model.settings.knownKeys } ?: 0
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    LtrText(
                        "${route.level.name} · ${sectionLabel(text, route.section)}",
                        style = MaterialTheme.typography.titleLarge,
                    )
                },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
                actions = {
                    if (route.section != Section.Grammar) {
                        StudyTextButton(text.marksTitle) { showMarks = true }
                    }
                },
            )
        },
    ) { padding ->
        // Search, filters, and the section actions scroll away with the rows.
        // Only the top bar stays. A pinned block this tall left a short strip
        // of list and the first row sat under the Flashcards button.
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item(key = "controls") {
                BrowseControls(
                    text = text,
                    query = model.query,
                    onQuery = { model.query = it },
                    filter = model.listFilter,
                    onFilter = { model.listFilter = it },
                    cumulative = route.cumulative,
                    onCumulative = model::setCumulative,
                    saveChoice = route.section.wire in model.settings.savedCumulative,
                    onSaveChoice = model::setSaveChoice,
                    showEasiest = route.cumulative,
                    easiestFirst = model.settings.easiestFirst,
                    onEasiest = model::toggleEasiest,
                    knownLabel = fill(text.knownOf, known, total),
                    showLegend = route.section != Section.Grammar && model.settings.showErrataMarks,
                    includeTranslation = model.showsTranslationMark(),
                    flashcards = text.flashcards,
                    onFlashcards = model::openCards,
                )
            }
            when {
                model.loading -> item(key = "loading") {
                    CircularProgressIndicator(Modifier.padding(vertical = 12.dp))
                }
                model.error != null -> item(key = "error") {
                    StudyText(model.error.orEmpty())
                }
                displayed.isEmpty() -> item(key = "empty") {
                    StudyText(text.noResults)
                }
                else -> itemsIndexed(displayed, key = { _, entry -> entry.key }) { index, entry ->
                    EntryRow(entry, model.settings.showErrataMarks, entry.key in model.settings.knownKeys) {
                        model.open(Route.Entry(entry.key, index + 1, displayed.size))
                    }
                }
            }
        }
    }
    if (showMarks) {
        AlertDialog(
            onDismissRequest = { showMarks = false },
            confirmButton = { StudyTextButton(text.back) { showMarks = false } },
            title = { StudyText(text.marksTitle, style = MaterialTheme.typography.titleLarge) },
            text = { MarksLegend(includeTranslation = model.showsTranslationMark()) },
        )
    }
}

@Composable
private fun BrowseControls(
    text: UiText,
    query: String,
    onQuery: (String) -> Unit,
    filter: ListFilter,
    onFilter: (ListFilter) -> Unit,
    cumulative: Boolean,
    onCumulative: (Boolean) -> Unit,
    saveChoice: Boolean,
    onSaveChoice: (Boolean) -> Unit,
    showEasiest: Boolean,
    easiestFirst: Boolean,
    onEasiest: (Boolean) -> Unit,
    knownLabel: String,
    showLegend: Boolean,
    includeTranslation: Boolean,
    flashcards: String,
    onFlashcards: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { StudyText(text.search, style = MaterialTheme.typography.bodyMedium) },
            textStyle = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(filter == ListFilter.All, { onFilter(ListFilter.All) }, label = { StudyText(text.all) })
            FilterChip(filter == ListFilter.Unknown, { onFilter(ListFilter.Unknown) }, label = { StudyText(text.unknown) })
            FilterChip(filter == ListFilter.Known, { onFilter(ListFilter.Known) }, label = { StudyText(text.known) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = cumulative, onCheckedChange = onCumulative)
            StudyText(
                if (cumulative) text.thisLevelAndLower else text.thisLevelOnly,
                modifier = Modifier.padding(start = 8.dp).weight(1f),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = saveChoice, onCheckedChange = onSaveChoice)
            StudyText(text.saveMyChoice)
        }
        if (showEasiest) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(checked = easiestFirst, onCheckedChange = onEasiest)
                StudyText(text.easiestFirst, modifier = Modifier.padding(start = 8.dp))
            }
        }
        StudyText(
            knownLabel,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (showLegend) MarksLegend(includeTranslation = includeTranslation)
        StudyOutlinedButton(flashcards, onClick = onFlashcards, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
private fun EntryRow(entry: StudyEntry, showMarks: Boolean, known: Boolean, onClick: () -> Unit) {
    WideCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            NumberBadge(entry.numberLabel, if (showMarks) entry.marks else "")
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                LtrText(entry.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, japanese = true)
                val reading = when (entry.section) {
                    Section.Vocabulary -> entry.reading
                    Section.Kanji -> listOf(entry.onYomi, entry.kunYomi).filter { it.isNotBlank() }.joinToString("   ")
                    Section.Grammar -> entry.reading
                }
                if (reading.isNotBlank()) {
                    LtrText(
                        reading,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        japanese = true,
                    )
                }
                if (entry.body.isNotBlank()) {
                    StudyText(
                        entry.body,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 2,
                    )
                }
            }
            if (known) {
                StudyText("●", color = MaterialTheme.colorScheme.secondary)
            }
        }
    }
}

@Composable
internal fun NumberBadge(label: String, marks: String) {
    Surface(
        color = MaterialTheme.colorScheme.primaryContainer,
        shape = MaterialTheme.shapes.small,
    ) {
        LtrText(
            if (marks.isEmpty()) label else "$label$marks",
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
        )
    }
}

@Composable
internal fun MarksLegend(includeTranslation: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        LtrText(MARK_STAR, style = MaterialTheme.typography.bodyMedium)
        LtrText(MARK_FILLED, style = MaterialTheme.typography.bodyMedium)
        if (includeTranslation) {
            LtrText(MARK_TRANSLATION, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
