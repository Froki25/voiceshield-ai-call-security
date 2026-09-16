package com.voiceshield.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Navy,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCE8FF),
    onPrimaryContainer = Navy,
    secondary = Teal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFBFF4ED),
    onSecondaryContainer = Color(0xFF003733),
    background = Ice,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
    surfaceVariant = Color(0xFFE7EEF5),
    onSurfaceVariant = Muted,
    error = DangerRed,
)

private val DarkColors = darkColorScheme(
    primary = TealLight,
    onPrimary = Color(0xFF003733),
    primaryContainer = NavyLight,
    onPrimaryContainer = Color(0xFFDCE8FF),
    secondary = TealLight,
    background = Color(0xFF0C1424),
    onBackground = Color(0xFFE9EEF7),
    surface = Color(0xFF121D31),
    onSurface = Color(0xFFE9EEF7),
    surfaceVariant = Color(0xFF25324A),
    onSurfaceVariant = Color(0xFFBEC8D8),
    error = Color(0xFFFFB4AB),
)

@Composable
fun VoiceShieldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content,
    )
}
