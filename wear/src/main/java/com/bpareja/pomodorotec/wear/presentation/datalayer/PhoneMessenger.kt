package com.bpareja.pomodorotec.wear.presentation.datalayer

import android.content.Context
import android.util.Log
import com.google.android.gms.wearable.Wearable

/**
 * Envía órdenes al teléfono usando MessageClient.
 * Se usan mensajes (y no DataItems) porque cada toque debe llegar,
 * aunque se repita la misma orden dos veces seguidas.
 */
object PhoneMessenger {

    private const val TAG = "PhoneMessenger"

    fun sendAction(context: Context, action: String) {
        val appContext = context.applicationContext
        Wearable.getNodeClient(appContext).connectedNodes
            .addOnSuccessListener { nodes ->
                if (nodes.isEmpty()) Log.w(TAG, "No hay teléfono conectado")
                nodes.forEach { node ->
                    Wearable.getMessageClient(appContext)
                        .sendMessage(node.id, WearProtocol.PATH_ACTION, action.toByteArray())
                        .addOnFailureListener { Log.e(TAG, "No se pudo enviar $action", it) }
                }
            }
            .addOnFailureListener { Log.e(TAG, "No se pudieron obtener los nodos", it) }
    }
}
