package com.squirelworks.jlpt.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val Ink = Color(0xFF1E1A16)
private val Paper = Color(0xFFF4F0E6)
private val Card = Color(0xFFFFFBF4)
private val Muted = Color(0xFF5E564C)
private val Accent = Color(0xFF1F4B6E)
private val AccentSoft = Color(0xFFD5E2EE)
private val Known = Color(0xFF1F6B45)

private val InkDark = Color(0xFFF3EDE3)
private val PaperDark = Color(0xFF161411)
private val CardDark = Color(0xFF221F1B)
private val MutedDark = Color(0xFFB7A99A)
private val AccentDark = Color(0xFF8FB4D4)

private val LightColors = lightColorScheme(
    primary = Accent,
    onPrimary = Color.White,
    primaryContainer = AccentSoft,
    onPrimaryContainer = Accent,
    secondary = Known,
    onSecondary = Color.White,
    background = Paper,
    onBackground = Ink,
    surface = Card,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7E0D4),
    onSurfaceVariant = Muted,
    outline = Color(0xFFC9C0B2),
)

private val DarkColors = darkColorScheme(
    primary = AccentDark,
    onPrimary = Color(0xFF102433),
    primaryContainer = Color(0xFF24384A),
    onPrimaryContainer = AccentDark,
    secondary = Color(0xFF8FCBAA),
    onSecondary = Color(0xFF123222),
    background = PaperDark,
    onBackground = InkDark,
    surface = CardDark,
    onSurface = InkDark,
    surfaceVariant = Color(0xFF2C2823),
    onSurfaceVariant = MutedDark,
    outline = Color(0xFF4A433B),
)

@Composable
fun StudyTheme(
    dark: Boolean,
    content: @Composable () -> Unit,
) {
    val font = rememberAppFontFamily()
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        typography = studyTypography(font),
        content = content,
    )
}

private fun studyTypography(font: FontFamily): Typography {
    val base = Typography()
    fun TextStyle.face(size: Int, weight: FontWeight = FontWeight.Normal) =
        copy(fontFamily = font, fontSize = size.sp, fontWeight = weight, lineHeight = (size + 8).sp)
    return Typography(
        headlineMedium = base.headlineMedium.face(28, FontWeight.Bold),
        headlineSmall = base.headlineSmall.face(22, FontWeight.Bold),
        titleLarge = base.titleLarge.face(22, FontWeight.Bold),
        titleMedium = base.titleMedium.face(18, FontWeight.Bold),
        bodyLarge = base.bodyLarge.face(18),
        bodyMedium = base.bodyMedium.face(16),
        labelLarge = base.labelLarge.face(15, FontWeight.Bold),
    )
}
