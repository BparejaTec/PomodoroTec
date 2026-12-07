package com.bpareja.pomodorotec

import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import com.bpareja.pomodorotec.widget.PomodoroProgressWidget

/**
 * Punto de entrada del widget. Glance se encarga de componer y actualizar
 * las vistas remotas del widget de progreso.
 */
class PomodoroWidgetProvider : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PomodoroProgressWidget()
}
