package com.bioasiste.app.security

/**
 * Resultado de la operación de autenticación biométrica y firma.
 */
sealed interface BiometricAuthResult {
    data class Success(val signatureBase64: String) : BiometricAuthResult
    data class Error(val errorCode: Int, val errorMessage: String) : BiometricAuthResult
    object Cancelled : BiometricAuthResult
    object HardwareUnavailable : BiometricAuthResult
}
