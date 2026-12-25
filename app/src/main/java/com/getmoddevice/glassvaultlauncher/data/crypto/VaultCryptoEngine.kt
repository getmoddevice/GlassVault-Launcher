package com.getmoddevice.glassvaultlauncher.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Provides local-only cryptographic primitives for GlassVault Launcher:
 * - Salted PBKDF2-HMAC-SHA256 credential hashing (PIN, Pattern, Recovery Key)
 * - Android Keystore AES-256-GCM key management for private vault media
 * - Portable passphrase/recovery-key encrypted .vault container serialization
 */
class VaultCryptoEngine(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) {
    private val random = SecureRandom()

    fun generateSalt(bytes: Int = 16): ByteArray = ByteArray(bytes).also { random.nextBytes(it) }

    fun hashSecret(secret: String, salt: ByteArray = generateSalt()): String {
        val passwordChars = secret.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, 256)
        try {
            val derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            return try {
                val encoder = Base64.getEncoder().withoutPadding()
                "${encoder.encodeToString(salt)}:${encoder.encodeToString(derived)}"
            } finally {
                derived.fill(0)
            }
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
        }
    }

    fun verifySecret(candidate: String, storedSaltedHash: String): Boolean {
        val parts = storedSaltedHash.split(":")
        if (parts.size != 2) return false
        val salt = runCatching { Base64.getDecoder().decode(parts[0]) }.getOrNull() ?: return false
        val expected = runCatching { Base64.getDecoder().decode(parts[1]) }.getOrNull() ?: return false
        if (salt.size !in 8..64 || expected.size != 32) {
            expected.fill(0)
            return false
        }
        val passwordChars = candidate.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, 256)
        try {
            val actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            return try {
                MessageDigest.isEqual(expected, actual)
            } finally {
                actual.fill(0)
                expected.fill(0)
            }
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
        }
    }

    /**
     * Generates a locally-stored 24-character Recovery Key formatted as 6 groups of 4.
     * Uses an unambiguous Crockford-like alphabet without O/0/I/1 confusion.
     */
    fun generateRecoveryKey(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val groups = (0 until 6).map {
            buildString(4) {
                repeat(4) {
                    append(alphabet[random.nextInt(alphabet.length)])
                }
            }
        }
        return groups.joinToString("-")
    }

    fun normalizeRecoveryKey(input: String): String =
        input.uppercase().replace("-", "").replace(" ", "").trim()

    fun getOrCreateKeystoreSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)
            .build()
        generator.init(spec)
        return generator.generateKey()
    }

    fun encryptWithKey(plaintext: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return ByteArrayOutputStream().use { out ->
            DataOutputStream(out).use { data ->
                data.writeInt(iv.size)
                data.write(iv)
                data.writeInt(ciphertext.size)
                data.write(ciphertext)
            }
            out.toByteArray()
        }
    }

    fun decryptWithKey(blob: ByteArray, key: SecretKey): ByteArray {
        DataInputStream(ByteArrayInputStream(blob)).use { data ->
            val ivLen = data.readInt()
            require(ivLen in 12..32) { "Invalid GCM IV length" }
            val iv = ByteArray(ivLen).also { data.readFully(it) }
            val ctLen = data.readInt()
            require(ctLen >= 16 && ctLen == data.available()) { "Invalid ciphertext length or trailing data" }
            val ciphertext = ByteArray(ctLen).also { data.readFully(it) }
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(ciphertext)
        }
    }

    fun deriveAesKeyFromPassphrase(passphrase: String, salt: ByteArray): SecretKey {
        val passwordChars = passphrase.toCharArray()
        val spec = PBEKeySpec(passwordChars, salt, PBKDF2_ITERATIONS, 256)
        try {
            val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec).encoded
            return try {
                SecretKeySpec(bytes, "AES")
            } finally {
                bytes.fill(0)
            }
        } finally {
            spec.clearPassword()
            passwordChars.fill('\u0000')
        }
    }

    fun packPortableVaultBlob(payload: ByteArray, passphrase: String): ByteArray {
        val salt = generateSalt(16)
        val key = deriveAesKeyFromPassphrase(passphrase, salt)
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        val iv = ByteArray(12).also { random.nextBytes(it) }
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val ciphertext = cipher.doFinal(payload)
        return ByteArrayOutputStream().use { out ->
            DataOutputStream(out).use { data ->
                data.write(VAULT_MAGIC.toByteArray(StandardCharsets.US_ASCII))
                data.writeInt(VAULT_FORMAT_VERSION)
                data.writeInt(salt.size)
                data.write(salt)
                data.writeInt(iv.size)
                data.write(iv)
                data.writeInt(ciphertext.size)
                data.write(ciphertext)
            }
            out.toByteArray()
        }
    }

    fun unpackPortableVaultBlob(blob: ByteArray, passphrase: String): ByteArray {
        DataInputStream(ByteArrayInputStream(blob)).use { data ->
            val magic = ByteArray(4).also { data.readFully(it) }
            require(String(magic, StandardCharsets.US_ASCII) == VAULT_MAGIC) {
                "Unsupported vault archive header"
            }
            val version = data.readInt()
            require(version == VAULT_FORMAT_VERSION) { "Unsupported vault format version: $version" }
            val saltLen = data.readInt()
            require(saltLen in 8..64) { "Invalid salt length" }
            val salt = ByteArray(saltLen).also { data.readFully(it) }
            val ivLen = data.readInt()
            require(ivLen in 12..32) { "Invalid IV length" }
            val iv = ByteArray(ivLen).also { data.readFully(it) }
            val ctLen = data.readInt()
            require(ctLen >= 16 && ctLen == data.available()) { "Invalid payload size or trailing data" }
            val ciphertext = ByteArray(ctLen).also { data.readFully(it) }

            val key = deriveAesKeyFromPassphrase(passphrase, salt)
            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(ciphertext)
        }
    }

    companion object {
        private const val DEFAULT_KEY_ALIAS = "glassvault_master_aes256_gcm"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val VAULT_MAGIC = "GVLT"
        private const val VAULT_FORMAT_VERSION = 1
    }
}
