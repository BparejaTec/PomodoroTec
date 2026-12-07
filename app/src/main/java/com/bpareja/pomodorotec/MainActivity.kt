package com.bpareja.pomodorotec

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import com.bpareja.pomodorotec.pomodoro.PomodoroViewModel
import androidx.activity.viewModels
import com.bpareja.pomodorotec.pomodoro.PomodoroScreen


class MainActivity : ComponentActivity() {

    private val viewModel: PomodoroViewModel by viewModels()


    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        viewModel.updateTimerData()

        setContent {
            PomodoroScreen(viewModel)
        }
        // Crear los canales de notificaciones
        createNotificationChannels()
        // Solicitar permiso para notificaciones en Android 13+
        requestNotificationPermission()

        }


    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val soundUri = Uri.parse(
                "android.resource://${packageName}/${R.raw.notification_sound}"
            )

            // Canal silencioso: solo muestra el estado del temporizador.
            val ongoingChannel = NotificationChannel(
                CHANNEL_ID_ONGOING,
                "Temporizador en curso",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Muestra el estado del temporizador sin interrumpir"
                setSound(null, null)
                enableVibration(false)
            }

            // Canal con aviso: se usa cuando termina una sesión.
            val alertChannel = NotificationChannel(
                CHANNEL_ID_ALERT,
                "Fin de sesión",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisa cuando termina una sesión de concentración o descanso"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(soundUri, audioAttributes)
            }

            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            // Canales anteriores que ya no se usan.
            notificationManager.deleteNotificationChannel("pomodoro_channel")
            notificationManager.deleteNotificationChannel("pomodoro_channel_v2")
            notificationManager.deleteNotificationChannel("pomodoro_alert_channel")

            notificationManager.createNotificationChannels(
                listOf(ongoingChannel, alertChannel)
            )
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    this, android.Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                    REQUEST_CODE
                )
            }
        }
    }

    companion object {
        const val CHANNEL_ID_ONGOING = "pomodoro_ongoing_channel"
        const val CHANNEL_ID_ALERT = "pomodoro_alert_channel_v2"
        private const val REQUEST_CODE = 1
        const val NOTIFICATION_ID_ONGOING = 1
        const val NOTIFICATION_ID_ALERT = 2
    }
}