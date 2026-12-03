package com.squirelworks.jlpt.ui

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.AndroidFont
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
import java.io.File
import org.jetbrains.compose.resources.Font
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
actual fun rememberAppFontFamily(): FontFamily {
    val context = LocalContext.current
    val immediate = FontFamily(
        Font(Res.font.notosans_regular, FontWeight.Normal),
        Font(Res.font.notosanscjkjp_regular, FontWeight.Normal),
        Font(Res.font.notosanscjksc_regular, FontWeight.Normal),
        Font(Res.font.notosanscjktc_regular, FontWeight.Normal),
        Font(Res.font.notosanscjkkr_regular, FontWeight.Normal),
        Font(Res.font.notosansarabic_regular, FontWeight.Normal),
        Font(Res.font.notosansdevanagari_regular, FontWeight.Normal),
        Font(Res.font.notosans_bold, FontWeight.Bold),
        Font(Res.font.notosanscjkjp_bold, FontWeight.Bold),
        Font(Res.font.notosanscjksc_bold, FontWeight.Bold),
        Font(Res.font.notosanscjktc_bold, FontWeight.Bold),
        Font(Res.font.notosanscjkkr_bold, FontWeight.Bold),
        Font(Res.font.notosansarabic_bold, FontWeight.Bold),
        Font(Res.font.notosansdevanagari_bold, FontWeight.Bold),
    )
    var family by remember { mutableStateOf(immediate) }
    LaunchedEffect(Unit) {
        val built = withContext(Dispatchers.IO) { runCatching { fallbackFamily(context) }.getOrNull() }
        if (built != null) family = built
    }
    return family
}

private suspend fun fallbackFamily(context: Context): FontFamily? {
    if (Build.VERSION.SDK_INT < 29) return null
    val regular = chain(
        context,
        listOf(
            "font/notosans_regular.ttf",
            "font/notosanscjkjp_regular.otf",
            "font/notosanscjksc_regular.otf",
            "font/notosanscjktc_regular.otf",
            "font/notosanscjkkr_regular.otf",
            "font/notosansarabic_regular.ttf",
            "font/notosansdevanagari_regular.ttf",
        ),
        "regular",
    ) ?: return null
    val bold = chain(
        context,
        listOf(
            "font/notosans_bold.ttf",
            "font/notosanscjkjp_bold.otf",
            "font/notosanscjksc_bold.otf",
            "font/notosanscjktc_bold.otf",
            "font/notosanscjkkr_bold.otf",
            "font/notosansarabic_bold.ttf",
            "font/notosansdevanagari_bold.ttf",
        ),
        "bold",
    ) ?: regular
    return FontFamily(
        TypefaceFont(regular, FontWeight.Normal),
        TypefaceFont(bold, FontWeight.Bold),
    )
}

private suspend fun chain(context: Context, paths: List<String>, name: String): Typeface? {
    val families = paths.mapIndexedNotNull { index, path ->
        val bytes = runCatching { Res.readBytes(path) }.getOrNull() ?: return@mapIndexedNotNull null
        val file = File(context.cacheDir, "jlpt-$name-$index.font")
        file.writeBytes(bytes)
        val font = android.graphics.fonts.Font.Builder(file).build()
        android.graphics.fonts.FontFamily.Builder(font).build()
    }
    if (families.isEmpty()) return null
    val builder = Typeface.CustomFallbackBuilder(families.first())
    families.drop(1).forEach { builder.addCustomFallback(it) }
    return builder.setSystemFallback("sans-serif").build()
}

private class TypefaceFont(
    private val typeface: Typeface,
    override val weight: FontWeight,
    override val style: FontStyle = FontStyle.Normal,
) : AndroidFont(FontLoadingStrategy.Blocking, Loader, FontVariation.Settings()) {
    private object Loader : TypefaceLoader {
        override fun loadBlocking(context: Context, font: AndroidFont): Typeface =
            (font as TypefaceFont).typeface

        override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface =
            loadBlocking(context, font)
    }
}
