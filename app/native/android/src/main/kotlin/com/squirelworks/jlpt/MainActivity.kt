package com.squirelworks.jlpt

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.squirelworks.jlpt.platform.AndroidSettingsStore
import com.squirelworks.jlpt.platform.ClasspathStudySource
import com.squirelworks.jlpt.ui.App

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            App(
                source = ClasspathStudySource(),
                settings = AndroidSettingsStore(applicationContext),
            )
        }
    }
}
