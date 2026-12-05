package com.squirelworks.jlpt.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.squirelworks.jlpt.data.StudySource
import com.squirelworks.jlpt.settings.SettingsJson
import com.squirelworks.jlpt.settings.SettingsStore
import com.squirelworks.jlpt.settings.StudySettings

class ClasspathStudySource : StudySource {
    override fun read(path: String): ByteArray? =
        javaClass.classLoader.getResourceAsStream(path)?.use { it.readBytes() }
}

class AndroidSettingsStore(context: Context) : SettingsStore {
    private val prefs = context.applicationContext.getSharedPreferences("jlpt-study", Context.MODE_PRIVATE)

    override fun load(): StudySettings {
        val text = prefs.getString(KEY, null) ?: return StudySettings()
        return runCatching { SettingsJson.decode(text) }.getOrDefault(StudySettings())
    }

    override fun save(settings: StudySettings) {
        prefs.edit().putString(KEY, SettingsJson.encode(settings)).apply()
    }

    private companion object {
        const val KEY = "settings_json"
    }
}

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    BackHandler(enabled = enabled, onBack = onBack)
}

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit {
    val context = LocalContext.current
    return { url ->
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }
    }
}
