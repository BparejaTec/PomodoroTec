package com.bpareja.pomodorotec.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [SessionEntity::class], version = 1, exportSchema = false)
abstract class PomodoroDatabase : RoomDatabase() {

    abstract fun sessionDao(): SessionDao

    companion object {
        @Volatile
        private var INSTANCE: PomodoroDatabase? = null

        /** Una sola instancia de la base de datos para toda la app (patrón singleton). */
        fun getInstance(context: Context): PomodoroDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PomodoroDatabase::class.java,
                    "pomodoro.db"
                ).build().also { INSTANCE = it }
            }
    }
}
