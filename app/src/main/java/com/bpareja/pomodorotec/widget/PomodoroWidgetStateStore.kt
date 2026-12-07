package com.bpareja.pomodorotec.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.bpareja.pomodorotec.PomodoroWidgetProvider
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Estado que comparte el temporizador con el widget de la pantalla de inicio.
 */
data class PomodoroWidgetState(
    val isBreak: Boolean,
    val timeLeft: String,
    val progress: Float,
    val isRunning: Boolean,
) {
    val remainingFraction: Float
        get() = (1f - progress).coerceIn(0f, 1f)

    companion object {
        fun default() = PomodoroWidgetState(
            isBreak = false,
            timeLeft = "25:00",
            progress = 0f,
            isRunning = false,
        )
    }
}

/**
 * Guarda el estado en SharedPreferences para que el widget pueda leerlo incluso
 * después de que el proceso de la app se haya reiniciado, y lo expone como un
 * [StateFlow] para que la composición de Glance se actualice mientras está viva.
 */
object PomodoroWidgetStateStore {
    private const val PREFS_NAME = "pomodoro_prefs"
    private const val KEY_PHASE = "phase"
    private const val KEY_IS_BREAK = "isBreak"
    private const val KEY_TIME_LEFT = "timeLeft"
    private const val KEY_PROGRESS = "progress"
    private const val KEY_IS_RUNNING = "isRunning"

    private val _state = MutableStateFlow(PomodoroWidgetState.default())
    val state: StateFlow<PomodoroWidgetState> = _state.asStateFlow()

    fun ensureLoaded(context: Context) {
        _state.value = read(context)
    }

    fun read(context: Context): PomodoroWidgetState {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val isBreak = prefs.getBoolean(
            KEY_IS_BREAK,
            prefs.getString(KEY_PHASE, null)?.contains("Descanso") == true,
        )

        return PomodoroWidgetState(
            isBreak = isBreak,
            timeLeft = prefs.getString(KEY_TIME_LEFT, "25:00") ?: "25:00",
            progress = prefs.getInt(KEY_PROGRESS, 0).coerceIn(0, 100) / 100f,
            isRunning = prefs.getBoolean(KEY_IS_RUNNING, false),
        )
    }

    fun update(context: Context, state: PomodoroWidgetState) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().apply {
            putString(KEY_PHASE, if (state.isBreak) "Descanso" else "Concentración")
            putBoolean(KEY_IS_BREAK, state.isBreak)
            putString(KEY_TIME_LEFT, state.timeLeft)
            putInt(KEY_PROGRESS, (state.progress.coerceIn(0f, 1f) * 100).roundToInt())
            putBoolean(KEY_IS_RUNNING, state.isRunning)
            apply()
        }

        _state.value = state
        notifyWidgets(context)
    }

    fun reset(context: Context) {
        update(context, PomodoroWidgetState.default())
    }

    private fun notifyWidgets(context: Context) {
        val provider = ComponentName(context, PomodoroWidgetProvider::class.java)
        val ids = AppWidgetManager.getInstance(context).getAppWidgetIds(provider)
        if (ids.isEmpty()) return

        val intent = Intent(context, PomodoroWidgetProvider::class.java).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        context.sendBroadcast(intent)
    }
}
