package com.bpareja.pomodorotec.utils

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.PutDataMapRequest
import com.google.android.gms.wearable.Wearable

/**
 * Publica el estado del temporizador en la Wearable Data Layer para que el reloj lo muestre.
 *
 * Solo se envía cuando el estado cambia (iniciar, pausar, cambio de fase, reiniciar),
 * no en cada segundo: el reloj calcula la cuenta regresiva por su cuenta a partir
 * del tiempo restante, lo que ahorra batería y ancho de banda.
 */
object WearStateSync {

    private const val TAG = "WearStateSync"

    fun publish(
        context: Context,
        phase: String,
        running: Boolean,
        remainingMs: Long,
        totalMs: Long,
        completedPomodoros: Int
    ) {
        val request = PutDataMapRequest.create(WearProtocol.PATH_STATE).apply {
            dataMap.putString(WearProtocol.KEY_PHASE, phase)
            dataMap.putBoolean(WearProtocol.KEY_RUNNING, running)
            dataMap.putLong(WearProtocol.KEY_REMAINING_MS, remainingMs)
            dataMap.putLong(WearProtocol.KEY_TOTAL_MS, totalMs)
            dataMap.putInt(WearProtocol.KEY_COMPLETED, completedPomodoros)
            dataMap.putLong(WearProtocol.KEY_UPDATED_AT, System.currentTimeMillis())
        }.asPutDataRequest().setUrgent() // entrega inmediata en vez de esperar a agrupar datos

        Wearable.getDataClient(context).putDataItem(request)
            .addOnFailureListener { Log.e(TAG, "No se pudo enviar el estado al reloj", it) }
    }
}
