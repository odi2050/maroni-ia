package me.rerere.rikkahub.data.sync

import org.junit.Assert.*
import org.junit.Test

class MaroniBackupCipherTest {
    @Test fun roundTripAndAuthentication() {
        val plain = "Maroni test backup".toByteArray()
        val password = "test password".toCharArray()
        val encrypted = MaroniBackupCipher.encrypt(plain, password)
        assertArrayEquals(plain, MaroniBackupCipher.decrypt(encrypted, password))
        assertFalse(encrypted.contentEquals(MaroniBackupCipher.encrypt(plain, password)))
        assertTrue(runCatching {
            MaroniBackupCipher.decrypt(encrypted, "wrong".toCharArray())
        }.isFailure)
        encrypted[encrypted.lastIndex] = (encrypted.last().toInt() xor 1).toByte()
        assertTrue(runCatching {
            MaroniBackupCipher.decrypt(encrypted, password)
        }.isFailure)
    }
}
