package com.squirelworks.jlpt.platform

import androidx.compose.runtime.Composable

@Composable
expect fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit)

/** Opens an http(s) address in the system browser. The app does not request INTERNET. */
@Composable
expect fun rememberExternalUrlOpener(): (String) -> Unit
