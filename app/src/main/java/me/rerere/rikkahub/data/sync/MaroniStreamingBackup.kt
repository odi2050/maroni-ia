package me.rerere.rikkahub.data.sync

import com.google.crypto.tink.subtle.AesGcmHkdfStreaming
import java.io.InputStream
import java.io.OutputStream
import java.io.DataInputStream
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Version 2: password-derived key and Tink authenticated streaming segments. */
internal object MaroniStreamingBackup {
    private val magic = "MARONI-BACKUP-2".toByteArray(Charsets.US_ASCII)
    private const val SALT_SIZE = 16

    private fun primitive(password: CharArray, salt: ByteArray): AesGcmHkdfStreaming {
        require(password.isNotEmpty()) { "Backup password required" }
        val spec = PBEKeySpec(password, salt, 600_000, 256)
        val key = try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally { spec.clearPassword() }
        return try {
            AesGcmHkdfStreaming(key, "HmacSha256", 32, 1024 * 1024, 0)
        } finally { key.fill(0) }
    }

    suspend fun encryptArchive(output: OutputStream, password: CharArray, write: suspend (OutputStream) -> Unit) {
        val salt = ByteArray(SALT_SIZE).also { SecureRandom().nextBytes(it) }
        val header = magic + salt
        output.write(header)
        primitive(password, salt).newEncryptingStream(output, header).use { encrypted ->
            // ZIP owns its wrapper, but only Tink owns finalization of the encrypted stream.
            write(object : java.io.FilterOutputStream(encrypted) {
                override fun write(b: ByteArray, off: Int, len: Int) = encrypted.write(b, off, len)
                override fun close() = flush()
            })
        }
    }

    fun encrypt(input: InputStream, output: OutputStream, password: CharArray) {
        val salt = ByteArray(SALT_SIZE).also { SecureRandom().nextBytes(it) }
        val header = magic + salt
        output.write(header)
        primitive(password, salt).newEncryptingStream(output, header).use { encrypted ->
            input.copyTo(encrypted)
        }
    }

    /** Caller must discard all output on any failure and never publish partial plaintext. */
    fun decrypt(input: InputStream, output: OutputStream, password: CharArray) {
        val source = DataInputStream(input)
        val header = ByteArray(magic.size + SALT_SIZE)
        source.readFully(header)
        require(header.copyOfRange(0, magic.size).contentEquals(magic)) { "Unsupported backup format" }
        val salt = header.copyOfRange(magic.size, header.size)
        primitive(password, salt).newDecryptingStream(source, header).use { decrypted ->
            decrypted.copyTo(output)
        }
    }
}
