package com.squirelworks.jlpt.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider
import com.squirelworks.jlpt.data.References
import com.squirelworks.jlpt.platform.rememberExternalUrlOpener

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(model: StudyAppModel) {
    val text = uiText(model.settings.languageCode)
    var confirm by remember { mutableStateOf(false) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.settings, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            StudyText(text.changeLanguage, style = MaterialTheme.typography.labelLarge)
            StudyOutlinedButton(model.language.nativeName, onClick = { model.open(Route.Language) })
            SettingSwitch(text.showMarks, model.settings.showErrataMarks) {
                model.update { current -> current.copy(showErrataMarks = it) }
            }
            SettingSwitch(text.easiestFirst, model.settings.easiestFirst, model::toggleEasiest)
            SettingSwitch(text.darkTheme, model.settings.darkTheme) {
                model.update { current -> current.copy(darkTheme = it) }
            }
            StudyOutlinedButton(text.clearProgress, onClick = { confirm = true })
        }
    }
    if (confirm) {
        AlertDialog(
            onDismissRequest = { confirm = false },
            title = { StudyText(text.clearProgress) },
            text = { StudyText(text.confirmClear) },
            confirmButton = {
                StudyTextButton(text.clearProgress) {
                    model.update { it.copy(knownKeys = emptySet()) }
                    confirm = false
                }
            },
            dismissButton = { StudyTextButton(text.cancel) { confirm = false } },
        )
    }
}

@Composable
private fun SettingSwitch(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Switch(checked = checked, onCheckedChange = onChange)
        StudyText(label, modifier = Modifier.padding(start = 8.dp))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(model: StudyAppModel) {
    val text = uiText(model.settings.languageCode)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.about, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                StudyText("JLPT Study", style = MaterialTheme.typography.headlineSmall)
                StudyText(DISCLAIMER)
                StudyText(SOURCE_CREDIT)
                StudyText(GLOSS_NOTE)
                StudyText(OUR_LICENCE)
                StudyText(CREDIT_LINE)
                StudyText(text.marksTitle, style = MaterialTheme.typography.titleMedium)
                MarksLegend(includeTranslation = model.showsTranslationMark())
                StudyText(FONT_NOTE)
                StudyText(OFFLINE_NOTE)
                StudyOutlinedButton(text.references, onClick = { model.open(Route.References) })
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReferencesScreen(model: StudyAppModel) {
    val text = uiText(model.settings.languageCode)
    val openUrl = rememberExternalUrlOpener()
    val entries = remember { References.parse(model.readText("references.json")) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.references, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Column(
                Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                StudyText(REFERENCES_NOTE)
                entries.forEach { entry ->
                    WideCard {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            StudyText(entry.title, style = MaterialTheme.typography.titleMedium)
                            StudyText(entry.publisher, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            StudyText(entry.description)
                            StudyText(entry.licence, style = MaterialTheme.typography.bodyMedium)
                            StudyOutlinedButton(text.openLink, modifier = Modifier.fillMaxWidth(), onClick = { openUrl(entry.url) })
                        }
                    }
                }
            }
        }
    }
}
