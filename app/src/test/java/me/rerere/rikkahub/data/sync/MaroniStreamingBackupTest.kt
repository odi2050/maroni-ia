package me.rerere.rikkahub.data.sync

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import org.junit.Assert.*
import org.junit.Test

class MaroniStreamingBackupTest {
    private val password = "test-password-only".toCharArray()
    private fun encrypt(data: ByteArray): ByteArray =
        ByteArrayOutputStream().also {
            MaroniStreamingBackup.encrypt(ByteArrayInputStream(data), it, password)
        }.toByteArray()

    private fun decrypt(data: ByteArray, secret: CharArray = password): ByteArray =
        ByteArrayOutputStream().also {
            MaroniStreamingBackup.decrypt(ByteArrayInputStream(data), it, secret)
        }.toByteArray()

    private fun rejects(block: () -> Unit) {
        try { block() } catch (_: Exception) { return }
        fail("Invalid encrypted archive was accepted")
    }

    @Test fun multiSegmentRoundTrip() {
        val data = ByteArray(3 * 1024 * 1024 + 17) { (it % 251).toByte() }
        assertArrayEquals(data, decrypt(encrypt(data)))
    }

    @Test fun rejectsWrongPasswordAndTampering() {
        val archive = encrypt(ByteArray(2 * 1024 * 1024))
        rejects { decrypt(archive, "incorrect-password".toCharArray()) }
        val modified = archive.copyOf()
        modified[modified.size / 2] = (modified[modified.size / 2].toInt() xor 1).toByte()
        rejects { decrypt(modified) }
        rejects { decrypt(archive.copyOf(archive.size - 1)) }
    }

    @Test fun randomizedEncryption() {
        val data = byteArrayOf(1, 2, 3)
        assertFalse(encrypt(data).contentEquals(encrypt(data)))
    }
}
