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
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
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
import com.squirelworks.jlpt.data.Language
import com.squirelworks.jlpt.data.Level
import com.squirelworks.jlpt.data.Section

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageScreen(model: StudyAppModel, showDisclaimer: Boolean) {
    val text = uiText(model.settings.languageCode)
    val languages = model.manifest.languagesForPicker()
    var selected by remember(model.settings.languageCode) { mutableStateOf(model.settings.languageCode) }
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.chooseLanguage, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    if (model.canBack()) StudyTextButton(text.back) { model.back() }
                },
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            if (showDisclaimer) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    WideCard(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                        StudyText(
                            DISCLAIMER,
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    }
                }
            }
            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(languages, key = { it.code }) { language ->
                    LanguageRow(language, selected = language.code == selected) { selected = language.code }
                }
            }
            StudyButton(
                text.continueLabel,
                onClick = { model.chooseLanguage(selected) },
                modifier = Modifier.fillMaxWidth().padding(16.dp),
            )
        }
    }
}

@Composable
private fun LanguageRow(language: Language, selected: Boolean, onClick: () -> Unit) {
    WideCard(Modifier.clickable(onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RadioButton(selected = selected, onClick = onClick)
            Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                StudyText(language.nativeName, style = MaterialTheme.typography.titleMedium)
                if (language.nativeName != language.name) {
                    StudyText(
                        language.name,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (!language.complete) {
                StudyText(
                    uiText("en").incomplete,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelsScreen(model: StudyAppModel) {
    val text = uiText(model.settings.languageCode)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.levels, style = MaterialTheme.typography.titleLarge) },
                actions = {
                    StudyTextButton(text.references) { model.open(Route.References) }
                    StudyTextButton(text.settings) { model.open(Route.Settings) }
                    StudyTextButton(text.about) { model.open(Route.About) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                StudyText(
                    model.language.nativeName,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            item {
                WideCard(Modifier.clickable { model.open(Route.References) }) {
                    StudyText(
                        text.references,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
            items(model.manifest.levels) { level ->
                WideCard(Modifier.clickable { model.open(Route.LevelHome(level)) }) {
                    StudyText(
                        level.name,
                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp),
                        style = MaterialTheme.typography.headlineSmall,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LevelScreen(model: StudyAppModel, level: Level) {
    val text = uiText(model.settings.languageCode)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { LtrText(level.name, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Section.entries.forEach { section ->
                val count = model.language.count(section, level)
                val label = sectionLabel(text, section)
                WideCard(Modifier.clickable { model.openSection(level, section) }) {
                    Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
                        StudyText(label, style = MaterialTheme.typography.headlineSmall)
                        StudyText(
                            fill(text.entries, count),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(model: StudyAppModel, route: Route.Setup) {
    val text = uiText(model.settings.languageCode)
    var cumulative by remember { mutableStateOf(false) }
    var save by remember { mutableStateOf(false) }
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
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ChoiceRow(text.thisLevelOnly, selected = !cumulative) { cumulative = false }
            ChoiceRow(text.thisLevelAndLower, selected = cumulative) { cumulative = true }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = save, onCheckedChange = { save = it })
                StudyText(text.saveMyChoice, modifier = Modifier.clickable { save = !save })
            }
            StudyButton(
                text.continueLabel,
                onClick = { model.confirmSetup(route.level, route.section, cumulative, save) },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, onClick: () -> Unit) {
    WideCard(Modifier.clickable(onClick = onClick)) {
        Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            RadioButton(selected = selected, onClick = onClick)
            StudyText(label, style = MaterialTheme.typography.titleMedium)
        }
    }
}

fun sectionLabel(text: UiText, section: Section): String = when (section) {
    Section.Grammar -> text.grammar
    Section.Kanji -> text.kanji
    Section.Vocabulary -> text.vocabulary
}
