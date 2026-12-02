package me.rerere.rikkahub.data.sync

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned portable encryption for backup payloads. Not tied to Android Keystore. */
internal object MaroniBackupCipher {
    private val magic = "MARONI-BACKUP-1".toByteArray(Charsets.US_ASCII)
    private const val SALT_SIZE = 16
    private const val IV_SIZE = 12
    private const val ITERATIONS = 600_000
    private val random = SecureRandom()

    private fun cipher(mode: Int, password: CharArray, salt: ByteArray, iv: ByteArray): Cipher {
        require(password.isNotEmpty()) { "Backup password required" }
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
        return try {
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(128, iv))
                updateAAD(magic + salt + iv)
            }
        } finally {
            key.fill(0)
        }
    }

    // Intended for bounded payloads; large archives require streaming integration.
    fun encrypt(payload: ByteArray, password: CharArray): ByteArray {
        val salt = ByteArray(SALT_SIZE).also(random::nextBytes)
        val iv = ByteArray(IV_SIZE).also(random::nextBytes)
        return magic + salt + iv + cipher(Cipher.ENCRYPT_MODE, password, salt, iv).doFinal(payload)
    }

    fun decrypt(payload: ByteArray, password: CharArray): ByteArray {
        val offset = magic.size + SALT_SIZE + IV_SIZE
        require(payload.size >= offset + 16)
        require(payload.copyOfRange(0, magic.size).contentEquals(magic)) { "Unsupported backup format" }
        val salt = payload.copyOfRange(magic.size, magic.size + SALT_SIZE)
        val iv = payload.copyOfRange(magic.size + SALT_SIZE, offset)
        return cipher(Cipher.DECRYPT_MODE, password, salt, iv).doFinal(payload, offset, payload.size - offset)
    }
}
