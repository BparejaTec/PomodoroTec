package com.bpareja.pomodorotec.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.provider.CalendarContract
import android.widget.Toast
import androidx.core.content.ContextCompat
import com.bpareja.pomodorotec.pomodoro.Phase
import java.util.TimeZone

object GoogleCalendarSyncManager {

    private const val PREFS_NAME = "pomodoro_prefs"
    private const val KEY_AUTO_SYNC_CALENDAR = "auto_sync_calendar"

    fun isAutoSyncEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_AUTO_SYNC_CALENDAR, true)
    }

    fun setAutoSyncEnabled(context: Context, enabled: Boolean) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(KEY_AUTO_SYNC_CALENDAR, enabled).apply()
    }

    fun syncCompletedSession(
        context: Context,
        phase: Phase,
        startTimeMillis: Long,
        endTimeMillis: Long
    ) {
        if (!isAutoSyncEnabled(context)) return

        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.WRITE_CALENDAR
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            val primaryCalendarId = getPrimaryCalendarId(context)
            if (primaryCalendarId != null) {
                insertEventDirectly(context, primaryCalendarId, phase, startTimeMillis, endTimeMillis)
            } else {
                launchCalendarInsertIntent(context, phase, startTimeMillis, endTimeMillis)
            }
        } else {
            launchCalendarInsertIntent(context, phase, startTimeMillis, endTimeMillis)
        }
    }

    private fun getPrimaryCalendarId(context: Context): Long? {
        val projection = arrayOf(
            CalendarContract.Calendars._ID,
            CalendarContract.Calendars.IS_PRIMARY
        )
        val selection = "${CalendarContract.Calendars.VISIBLE} = 1"

        var primaryId: Long? = null
        try {
            val cursor: Cursor? = context.contentResolver.query(
                CalendarContract.Calendars.CONTENT_URI,
                projection,
                selection,
                null,
                null
            )
            cursor?.use {
                while (it.moveToNext()) {
                    val id = it.getLong(0)
                    val isPrimary = it.getInt(1)
                    if (isPrimary == 1) {
                        return id
                    }
                    if (primaryId == null) {
                        primaryId = id
                    }
                }
            }
        } catch (_: Exception) {}
        return primaryId
    }

    private fun insertEventDirectly(
        context: Context,
        calendarId: Long,
        phase: Phase,
        startTimeMillis: Long,
        endTimeMillis: Long
    ) {
        val isFocus = phase == Phase.FOCUS
        val title = if (isFocus) "🎯 Pomodoro: Sesión de Concentración" else "☕ Pomodoro: Tiempo de Descanso"
        val description = "Sesión del Método Pomodoro registrada por PomodoroTec para seguimiento de productividad diario."

        val values = ContentValues().apply {
            put(CalendarContract.Events.DTSTART, startTimeMillis)
            put(CalendarContract.Events.DTEND, endTimeMillis)
            put(CalendarContract.Events.TITLE, title)
            put(CalendarContract.Events.DESCRIPTION, description)
            put(CalendarContract.Events.CALENDAR_ID, calendarId)
            put(CalendarContract.Events.EVENT_TIMEZONE, TimeZone.getDefault().id)
        }

        try {
            val uri = context.contentResolver.insert(CalendarContract.Events.CONTENT_URI, values)
            if (uri != null) {
                Toast.makeText(
                    context,
                    "📅 Sesión sincronizada con Google Calendar",
                    Toast.LENGTH_SHORT
                ).show()
            }
        } catch (_: Exception) {
            launchCalendarInsertIntent(context, phase, startTimeMillis, endTimeMillis)
        }
    }

    fun launchCalendarInsertIntent(
        context: Context,
        phase: Phase,
        startTimeMillis: Long,
        endTimeMillis: Long
    ) {
        val isFocus = phase == Phase.FOCUS
        val title = if (isFocus) "🎯 Pomodoro: Sesión de Concentración" else "☕ Pomodoro: Tiempo de Descanso"
        val description = "Sesión del Método Pomodoro registrada por PomodoroTec para seguimiento de productividad diario."

        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, startTimeMillis)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, endTimeMillis)
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, description)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK
        }

        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se encontró una aplicación de calendario instalada",
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}