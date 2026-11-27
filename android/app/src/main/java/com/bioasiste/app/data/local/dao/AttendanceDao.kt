package com.bioasiste.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bioasiste.app.data.local.entity.AttendanceEventEntity
import com.bioasiste.app.data.local.entity.SyncStatus
import kotlinx.coroutines.flow.Flow

/**
 * Data Access Object (DAO) para eventos de asistencia local.
 * Cumple con el principio de inmutabilidad: no se permiten operaciones de UPDATE ni DELETE
 * sobre los datos de la marcación (solo transiciones de estado de sincronización).
 */
@Dao
interface AttendanceDao {

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertEvent(event: AttendanceEventEntity): Long

    @Query("SELECT * FROM attendance_events_local WHERE sync_status = 'PENDING' ORDER BY timestamp_captured ASC")
    suspend fun getPendingEvents(): List<AttendanceEventEntity>

    @Query("SELECT * FROM attendance_events_local WHERE sync_status = 'PENDING' ORDER BY timestamp_captured ASC")
    fun observePendingEvents(): Flow<List<AttendanceEventEntity>>

    @Query("SELECT COUNT(*) FROM attendance_events_local WHERE sync_status = 'PENDING'")
    fun observePendingCount(): Flow<Int>

    @Query("SELECT * FROM attendance_events_local ORDER BY timestamp_captured DESC")
    fun observeAllEvents(): Flow<List<AttendanceEventEntity>>

    @Query("SELECT * FROM attendance_events_local WHERE client_event_id = :clientEventId LIMIT 1")
    suspend fun getEventById(clientEventId: String): AttendanceEventEntity?

    @Query("SELECT * FROM attendance_events_local WHERE employee_id = :employeeId ORDER BY timestamp_captured DESC LIMIT 1")
    fun observeLatestEvent(employeeId: String): Flow<AttendanceEventEntity?>

    @Query("UPDATE attendance_events_local SET sync_status = :status WHERE client_event_id = :clientEventId")
    suspend fun updateSyncStatus(clientEventId: String, status: SyncStatus)

    @Query("UPDATE attendance_events_local SET sync_attempts = sync_attempts + 1 WHERE client_event_id = :clientEventId")
    suspend fun incrementSyncAttempts(clientEventId: String)
}
