package com.bpareja.pomodorotec.wear.presentation.theme

import androidx.compose.runtime.Composable
import androidx.wear.compose.material.MaterialTheme

/** Tema de Wear OS (Material para relojes, no el Material 3 del teléfono). */
@Composable
fun PomodoroTecTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(content = content)
}
