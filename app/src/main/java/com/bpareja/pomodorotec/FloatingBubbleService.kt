package com.bpareja.pomodorotec

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

class FloatingBubbleService : Service() {

    private lateinit var windowManager: WindowManager
    private var floatingView: View? = null
    private var params: WindowManager.LayoutParams? = null

    private var timerTextView: TextView? = null
    private var iconImageView: ImageView? = null
    private var bubbleRoot: View? = null

    private val updateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            intent?.let {
                val timeLeft = it.getStringExtra("EXTRA_TIME_LEFT") ?: "00:10"
                val phaseStr = it.getStringExtra("EXTRA_PHASE") ?: "FOCUS"
                val isRunning = it.getBooleanExtra("EXTRA_IS_RUNNING", true)
                updateBubbleUI(timeLeft, phaseStr, isRunning)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager

        startForegroundServiceNotification()
        createFloatingBubble()

        val filter = IntentFilter(ACTION_UPDATE_BUBBLE)
        ContextCompat.registerReceiver(
            this,
            updateReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
    }

    private fun startForegroundServiceNotification() {
        val channelId = "floating_bubble_channel"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Burbuja Flotante Pomodoro",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            manager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, channelId)
            .setContentTitle("Burbuja Flotante Activa")
            .setContentText("Puedes arrastrar la burbuja por toda la pantalla")
            .setSmallIcon(R.drawable.baseline_center_focus_strong_24)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                1001,
                notification,
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(1001, notification)
        }
    }

    private fun createFloatingBubble() {
        floatingView = LayoutInflater.from(this).inflate(R.layout.floating_bubble_layout, null)

        timerTextView = floatingView?.findViewById(R.id.bubble_timer_text)
        iconImageView = floatingView?.findViewById(R.id.bubble_icon)
        bubbleRoot = floatingView?.findViewById(R.id.bubble_root)

        val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 300
        }

        windowManager.addView(floatingView, params)

        setupDragAndClickTouchListener()
    }

    private fun setupDragAndClickTouchListener() {
        floatingView?.setOnTouchListener(object : View.OnTouchListener {
            private var initialX = 0
            private var initialY = 0
            private var initialTouchX = 0f
            private var initialTouchY = 0f
            private var touchDownTime = 0L

            override fun onTouch(v: View?, event: MotionEvent?): Boolean {
                event ?: return false
                val currentParams = params ?: return false

                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = currentParams.x
                        initialY = currentParams.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        touchDownTime = System.currentTimeMillis()
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        currentParams.x = initialX + (event.rawX - initialTouchX).toInt()
                        currentParams.y = initialY + (event.rawY - initialTouchY).toInt()
                        windowManager.updateViewLayout(floatingView, currentParams)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        val diffX = (event.rawX - initialTouchX).toInt()
                        val diffY = (event.rawY - initialTouchY).toInt()
                        val diffTime = System.currentTimeMillis() - touchDownTime

                        // Si fue un toque corto sin arrastre significativo -> abrir la app
                        if (kotlin.math.abs(diffX) < 10 && kotlin.math.abs(diffY) < 10 && diffTime < 300) {
                            openMainActivity()
                        }
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun openMainActivity() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_REORDER_TO_FRONT
        }
        startActivity(intent)
    }

    fun updateBubbleUI(timeLeft: String, phaseStr: String, isRunning: Boolean) {
        timerTextView?.text = timeLeft

        val isFocus = phaseStr == "FOCUS"
        val bgColor = when {
            !isRunning -> Color.rgb(245, 124, 0) // Ámbar en pausa
            isFocus -> Color.rgb(211, 47, 47) // Rojo carmesí
            else -> Color.rgb(46, 125, 50) // Verde esmeralda
        }

        iconImageView?.setImageResource(
            if (isFocus) R.drawable.baseline_center_focus_strong_24
            else R.drawable.baseline_free_breakfast_24
        )

        val backgroundDrawable = bubbleRoot?.background as? GradientDrawable
            ?: ContextCompat.getDrawable(this, R.drawable.bg_circle_bubble)?.mutate() as? GradientDrawable

        backgroundDrawable?.setColor(bgColor)
        bubbleRoot?.background = backgroundDrawable
    }

    override fun onDestroy() {
        super.onDestroy()
        try {
            unregisterReceiver(updateReceiver)
        } catch (_: Exception) {}

        if (floatingView != null) {
            windowManager.removeView(floatingView)
        }
    }

    companion object {
        const val ACTION_UPDATE_BUBBLE = "com.bpareja.pomodorotec.UPDATE_BUBBLE"

        fun sendUpdate(context: Context, timeLeft: String, phase: String, isRunning: Boolean) {
            val intent = Intent(ACTION_UPDATE_BUBBLE).apply {
                setPackage(context.packageName)
                putExtra("EXTRA_TIME_LEFT", timeLeft)
                putExtra("EXTRA_PHASE", phase)
                putExtra("EXTRA_IS_RUNNING", isRunning)
            }
            context.sendBroadcast(intent)
        }
    }
}