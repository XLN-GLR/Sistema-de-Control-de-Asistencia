package com.bioasiste.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.bioasiste.app.data.local.dao.AttendanceDao
import com.bioasiste.app.data.local.entity.AttendanceEventEntity
import com.bioasiste.app.data.local.entity.SyncStatus

/**
 * Convertidores de tipos para almacenar enumerados en SQLite de forma segura.
 */
class BioAsisteTypeConverters {
    @TypeConverter
    fun fromSyncStatus(status: SyncStatus): String = status.name

    @TypeConverter
    fun toSyncStatus(value: String): SyncStatus = try {
        SyncStatus.valueOf(value)
    } catch (e: Exception) {
        SyncStatus.PENDING
    }
}

/**
 * Base de datos local SQLite (Room) para BioAsiste (Offline-First).
 */
@Database(
    entities = [AttendanceEventEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(BioAsisteTypeConverters::class)
abstract class BioAsisteDatabase : RoomDatabase() {

    abstract fun attendanceDao(): AttendanceDao

    companion object {
        private const val DATABASE_NAME = "bioasiste_local.db"

        @Volatile
        private var INSTANCE: BioAsisteDatabase? = null

        fun getDatabase(context: Context): BioAsisteDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    BioAsisteDatabase::class.java,
                    DATABASE_NAME
                )
                    .fallbackToDestructiveMigration()
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
