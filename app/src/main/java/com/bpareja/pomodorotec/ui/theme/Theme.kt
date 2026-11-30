package com.bpareja.pomodorotec.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFFF6B6B),
    secondary = Color(0xFFFFE66D),
    tertiary = Color(0xFF4CAF7D),
    background = Color(0xFF121212),
    surface = Color(0xFF1E1E1E),
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onTertiary = Color.Black,
    onBackground = Color.White,
    onSurface = Color.White,
    primaryContainer = Color(0xFF3F2323),
    onPrimaryContainer = Color(0xFFFFDADA),
    secondaryContainer = Color(0xFF352626),
    onSecondaryContainer = Color(0xFFFAD8D8),
    tertiaryContainer = Color(0xFF1D3B2B),
    onTertiaryContainer = Color(0xFFB8F0CF),
    surfaceVariant = Color(0xFF282222),
    onSurfaceVariant = Color(0xFFCFC2C2),
    outline = Color(0xFF4A3838)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFFB22222),
    secondary = Color(0xFFFFD740),
    tertiary = Color(0xFF2E8B57),
    background = Color(0xFFFFF0F0),
    surface = Color.White,
    onPrimary = Color.White,
    onSecondary = Color.Black,
    onTertiary = Color.White,
    onBackground = Color(0xFFB22222),
    onSurface = Color(0xFF3D1414),
    primaryContainer = Color(0xFFFFE0E0),
    onPrimaryContainer = Color(0xFF7A1414),
    secondaryContainer = Color(0xFFFDE4E4),
    onSecondaryContainer = Color(0xFF7A1414),
    tertiaryContainer = Color(0xFFDCF3E5),
    onTertiaryContainer = Color(0xFF14522E),
    surfaceVariant = Color(0xFFFFE6E6),
    onSurfaceVariant = Color(0xFF6E4343),
    outline = Color(0xFFE6C2C2)
)

@Composable
fun PomodoroTecTheme(
    darkTheme: Boolean = isSystemInDarkTheme(), // Usa la preferencia del sistema por defecto
    content: @Composable () -> Unit
) {
    // Selecciona el esquema de colores basado en el modo oscuro/claro
    val colorScheme = if (darkTheme) {
        DarkColorScheme
    } else {
        LightColorScheme
    }

    // Aplica el tema utilizando MaterialTheme
    MaterialTheme(
        colorScheme = colorScheme,    // Aplica el esquema de colores seleccionado
        typography = Typography,       // Usa la tipografía definida en Typography.kt
        content = content             // Envuelve el contenido con el tema
    )
}