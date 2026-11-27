package com.bioasiste.app.domain.model

/**
 * Representa el registro de vinculación del teléfono móvil con el empleado.
 */
data class DeviceBinding(
    val deviceId: String,
    val employeeId: String,
    val deviceFingerprintId: String,
    val deviceModel: String,
    val osVersion: String,
    val hasBiometricHardware: Boolean = true,
    val isActive: Boolean = true
)
