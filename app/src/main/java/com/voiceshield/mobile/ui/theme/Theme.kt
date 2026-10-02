package com.voiceshield.mobile.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Teal, onPrimary = Color.White,
    primaryContainer = Color(0xFFD7F2EB), onPrimaryContainer = Color(0xFF085A50),
    secondary = Color(0xFF506985), onSecondary = Color.White,
    secondaryContainer = Color(0xFFE4ECF5), onSecondaryContainer = Ink,
    tertiary = Color(0xFF68548C), onTertiary = Color.White,
    background = Ice, onBackground = Ink,
    surface = Color.White, onSurface = Ink,
    surfaceVariant = Color(0xFFEAF0F3), onSurfaceVariant = Muted,
    outline = Color(0xFF74858E), outlineVariant = Color(0xFFDCE5E9),
    surfaceTint = Color.Transparent,
    error = Color(0xFFB53648), onError = Color.White,
    errorContainer = Color(0xFFFFE8EB), onErrorContainer = Color(0xFF872334),
)

private val DarkColors = darkColorScheme(
    primary = TealLight, onPrimary = Color(0xFF092A27),
    primaryContainer = Color(0xFF193C3B), onPrimaryContainer = Color(0xFFB0F3E4),
    secondary = Color(0xFFACC7E6), onSecondary = Navy,
    secondaryContainer = Color(0xFF21354C), onSecondaryContainer = Color(0xFFD8E7F8),
    tertiary = Color(0xFFCFB8F0), onTertiary = Navy,
    background = Navy, onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF141F2E), onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B2A3B), onSurfaceVariant = Color(0xFFA9BACB),
    outline = Color(0xFF73879A), outlineVariant = Color(0xFF293849),
    surfaceTint = Color.Transparent,
    error = DangerRed, onError = Color(0xFF430C17),
    errorContainer = Color(0xFF3C202B), onErrorContainer = Color(0xFFFFD9DE),
)

private fun type(size: Int, height: Int, weight: FontWeight = FontWeight.Normal, spacing: Double = 0.0) = TextStyle(
    fontFamily = FontFamily.SansSerif, fontWeight = weight,
    fontSize = size.sp, lineHeight = height.sp, letterSpacing = spacing.sp,
)

private val AppTypography = Typography(
    headlineLarge = type(32, 38, FontWeight.Bold, -0.8),
    headlineMedium = type(27, 33, FontWeight.Bold, -0.5),
    headlineSmall = type(23, 29, FontWeight.Bold),
    titleLarge = type(20, 26, FontWeight.SemiBold),
    titleMedium = type(16, 23, FontWeight.SemiBold),
    titleSmall = type(14, 20, FontWeight.SemiBold),
    bodyLarge = type(16, 25), bodyMedium = type(14, 22), bodySmall = type(12, 18),
    labelLarge = type(14, 20, FontWeight.SemiBold),
    labelMedium = type(12, 17, FontWeight.SemiBold),
    labelSmall = type(11, 16, FontWeight.Medium, 0.5),
)

@Composable
fun VoiceShieldTheme(
    mode: VoiceShieldThemeMode = VoiceShieldThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (mode) {
        VoiceShieldThemeMode.SYSTEM -> isSystemInDarkTheme()
        VoiceShieldThemeMode.LIGHT -> false
        VoiceShieldThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(18.dp), large = RoundedCornerShape(24.dp),
            extraLarge = RoundedCornerShape(28.dp),
        ),
        content = content,
    )
}

enum class VoiceShieldThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
}
