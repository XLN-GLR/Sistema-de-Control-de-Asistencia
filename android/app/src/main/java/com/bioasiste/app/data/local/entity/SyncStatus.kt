package com.bioasiste.app.data.local.entity

/**
 * Estados locales de sincronización del evento de asistencia (ADR-002).
 */
enum class SyncStatus {
    PENDING, // Guardado localmente sin conexión a Internet
    SYNCED,  // Transmitido y confirmado con éxito por Supabase
    FAILED   // Reintentos agotados temporalmente; WorkManager reintentará con backoff
}
