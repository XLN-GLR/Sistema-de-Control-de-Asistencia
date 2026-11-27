package com.bioasiste.app.security

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

/**
 * Gestor oficial de autenticación mediante huella dactilar (ADR-001).
 * Implementa androidx.biometric.BiometricPrompt restringido exclusivamente
 * al estándar de seguridad Class 3 (BIOMETRIC_STRONG), sin permitir PIN ni contraseña.
 */
class BiometricAuthManager(
    private val cryptoManager: BiometricCryptoManager = BiometricCryptoManager()
) {

    /**
     * Lanza el diálogo nativo de huella dactilar del sistema operativo,
     * desbloquea la clave en AndroidKeyStore y firma el payload de la marcación.
     *
     * @param activity FragmentActivity anfitriona requerida por BiometricPrompt.
     * @param payload Cadena de texto canónica que representa el evento de asistencia.
     * @param onResult Callback con el resultado firmado o error.
     */
    fun authenticateAndSign(
        activity: FragmentActivity,
        payload: String,
        onResult: (BiometricAuthResult) -> Unit
    ) {
        val executor = ContextCompat.getMainExecutor(activity)

        // 1. Configuración de la hoja biométrica del sistema
        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Confirmar Marcación")
            .setSubtitle("Coloca tu huella en el sensor para autorizar la marcación")
            .setNegativeButtonText("Cancelar") // Obligatorio al usar BIOMETRIC_STRONG
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        // 2. Inicialización del CryptoObject respaldado por Keystore
        val cryptoObject = cryptoManager.createCryptoObject()
        if (cryptoObject == null || cryptoObject.signature == null) {
            onResult(
                BiometricAuthResult.Error(
                    errorCode = -1,
                    errorMessage = "No se pudo inicializar la clave criptográfica en el enclave seguro."
                )
            )
            return
        }

        // 3. Creación y ejecución de BiometricPrompt
        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    val authenticatedSignature = result.cryptoObject?.signature

                    if (authenticatedSignature != null) {
                        try {
                            val signatureBase64 = cryptoManager.signData(authenticatedSignature, payload)
                            onResult(BiometricAuthResult.Success(signatureBase64))
                        } catch (e: Exception) {
                            onResult(
                                BiometricAuthResult.Error(
                                    errorCode = -2,
                                    errorMessage = "Error al firmar la marcación: ${e.localizedMessage}"
                                )
                            )
                        }
                    } else {
                        onResult(
                            BiometricAuthResult.Error(
                                errorCode = -3,
                                errorMessage = "Firma biométrica nula tras la autenticación."
                            )
                        )
                    }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    super.onAuthenticationError(errorCode, errString)
                    if (errorCode == BiometricPrompt.ERROR_NEGATIVE_BUTTON || 
                        errorCode == BiometricPrompt.ERROR_USER_CANCELED) {
                        onResult(BiometricAuthResult.Cancelled)
                    } else {
                        onResult(BiometricAuthResult.Error(errorCode, errString.toString()))
                    }
                }

                override fun onAuthenticationFailed() {
                    super.onAuthenticationFailed()
                    // La huella no fue reconocida. El sistema operativo mantiene el diálogo
                    // abierto automáticamente para permitir reintentos con otro dedo.
                }
            }
        )

        biometricPrompt.authenticate(promptInfo, cryptoObject)
    }

    /**
     * Permite obtener la clave pública del dispositivo para asociarla a la cuenta.
     */
    fun getDevicePublicKey(): String? = cryptoManager.getPublicKeyBase64()
}
