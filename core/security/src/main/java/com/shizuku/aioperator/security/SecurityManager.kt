package com.shizuku.aioperator.security

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys
import com.shizuku.aioperator.domain.model.RiskLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.KeyStore
import java.security.KeyPairGenerator
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class SecurityManager(private val context: Context) {

    private val prefs: SharedPreferences
    private val masterKeyAlias = "shizuku_ai_operator_master_key"
    private val encryptionPrefs: SharedPreferences

    init {
        prefs = context.getSharedPreferences("security_prefs", Context.MODE_PRIVATE)
        encryptionPrefs = createEncryptedPrefs()
    }

    private fun createEncryptedPrefs(): SharedPreferences {
        return try {
            val masterKey = MasterKeys.getOrCreate(KeyGenParameterSpec.Builder(
                masterKeyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build())

            EncryptedSharedPreferences.create(
                "encrypted_prefs",
                masterKey,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // Fallback to regular prefs if encryption fails
            context.getSharedPreferences("encrypted_prefs_fallback", Context.MODE_PRIVATE)
        }
    }

    suspend fun encryptData(data: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val encrypted = encrypt(data)
                Result.Success(encrypted)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    suspend fun decryptData(encryptedData: String): Result<String> {
        return withContext(Dispatchers.IO) {
            try {
                val decrypted = decrypt(encryptedData)
                Result.Success(decrypted)
            } catch (e: Exception) {
                Result.Error(e)
            }
        }
    }

    private fun encrypt(data: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val key = getOrCreateKey()
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(data.toByteArray())
        return android.util.Base64.encodeToString(iv + encrypted, android.util.Base64.NO_WRAP)
    }

    private fun decrypt(encryptedData: String): String {
        val decoded = android.util.Base64.decode(encryptedData, android.util.Base64.NO_WRAP)
        val iv = decoded.copyOfRange(0, 12)
        val encrypted = decoded.copyOfRange(12, decoded.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        val key = getOrCreateKey()
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        return String(cipher.doFinal(encrypted))
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore")
        keyStore.load(null)

        if (!keyStore.containsAlias(masterKeyAlias)) {
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
            val spec = KeyGenParameterSpec.Builder(
                masterKeyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setUserAuthenticationRequired(false)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        }

        return keyStore.getKey(masterKeyAlias, null) as SecretKey
    }

    fun storeSecureValue(key: String, value: String) {
        encryptionPrefs.edit().putString(key, value).apply()
    }

    fun getSecureValue(key: String): String? {
        return encryptionPrefs.getString(key, null)
    }

    fun removeSecureValue(key: String) {
        encryptionPrefs.edit().remove(key).apply()
    }

    fun clearAllSecureValues() {
        encryptionPrefs.edit().clear().apply()
    }

    fun isBiometricAvailable(): Boolean {
        return androidx.biometric.BiometricManager.from(context).canAuthenticate() ==
            androidx.biometric.BiometricManager.BIOMETRIC_SUCCESS
    }

    fun validateOperationRisk(
        riskLevel: RiskLevel,
        userPreferences: SecurityPreferences
    ): ValidationResult {
        return when {
            riskLevel == RiskLevel.CRITICAL && !userPreferences.allowCriticalOperations -> {
                ValidationResult(false, "Operaciones críticas no permitidas", RiskLevel.CRITICAL)
            }
            riskLevel == RiskLevel.HIGH && !userPreferences.allowHighRiskOperations -> {
                ValidationResult(false, "Operaciones de alto riesgo no permitidas", RiskLevel.HIGH)
            }
            riskLevel == RiskLevel.MEDIUM && !userPreferences.allowMediumRiskOperations -> {
                ValidationResult(false, "Operaciones de riesgo medio no permitidas", RiskLevel.MEDIUM)
            }
            riskLevel == RiskLevel.LOW && !userPreferences.allowLowRiskOperations -> {
                ValidationResult(false, "Operaciones de bajo riesgo no permitidas", RiskLevel.LOW)
            }
            else -> ValidationResult(true, "Operación permitida", riskLevel)
        }
    }

    fun generateConfirmationToken(operationId: String): String {
        val timestamp = System.currentTimeMillis()
        val data = "$operationId:$timestamp:${java.util.UUID.randomUUID()}"
        return android.util.Base64.encodeToString(data.toByteArray(), android.util.Base64.NO_WRAP)
        .replace("+", "-").replace("/", "_").replace("=", "")
    }

    fun verifyConfirmationToken(token: String, operationId: String, maxAge: Long = 5 * 60 * 1000): Boolean {
        try {
            val decoded = android.util.Base64.decode(token.replace("-", "+").replace("_", "/"), android.util.Base64.NO_WRAP)
            val parts = String(decoded).split(":")
            if (parts.size >= 2) {
                val tokenOpId = parts[0]
                val timestamp = parts[1].toLongOrNull() ?: 0
                return tokenOpId == operationId && (System.currentTimeMillis() - timestamp) < maxAge
            }
        } catch (e: Exception) {
            // Ignore
        }
        return false
    }

    data class ValidationResult(
        val isValid: Boolean,
        val message: String,
        val riskLevel: RiskLevel
    )

    data class SecurityPreferences(
        val allowLowRiskOperations: Boolean = true,
        val allowMediumRiskOperations: Boolean = true,
        val allowHighRiskOperations: Boolean = false,
        val allowCriticalOperations: Boolean = false,
        val requireBiometricForHighRisk: Boolean = true,
        val requireBiometricForCritical: Boolean = true,
        val sessionTimeout: Long = 30 * 60 * 1000 // 30 minutes
    )

    fun getSecurityPreferences(): SecurityPreferences {
        return SecurityPreferences(
            allowLowRiskOperations = prefs.getBoolean("allow_low_risk", true),
            allowMediumRiskOperations = prefs.getBoolean("allow_medium_risk", true),
            allowHighRiskOperations = prefs.getBoolean("allow_high_risk", false),
            allowCriticalOperations = prefs.getBoolean("allow_critical", false),
            requireBiometricForHighRisk = prefs.getBoolean("biometric_high_risk", true),
            requireBiometricForCritical = prefs.getBoolean("biometric_critical", true),
            sessionTimeout = prefs.getLong("session_timeout", 30 * 60 * 1000)
        )
    }

    fun saveSecurityPreferences(prefs: SecurityPreferences) {
        this.prefs.edit()
            .putBoolean("allow_low_risk", prefs.allowLowRiskOperations)
            .putBoolean("allow_medium_risk", prefs.allowMediumRiskOperations)
            .putBoolean("allow_high_risk", prefs.allowHighRiskOperations)
            .putBoolean("allow_critical", prefs.allowCriticalOperations)
            .putBoolean("biometric_high_risk", prefs.requireBiometricForHighRisk)
            .putBoolean("biometric_critical", prefs.requireBiometricForCritical)
            .putLong("session_timeout", prefs.sessionTimeout)
            .apply()
    }

    fun isDeviceSecure(): Boolean {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as android.app.KeyguardManager
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            keyguardManager.isDeviceSecure
        } else {
            keyguardManager.isKeyguardSecure
        }
    }

    fun getEncryptionStatus(): EncryptionStatus {
        return try {
            val keyStore = KeyStore.getInstance("AndroidKeyStore")
            keyStore.load(null)
            val hasKey = keyStore.containsAlias(masterKeyAlias)
            EncryptionStatus(hasKey, if (hasKey) "AES-256-GCM" else "None")
        } catch (e: Exception) {
            EncryptionStatus(false, "Error")
        }
    }

    data class EncryptionStatus(
        val isEncrypted: Boolean,
        val algorithm: String
    )
}
