package com.bpareja.pomodorotec.wear.presentation.viewmodel

import android.app.Application
import android.os.CountDownTimer
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import com.bpareja.pomodorotec.wear.presentation.datalayer.PhoneMessenger
import com.bpareja.pomodorotec.wear.presentation.datalayer.WearProtocol
import com.google.android.gms.wearable.DataClient
import com.google.android.gms.wearable.DataEvent
import com.google.android.gms.wearable.DataEventBuffer
import com.google.android.gms.wearable.DataMap
import com.google.android.gms.wearable.DataMapItem
import com.google.android.gms.wearable.Wearable

/**
 * Estado del Pomodoro en el reloj.
 *
 * El teléfono es la fuente de verdad: publica su estado en la Data Layer cada vez que cambia.
 * El reloj lo recibe y, mientras el temporizador corre, hace su propia cuenta regresiva local
 * para no depender de un mensaje por segundo.
 */
class WearPomodoroViewModel(application: Application) : AndroidViewModel(application),
    DataClient.OnDataChangedListener {

    private val dataClient = Wearable.getDataClient(application)
    private val mainHandler = Handler(Looper.getMainLooper())

    private val _hasPhoneState = MutableLiveData(false) // ¿ya llegó algún estado del teléfono?
    val hasPhoneState: LiveData<Boolean> = _hasPhoneState

    private val _phase = MutableLiveData(PHASE_FOCUS)
    val phase: LiveData<String> = _phase

    private val _isRunning = MutableLiveData(false)
    val isRunning: LiveData<Boolean> = _isRunning

    private val _timeLeft = MutableLiveData("25:00")
    val timeLeft: LiveData<String> = _timeLeft

    private val _progress = MutableLiveData(0f)
    val progress: LiveData<Float> = _progress

    private val _completedPomodoros = MutableLiveData(0)
    val completedPomodoros: LiveData<Int> = _completedPomodoros

    private var remainingMs = 25 * 60 * 1000L
    private var totalMs = 25 * 60 * 1000L
    private var localTicker: CountDownTimer? = null

    init {
        dataClient.addListener(this)
        // Leer el último estado guardado, por si el reloj abre la app con el pomodoro ya corriendo
        dataClient.dataItems.addOnSuccessListener { items ->
            items.forEach { item ->
                if (item.uri.path == WearProtocol.PATH_STATE) {
                    applyState(DataMapItem.fromDataItem(item).dataMap)
                }
            }
            items.release()
        }
    }

    override fun onDataChanged(dataEvents: DataEventBuffer) {
        dataEvents.forEach { event ->
            if (event.type == DataEvent.TYPE_CHANGED &&
                event.dataItem.uri.path == WearProtocol.PATH_STATE
            ) {
                applyState(DataMapItem.fromDataItem(event.dataItem).dataMap)
            }
        }
    }

    private fun applyState(map: DataMap) {
        // Se copian los valores antes de salir del callback (el buffer se libera después)
        val phase = map.getString(WearProtocol.KEY_PHASE, PHASE_FOCUS)
        val running = map.getBoolean(WearProtocol.KEY_RUNNING, false)
        val remaining = map.getLong(WearProtocol.KEY_REMAINING_MS, 0L)
        val total = map.getLong(WearProtocol.KEY_TOTAL_MS, 0L)
        val completed = map.getInt(WearProtocol.KEY_COMPLETED, 0)

        mainHandler.post {
            localTicker?.cancel()
            _hasPhoneState.value = true
            _phase.value = phase
            _isRunning.value = running
            _completedPomodoros.value = completed
            totalMs = if (total > 0) total else 1L
            updateDisplay(remaining)
            if (running) startLocalCountdown(remaining)
        }
    }

    /** Cuenta regresiva local; el teléfono enviará el nuevo estado al cambiar de fase. */
    private fun startLocalCountdown(fromMs: Long) {
        localTicker = object : CountDownTimer(fromMs, 250) {
            override fun onTick(millisUntilFinished: Long) = updateDisplay(millisUntilFinished)
            override fun onFinish() = updateDisplay(0L)
        }.start()
    }

    private fun updateDisplay(millis: Long) {
        remainingMs = millis
        val totalSeconds = millis / 1000 // mismo redondeo que el teléfono para que ambos coincidan
        _timeLeft.value = String.format("%02d:%02d", totalSeconds / 60, totalSeconds % 60)
        _progress.value = (1f - millis.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    }

    // ------------------- ÓRDENES HACIA EL TELÉFONO -------------------

    /** Botón principal: pausa si corre; si no, reanuda o inicia según el caso. */
    fun onPrimaryAction() {
        val action = when {
            _isRunning.value == true -> WearProtocol.ACTION_PAUSE
            remainingMs in 1 until totalMs -> WearProtocol.ACTION_RESUME
            else -> WearProtocol.ACTION_START
        }
        PhoneMessenger.sendAction(getApplication(), action)
    }

    fun onReset() = PhoneMessenger.sendAction(getApplication(), WearProtocol.ACTION_RESET)

    fun onSkipBreak() = PhoneMessenger.sendAction(getApplication(), WearProtocol.ACTION_SKIP_BREAK)

    override fun onCleared() {
        super.onCleared()
        localTicker?.cancel()
        dataClient.removeListener(this)
    }

    companion object {
        const val PHASE_FOCUS = "FOCUS"
        const val PHASE_BREAK = "BREAK"
    }
}
