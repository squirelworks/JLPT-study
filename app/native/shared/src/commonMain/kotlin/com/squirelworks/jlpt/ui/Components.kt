package com.squirelworks.jlpt.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.CompositionLocalProvider

/** Han region for the selected language. Japanese master fields override it. */
val LocalHanRegion = compositionLocalOf { HanRegion.Japanese }

/**
 * BCP 47 tag for the text being drawn. Japanese master fields override it to `ja`.
 * Gloss text uses the code from the manifest.
 */
val LocalTextLanguage = compositionLocalOf { "ja" }

@Composable
fun StudyText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    han: HanRegion? = null,
) {
    val region = han ?: LocalHanRegion.current
    val languageCode = LocalTextLanguage.current
    val common = rememberScriptFamily(ScriptFace.Common, region)
    val arabic = rememberScriptFamily(ScriptFace.Arabic, region)
    val devanagari = rememberScriptFamily(ScriptFace.Devanagari, region)
    val kana = rememberScriptFamily(ScriptFace.Kana, region)
    val hangul = rememberScriptFamily(ScriptFace.Hangul, region)
    val hanFace = rememberScriptFamily(ScriptFace.Han, region)
    Text(
        text = styled(text, style.fontWeight, languageCode, region, common, arabic, devanagari, kana, hangul, hanFace),
        modifier = modifier,
        style = style.copy(localeList = LocaleList(Locale(languageCode))),
        color = color,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
fun LtrText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyLarge,
    color: androidx.compose.ui.graphics.Color = androidx.compose.ui.graphics.Color.Unspecified,
    maxLines: Int = Int.MAX_VALUE,
    japanese: Boolean = false,
) {
    val draw = @Composable {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            StudyText(
                text,
                modifier,
                style,
                color,
                maxLines,
                han = if (japanese) HanRegion.Japanese else null,
            )
        }
    }
    if (japanese) {
        CompositionLocalProvider(
            LocalHanRegion provides HanRegion.Japanese,
            LocalTextLanguage provides "ja",
        ) { draw() }
    } else {
        draw()
    }
}

@Composable
fun StudyButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Button(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled) {
        StudyText(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimary)
    }
}

@Composable
fun StudyOutlinedButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    OutlinedButton(onClick = onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled) {
        StudyText(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun StudyTextButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = modifier) {
        StudyText(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
    }
}

@Composable
fun WideCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    androidx.compose.material3.Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        shadowElevation = 0.dp,
        content = { Column(content = content) },
    )
}

private fun styled(
    text: String,
    weight: FontWeight?,
    languageCode: String,
    han: HanRegion,
    common: FontFamily,
    arabic: FontFamily,
    devanagari: FontFamily,
    kana: FontFamily,
    hangul: FontFamily,
    hanFamily: FontFamily,
): AnnotatedString = buildAnnotatedString {
    for ((face, run) in scriptRuns(text)) {
        val family = when (face) {
            ScriptFace.Common -> common
            ScriptFace.Arabic -> arabic
            ScriptFace.Devanagari -> devanagari
            ScriptFace.Kana -> kana
            ScriptFace.Hangul -> hangul
            ScriptFace.Han -> hanFamily
        }
        val tag = localeTagFor(face, han, languageCode)
        pushStyle(
            SpanStyle(
                fontFamily = family,
                fontWeight = weight,
                localeList = LocaleList(Locale(tag)),
            ),
        )
        append(run)
        pop()
    }
}
