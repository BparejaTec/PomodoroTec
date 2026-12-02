package com.bpareja.pomodorotec

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.bpareja.pomodorotec.pomodoro.PomodoroViewModel
import com.bpareja.pomodorotec.utils.WearProtocol
import com.google.android.gms.wearable.MessageEvent
import com.google.android.gms.wearable.WearableListenerService

/**
 * Recibe las órdenes que envía el reloj (Iniciar, Pausar, Reanudar, Saltar descanso, Terminar)
 * y las ejecuta sobre el temporizador del teléfono.
 */
class ActionReceiverService : WearableListenerService() {

    // Los mensajes llegan en un hilo secundario; LiveData debe modificarse en el hilo principal
    private val mainHandler = Handler(Looper.getMainLooper())

    override fun onMessageReceived(messageEvent: MessageEvent) {
        if (messageEvent.path != WearProtocol.PATH_ACTION) return
        val action = String(messageEvent.data)
        Log.d(TAG, "Orden recibida del reloj: $action")
        mainHandler.post { handleAction(action) }
    }

    private fun handleAction(action: String) {
        val viewModel = PomodoroViewModel.instance
        if (viewModel == null) {
            // El temporizador vive en el ViewModel: si la app no está abierta no hay nada que controlar
            Log.w(TAG, "La app del teléfono no está abierta; se ignora la orden $action")
            return
        }
        when (action) {
            WearProtocol.ACTION_START -> viewModel.startFocusSession()
            WearProtocol.ACTION_PAUSE -> viewModel.pauseTimer()
            WearProtocol.ACTION_RESUME -> viewModel.startTimer()
            WearProtocol.ACTION_SKIP_BREAK -> PomodoroViewModel.skipBreak()
            WearProtocol.ACTION_RESET -> viewModel.resetTimer()
            else -> Log.w(TAG, "Orden desconocida: $action")
        }
    }

    companion object {
        private const val TAG = "ActionReceiverService"
    }
}
