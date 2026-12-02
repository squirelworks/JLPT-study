package com.squirelworks.jlpt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
fun DetailScreen(model: StudyAppModel, route: Route.Entry) {
    val text = uiText(model.settings.languageCode)
    var entry by remember(route.key) { mutableStateOf<StudyEntry?>(null) }
    var failure by remember(route.key) { mutableStateOf<String?>(null) }
    LaunchedEffect(route.key, model.settings.languageCode) {
        val loaded = runCatching { model.resolve(route.key) }
        loaded.onSuccess { entry = it }
        loaded.onFailure { failure = it.message }
    }
    val shown = entry
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (route.total > 0) {
                        StudyText(fill(text.itemOf, route.item, route.total), style = MaterialTheme.typography.titleMedium)
                    }
                },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        when {
            shown == null && failure == null -> StudyText(text.loading, modifier = Modifier.padding(padding).padding(16.dp))
            shown == null -> StudyText(failure.orEmpty(), modifier = Modifier.padding(padding).padding(16.dp))
            else -> Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NumberBadge(shown.numberLabel, if (model.settings.showErrataMarks) shown.marks else "")
                }
                LtrText(shown.title, style = MaterialTheme.typography.headlineMedium, japanese = true)
                if (shown.section == Section.Vocabulary && shown.reading.isNotBlank()) {
                    LtrText(shown.reading, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, japanese = true)
                }
                if (shown.section == Section.Kanji) {
                    if (shown.onYomi.isNotBlank()) {
                        StudyText(text.onYomi, style = MaterialTheme.typography.labelLarge)
                        LtrText(shown.onYomi, style = MaterialTheme.typography.titleMedium, japanese = true)
                    }
                    if (shown.kunYomi.isNotBlank()) {
                        StudyText(text.kunYomi, style = MaterialTheme.typography.labelLarge)
                        LtrText(shown.kunYomi, style = MaterialTheme.typography.titleMedium, japanese = true)
                    }
                }
                if (shown.grammar == null && shown.body.isNotBlank()) {
                    StudyText(shown.body)
                }
                shown.grammar?.let { grammar ->
                    SectionBlock(text.meaning, grammar.meaning)
                    SectionBlock(text.formation, grammar.formation)
                    if (grammar.reading.isNotBlank()) SectionBlock(text.reading, grammar.reading, ltr = true)
                    if (grammar.notes.isNotEmpty()) {
                        StudyText(text.notes, style = MaterialTheme.typography.labelLarge)
                        grammar.notes.forEach { StudyText(it) }
                    }
                    if (grammar.examples.isNotEmpty()) {
                        StudyText(text.examples, style = MaterialTheme.typography.labelLarge)
                        grammar.examples.forEach { example ->
                            LtrText(example.ja, style = MaterialTheme.typography.bodyLarge, japanese = true)
                            if (example.reading.isNotBlank()) {
                                LtrText(example.reading, color = MaterialTheme.colorScheme.onSurfaceVariant, japanese = true)
                            }
                            if (example.translation.isNotBlank() && example.translation != example.ja) {
                                StudyText(example.translation)
                            }
                        }
                    }
                    if (grammar.related.isNotEmpty()) {
                        StudyText(text.related, style = MaterialTheme.typography.labelLarge)
                        grammar.related.forEach { id ->
                            StudyOutlinedButton(id, onClick = { model.open(Route.Entry("grammar/$id", 0, 0)) })
                        }
                    }
                }
                val known = shown.key in model.settings.knownKeys
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(checked = known, onCheckedChange = { model.mark(shown.key, it) })
                    StudyText(if (known) text.known else text.unknown, modifier = Modifier.padding(start = 8.dp))
                }
            }
        }
    }
}

@Composable
private fun SectionBlock(title: String, body: String, ltr: Boolean = false) {
    if (body.isBlank()) return
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StudyText(title, style = MaterialTheme.typography.labelLarge)
        if (ltr) LtrText(body, japanese = true) else StudyText(body)
    }
}
