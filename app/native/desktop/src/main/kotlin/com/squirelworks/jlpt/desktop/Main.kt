package com.squirelworks.jlpt.desktop

import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.squirelworks.jlpt.platform.ClasspathStudySource
import com.squirelworks.jlpt.platform.FileSettingsStore
import com.squirelworks.jlpt.platform.defaultSettingsFile
import com.squirelworks.jlpt.ui.App

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "JLPT Study",
        state = rememberWindowState(width = 1100.dp, height = 760.dp),
    ) {
        App(
            source = ClasspathStudySource(),
            settings = FileSettingsStore(defaultSettingsFile()),
        )
    }
}
