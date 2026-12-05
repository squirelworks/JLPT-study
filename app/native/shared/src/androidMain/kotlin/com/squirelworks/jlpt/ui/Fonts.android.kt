package com.squirelworks.jlpt.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

/**
 * Android does not ship font files. The system fonts draw the text, and each
 * run's locale list (Japanese `ja`, Simplified Chinese `zh-Hans`, Traditional
 * Chinese (Taiwan) `zh-Hant-TW`, Korean `ko`, or the gloss language) picks the
 * regional shapes, including Han-unified characters such as 骨, 直, and 誤.
 */
@Composable
actual fun rememberAppFontFamily(): FontFamily = FontFamily.Default

@Composable
actual fun rememberScriptFamily(
    @Suppress("UNUSED_PARAMETER") face: ScriptFace,
    @Suppress("UNUSED_PARAMETER") han: HanRegion,
): FontFamily = FontFamily.Default
