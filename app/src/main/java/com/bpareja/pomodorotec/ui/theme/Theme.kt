package com.bpareja.pomodorotec.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = SoftViolet,
    secondary = PastelPink,
    background = Color(0xFF2F2638),
    surface = Color(0xFF3C3148),
    onPrimary = Color.White,
    onSecondary = DeepPurple,
    onBackground = Color(0xFFF7EEFF),
    onSurface = Color(0xFFF7EEFF),
    primaryContainer = Color(0xFF4A3B59),
    onPrimaryContainer = Color(0xFFF7EEFF),
    surfaceVariant = Color(0xFF4A3B59),
    onSurfaceVariant = LilacPastel,
    outline = SoftViolet
)

private val LightColorScheme = lightColorScheme(
    primary = MalvaPurple,
    secondary = PastelPink,
    background = LavenderBackground,
    surface = WarmWhite,
    onPrimary = Color.White,
    onSecondary = DeepPurple,
    onBackground = DeepPurple,
    onSurface = DeepPurple,
    primaryContainer = LilacPastel,
    onPrimaryContainer = DeepPurple,
    surfaceVariant = LilacPastel,
    onSurfaceVariant = DeepPurple,
    outline = SoftViolet
)

@Composable
fun PomodoroTecTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
