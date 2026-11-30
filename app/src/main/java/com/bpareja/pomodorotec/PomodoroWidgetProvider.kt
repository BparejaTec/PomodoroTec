package com.bpareja.pomodorotec

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews

class PomodoroWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        // Por cada widget activo
        for (appWidgetId in appWidgetIds) {
            updateWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            // Lee los datos desde SharedPreferences (guardados por el ViewModel)
            val prefs = context.getSharedPreferences("pomodoro_prefs", Context.MODE_PRIVATE)
            val phase = prefs.getString("phase", "Concentración") ?: "Concentración"
            val timeLeft = prefs.getString("timeLeft", "25:00") ?: "25:00"
            val progress = prefs.getInt("progress", 0)
            val isRunning = prefs.getBoolean("isRunning", false)

            val views = RemoteViews(context.packageName, R.layout.widget_pomodoro)
            views.setTextViewText(R.id.widget_phase, phase)
            views.setProgressBar(R.id.widget_progress, 100, progress, false)

            // Colores de fondo y texto dinámicos según estado (corriendo/pausado y fase)
            if (isRunning) {
                if (phase == "Concentración") {
                    // Fondo suave rojizo en concentración activa
                    views.setInt(R.id.widget_container, "setBackgroundColor", Color.parseColor("#FFF0F0"))
                    views.setTextColor(R.id.widget_time, Color.parseColor("#B22222"))
                    views.setTextColor(R.id.widget_phase, Color.parseColor("#B22222"))
                } else {
                    // Fondo suave verdoso en descanso activo
                    views.setInt(R.id.widget_container, "setBackgroundColor", Color.parseColor("#E8F8F5"))
                    views.setTextColor(R.id.widget_time, Color.parseColor("#2E8B57"))
                    views.setTextColor(R.id.widget_phase, Color.parseColor("#2E8B57"))
                }
                views.setTextViewText(R.id.widget_time, "⏳ $timeLeft")
                views.setTextViewText(R.id.widget_btn_start, "▶ En curso")
                views.setTextViewText(R.id.widget_btn_pause, "⏸ Pausar")
            } else {
                // Fondo cálido amarillento cuando está pausado
                views.setInt(R.id.widget_container, "setBackgroundColor", Color.parseColor("#FFF8E1"))
                views.setTextColor(R.id.widget_time, Color.parseColor("#E65100"))
                views.setTextColor(R.id.widget_phase, Color.parseColor("#E65100"))

                views.setTextViewText(R.id.widget_time, "⏸ $timeLeft")
                views.setTextViewText(R.id.widget_btn_start, "▶ Iniciar")
                views.setTextViewText(R.id.widget_btn_pause, "⏸ Pausado")
            }

            // Botones de Iniciar y Pausar
            val startIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "RESUME_TIMER" }
            val startPendingIntent = PendingIntent.getBroadcast(context, 10, startIntent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_btn_start, startPendingIntent)

            val pauseIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "PAUSE_TIMER" }
            val pausePendingIntent = PendingIntent.getBroadcast(context, 11, pauseIntent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_btn_pause, pausePendingIntent)

            // Botón para abrir la app principal
            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
            views.setOnClickPendingIntent(R.id.widget_open_app, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}