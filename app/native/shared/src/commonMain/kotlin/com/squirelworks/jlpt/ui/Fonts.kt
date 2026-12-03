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
import com.squirelworks.jlpt.generated.resources.notosanscjkkr_bold
import com.squirelworks.jlpt.generated.resources.notosanscjkkr_regular
import com.squirelworks.jlpt.generated.resources.notosanscjksc_bold
import com.squirelworks.jlpt.generated.resources.notosanscjksc_regular
import com.squirelworks.jlpt.generated.resources.notosanscjktc_bold
import com.squirelworks.jlpt.generated.resources.notosanscjktc_regular
import com.squirelworks.jlpt.generated.resources.notosansdevanagari_bold
import com.squirelworks.jlpt.generated.resources.notosansdevanagari_regular
import org.jetbrains.compose.resources.Font

@Composable
expect fun rememberAppFontFamily(): FontFamily

@Composable
fun rememberScriptFamily(face: ScriptFace, han: HanRegion): FontFamily {
    val common = rememberFamily(Res.font.notosans_regular, Res.font.notosans_bold)
    val arabic = rememberFamily(Res.font.notosansarabic_regular, Res.font.notosansarabic_bold)
    val devanagari = rememberFamily(Res.font.notosansdevanagari_regular, Res.font.notosansdevanagari_bold)
    return when (cjkFace(face, han)) {
        CjkFace.Japanese -> rememberCjkFamily(CjkFace.Japanese)
        CjkFace.Simplified -> rememberCjkFamily(CjkFace.Simplified)
        CjkFace.Traditional -> rememberCjkFamily(CjkFace.Traditional)
        CjkFace.Korean -> rememberCjkFamily(CjkFace.Korean)
        null -> when (face) {
            ScriptFace.Arabic -> arabic
            ScriptFace.Devanagari -> devanagari
            else -> common
        }
    }
}

@Composable
fun rememberCjkFamily(face: CjkFace): FontFamily = when (face) {
    CjkFace.Japanese -> rememberFamily(Res.font.notosanscjkjp_regular, Res.font.notosanscjkjp_bold)
    CjkFace.Simplified -> rememberFamily(Res.font.notosanscjksc_regular, Res.font.notosanscjksc_bold)
    CjkFace.Traditional -> rememberFamily(Res.font.notosanscjktc_regular, Res.font.notosanscjktc_bold)
    CjkFace.Korean -> rememberFamily(Res.font.notosanscjkkr_regular, Res.font.notosanscjkkr_bold)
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
