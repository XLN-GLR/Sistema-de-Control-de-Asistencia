package com.bioasiste.app.data.repository

import com.bioasiste.app.domain.model.AuthUser
import com.bioasiste.app.domain.model.DeviceBinding

/**
 * Contrato de repositorio para autenticación y vinculación de dispositivos.
 */
interface AuthRepository {
    suspend fun login(email: String, password: String): Result<AuthUser>
    suspend fun registerDevice(employeeId: String): Result<DeviceBinding>
    fun isDeviceCompatible(): Boolean
    fun checkBiometricEnrollment(): Boolean
    fun getSavedUser(): AuthUser?
    fun logout()
}
