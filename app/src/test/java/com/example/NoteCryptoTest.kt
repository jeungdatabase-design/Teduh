package com.example

import com.example.data.crypto.NoteCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import javax.crypto.AEADBadTagException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NoteCryptoTest {

    @Test
    fun lockNewAndUnlock_roundTripsPlaintext() {
        val secret = "Catatan rahasia Teduh\nBaris kedua dengan emoji 🌿"
        val (lock, unlocked) = NoteCrypto.lockNew("4829", secret)

        assertTrue(lock.s.isNotBlank())
        assertTrue(lock.iv.isNotBlank())
        assertTrue(lock.ct.isNotBlank())
        assertNotEquals(secret, lock.ct)

        val reopened = NoteCrypto.unlock("4829", lock)
        assertEquals(secret, reopened.body)
        assertEquals(unlocked.keyBytes.toList(), reopened.keyBytes.toList())
    }

    @Test(expected = AEADBadTagException::class)
    fun unlock_withWrongPin_failsAuthentication() {
        val (lock, _) = NoteCrypto.lockNew("1234", "Rahasia banget")
        NoteCrypto.unlock("9999", lock)
    }

    @Test
    fun sealAndUnlockWithKey_supportsBiometricReuse() {
        val (initialLock, unlocked) = NoteCrypto.lockNew("5678", "Awal")
        val reopenedInitial = NoteCrypto.unlockWithKey(unlocked.keyBytes, unlocked.salt, initialLock)
        assertEquals("Awal", reopenedInitial.body)

        val updatedText = "Isi yang sudah diperbarui tanpa meminta PIN ulang"
        val resealed = NoteCrypto.seal(unlocked.keyBytes, unlocked.salt, updatedText)
        assertEquals(initialLock.s, resealed.s)
        assertNotEquals(initialLock.iv, resealed.iv)

        val viaKey = NoteCrypto.unlockWithKey(unlocked.keyBytes, unlocked.salt, resealed)
        assertEquals(updatedText, viaKey.body)

        val viaPin = NoteCrypto.unlock("5678", resealed)
        assertEquals(updatedText, viaPin.body)
    }
}
