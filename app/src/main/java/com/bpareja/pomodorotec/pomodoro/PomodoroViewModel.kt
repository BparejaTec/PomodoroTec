package com.bpareja.pomodorotec.pomodoro

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.RingtoneManager
import android.os.CountDownTimer
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.bpareja.pomodorotec.MainActivity
import com.bpareja.pomodorotec.PomodoroReceiver
import com.bpareja.pomodorotec.R
import com.bpareja.pomodorotec.utils.DataSyncManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName

enum class Phase {
    FOCUS, BREAK
}

class PomodoroViewModel(application: Application) : AndroidViewModel(application) {
    init {
        instance = this
    }
    // Singleton para acceder al ViewModel desde el BroadcastReceiver
    companion object {
        internal var instance: PomodoroViewModel? = null
        fun skipBreak() {
            instance?.startFocusSession()  // Saltar el descanso y comenzar sesión de concentración
        }
    }

    private val context = getApplication<Application>().applicationContext

    // Estados observables (LiveData)
    private val _timeLeft = MutableLiveData("00:10") // <-- CAMBIADO PARA PRUEBA (antes "25:00")
    val timeLeft: LiveData<String> = _timeLeft

    private val _isRunning = MutableLiveData(false) // Estado del timer
    val isRunning: LiveData<Boolean> = _isRunning

    private val _currentPhase = MutableLiveData(Phase.FOCUS)// Fase actual
    val currentPhase: LiveData<Phase> = _currentPhase

    private val _isSkipBreakButtonVisible = MutableLiveData(false)// Visibilidad botón saltar
    val isSkipBreakButtonVisible: LiveData<Boolean> = _isSkipBreakButtonVisible

    private val _progress = MutableLiveData(0f) // Progreso (0-1)
    val progress: LiveData<Float> = _progress

    // Variables de control del timer
    private var countDownTimer: CountDownTimer? = null

    private var totalTimeInMillis: Long = 10 * 1000L // <-- CAMBIADO PARA PRUEBA: 10 segundos (antes 25 * 60 * 1000L)
    private var timeRemainingInMillis: Long = 10 * 1000L // <-- CAMBIADO PARA PRUEBA: 10 segundos (antes 25 * 60 * 1000L)

    private var sessionStartTimeMillis: Long = System.currentTimeMillis()

    // ----------- FUNCIONES PRINCIPALES ------------

    fun startFocusSession() {
        countDownTimer?.cancel()
        _currentPhase.value = Phase.FOCUS
        sessionStartTimeMillis = System.currentTimeMillis()
        timeRemainingInMillis = 10 * 1000L // <-- CAMBIADO PARA PRUEBA: 10 segundos (antes 25 * 60 * 1000L)
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "00:10" // <-- CAMBIADO PARA PRUEBA (antes "25:00")
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false
        updateNotification(soundAlert = true)
        startTimer()
    }

    private fun startBreakSession() {
        _currentPhase.value = Phase.BREAK
        sessionStartTimeMillis = System.currentTimeMillis()
        timeRemainingInMillis = 5 * 1000L // <-- CAMBIADO PARA PRUEBA: 5 segundos (antes 5 * 60 * 1000L)
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "00:05" // <-- CAMBIADO PARA PRUEBA (antes "05:00")
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = true
        updateNotification(soundAlert = true)
        startTimer()
    }

