package com.bioasiste.app.security

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricManager.Authenticators

/**
 * Verifica la compatibilidad de hardware del dispositivo móvil con BioAsiste.
 * Cumple con la directriz de ADR-001 (Verificación estricta de hardware de huella).
 */
class DeviceHardwareChecker(private val context: Context) {

    /**
     * Valida si el dispositivo cuenta físicamente con lector de huella dactilar.
     */
    fun hasFingerprintSensor(): Boolean {
        return context.packageManager.hasSystemFeature(PackageManager.FEATURE_FINGERPRINT)
    }

    /**
     * Valida el estado de la biometría fuerte (Class 3 / BIOMETRIC_STRONG).
     */
    fun checkBiometricStatus(): BiometricStatus {
        val biometricManager = BiometricManager.from(context)
        return when (biometricManager.canAuthenticate(Authenticators.BIOMETRIC_STRONG)) {
            BiometricManager.BIOMETRIC_SUCCESS -> BiometricStatus.READY
            BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> BiometricStatus.NOT_ENROLLED
            BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> BiometricStatus.NO_HARDWARE
            BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> BiometricStatus.HW_UNAVAILABLE
            else -> BiometricStatus.UNKNOWN_ERROR
        }
    }

    /**
     * Obtiene una huella digital única y reproducible del dispositivo móvil
     * para asociarlo de manera unívoca a la tabla 'devices' en el backend.
     */
    fun getDeviceFingerprintId(): String {
        val androidId = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ANDROID_ID
        ) ?: "unknown_device"
        val model = Build.MODEL.replace(" ", "_")
        val manufacturer = Build.MANUFACTURER.replace(" ", "_")
        return "${manufacturer}_${model}_$androidId"
    }

    fun getDeviceModel(): String = "${Build.MANUFACTURER} ${Build.MODEL}"
    fun getOsVersion(): String = "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
}

enum class BiometricStatus {
    READY,
    NOT_ENROLLED,
    NO_HARDWARE,
    HW_UNAVAILABLE,
    UNKNOWN_ERROR
}
