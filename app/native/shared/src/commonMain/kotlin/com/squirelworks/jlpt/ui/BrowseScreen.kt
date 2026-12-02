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
        Column(Modifier.fillMaxSize().padding(padding)) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = model.query,
                    onValueChange = { model.query = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    placeholder = { StudyText(text.search) },
                    textStyle = MaterialTheme.typography.bodyLarge,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(model.listFilter == ListFilter.All, { model.listFilter = ListFilter.All }, label = { StudyText(text.all) })
                    FilterChip(model.listFilter == ListFilter.Unknown, { model.listFilter = ListFilter.Unknown }, label = { StudyText(text.unknown) })
                    FilterChip(model.listFilter == ListFilter.Known, { model.listFilter = ListFilter.Known }, label = { StudyText(text.known) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = route.cumulative, onCheckedChange = model::setCumulative)
                    StudyText(
                        if (route.cumulative) text.thisLevelAndLower else text.thisLevelOnly,
                        modifier = Modifier.padding(start = 8.dp).weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val saved = route.section.wire in model.settings.savedCumulative
                    Checkbox(checked = saved, onCheckedChange = model::setSaveChoice)
                    StudyText(text.saveMyChoice)
                }
                if (route.cumulative) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = model.settings.easiestFirst, onCheckedChange = model::toggleEasiest)
                        StudyText(text.easiestFirst, modifier = Modifier.padding(start = 8.dp))
                    }
                }
                StudyText(
                    fill(text.knownOf, known, total),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (route.section != Section.Grammar && model.settings.showErrataMarks) {
                    MarksLegend(includeTranslation = model.showsTranslationMark())
                }
                StudyOutlinedButton(text.flashcards, onClick = model::openCards, modifier = Modifier.fillMaxWidth())
            }
            when {
                model.loading -> CircularProgressIndicator(Modifier.padding(24.dp))
                model.error != null -> StudyText(model.error.orEmpty(), modifier = Modifier.padding(16.dp))
                displayed.isEmpty() -> StudyText(text.noResults, modifier = Modifier.padding(16.dp))
                else -> LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(displayed, key = { _, entry -> entry.key }) { index, entry ->
                        EntryRow(entry, model.settings.showErrataMarks, entry.key in model.settings.knownKeys) {
                            model.open(Route.Entry(entry.key, index + 1, displayed.size))
                        }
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
private fun EntryRow(entry: StudyEntry, showMarks: Boolean, known: Boolean, onClick: () -> Unit) {
    WideCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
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
