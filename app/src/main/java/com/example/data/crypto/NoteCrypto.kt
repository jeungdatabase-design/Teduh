package com.example.data.crypto

import android.os.Build
import android.util.Base64
import com.example.data.NoteLock
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Client-side encryption matching the web Teduh WebCrypto format byte-for-byte:
 * - PBKDF2-HMAC-SHA256 with 210,000 iterations, 16-byte salt, 256-bit derived key
 * - AES-256-GCM with 12-byte random IV and 128-bit authentication tag
 * - Standard Base64 encoding for { s, iv, ct }
 */
object NoteCrypto {
    private const val ITERATIONS = 210_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val TAG_BITS = 128

    private val random = SecureRandom()

    data class UnlockedKey(
        val keyBytes: ByteArray,
        val salt: ByteArray,
        val body: String
    ) {
        override fun equals(other: Any?): Boolean {
            if (this === other) return true
            if (other !is UnlockedKey) return false
            return keyBytes.contentEquals(other.keyBytes) &&
                salt.contentEquals(other.salt) &&
                body == other.body
        }

        override fun hashCode(): Int {
            var result = keyBytes.contentHashCode()
            result = 31 * result + salt.contentHashCode()
            result = 31 * result + body.hashCode()
            return result
        }
    }

    fun lockNew(pin: String, plaintext: String): Pair<NoteLock, UnlockedKey> {
        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val keyBytes = deriveKey(pin, salt)
        val lock = seal(keyBytes, salt, plaintext)
        return lock to UnlockedKey(keyBytes = keyBytes, salt = salt, body = plaintext)
    }

    fun seal(keyBytes: ByteArray, salt: ByteArray, plaintext: String): NoteLock {
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
        val ct = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return NoteLock(
            s = b64Encode(salt),
            iv = b64Encode(iv),
            ct = b64Encode(ct)
        )
    }

    fun unlock(pin: String, lock: NoteLock): UnlockedKey {
        val salt = b64Decode(lock.s)
        val keyBytes = deriveKey(pin, salt)
        return unlockWithKey(keyBytes, salt, lock)
    }

    fun unlockWithKey(keyBytes: ByteArray, salt: ByteArray, lock: NoteLock): UnlockedKey {
        val iv = b64Decode(lock.iv)
        val ct = b64Decode(lock.ct)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(TAG_BITS, iv))
        val pt = cipher.doFinal(ct)
        return UnlockedKey(
            keyBytes = keyBytes,
            salt = salt,
            body = String(pt, Charsets.UTF_8)
        )
    }

    private fun deriveKey(pin: String, salt: ByteArray): ByteArray {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            return factory.generateSecret(spec).encoded
        }
        return pbkdf2HmacSha256(pin.toByteArray(Charsets.UTF_8), salt, ITERATIONS, KEY_LENGTH_BITS / 8)
    }

    /** RFC 2898 PBKDF2-HMAC-SHA256 fallback for API 24–25 where SecretKeyFactory lacks SHA256. */
    private fun pbkdf2HmacSha256(password: ByteArray, salt: ByteArray, iterations: Int, dkLen: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(password, "HmacSHA256"))
        val hLen = mac.macLength
        val blocks = (dkLen + hLen - 1) / hLen
        val out = ByteArray(blocks * hLen)
        val blockIndex = ByteArray(4)

        for (i in 1..blocks) {
            blockIndex[0] = ((i shr 24) and 0xFF).toByte()
            blockIndex[1] = ((i shr 16) and 0xFF).toByte()
            blockIndex[2] = ((i shr 8) and 0xFF).toByte()
            blockIndex[3] = (i and 0xFF).toByte()

            mac.update(salt)
            var u = mac.doFinal(blockIndex)
            val t = u.copyOf()
            for (c in 1 until iterations) {
                u = mac.doFinal(u)
                for (j in t.indices) {
                    t[j] = (t[j].toInt() xor u[j].toInt()).toByte()
                }
            }
            System.arraycopy(t, 0, out, (i - 1) * hLen, hLen)
        }
        return out.copyOf(dkLen)
    }

    private fun b64Encode(bytes: ByteArray): String =
        Base64.encodeToString(bytes, Base64.NO_WRAP)

    private fun b64Decode(str: String): ByteArray =
        Base64.decode(str, Base64.DEFAULT)
}
