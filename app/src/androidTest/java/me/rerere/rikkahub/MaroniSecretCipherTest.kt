package me.rerere.rikkahub

import androidx.test.ext.junit.runners.AndroidJUnit4
import me.rerere.rikkahub.utils.MaroniSecretCipher
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MaroniSecretCipherTest {
    @Test fun roundTripAndRandomIv() {
        val secret = "test-secret-é"
        val first = MaroniSecretCipher.encrypt(secret)
        val second = MaroniSecretCipher.encrypt(secret)
        assertNotEquals(first, second)
        assertFalse(first.contains(secret))
        assertEquals(secret, MaroniSecretCipher.decrypt(first))
        assertEquals(secret, MaroniSecretCipher.decrypt(second))
    }

    @Test fun rejectsTamperedCiphertext() {
        val encrypted = MaroniSecretCipher.encrypt("test-secret")
        val index = encrypted.indexOf(':', encrypted.indexOf(':') + 1) + 1
        val changed = encrypted.replaceRange(index, index + 1, if (encrypted[index] == 'A') "B" else "A")
        assertTrue(runCatching { MaroniSecretCipher.decrypt(changed) }.isFailure)
    }
}
