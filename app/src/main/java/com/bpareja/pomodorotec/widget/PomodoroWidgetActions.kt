package com.bpareja.pomodorotec.widget

import android.content.Context
import android.content.Intent
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.bpareja.pomodorotec.MainActivity
import com.bpareja.pomodorotec.PomodoroReceiver
import com.bpareja.pomodorotec.pomodoro.PomodoroViewModel

/**
 * Inicia o pausa el temporizador desde el widget. Si la app ya tiene el
 * ViewModel vivo reutiliza el mismo receptor que usan las notificaciones.
 */
class TogglePomodoroAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val viewModel = PomodoroViewModel.instance
        if (viewModel != null) {
            val action = if (viewModel.isRunning.value == true) "PAUSE_TIMER" else "RESUME_TIMER"
            context.sendBroadcast(Intent(context, PomodoroReceiver::class.java).setAction(action))
            return
        }

        // No hay temporizador en memoria: abrimos la app y arrancamos la sesión.
        val state = PomodoroWidgetStateStore.read(context)
        if (state.isRunning) {
            PomodoroWidgetStateStore.update(context, state.copy(isRunning = false))
        } else {
            context.startActivity(MainActivity.createStartFocusIntent(context))
        }
    }
}

/**
 * Reinicia la sesión de concentración desde el widget.
 */
class ResetPomodoroAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters,
    ) {
        val viewModel = PomodoroViewModel.instance
        if (viewModel != null) {
            context.sendBroadcast(Intent(context, PomodoroReceiver::class.java).setAction("END_TIMER"))
        } else {
            PomodoroWidgetStateStore.reset(context)
        }
    }
}
