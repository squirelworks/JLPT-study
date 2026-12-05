package com.squirelworks.jlpt.platform

import androidx.compose.runtime.Composable
import com.squirelworks.jlpt.data.StudySource
import com.squirelworks.jlpt.settings.SettingsJson
import com.squirelworks.jlpt.settings.SettingsStore
import com.squirelworks.jlpt.settings.StudySettings
import java.io.File

class ClasspathStudySource : StudySource {
    override fun read(path: String): ByteArray? =
        javaClass.classLoader.getResourceAsStream(path)?.use { it.readBytes() }
}

class FileSettingsStore(private val file: File) : SettingsStore {
    override fun load(): StudySettings {
        if (!file.isFile) return StudySettings()
        return runCatching { SettingsJson.decode(file.readText()) }.getOrDefault(StudySettings())
    }

    override fun save(settings: StudySettings) {
        file.parentFile?.mkdirs()
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(SettingsJson.encode(settings))
        if (!tmp.renameTo(file)) {
            file.writeText(tmp.readText())
            tmp.delete()
        }
    }
}

fun defaultSettingsFile(): File = File(System.getProperty("user.home"), ".jlpt-study/settings.json")

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) = Unit

@Composable
actual fun rememberExternalUrlOpener(): (String) -> Unit = { url ->
    runCatching {
        if (java.awt.Desktop.isDesktopSupported()) {
            java.awt.Desktop.getDesktop().browse(java.net.URI(url))
        }
    }
}
