package com.bioasiste.app.data.repository

import com.bioasiste.app.data.local.dao.AttendanceDao
import com.bioasiste.app.data.local.entity.AttendanceEventEntity
import com.bioasiste.app.data.local.entity.SyncStatus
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
 */
class AttendanceRepositoryImpl(
    private val attendanceDao: AttendanceDao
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
