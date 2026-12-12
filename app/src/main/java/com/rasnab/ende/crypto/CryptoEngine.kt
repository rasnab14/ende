package com.rasnab.ende.crypto

import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.AEADBadTagException
import javax.crypto.BadPaddingException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec
import kotlin.io.encoding.Base64

class CryptoException(message: String, cause: Throwable? = null) : Exception(message, cause)

object CryptoEngine {

    private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
    private const val AES_CBC_TRANSFORMATION = "AES/CBC/PKCS5Padding"
    private const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val AES_KEY_BITS = 256
    private const val AES_KEY_BYTES = AES_KEY_BITS / 8
    private const val GCM_SALT_BYTES = 16
    private const val GCM_IV_BYTES = 12
    private const val GCM_TAG_BITS = 128
    private const val GCM_TAG_BYTES = GCM_TAG_BITS / 8

    private val OPENSSL_SALTED_PREFIX = "Salted__".encodeToByteArray()
    private const val OPENSSL_SALT_BYTES = 8
    private const val CBC_IV_BYTES = 16

    private val secureRandom = SecureRandom()

    fun encrypt(method: EncryptionMethod, text: String, key: String): String {
        if (text.isEmpty()) {
            throw CryptoException("Please enter text to encrypt.")
        }
        return when (method) {
            EncryptionMethod.AES_256_GCM -> encryptAesGcm(text, key)
            EncryptionMethod.AES_256_CBC -> encryptAesCbcLegacy(text, key)
            EncryptionMethod.VIGENERE -> transformVigenere(text, key, encrypt = true)
            EncryptionMethod.CAESAR -> transformCaesar(text, key, encrypt = true)
            EncryptionMethod.BASE64 -> Base64.encode(text.encodeToByteArray())
        }
    }

    fun decrypt(method: EncryptionMethod, text: String, key: String): String {
        if (text.isEmpty()) {
            throw CryptoException("Please enter text to decrypt.")
        }
        return when (method) {
            EncryptionMethod.AES_256_GCM -> decryptAesGcm(text, key)
            EncryptionMethod.AES_256_CBC -> decryptAesCbcLegacy(text, key)
            EncryptionMethod.VIGENERE -> transformVigenere(text, key, encrypt = false)
            EncryptionMethod.CAESAR -> transformCaesar(text, key, encrypt = false)
            EncryptionMethod.BASE64 -> decodeBase64(text)
        }
    }

    private fun encryptAesGcm(plaintext: String, passphrase: String): String {
        if (passphrase.isEmpty()) {
            throw CryptoException("Please enter a passphrase.")
        }
        val salt = ByteArray(GCM_SALT_BYTES).also(secureRandom::nextBytes)
        val iv = ByteArray(GCM_IV_BYTES).also(secureRandom::nextBytes)
        val secretKey = derivePbkdf2Key(passphrase, salt)

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
        val ciphertext = cipher.doFinal(plaintext.encodeToByteArray())

        val payload = ByteArray(GCM_SALT_BYTES + GCM_IV_BYTES + ciphertext.size)
        System.arraycopy(salt, 0, payload, 0, GCM_SALT_BYTES)
        System.arraycopy(iv, 0, payload, GCM_SALT_BYTES, GCM_IV_BYTES)
        System.arraycopy(ciphertext, 0, payload, GCM_SALT_BYTES + GCM_IV_BYTES, ciphertext.size)

        return Base64.encode(payload)
    }

