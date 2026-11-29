package com.bpareja.pomodorotec.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/**
 * Una sesión terminada (concentración o descanso) guardada en la base de datos local.
 */
@Entity(tableName = "sessions")
data class SessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    /** "FOCUS" o "BREAK" (nombre del enum Phase) */
    @ColumnInfo(name = "phase") val phase: String,
    /** Duración real de la sesión en milisegundos */
    @ColumnInfo(name = "duration_millis") val durationMillis: Long,
    /** Momento en que terminó la sesión (epoch millis) */
    @ColumnInfo(name = "completed_at") val completedAt: Long
)
