package com.squirelworks.jlpt.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import com.squirelworks.jlpt.generated.resources.Res
import com.squirelworks.jlpt.generated.resources.notosans_bold
import com.squirelworks.jlpt.generated.resources.notosans_regular
import com.squirelworks.jlpt.generated.resources.notosansarabic_bold
import com.squirelworks.jlpt.generated.resources.notosansarabic_regular
import com.squirelworks.jlpt.generated.resources.notosanscjkjp_bold
import com.squirelworks.jlpt.generated.resources.notosanscjkjp_regular
import com.squirelworks.jlpt.generated.resources.notosansdevanagari_bold
import com.squirelworks.jlpt.generated.resources.notosansdevanagari_regular
import org.jetbrains.compose.resources.Font

/**
 * One family, Noto Sans first, then CJK JP, Arabic, and Devanagari.
 * Desktop text shaping falls through to the next face when a glyph is missing,
 * so a search field can hold Cyrillic and kana in the same line.
 */
@Composable
actual fun rememberAppFontFamily(): FontFamily {
    val sans = Font(Res.font.notosans_regular, FontWeight.Normal)
    val sansBold = Font(Res.font.notosans_bold, FontWeight.Bold)
    val cjk = Font(Res.font.notosanscjkjp_regular, FontWeight.Normal)
    val cjkBold = Font(Res.font.notosanscjkjp_bold, FontWeight.Bold)
    val arabic = Font(Res.font.notosansarabic_regular, FontWeight.Normal)
    val arabicBold = Font(Res.font.notosansarabic_bold, FontWeight.Bold)
    val devanagari = Font(Res.font.notosansdevanagari_regular, FontWeight.Normal)
    val devanagariBold = Font(Res.font.notosansdevanagari_bold, FontWeight.Bold)
    return remember {
        FontFamily(sans, cjk, arabic, devanagari, sansBold, cjkBold, arabicBold, devanagariBold)
    }
}
