package com.bpareja.pomodorotec.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert
    suspend fun insert(session: SessionEntity)

    /** Lista de sesiones, la más reciente primero. Se actualiza sola al insertar. */
    @Query("SELECT * FROM sessions ORDER BY completed_at DESC")
    fun getAll(): Flow<List<SessionEntity>>

    @Query("DELETE FROM sessions")
    suspend fun deleteAll()
}
