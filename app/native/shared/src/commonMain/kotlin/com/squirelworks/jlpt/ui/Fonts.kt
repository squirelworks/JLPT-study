package com.squirelworks.jlpt.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily

/**
 * The typeface for Material chrome. Desktop loads the bundled Noto chain.
 * Android uses [FontFamily.Default] (the system fonts). Study text does not
 * rely on this family alone: each run picks a face and a language tag.
 */
@Composable
expect fun rememberAppFontFamily(): FontFamily

/**
 * Face for one script run. Desktop returns the bundled Noto file for that
 * script and Han region. Android returns [FontFamily.Default]; the run's
 * [localeTagFor] is what selects the regional glyphs.
 */
@Composable
expect fun rememberScriptFamily(face: ScriptFace, han: HanRegion): FontFamily
