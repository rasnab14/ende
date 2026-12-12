package com.rasnab.ende.crypto

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class CryptoEngineTest {

    @Test
    fun aesGcm_roundTrip_withUnicodeAndEmoji() {
        val original = "Halo dunia! 🔐 Rahasia baris 1\nBaris 2 — café"
        val passphrase = "my-strong-passphrase"

        val encrypted = CryptoEngine.encrypt(EncryptionMethod.AES_256_GCM, original, passphrase)
        val decrypted = CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, encrypted, passphrase)

        assertNotEquals(original, encrypted)
        assertEquals(original, decrypted)
    }

    @Test
    fun aesGcm_producesDifferentCiphertextForSameInput() {
        val original = "Same plaintext"
        val passphrase = "same-password"

        val first = CryptoEngine.encrypt(EncryptionMethod.AES_256_GCM, original, passphrase)
        val second = CryptoEngine.encrypt(EncryptionMethod.AES_256_GCM, original, passphrase)

        assertNotEquals(first, second)
        assertEquals(original, CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, first, passphrase))
        assertEquals(original, CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, second, passphrase))
    }

    @Test
    fun aesGcm_wrongPassphrase_throwsCryptoException() {
        val encrypted = CryptoEngine.encrypt(EncryptionMethod.AES_256_GCM, "Secret", "correct")

        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, encrypted, "wrong")
        }
    }

    @Test
    fun aesGcm_corruptedPayload_throwsCryptoException() {
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, "not-valid-base64!!!", "pass")
        }
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_GCM, "c2hvcnQ=", "pass")
        }
    }

    @Test
    fun aesCbc_roundTrip_withUnicodeAndEmoji() {
        val original = "Halo dunia CBC! 🔐 Baris 1\nBaris 2 — café"
        val passphrase = "my-strong-cbc-passphrase"

        val encrypted = CryptoEngine.encrypt(EncryptionMethod.AES_256_CBC, original, passphrase)
        val decrypted = CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, encrypted, passphrase)

        assertNotEquals(original, encrypted)
        org.junit.Assert.assertTrue(encrypted.startsWith("U2FsdGVkX1"))
        assertEquals(original, decrypted)
    }

    @Test
    fun aesCbc_producesDifferentCiphertextForSameInput() {
        val original = "Same plaintext CBC"
        val passphrase = "same-password"

        val first = CryptoEngine.encrypt(EncryptionMethod.AES_256_CBC, original, passphrase)
        val second = CryptoEngine.encrypt(EncryptionMethod.AES_256_CBC, original, passphrase)

        assertNotEquals(first, second)
        assertEquals(original, CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, first, passphrase))
        assertEquals(original, CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, second, passphrase))
    }

    @Test
    fun aesCbc_wrongPassphrase_throwsCryptoException() {
        val encrypted = CryptoEngine.encrypt(EncryptionMethod.AES_256_CBC, "Secret CBC message", "correct")

        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, encrypted, "wrong")
        }
    }

    @Test
    fun aesCbc_corruptedOrNonSaltedPayload_throwsCryptoException() {
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, "not-valid-base64!!!", "pass")
        }
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.AES_256_CBC, "c2hvcnQ=", "pass")
        }
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(
                EncryptionMethod.AES_256_CBC,
                "AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
                "pass"
            )
        }
    }

    @Test
    fun caesar_roundTrip_preservesCaseAndPunctuation() {
        val original = "Hello, World! 123"
        val encrypted = CryptoEngine.encrypt(EncryptionMethod.CAESAR, original, "3")
        assertEquals("Khoor, Zruog! 123", encrypted)

        val decrypted = CryptoEngine.decrypt(EncryptionMethod.CAESAR, encrypted, "3")
        assertEquals(original, decrypted)
    }

    @Test
    fun caesar_negativeAndLargeShift_workCorrectly() {
        val original = "Attack at Dawn"
        val encrypted = CryptoEngine.encrypt(EncryptionMethod.CAESAR, original, "-5")
        val decrypted = CryptoEngine.decrypt(EncryptionMethod.CAESAR, encrypted, "-5")
        assertEquals(original, decrypted)

        val rot13 = CryptoEngine.encrypt(EncryptionMethod.CAESAR, original, "13")
        assertEquals(original, CryptoEngine.encrypt(EncryptionMethod.CAESAR, rot13, "13"))
    }

    @Test
    fun caesar_nonNumericShift_throwsCryptoException() {
        assertThrows(CryptoException::class.java) {
            CryptoEngine.encrypt(EncryptionMethod.CAESAR, "Hello", "abc")
        }
    }

    @Test
    fun vigenere_roundTrip_preservesCaseAndNonLetters() {
        val original = "Attack at Dawn! 08:00"
        val encrypted = CryptoEngine.encrypt(EncryptionMethod.VIGENERE, original, "LEMON")
        assertEquals("Lxfopv ef Rnhr! 08:00", encrypted)

        val decrypted = CryptoEngine.decrypt(EncryptionMethod.VIGENERE, encrypted, "LEMON")
        assertEquals(original, decrypted)
    }

    @Test
    fun vigenere_keyWithoutLetters_throwsCryptoException() {
        assertThrows(CryptoException::class.java) {
            CryptoEngine.encrypt(EncryptionMethod.VIGENERE, "Hello", "1234!")
        }
    }

    @Test
    fun base64_roundTrip_worksWithoutKey() {
        val original = "EnDe Base64 Test 🚀"
        val encoded = CryptoEngine.encrypt(EncryptionMethod.BASE64, original, "")
        val decoded = CryptoEngine.decrypt(EncryptionMethod.BASE64, encoded, "")

        assertEquals(original, decoded)
    }

    @Test
    fun base64_invalidInput_throwsCryptoException() {
        assertThrows(CryptoException::class.java) {
            CryptoEngine.decrypt(EncryptionMethod.BASE64, "%%%invalid%%%", "")
        }
    }

    @Test
    fun emptyInput_throwsCryptoException() {
        EncryptionMethod.entries.forEach { method ->
            assertThrows(CryptoException::class.java) {
                CryptoEngine.encrypt(method, "", "key")
            }
            assertThrows(CryptoException::class.java) {
                CryptoEngine.decrypt(method, "", "key")
            }
        }
    }
}
