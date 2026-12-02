package com.bpareja.pomodorotec.wear.presentation.datalayer

/**
 * Contrato de comunicación entre el teléfono y el reloj (Wearable Data Layer).
 * Existe una copia idéntica en cada módulo: app y wear.
 *
 *  - Estado (teléfono -> reloj): DataItem en PATH_STATE.
 *  - Órdenes (reloj -> teléfono): Message en PATH_ACTION con el nombre de la acción.
 */
object WearProtocol {
    const val PATH_STATE = "/pomodoro/state"
    const val PATH_ACTION = "/pomodoro/action"

    // Claves del DataItem de estado
    const val KEY_PHASE = "phase"               // "FOCUS" o "BREAK"
    const val KEY_RUNNING = "running"           // Boolean
    const val KEY_REMAINING_MS = "remaining_ms" // Long
    const val KEY_TOTAL_MS = "total_ms"         // Long
    const val KEY_COMPLETED = "completed"       // Int: pomodoros completados
    const val KEY_UPDATED_AT = "updated_at"     // Long: asegura que cada envío cuente como cambio

    // Órdenes que el reloj puede enviar
    const val ACTION_START = "start"
    const val ACTION_PAUSE = "pause"
    const val ACTION_RESUME = "resume"
    const val ACTION_SKIP_BREAK = "skip_break"
    const val ACTION_RESET = "reset"
}
