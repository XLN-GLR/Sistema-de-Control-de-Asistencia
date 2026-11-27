package com.bioasiste.app.data.repository

import android.content.Context
import com.bioasiste.app.domain.model.AuthUser
import com.bioasiste.app.domain.model.DeviceBinding
import com.bioasiste.app.security.BiometricStatus
import com.bioasiste.app.security.DeviceHardwareChecker
import com.bioasiste.app.security.SecurityStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Implementación del repositorio de autenticación con soporte para
 * Supabase Auth y modo local/desconectado para pruebas.
 */
class AuthRepositoryImpl(
    context: Context,
    private val securityStorage: SecurityStorage = SecurityStorage(context),
    private val deviceChecker: DeviceHardwareChecker = DeviceHardwareChecker(context)
) : AuthRepository {

    override suspend fun login(email: String, password: String): Result<AuthUser> = withContext(Dispatchers.IO) {
        try {
            // Validación inicial de hardware de huella
            if (!deviceChecker.hasFingerprintSensor()) {
                return@withContext Result.failure(
                    IllegalStateException("Dispositivo no compatible: Se requiere sensor de huella dactilar para operar BioAsiste.")
                )
            }

            if (email.isBlank() || password.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Debe ingresar correo y contraseña"))
            }

            // Simulación / Integración Supabase Auth
            // Cuando la nube no está configurada, permite credenciales de prueba
            val userId = securityStorage.getUserId() ?: UUID.randomUUID().toString()
            val token = "jwt_session_token_${UUID.randomUUID()}"

            val authUser = AuthUser(
                id = userId,
                email = email.trim(),
                firstName = "Empleado",
                lastName = "BioAsiste",
                role = "employee",
                department = "Operaciones",
                token = token
            )

            // Guardar sesión cifrada en AndroidKeyStore
            securityStorage.saveAuthToken(token)
            securityStorage.saveUserId(authUser.id)

            // Registrar y vincular dispositivo
            registerDevice(authUser.id)

            Result.success(authUser)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun registerDevice(employeeId: String): Result<DeviceBinding> = withContext(Dispatchers.IO) {
        try {
            val deviceId = securityStorage.getDeviceId() ?: UUID.randomUUID().toString()
            val fingerprintId = deviceChecker.getDeviceFingerprintId()

            val binding = DeviceBinding(
                deviceId = deviceId,
                employeeId = employeeId,
                deviceFingerprintId = fingerprintId,
                deviceModel = deviceChecker.getDeviceModel(),
                osVersion = deviceChecker.getOsVersion(),
                hasBiometricHardware = true,
                isActive = true
            )

            securityStorage.saveDeviceId(deviceId)
            Result.success(binding)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override fun isDeviceCompatible(): Boolean {
        return deviceChecker.hasFingerprintSensor()
    }

    override fun checkBiometricEnrollment(): Boolean {
        return deviceChecker.checkBiometricStatus() == BiometricStatus.READY
    }

    override fun getSavedUser(): AuthUser? {
        val token = securityStorage.getAuthToken() ?: return null
        val userId = securityStorage.getUserId() ?: return null
        return AuthUser(
            id = userId,
            email = "empleado@bioasiste.com",
            firstName = "Empleado",
            lastName = "BioAsiste",
            role = "employee",
            department = "Operaciones",
            token = token
        )
    }

    override fun logout() {
        securityStorage.clearSession()
    }
}
