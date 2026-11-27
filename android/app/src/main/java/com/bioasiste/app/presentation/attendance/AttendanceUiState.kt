package com.bioasiste.app.presentation.attendance

import com.bioasiste.app.data.local.entity.AttendanceEventEntity

/**
 * Estado reactivo inmutable de la pantalla de marcación de asistencia (DESIGN.md).
 */
data class AttendanceUiState(
    val currentTime: String = "--:--:--",
    val currentDate: String = "",
    val isOnline: Boolean = true,
    val pendingSyncCount: Int = 0,
    val latestEvent: AttendanceEventEntity? = null,
    val isLoading: Boolean = false,
    val successMessage: String? = null,
    val errorMessage: String? = null
)
