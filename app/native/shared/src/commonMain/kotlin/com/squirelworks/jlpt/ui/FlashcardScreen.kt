package com.squirelworks.jlpt.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.squirelworks.jlpt.data.Section

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlashcardScreen(model: StudyAppModel, route: Route.Cards) {
    val text = uiText(model.settings.languageCode)
    LaunchedEffect(route, model.settings.languageCode, model.settings.easiestFirst) {
        model.ensurePage(Route.Browse(route.level, route.section, route.cumulative))
    }
    val deck = model.deck()
    val index = model.cardIndex.coerceIn(0, (deck.size - 1).coerceAtLeast(0))
    val card = deck.getOrNull(index)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { StudyText(text.flashcards, style = MaterialTheme.typography.titleLarge) },
                navigationIcon = { StudyTextButton(text.back) { model.back() } },
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Switch(
                    checked = model.unknownOnly,
                    onCheckedChange = {
                        model.unknownOnly = it
                        model.cardIndex = 0
                        model.cardRevealed = false
                    },
                )
                StudyText(text.unknownOnly, modifier = Modifier.padding(start = 8.dp))
            }
            if (card == null) {
                StudyText(text.nothingToReview)
                if (model.unknownOnly && (model.page?.entries?.isNotEmpty() == true)) {
                    StudyOutlinedButton(text.all, onClick = {
                        model.unknownOnly = false
                        model.cardIndex = 0
                        model.cardRevealed = false
                    })
                }
            } else {
                StudyText(
                    fill(text.itemOf, index + 1, deck.size),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                WideCard(
                    Modifier.fillMaxWidth().clickable { model.cardRevealed = !model.cardRevealed },
                ) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        LtrText(card.title, style = MaterialTheme.typography.headlineMedium, japanese = true)
                        if (card.section != Section.Kanji && card.reading.isNotBlank()) {
                            LtrText(card.reading, color = MaterialTheme.colorScheme.onSurfaceVariant, japanese = true)
                        }
                        if (model.cardRevealed) {
                            if (card.section == Section.Kanji) {
                                if (card.onYomi.isNotBlank()) LtrText(card.onYomi, japanese = true)
                                if (card.kunYomi.isNotBlank()) LtrText(card.kunYomi, japanese = true)
                            }
                            if (card.body.isNotBlank()) StudyText(card.body)
                            card.grammar?.examples?.firstOrNull()?.let { example ->
                                LtrText(example.ja, japanese = true)
                                if (example.translation.isNotBlank()) StudyText(example.translation)
                            }
                        } else {
                            StudyText(text.reveal, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyOutlinedButton(text.unknown, modifier = Modifier.weight(1f), onClick = {
                        model.mark(card.key, false)
                        advance(model, deck.size)
                    })
                    StudyButton(text.known, modifier = Modifier.weight(1f), onClick = {
                        model.mark(card.key, true)
                        model.cardRevealed = false
                        if (!model.unknownOnly) advance(model, deck.size)
                    })
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyTextButton(text.previous) {
                        if (model.cardIndex > 0) {
                            model.cardIndex -= 1
                            model.cardRevealed = false
                        }
                    }
                    StudyTextButton(text.next) { advance(model, deck.size) }
                }
            }
        }
    }
}

private fun advance(model: StudyAppModel, size: Int) {
    model.cardRevealed = false
    if (model.cardIndex < size - 1) model.cardIndex += 1
}