    fun startTimer() {
        countDownTimer?.cancel()
        _isRunning.value = true
        updateNotification(soundAlert = false)

        countDownTimer = object : CountDownTimer(timeRemainingInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeRemainingInMillis = millisUntilFinished
                val minutes = (millisUntilFinished / 1000) / 60
                val seconds = (millisUntilFinished / 1000) % 60
                _timeLeft.value = String.format("%02d:%02d", minutes, seconds)
                val currentProg = 1f - (millisUntilFinished.toFloat() / totalTimeInMillis.toFloat())
                _progress.value = currentProg

                // ----------- GUARDAR DATOS PARA EL WIDGET, NOTIFICACIÓN Y BURBUJA -------------
                updateWidgetData()
                updateNotification(soundAlert = false)
                notifyBubbleUpdate()
            }
            override fun onFinish() {
                _isRunning.value = false
                _progress.value = 1f

                val completedPhase = _currentPhase.value ?: Phase.FOCUS
                val endTime = System.currentTimeMillis()
                com.bpareja.pomodorotec.utils.GoogleCalendarSyncManager.syncCompletedSession(
                    context,
                    completedPhase,
                    sessionStartTimeMillis,
                    endTime
                )

                when (_currentPhase.value) {
                    Phase.FOCUS -> startBreakSession()
                    Phase.BREAK -> startFocusSession()
                    null -> {}
                }
            }
        }.start()
    }

    fun updateDurations(sessionDuration: Int, breakDuration: Int) {
        DataSyncManager.sendPomodoroData(
            context = getApplication(),
            sessionDuration = sessionDuration,
            breakDuration = breakDuration
        )
    }

    fun updateTimerData() {
        DataSyncManager.sendPomodoroData(
            context = getApplication(),
            sessionDuration = 25,
            breakDuration = 5
        )
    }

    fun pauseTimer() {
        countDownTimer?.cancel()
        _isRunning.value = false
        updateNotification(soundAlert = false)
        notifyBubbleUpdate()
    }

    fun resetTimer() {
        countDownTimer?.cancel()
        _isRunning.value = false
        _currentPhase.value = Phase.FOCUS
        timeRemainingInMillis = 10 * 1000L // <-- CAMBIADO PARA PRUEBA: 10 segundos (antes 25 * 60 * 1000L)
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "00:10" // <-- CAMBIADO PARA PRUEBA (antes "25:00")
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false
        updateWidgetData()
        cancelNotification()
        notifyBubbleUpdate()
    }

    // -------------- ACTUALIZACIÓN DE WIDGET -----------------

    private fun updateWidgetData() {
        // Guarda datos en SharedPreferences
        val prefs = context.getSharedPreferences("pomodoro_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("phase", _currentPhase.value?.let { if (it == Phase.FOCUS) "Concentración" else "Descanso" } ?: "Concentración")
            putString("timeLeft", _timeLeft.value ?: "00:10") // <-- CAMBIADO PARA PRUEBA (antes "25:00")
            putInt("progress", ((1f - (timeRemainingInMillis.toFloat() / totalTimeInMillis.toFloat())) * 100).toInt())
            apply()
        }
        // Fuerza actualización de widget
        val intent = Intent(context, com.bpareja.pomodorotec.PomodoroWidgetProvider::class.java)
        intent.action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
        val ids = AppWidgetManager.getInstance(context)
            .getAppWidgetIds(ComponentName(context, com.bpareja.pomodorotec.PomodoroWidgetProvider::class.java))
        intent.putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        context.sendBroadcast(intent)
    }

    // -------------- SINCRONIZACIÓN GOOGLE CALENDAR -----------------

    fun syncLastSessionToCalendar() {
        val phase = _currentPhase.value ?: Phase.FOCUS
        val endTime = System.currentTimeMillis()
        val startTime = if (sessionStartTimeMillis > 0) sessionStartTimeMillis else endTime - totalTimeInMillis
        com.bpareja.pomodorotec.utils.GoogleCalendarSyncManager.launchCalendarInsertIntent(
            context,
            phase,
            startTime,
            endTime
        )
    }

    fun isCalendarAutoSyncEnabled(): Boolean {
        return com.bpareja.pomodorotec.utils.GoogleCalendarSyncManager.isAutoSyncEnabled(context)
    }

    fun setCalendarAutoSyncEnabled(enabled: Boolean) {
        com.bpareja.pomodorotec.utils.GoogleCalendarSyncManager.setAutoSyncEnabled(context, enabled)
    }

    // -------------- BURBUJA FLOTANTE (ARRASTRABLE) -----------------

    fun toggleFloatingBubble() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M &&
            !android.provider.Settings.canDrawOverlays(context)
        ) {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:${context.packageName}")
            ).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            context.startActivity(intent)
        } else {
            val intent = Intent(context, com.bpareja.pomodorotec.FloatingBubbleService::class.java)
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
            notifyBubbleUpdate()
        }
    }

    private fun notifyBubbleUpdate() {
        val phaseStr = _currentPhase.value?.name ?: "FOCUS"
        val isRunningState = _isRunning.value ?: false
        val formattedTime = _timeLeft.value ?: "00:10"
        com.bpareja.pomodorotec.FloatingBubbleService.sendUpdate(
            context,
            formattedTime,
            phaseStr,
            isRunningState
        )
    }

    // ----------------- NOTIFICACIÓN PERSONALIZADA Y AVANZADA ------------------------

    fun cancelNotification() {
        with(NotificationManagerCompat.from(context)) {
            cancel(MainActivity.NOTIFICATION_ID)
        }
    }

    private fun updateNotification(soundAlert: Boolean = false) {
        if (ActivityCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val phase = _currentPhase.value ?: Phase.FOCUS
        val isRunningState = _isRunning.value ?: false
        val formattedTime = _timeLeft.value ?: "00:00"
        val currentProgress = ((_progress.value ?: 0f) * 100).toInt()

        // Título atractivo según estado y fase
        val title = when {
            (!isRunningState && phase == Phase.FOCUS) -> "⏸️ Concentración en Pausa"
            (!isRunningState && phase == Phase.BREAK) -> "⏸️ Descanso en Pausa"
            phase == Phase.FOCUS -> "🎯 Concentración Activa"
            else -> "☕ Tiempo de Descanso"
        }

        // Subtexto y frase de experiencia de usuario
        val subText = if (phase == Phase.FOCUS) "PomodoroTec • Concentración" else "PomodoroTec • Descanso"
        val adviceText = when {
            !isRunningState -> "El temporizador está pausado. Toca Reanudar para continuar."
            phase == Phase.FOCUS -> "💪 Mantén el enfoque en tu objetivo actual."
            else -> "🧘‍♂️ Tómate un respiro, estírate e hidrátate."
        }

        val shortMessage = "⏱️ $formattedTime • Progreso: $currentProgress%"
        val expandedBigText = "$shortMessage\n$adviceText"

        // Iconos y estilo visual enriquecido
        val smallIconRes = if (phase == Phase.FOCUS) {
            R.drawable.baseline_center_focus_strong_24
        } else {
            R.drawable.baseline_free_breakfast_24
        }

        val largeIconBitmap = BitmapFactory.decodeResource(
            context.resources,
            R.mipmap.ic_pomodoro
        )

        val notificationColor = when {
            !isRunningState -> Color.rgb(245, 124, 0) // Ámbar cálido en pausa
            phase == Phase.FOCUS -> Color.rgb(211, 47, 47) // Rojo carmesí en concentración
            else -> Color.rgb(46, 125, 50) // Verde esmeralda en descanso
        }

        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID)
            .setSmallIcon(smallIconRes)
            .setLargeIcon(largeIconBitmap)
            .setContentTitle(title)
            .setContentText(shortMessage)
            .setSubText(subText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(expandedBigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(pendingIntent)
            .setOngoing(false) // Permite deslizar/arrastrar lateralmente para quitar la notificación libremente
            .setAutoCancel(true) // Cancela automáticamente al hacer clic en ella
            .setOnlyAlertOnce(true)
            .setColor(notificationColor)
            .setColorized(true)
            .setProgress(100, currentProgress, false)

        if (soundAlert) {
            val soundUri = RingtoneManager.getDefaultUri(
                if (phase == Phase.FOCUS) RingtoneManager.TYPE_RINGTONE
                else RingtoneManager.TYPE_NOTIFICATION
            )
            val vibrationPattern = if (phase == Phase.FOCUS)
                longArrayOf(0, 200, 100, 200)
            else
                longArrayOf(0, 400, 400)

            builder.setSound(soundUri)
                .setVibrate(vibrationPattern)
                .setLights(notificationColor, 1000, 1000)
        }

        // Intents para botones de acción interactivos
        val pausePendingIntent = PendingIntent.getBroadcast(
            context, 1,
            Intent(context, PomodoroReceiver::class.java).apply { action = "PAUSE_TIMER" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val resumePendingIntent = PendingIntent.getBroadcast(
            context, 2,
            Intent(context, PomodoroReceiver::class.java).apply { action = "RESUME_TIMER" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val endPendingIntent = PendingIntent.getBroadcast(
            context, 4,
            Intent(context, PomodoroReceiver::class.java).apply { action = "END_TIMER" },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Asignación limpia de botones contextuales según estado (Pausa vs En curso)
        if (isRunningState) {
            builder.addAction(R.drawable.baseline_pause_circle_24, "Pausar", pausePendingIntent)
            if (phase == Phase.BREAK) {
                val skipPendingIntent = PendingIntent.getBroadcast(
                    context, 3,
                    Intent(context, PomodoroReceiver::class.java).apply { action = "SKIP_BREAK" },
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                builder.addAction(R.drawable.ic_skip, "Saltar", skipPendingIntent)
            }
            builder.addAction(R.drawable.ic_stop, "Terminar", endPendingIntent)
        } else {
            builder.addAction(R.drawable.ic_resume, "Reanudar", resumePendingIntent)
            builder.addAction(R.drawable.ic_stop, "Terminar", endPendingIntent)
        }

        with(NotificationManagerCompat.from(context)) {
            notify(MainActivity.NOTIFICATION_ID, builder.build())
        }
    }
}