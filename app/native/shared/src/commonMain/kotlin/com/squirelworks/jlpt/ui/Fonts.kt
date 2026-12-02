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

@Composable
expect fun rememberAppFontFamily(): FontFamily

@Composable
fun rememberScriptFamily(face: ScriptFace): FontFamily {
    val common = rememberFamily(Res.font.notosans_regular, Res.font.notosans_bold)
    val cjk = rememberFamily(Res.font.notosanscjkjp_regular, Res.font.notosanscjkjp_bold)
    val arabic = rememberFamily(Res.font.notosansarabic_regular, Res.font.notosansarabic_bold)
    val devanagari = rememberFamily(Res.font.notosansdevanagari_regular, Res.font.notosansdevanagari_bold)
    return when (face) {
        ScriptFace.Common -> common
        ScriptFace.Cjk -> cjk
        ScriptFace.Arabic -> arabic
        ScriptFace.Devanagari -> devanagari
    }
}

@Composable
private fun rememberFamily(
    regular: org.jetbrains.compose.resources.FontResource,
    bold: org.jetbrains.compose.resources.FontResource,
): FontFamily {
    val regularFont = Font(regular, FontWeight.Normal)
    val boldFont = Font(bold, FontWeight.Bold)
    return remember(regular, bold) { FontFamily(regularFont, boldFont) }
}