    private fun decryptAesGcm(encodedPayload: String, passphrase: String): String {
        if (passphrase.isEmpty()) {
            throw CryptoException("Please enter a passphrase.")
        }
        val payload = decodeBase64Payload(encodedPayload)

        val minSize = GCM_SALT_BYTES + GCM_IV_BYTES + GCM_TAG_BYTES
        if (payload.size < minSize) {
            throw CryptoException("Invalid or truncated encrypted text.")
        }

        val salt = payload.copyOfRange(0, GCM_SALT_BYTES)
        val iv = payload.copyOfRange(GCM_SALT_BYTES, GCM_SALT_BYTES + GCM_IV_BYTES)
        val ciphertext = payload.copyOfRange(GCM_SALT_BYTES + GCM_IV_BYTES, payload.size)

        val secretKey = derivePbkdf2Key(passphrase, salt)
        return try {
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext).decodeToString()
        } catch (e: AEADBadTagException) {
            throw CryptoException("Wrong passphrase or corrupted encrypted text.", e)
        } catch (e: GeneralSecurityException) {
            throw CryptoException("Decryption failed: ${e.message ?: "invalid data"}", e)
        }
    }

    private fun encryptAesCbcLegacy(plaintext: String, passphrase: String): String {
        if (passphrase.isEmpty()) {
            throw CryptoException("Please enter a passphrase.")
        }
        val salt = ByteArray(OPENSSL_SALT_BYTES).also(secureRandom::nextBytes)
        val (secretKey, iv) = deriveOpenSslKeyAndIv(passphrase, salt)

        val cipher = Cipher.getInstance(AES_CBC_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, IvParameterSpec(iv))
        val ciphertext = cipher.doFinal(plaintext.encodeToByteArray())

        val headerSize = OPENSSL_SALTED_PREFIX.size + OPENSSL_SALT_BYTES
        val payload = ByteArray(headerSize + ciphertext.size)
        System.arraycopy(OPENSSL_SALTED_PREFIX, 0, payload, 0, OPENSSL_SALTED_PREFIX.size)
        System.arraycopy(salt, 0, payload, OPENSSL_SALTED_PREFIX.size, OPENSSL_SALT_BYTES)
        System.arraycopy(ciphertext, 0, payload, headerSize, ciphertext.size)

        return Base64.encode(payload)
    }

    private fun decryptAesCbcLegacy(encodedPayload: String, passphrase: String): String {
        if (passphrase.isEmpty()) {
            throw CryptoException("Please enter a passphrase.")
        }
        val payload = decodeBase64Payload(encodedPayload)
        val headerSize = OPENSSL_SALTED_PREFIX.size + OPENSSL_SALT_BYTES

        if (payload.size < headerSize + CBC_IV_BYTES) {
            throw CryptoException("Invalid or truncated encrypted text.")
        }
        val prefix = payload.copyOfRange(0, OPENSSL_SALTED_PREFIX.size)
        if (!prefix.contentEquals(OPENSSL_SALTED_PREFIX)) {
            throw CryptoException("Invalid legacy AES-256-CBC format (missing Salted__ header).")
        }

        val salt = payload.copyOfRange(OPENSSL_SALTED_PREFIX.size, headerSize)
        val ciphertext = payload.copyOfRange(headerSize, payload.size)
        val (secretKey, iv) = deriveOpenSslKeyAndIv(passphrase, salt)

        return try {
            val cipher = Cipher.getInstance(AES_CBC_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, IvParameterSpec(iv))
            cipher.doFinal(ciphertext).decodeToString()
        } catch (e: BadPaddingException) {
            throw CryptoException("Wrong passphrase or corrupted encrypted text.", e)
        } catch (e: GeneralSecurityException) {
            throw CryptoException("Decryption failed: ${e.message ?: "invalid data"}", e)
        }
    }

    private fun decodeBase64Payload(encodedPayload: String): ByteArray {
        return try {
            Base64.decode(encodedPayload.trim())
        } catch (e: IllegalArgumentException) {
            throw CryptoException("Invalid encrypted text format.", e)
        }
    }

    private fun derivePbkdf2Key(passphrase: String, salt: ByteArray): SecretKeySpec {
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
        val spec = PBEKeySpec(passphrase.toCharArray(), salt, PBKDF2_ITERATIONS, AES_KEY_BITS)
        return try {
            val secretBytes = factory.generateSecret(spec).encoded
            SecretKeySpec(secretBytes, "AES")
        } finally {
            spec.clearPassword()
        }
    }

    /**
     * OpenSSL EVP_BytesToKey (MD5, 1 iteration) used by CryptoJS / Encrypt Online
     * for Salted__ passphrase compatibility.
     */
    private fun deriveOpenSslKeyAndIv(
        passphrase: String,
        salt: ByteArray
    ): Pair<SecretKeySpec, ByteArray> {
        val md5 = MessageDigest.getInstance("MD5")
        val passphraseBytes = passphrase.encodeToByteArray()
        val totalNeeded = AES_KEY_BYTES + CBC_IV_BYTES
        val derived = ByteArray(totalNeeded)

        var offset = 0
        var previousBlock = ByteArray(0)
        while (offset < totalNeeded) {
            md5.reset()
            if (previousBlock.isNotEmpty()) {
                md5.update(previousBlock)
            }
            md5.update(passphraseBytes)
            md5.update(salt)
            previousBlock = md5.digest()

            val copyLen = minOf(previousBlock.size, totalNeeded - offset)
            System.arraycopy(previousBlock, 0, derived, offset, copyLen)
            offset += copyLen
        }

        val key = SecretKeySpec(derived.copyOfRange(0, AES_KEY_BYTES), "AES")
        val iv = derived.copyOfRange(AES_KEY_BYTES, totalNeeded)
        return key to iv
    }

    private fun transformCaesar(text: String, key: String, encrypt: Boolean): String {
        val rawShift = key.trim().toIntOrNull()
            ?: throw CryptoException("Shift must be a whole number (e.g. 3 or 13).")
        val normalizedShift = ((rawShift % 26) + 26) % 26
        val effectiveShift = if (encrypt) normalizedShift else (26 - normalizedShift) % 26

        return buildString(text.length) {
            for (ch in text) {
                append(shiftAsciiLetter(ch, effectiveShift))
            }
        }
    }

    private fun transformVigenere(text: String, key: String, encrypt: Boolean): String {
        val normalizedKey = key.filter { (it in 'A'..'Z') || (it in 'a'..'z') }.uppercase()
        if (normalizedKey.isEmpty()) {
            throw CryptoException("Key must contain at least one letter (A-Z).")
        }

        var keyIndex = 0
        return buildString(text.length) {
            for (ch in text) {
                if ((ch in 'A'..'Z') || (ch in 'a'..'z')) {
                    val shift = normalizedKey[keyIndex % normalizedKey.length] - 'A'
                    val effectiveShift = if (encrypt) shift else (26 - shift) % 26
                    append(shiftAsciiLetter(ch, effectiveShift))
                    keyIndex++
                } else {
                    append(ch)
                }
            }
        }
    }

    private fun shiftAsciiLetter(ch: Char, shift: Int): Char = when (ch) {
        in 'A'..'Z' -> ('A'.code + (ch.code - 'A'.code + shift) % 26).toChar()
        in 'a'..'z' -> ('a'.code + (ch.code - 'a'.code + shift) % 26).toChar()
        else -> ch
    }

    private fun decodeBase64(text: String): String {
        return try {
            Base64.decode(text.trim()).decodeToString()
        } catch (e: IllegalArgumentException) {
            throw CryptoException("Invalid Base64 text.", e)
        }
    }
}
