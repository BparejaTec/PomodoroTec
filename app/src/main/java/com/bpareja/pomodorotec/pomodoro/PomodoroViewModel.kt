package com.bpareja.pomodorotec.pomodoro

import android.app.Application
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.CountDownTimer
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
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
    // Singleton para acceder al ViewModel desde el BroadcastReceiver
    companion object {
        internal var instance: PomodoroViewModel? = null
        fun skipBreak() {
            instance?.startFocusSession()  // Saltar el descanso y comenzar sesión de concentración
        }
    }

    private val context = getApplication<Application>().applicationContext

    // Sonido corto para confirmar las acciones del usuario.
    private val feedbackSoundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private var feedbackSoundId = 0
    private var feedbackSoundReady = false

    init {
        instance = this
        feedbackSoundId = feedbackSoundPool.load(context, R.raw.notification_sound, 1)
        feedbackSoundPool.setOnLoadCompleteListener { _, _, status ->
            feedbackSoundReady = status == 0
        }
    }

    // Estados observables (LiveData)
    private val _timeLeft = MutableLiveData("25:00") // Tiempo mostrado en UI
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
    private var tickCount = 0

    private var totalTimeInMillis: Long = 25 * 60 * 1000L // Tiempo total (25 min)
    private var timeRemainingInMillis: Long = 25 * 60 * 1000L // Tiempo inicial para FOCUS

    // ----------- FUNCIONES PRINCIPALES ------------

    fun startFocusSession(playFeedback: Boolean = true) {
        countDownTimer?.cancel()
        _currentPhase.value = Phase.FOCUS
        timeRemainingInMillis = 25 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "25:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false
        if (playFeedback) playFeedbackSound()
        showOngoingNotification()
        startTimer()
    }

    private fun startBreakSession(playFeedback: Boolean = true) {
        _currentPhase.value = Phase.BREAK
        timeRemainingInMillis = 5 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "05:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = true
        if (playFeedback) playFeedbackSound()
        showOngoingNotification()
        startTimer()
    }

    fun startTimer() {
        countDownTimer?.cancel()
        _isRunning.value = true
        tickCount = 0

        countDownTimer = object : CountDownTimer(timeRemainingInMillis, 1000) {
            override fun onTick(millisUntilFinished: Long) {
                timeRemainingInMillis = millisUntilFinished
                val minutes = (millisUntilFinished / 1000) / 60
                val seconds = (millisUntilFinished / 1000) % 60
                _timeLeft.value = String.format("%02d:%02d", minutes, seconds)
                val progress = 1f - (millisUntilFinished.toFloat() / totalTimeInMillis.toFloat())
                _progress.value = progress

                // ----------- GUARDAR DATOS PARA EL WIDGET -------------
                updateWidgetData()

                // Actualiza la notificación de estado cada 5 segundos, sin sonar.
                tickCount++
                if (tickCount % 5 == 0) {
                    showOngoingNotification()
                }
            }
            override fun onFinish() {
                _isRunning.value = false
                _progress.value = 1f
                val completedPhase = _currentPhase.value

                // Aviso con sonido y vibración al terminar la sesión.
                if (completedPhase != null) {
                    vibrateSessionEnd()
                    showCompletionNotification(completedPhase)
                }

                when (completedPhase) {
                    Phase.FOCUS -> startBreakSession(playFeedback = false)
                    Phase.BREAK -> startFocusSession(playFeedback = false)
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
        playFeedbackSound()
    }

    fun resumeTimer() {
        playFeedbackSound()
        startTimer()
    }

    fun resetTimer() {
        countDownTimer?.cancel()
        _isRunning.value = false
        playFeedbackSound()
        _currentPhase.value = Phase.FOCUS
        timeRemainingInMillis = 25 * 60 * 1000L
        totalTimeInMillis = timeRemainingInMillis
        _timeLeft.value = "25:00"
        _progress.value = 0f
        _isSkipBreakButtonVisible.value = false
        // Actualizar widget aquí también si quieres
        updateWidgetData()
        cancelNotifications()
    }

    // -------------- ACTUALIZACIÓN DE WIDGET -----------------

    private fun updateWidgetData() {
        // Guarda datos en SharedPreferences
        val prefs = context.getSharedPreferences("pomodoro_prefs", Context.MODE_PRIVATE)
        prefs.edit().apply {
            putString("phase", _currentPhase.value?.let { if (it == Phase.FOCUS) "Concentración" else "Descanso" } ?: "Concentración")
            putString("timeLeft", _timeLeft.value ?: "25:00")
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

    // ----------------- NOTIFICACIÓN AVANZADA ------------------------

    private fun showOngoingNotification() {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val phase = _currentPhase.value ?: Phase.FOCUS
        val isFocus = phase == Phase.FOCUS
        val formattedTime = _timeLeft.value ?: if (isFocus) "25:00" else "05:00"

        val title = if (isFocus) "Concentración" else "Descanso"
        val message = if (isFocus) {
            "Restan $formattedTime. Mantén el enfoque."
        } else {
            "Restan $formattedTime. Relájate un momento."
        }

        val bigImage = BitmapFactory.decodeResource(
            context.resources,
            if (isFocus) R.drawable.focus_image else R.drawable.break_image
        )
        val style = NotificationCompat.BigPictureStyle()
            .bigPicture(bigImage)
            .setSummaryText(if (isFocus) "Sesión de concentración" else "Sesión de descanso")

        val notificationColor = if (isFocus) Color.rgb(178, 34, 34) else Color.rgb(46, 139, 87)

        // Intents para acciones
        val pauseIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "PAUSE_TIMER" }
        val pausePendingIntent = PendingIntent.getBroadcast(
            context, 1, pauseIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val resumeIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "RESUME_TIMER" }
        val resumePendingIntent = PendingIntent.getBroadcast(
            context, 2, resumeIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val skipIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "SKIP_BREAK" }
        val skipPendingIntent = PendingIntent.getBroadcast(
            context, 3, skipIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val endIntent = Intent(context, PomodoroReceiver::class.java).apply { action = "END_TIMER" }
        val endPendingIntent = PendingIntent.getBroadcast(
            context, 4, endIntent, PendingIntent.FLAG_IMMUTABLE
        )

        val progress = if (totalTimeInMillis > 0) {
            ((timeRemainingInMillis * 100) / totalTimeInMillis).toInt().coerceIn(0, 100)
        } else {
            0
        }

        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID_ONGOING)
            .setSmallIcon(
                if (isFocus) R.drawable.baseline_center_focus_strong_24
                else R.drawable.baseline_free_breakfast_24
            )
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setContentIntent(pendingIntent)
            .setAutoCancel(false)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setColor(notificationColor)
            .setColorized(true)
            .setProgress(100, progress, false)
            .addAction(R.drawable.baseline_pause_circle_24, "Pausar", pausePendingIntent)
            .addAction(R.drawable.ic_resume, "Reanudar", resumePendingIntent)
            .addAction(R.drawable.ic_stop, "Terminar", endPendingIntent)

        if (phase == Phase.BREAK) {
            builder.addAction(R.drawable.ic_skip, "Saltar Descanso", skipPendingIntent)
        }

        with(NotificationManagerCompat.from(context)) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                notify(MainActivity.NOTIFICATION_ID_ONGOING, builder.build())
            }
        }
    }

    private fun showCompletionNotification(completedPhase: Phase) {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        val pendingIntent = PendingIntent.getActivity(
            context, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (completedPhase == Phase.FOCUS) {
            "Concentración completada"
        } else {
            "Descanso completado"
        }
        val message = if (completedPhase == Phase.FOCUS) {
            "Es hora de descansar. La sesión de concentración terminó."
        } else {
            "Vuelve a concentrarte. El descanso terminó."
        }

        val bigImage = BitmapFactory.decodeResource(
            context.resources,
            if (completedPhase == Phase.FOCUS) R.drawable.focus_image else R.drawable.break_image
        )
        val style = NotificationCompat.BigPictureStyle()
            .bigPicture(bigImage)
            .setSummaryText(
                if (completedPhase == Phase.FOCUS) "Fin de la concentración" else "Fin del descanso"
            )

        val notificationColor = if (completedPhase == Phase.FOCUS) {
            Color.rgb(178, 34, 34)
        } else {
            Color.rgb(46, 139, 87)
        }

        val builder = NotificationCompat.Builder(context, MainActivity.CHANNEL_ID_ALERT)
            .setSmallIcon(
                if (completedPhase == Phase.FOCUS) R.drawable.baseline_center_focus_strong_24
                else R.drawable.baseline_free_breakfast_24
            )
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)
            .setOngoing(false)
            .setColor(notificationColor)
            .setColorized(true)
            .setVibrate(longArrayOf(0, 400, 200, 400))

        with(NotificationManagerCompat.from(context)) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    android.Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                notify(MainActivity.NOTIFICATION_ID_ALERT, builder.build())
            }
        }
    }

    private fun playFeedbackSound() {
        if (feedbackSoundReady) {
            feedbackSoundPool.play(feedbackSoundId, 1f, 1f, 1, 0, 1f)
        }
    }

    /**
     * Vibración directa al terminar la sesión. Se hace aparte de la vibración del
     * canal porque algunos fabricantes (MIUI, EMUI, etc.) la silencian aunque el
     * canal la tenga activada. El patrón es corto y de amplitud moderada para que
     * se note sin resultar molesto.
     */
    private fun vibrateSessionEnd() {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            manager.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (!vibrator.hasVibrator()) return

        val timings = longArrayOf(0, 400, 200, 400)
        val amplitudes = intArrayOf(0, 160, 0, 160)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val effect = VibrationEffect.createWaveform(timings, amplitudes, -1)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attributes = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attributes)
            } else {
                vibrator.vibrate(effect)
            }
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(timings, -1)
        }
    }

    private fun cancelNotifications() {
        with(NotificationManagerCompat.from(context)) {
            cancel(MainActivity.NOTIFICATION_ID_ONGOING)
            cancel(MainActivity.NOTIFICATION_ID_ALERT)
        }
    }

    override fun onCleared() {
        feedbackSoundPool.release()
        super.onCleared()
    }
}
