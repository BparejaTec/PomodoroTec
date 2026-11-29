package com.bpareja.pomodorotec.pomodoro

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.bpareja.pomodorotec.history.HistoryScreen
import com.bpareja.pomodorotec.ui.theme.PomodoroTecTheme

/**
 * Raíz de la UI: alterna entre el temporizador y la vista de historial.
 */
@Composable
fun PomodoroApp(viewModel: PomodoroViewModel) {
    var showHistory by rememberSaveable { mutableStateOf(false) }

    if (showHistory) {
        val sessions by viewModel.sessions.collectAsState(initial = emptyList())
        PomodoroTecTheme(darkTheme = false) {
            HistoryScreen(
                sessions = sessions,
                onClearHistory = { viewModel.clearHistory() },
                onBack = { showHistory = false }
            )
        }
    } else {
        PomodoroScreen(viewModel, onOpenHistory = { showHistory = true })
    }
}
