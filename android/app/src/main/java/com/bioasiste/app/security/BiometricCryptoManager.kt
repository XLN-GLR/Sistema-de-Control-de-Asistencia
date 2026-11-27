package com.bioasiste.app.security

import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricPrompt
import java.security.KeyPairGenerator
import java.security.KeyStore
import java.security.PrivateKey
import java.security.Signature
import java.security.spec.ECGenParameterSpec

/**
 * Gestor de criptografía respaldado por hardware en AndroidKeyStore (ADR-001 y SECURITY.md).
 * Genera claves asimétricas protegidas por biometría fuerte (BIOMETRIC_STRONG)
 * que solo pueden firmar datos tras una autenticación por huella dactilar exitosa.
 */
class BiometricCryptoManager {

    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply {
        load(null)
    }

    /**
     * Obtiene o genera el par de claves asimétricas ECDSA P-256 en el enclave seguro.
     */
    fun getOrCreateSigningKey(): Boolean {
        return try {
            if (!keyStore.containsAlias(KEY_ALIAS)) {
                generateAsymmetricKey()
            }
            true
        } catch (e: Exception) {
            false
        }
    }

    /**
     * Genera un par de claves con requisito obligatorio de autenticación biométrica fuerte.
     */
    private fun generateAsymmetricKey() {
        val keyPairGenerator = KeyPairGenerator.getInstance(
            KeyProperties.KEY_ALGORITHM_EC,
            ANDROID_KEYSTORE
        )

        val builder = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_SIGN
        )
            .setAlgorithmParameterSpec(ECGenParameterSpec("secp256r1"))
            .setDigests(KeyProperties.DIGEST_SHA256)
            .setUserAuthenticationRequired(true)

        // Configuración específica para control estricto de autenticación por operación
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            builder.setUserAuthenticationParameters(
                0, // 0 segundos: la clave solo es válida para esta operación atómica de firma
                KeyProperties.AUTH_BIOMETRIC_STRONG
            )
        } else {
            @Suppress("DEPRECATION")
            builder.setUserAuthenticationValidityDurationSeconds(-1) // Requiere autenticación por cada uso
        }

        keyPairGenerator.initialize(builder.build())
        keyPairGenerator.generateKeyPair()
    }

    /**
     * Inicializa un objeto Signature para ser envuelto en BiometricPrompt.CryptoObject.
     * La clave privada permanece bloqueada hasta que el sensor biométrico la autoriza.
     */
    fun createCryptoObject(): BiometricPrompt.CryptoObject? {
        return try {
            getOrCreateSigningKey()
            val privateKey = keyStore.getKey(KEY_ALIAS, null) as? PrivateKey ?: return null
            val signature = Signature.getInstance(SIGNATURE_ALGORITHM).apply {
                initSign(privateKey)
            }
            BiometricPrompt.CryptoObject(signature)
        } catch (e: Exception) {
            null
        }
    }

    /**
     * Firma digitalmente un payload de marcación una vez que el CryptoObject fue autorizado.
     */
    fun signData(signature: Signature, dataToSign: String): String {
        signature.update(dataToSign.toByteArray(Charsets.UTF_8))
        val signatureBytes = signature.sign()
        return Base64.encodeToString(signatureBytes, Base64.NO_WRAP)
    }

    /**
     * Obtiene la clave pública en formato Base64 para registrar en el backend.
     */
    fun getPublicKeyBase64(): String? {
        return try {
            val certificate = keyStore.getCertificate(KEY_ALIAS) ?: return null
            Base64.encodeToString(certificate.publicKey.encoded, Base64.NO_WRAP)
        } catch (e: Exception) {
            null
        }
    }

    companion object {
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "bioasiste_biometric_signing_key"
        private const val SIGNATURE_ALGORITHM = "SHA256withECDSA"
    }
}
