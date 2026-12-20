package com.example.data.crypto

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.biometric.BiometricManager
import androidx.fragment.app.FragmentActivity
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import org.json.JSONObject
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Hardware-backed Android Keystore wrapper for biometric note unlock.
 * Never stores the user's raw PIN — only wraps the derived AES-256 note key bytes
 * inside `teduh_bio_prefs` (excluded from backup/transfer rules).
 * Also stores optional user-entered non-secret PIN hints.
 */
class BiometricKeyStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun biometricStatusCode(): Int =
        BiometricManager.from(appContext)
            .canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG)

    fun isBiometricAvailable(): Boolean =
        biometricStatusCode() == BiometricManager.BIOMETRIC_SUCCESS

    fun needsBiometricEnroll(): Boolean =
        biometricStatusCode() == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED

    fun biometricStatusLabel(): String = when (biometricStatusCode()) {
        BiometricManager.BIOMETRIC_SUCCESS -> "Siap dipakai untuk membuka catatan terkunci"
        BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED -> "Belum ada sidik jari terdaftar di perangkat ini"
        BiometricManager.BIOMETRIC_ERROR_NO_HARDWARE -> "Perangkat ini tidak memiliki sensor sidik jari"
        BiometricManager.BIOMETRIC_ERROR_HW_UNAVAILABLE -> "Sensor sidik jari sedang tidak tersedia"
        else -> "Biometrik belum tersedia di perangkat ini"
    }

    fun isBiometricEnabled(): Boolean =
        prefs.getBoolean(ENABLED_KEY, true)

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(ENABLED_KEY, enabled).apply()
    }

    fun hasWrappedKey(noteId: String): Boolean = prefs.contains(KEY_PREFIX + noteId)

    fun savePinHint(noteId: String, hint: String) {
        val clean = hint.trim().take(80)
        if (clean.isEmpty()) {
            prefs.edit().remove(HINT_PREFIX + noteId).apply()
        } else {
            prefs.edit().putString(HINT_PREFIX + noteId, clean).apply()
        }
    }

    fun getPinHint(noteId: String): String =
        prefs.getString(HINT_PREFIX + noteId, "").orEmpty()

    fun clearNoteSecurity(noteId: String) {
        prefs.edit()
            .remove(KEY_PREFIX + noteId)
            .remove(HINT_PREFIX + noteId)
            .apply()
    }

    fun saveWrappedNoteKey(noteId: String, keyBytes: ByteArray, salt: ByteArray) {
        if (!isBiometricEnabled() || !isBiometricAvailable()) return
        runCatching {
            val secretKey = getOrCreateMasterKey()
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val payload = JSONObject()
                .put("k", Base64.encodeToString(keyBytes, Base64.NO_WRAP))
                .put("s", Base64.encodeToString(salt, Base64.NO_WRAP))
                .toString()
                .toByteArray(Charsets.UTF_8)
            val ct = cipher.doFinal(payload)
            val blob = JSONObject()
                .put("iv", Base64.encodeToString(cipher.iv, Base64.NO_WRAP))
                .put("ct", Base64.encodeToString(ct, Base64.NO_WRAP))
                .toString()
            prefs.edit().putString(KEY_PREFIX + noteId, blob).apply()
        }
    }

    fun promptUnlockNoteKey(
        activity: FragmentActivity,
        noteId: String,
        onSuccess: (keyBytes: ByteArray, salt: ByteArray) -> Unit,
        onError: (String) -> Unit
    ) {
        if (!isBiometricEnabled()) {
            onError("Fitur sidik jari sedang dimatikan di Tampilan & cadangan.")
            return
        }
        if (!isBiometricAvailable()) {
            onError(biometricStatusLabel())
            return
        }
        val rawBlob = prefs.getString(KEY_PREFIX + noteId, null)
        if (rawBlob.isNullOrBlank()) {
            onError("Buka catatan dengan PIN sekali untuk mengaktifkan sidik jari.")
            return
        }
        val parsed = runCatching {
            val obj = JSONObject(rawBlob)
            val iv = Base64.decode(obj.getString("iv"), Base64.NO_WRAP)
            val ct = Base64.decode(obj.getString("ct"), Base64.NO_WRAP)
            iv to ct
        }.getOrElse {
            onError("Data sidik jari tidak valid. Silakan buka dengan PIN.")
            return
        }

        val executor = ContextCompat.getMainExecutor(activity)
        val prompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    val decrypted = runCatching {
                        val secretKey = getOrCreateMasterKey()
                        val cipher = Cipher.getInstance(TRANSFORMATION)
                        cipher.init(
                            Cipher.DECRYPT_MODE,
                            secretKey,
                            GCMParameterSpec(TAG_BITS, parsed.first)
                        )
                        val pt = cipher.doFinal(parsed.second)
                        val json = JSONObject(String(pt, Charsets.UTF_8))
                        val keyBytes = Base64.decode(json.getString("k"), Base64.NO_WRAP)
                        val salt = Base64.decode(json.getString("s"), Base64.NO_WRAP)
                        keyBytes to salt
                    }
                    decrypted
                        .onSuccess { (k, s) -> onSuccess(k, s) }
                        .onFailure {
                            clearNoteSecurity(noteId)
                            onError("Kunci biometrik berubah. Silakan buka dengan PIN.")
                        }
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    if (errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON &&
                        errorCode != BiometricPrompt.ERROR_USER_CANCELED &&
                        errorCode != BiometricPrompt.ERROR_CANCELED
                    ) {
                        onError(errString.toString())
                    }
                }

                override fun onAuthenticationFailed() {
                    // System shows retry feedback automatically
                }
            }
        )

        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Buka catatan terkunci")
            .setSubtitle("Verifikasi sidik jari untuk membaca isi catatan")
            .setNegativeButtonText("Gunakan PIN")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        prompt.authenticate(info)
    }

    private fun getOrCreateMasterKey(): SecretKey {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = ks.getKey(KEY_ALIAS, null)
        if (existing is SecretKey) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    companion object {
        private const val PREFS_NAME = "teduh_bio_prefs"
        private const val ENABLED_KEY = "bio_enabled"
        private const val KEY_PREFIX = "bio_key_"
        private const val HINT_PREFIX = "pin_hint_"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "teduh_note_bio_master_v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val TAG_BITS = 128
    }
}
