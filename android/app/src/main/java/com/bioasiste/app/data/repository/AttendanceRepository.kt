package com.bioasiste.app.data.repository

import android.content.Context
import com.bioasiste.app.data.local.dao.AttendanceDao
import com.bioasiste.app.data.local.entity.AttendanceEventEntity
import com.bioasiste.app.data.local.entity.SyncStatus
import com.bioasiste.app.workers.SyncScheduler
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Contrato del repositorio para la gestión de eventos de asistencia.
 */
interface AttendanceRepository {
    suspend fun recordClockIn(
        employeeId: String,
        deviceId: String,
        biometricSignature: String
    ): Result<AttendanceEventEntity>

    fun observePendingCount(): Flow<Int>
    fun observeLatestEvent(employeeId: String): Flow<AttendanceEventEntity?>
    fun observeAllEvents(): Flow<List<AttendanceEventEntity>>
}

/**
 * Implementación del repositorio de asistencia conectado a Room (Offline-First).
 * Despacha automáticamente tareas a WorkManager para sincronización garantizada.
 */
class AttendanceRepositoryImpl(
    private val attendanceDao: AttendanceDao,
    private val context: Context? = null
) : AttendanceRepository {

    private val isoDateFormat = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
        timeZone = TimeZone.getTimeZone("UTC")
    }

    override suspend fun recordClockIn(
        employeeId: String,
        deviceId: String,
        biometricSignature: String
    ): Result<AttendanceEventEntity> {
        return try {
            val clientEventId = UUID.randomUUID().toString()
            val nowUtc = isoDateFormat.format(Date())
            val elapsedRealtime = android.os.SystemClock.elapsedRealtime()

            val entity = AttendanceEventEntity(
                clientEventId = clientEventId,
                employeeId = employeeId,
                deviceId = deviceId,
                eventType = "CLOCK_IN",
                timestampCaptured = nowUtc,
                elapsedRealtime = elapsedRealtime,
                biometricVerified = true,
                biometricSignature = biometricSignature,
                syncStatus = SyncStatus.PENDING,
                syncAttempts = 0
            )

            attendanceDao.insertEvent(entity)

            // Despachar sincronización inmediata en segundo plano con WorkManager
            context?.let { ctx ->
                SyncScheduler.scheduleImmediateSync(ctx)
            }

            Result.success(entity)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun observePendingCount(): Flow<Int> = attendanceDao.observePendingCount()

    override fun observeLatestEvent(employeeId: String): Flow<AttendanceEventEntity?> =
        attendanceDao.observeLatestEvent(employeeId)

    override fun observeAllEvents(): Flow<List<AttendanceEventEntity>> =
        attendanceDao.observeAllEvents()
}
