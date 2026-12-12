package com.omniyomi.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AniyomiDarkScheme = darkColorScheme(
    primary = Color(0xFF7B9CFF),
    onPrimary = Color(0xFF0A1940),
    primaryContainer = Color(0xFF213670),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = Color(0xFFFF7A90),
    onSecondary = Color(0xFF420A16),
    background = Color(0xFF101218),
    onBackground = Color(0xFFECEEF6),
    surface = Color(0xFF171A23),
    onSurface = Color(0xFFECEEF6),
    surfaceVariant = Color(0xFF232736),
    onSurfaceVariant = Color(0xFFB4B9CC)
)

@Composable
fun OmniYomiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AniyomiDarkScheme,
        content = content
    )
}
