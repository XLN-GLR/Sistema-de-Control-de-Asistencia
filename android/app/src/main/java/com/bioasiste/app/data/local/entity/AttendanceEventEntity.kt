package com.bioasiste.app.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Entidad de persistencia local en SQLite (Room) para eventos de marcación.
 * Diseñada para soportar funcionamiento estricto Offline-First (PRD Sección 4).
 *
 * El clientEventId es una clave primaria inmutable que garantiza idempotencia
 * total al transmitirse a la base de datos central de Supabase.
 */
@Entity(
    tableName = "attendance_events_local",
    indices = [
        Index(value = ["sync_status"]),
        Index(value = ["employee_id", "timestamp_captured"])
    ]
)
data class AttendanceEventEntity(
    @PrimaryKey
    @ColumnInfo(name = "client_event_id")
    val clientEventId: String,

    @ColumnInfo(name = "employee_id")
    val employeeId: String,

    @ColumnInfo(name = "device_id")
    val deviceId: String,

    @ColumnInfo(name = "event_type")
    val eventType: String, // "CLOCK_IN", "CLOCK_OUT", "BREAK_START", "BREAK_END"

    @ColumnInfo(name = "timestamp_captured")
    val timestampCaptured: String, // Fecha/Hora ISO-8601 UTC grabada por el teléfono

    @ColumnInfo(name = "elapsed_realtime")
    val elapsedRealtime: Long, // Monotonic clock para detección de alteración horaria

    @ColumnInfo(name = "biometric_verified")
    val biometricVerified: Boolean = true,

    @ColumnInfo(name = "biometric_signature")
    val biometricSignature: String, // Firma ECDSA Base64 generada por AndroidKeyStore

    @ColumnInfo(name = "sync_status")
    val syncStatus: SyncStatus = SyncStatus.PENDING,

    @ColumnInfo(name = "sync_attempts")
    val syncAttempts: Int = 0,

    @ColumnInfo(name = "notes")
    val notes: String? = null,

    @ColumnInfo(name = "created_at")
    val createdAt: Long = System.currentTimeMillis()
)
