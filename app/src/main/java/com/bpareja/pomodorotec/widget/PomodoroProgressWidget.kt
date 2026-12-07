package com.bpareja.pomodorotec.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.annotation.ColorRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import androidx.glance.unit.ColorProvider
import com.bpareja.pomodorotec.MainActivity
import com.bpareja.pomodorotec.R

/**
 * Widget de progreso visual del Pomodoro. Muestra un anillo con el tiempo
 * restante, la fase actual y accesos rápidos para controlar el temporizador.
 */
class PomodoroProgressWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        PomodoroWidgetStateStore.ensureLoaded(context)

        provideContent {
            val state by PomodoroWidgetStateStore.state.collectAsState()
            PomodoroWidgetContent(context = context, state = state)
        }
    }
}

@Composable
private fun PomodoroWidgetContent(context: Context, state: PomodoroWidgetState) {
    val accentColor = if (state.isBreak) R.color.widget_ring_break else R.color.colorPrimary
    val accent = ContextCompat.getColor(context, accentColor)
    val track = ContextCompat.getColor(context, R.color.widget_ring_track)
    val ring = remember(state.remainingFraction, accent, track) {
        createProgressRing(
            remainingFraction = state.remainingFraction,
            ringColor = accent,
            trackColor = track,
        )
    }

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(R.color.widget_bg)
            .cornerRadius(24.dp)
            .padding(10.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = GlanceModifier
                .size(120.dp)
                .clickable(actionStartActivity<MainActivity>()),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                provider = ImageProvider(ring),
                contentDescription = context.getString(R.string.widget_progress_description),
                modifier = GlanceModifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
            )

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(
                        if (state.isBreak) R.string.widget_phase_break
                        else R.string.widget_phase_focus
                    ).uppercase(),
                    style = TextStyle(
                        color = ColorProvider(accentColor),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = state.timeLeft,
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_text_primary),
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = context.getString(
                        if (state.isRunning) R.string.widget_status_running
                        else R.string.widget_status_paused
                    ),
                    style = TextStyle(
                        color = ColorProvider(R.color.widget_text_secondary),
                        fontSize = 10.sp,
                        textAlign = TextAlign.Center,
                    ),
                    maxLines = 1,
                )
            }
        }

        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WidgetButton(
                text = context.getString(
                    if (state.isRunning) R.string.widget_pause else R.string.widget_start
                ),
                action = actionRunCallback<TogglePomodoroAction>(),
                background = accentColor,
                textColor = R.color.white,
                modifier = GlanceModifier.padding(end = 6.dp),
            )
            WidgetButton(
                text = context.getString(R.string.widget_reset),
                action = actionRunCallback<ResetPomodoroAction>(),
                background = R.color.widget_button_secondary,
                textColor = R.color.widget_text_primary,
            )
        }
    }
}

@Composable
private fun WidgetButton(
    text: String,
    action: Action,
    @ColorRes background: Int,
    @ColorRes textColor: Int,
    modifier: GlanceModifier = GlanceModifier,
) {
    Box(
        modifier = modifier
            .background(background)
            .cornerRadius(16.dp)
            .clickable(action)
            .padding(horizontal = 16.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = TextStyle(
                color = ColorProvider(textColor),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                textAlign = TextAlign.Center,
            ),
            maxLines = 1,
        )
    }
}

/**
 * Dibuja el anillo de progreso en un bitmap para poder mostrarlo desde Glance.
 * El arco representa la fracción de tiempo que queda de la sesión.
 */
private fun createProgressRing(
    remainingFraction: Float,
    ringColor: Int,
    trackColor: Int,
    sizePx: Int = 420,
    strokePx: Int = 34,
): Bitmap {
    val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val center = sizePx / 2f
    val radius = (sizePx - strokePx) / 2f

    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = strokePx.toFloat()
        strokeCap = Paint.Cap.ROUND
    }

    paint.color = trackColor
    canvas.drawCircle(center, center, radius, paint)

    val sweep = 360f * remainingFraction.coerceIn(0f, 1f)
    if (sweep > 0f) {
        paint.color = ringColor
        val bounds = RectF(center - radius, center - radius, center + radius, center + radius)
        canvas.drawArc(bounds, -90f, sweep, false, paint)
    }

    return bitmap
}
