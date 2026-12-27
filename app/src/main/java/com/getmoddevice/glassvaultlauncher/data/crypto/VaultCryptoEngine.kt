package com.getmoddevice.glassvaultlauncher.data.crypto

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Arrays
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Local-only cryptographic engine for GlassVault Launcher:
 * - Salted PBKDF2-HMAC-SHA256 credential hashing (PIN, Pattern, Decoy PIN, Recovery Key)
 * - Android Keystore AES-256-GCM key management (preserving v1.0.0 keyAlias)
 * - Streaming chunked AES-256-GCM (`GVLT2`) for large media files without OOM
 * - Backward-compatible reader for v1.0.0 (`GVLT`) single-blob archives
 */
class VaultCryptoEngine(
    private val keyAlias: String = DEFAULT_KEY_ALIAS
) {
    private val random = SecureRandom()

    fun generateSalt(bytes: Int = 16): ByteArray = ByteArray(bytes).also { random.nextBytes(it) }

    fun hashSecret(secret: String, salt: ByteArray = generateSalt()): String {
        val chars = secret.toCharArray()
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        var derived: ByteArray? = null
        return try {
            derived = factory.generateSecret(spec).encoded
            val encoder = Base64.getEncoder().withoutPadding()
            "$HASH_VERSION_PREFIX$$PBKDF2_ITERATIONS$${encoder.encodeToString(salt)}$${encoder.encodeToString(derived)}"
        } finally {
            spec.clearPassword()
            Arrays.fill(chars, '\u0000')
            derived?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    fun verifySecret(candidate: String, storedSaltedHash: String): Boolean {
        val iterations: Int
        val saltPart: String
        val hashPart: String
        if (storedSaltedHash.startsWith("$HASH_VERSION_PREFIX$")) {
            val parts = storedSaltedHash.split("$")
            if (parts.size != 4) return false
            iterations = parts[1].toIntOrNull()?.takeIf { it in 10_000..1_000_000 } ?: return false
            saltPart = parts[2]
            hashPart = parts[3]
        } else {
            val parts = storedSaltedHash.split(":")
            if (parts.size != 2) return false
            iterations = PBKDF2_ITERATIONS
            saltPart = parts[0]
            hashPart = parts[1]
        }
        val salt = runCatching { Base64.getDecoder().decode(saltPart) }.getOrNull() ?: return false
        val expected = runCatching { Base64.getDecoder().decode(hashPart) }.getOrNull() ?: return false
        val chars = candidate.toCharArray()
        val spec = PBEKeySpec(chars, salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        var actual: ByteArray? = null
        return try {
            actual = factory.generateSecret(spec).encoded
            MessageDigest.isEqual(expected, actual)
        } finally {
            spec.clearPassword()
            Arrays.fill(chars, '\u0000')
            actual?.let { Arrays.fill(it, 0.toByte()) }
            Arrays.fill(salt, 0.toByte())
            Arrays.fill(expected, 0.toByte())
        }
    }

    fun generateRecoveryKey(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (0 until 6).joinToString("-") {
            buildString(4) {
                repeat(4) { append(alphabet[random.nextInt(alphabet.length)]) }
            }
        }
    }

    fun normalizeRecoveryKey(input: String): String = input.uppercase().replace("-", "").replace(" ", "").trim()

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

    fun deriveAesKeyFromPassphrase(passphrase: String, salt: ByteArray): SecretKey {
        val chars = passphrase.toCharArray()
        val spec = PBEKeySpec(chars, salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance(PBKDF2_ALGO)
        var bytes: ByteArray? = null
        return try {
            bytes = factory.generateSecret(spec).encoded
            SecretKeySpec(bytes, "AES")
        } finally {
            spec.clearPassword()
            Arrays.fill(chars, '\u0000')
            bytes?.let { Arrays.fill(it, 0.toByte()) }
        }
    }

    /**
     * Encrypts a small in-memory payload (v1-compatible binary envelope).
     */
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

    /**
     * Decrypts a v1-compatible single-envelope blob, rejecting trailing garbage bytes.
     */
    fun decryptWithKey(blob: ByteArray, key: SecretKey): ByteArray {
        DataInputStream(ByteArrayInputStream(blob)).use { data ->
            val ivLen = data.readInt()
            require(ivLen in 12..32 && ivLen <= data.available()) { "Invalid GCM IV length" }
            val iv = ByteArray(ivLen).also { data.readFully(it) }
            val ctLen = data.readInt()
            require(ctLen in 16..MAX_BLOB_BYTES && ctLen <= data.available()) { "Invalid ciphertext length" }
            val ciphertext = ByteArray(ctLen).also { data.readFully(it) }
            require(data.available() == 0) { "Unexpected trailing bytes in encrypted blob" }
            return try {
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.doFinal(ciphertext)
            } finally {
                Arrays.fill(iv, 0.toByte())
                Arrays.fill(ciphertext, 0.toByte())
            }
        }
    }

    /**
     * Decrypts the legacy single-envelope local-media format incrementally without buffering the file.
     */
    fun decryptLegacyStream(input: InputStream, output: OutputStream, key: SecretKey): Long {
        val dataIn = DataInputStream(BufferedInputStream(input, DEFAULT_CHUNK_SIZE))
        val ivLength = dataIn.readInt()
        require(ivLength in 12..32) { "Invalid legacy GCM IV length" }
        val iv = ByteArray(ivLength).also { dataIn.readFully(it) }
        val ciphertextLength = dataIn.readInt()
        require(ciphertextLength in 16..MAX_LEGACY_MEDIA_BYTES) { "Invalid legacy ciphertext length" }

        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        val buffer = ByteArray(DEFAULT_CHUNK_SIZE)
        var remaining = ciphertextLength
        var totalPlainBytes = 0L
        try {
            while (remaining > 0) {
                val count = minOf(buffer.size, remaining)
                dataIn.readFully(buffer, 0, count)
                val plaintext = cipher.update(buffer, 0, count)
                if (plaintext != null) {
                    output.write(plaintext)
                    totalPlainBytes += plaintext.size
                    Arrays.fill(plaintext, 0.toByte())
                }
                remaining -= count
            }
            val finalPlaintext = cipher.doFinal()
            if (finalPlaintext.isNotEmpty()) {
                output.write(finalPlaintext)
                totalPlainBytes += finalPlaintext.size
                Arrays.fill(finalPlaintext, 0.toByte())
            }
            require(dataIn.read() == -1) { "Unexpected trailing data in legacy encrypted media" }
            output.flush()
            return totalPlainBytes
        } finally {
            Arrays.fill(buffer, 0.toByte())
        }
    }

    /**
     * Streaming chunked AES-256-GCM encryption (`GVS2` format).
     * Each 64 KB chunk uses an authenticated AAD containing chunk index + final flag,
     * preventing truncation, reordering, or tampering without loading entire files into RAM.
     * Note: Android Keystore keys require randomized IVs unless explicitly disabled, so for
     * Keystore-backed local files we generate a fresh random IV per chunk; for passphrase-derived
     * keys we can safely use either per-chunk random IVs too (self-contained, zero nonce reuse).
     */
    fun encryptStream(
        input: InputStream,
        output: OutputStream,
        key: SecretKey,
        chunkSize: Int = DEFAULT_CHUNK_SIZE,
        headerAad: ByteArray = ByteArray(0)
    ): Long {
        require(chunkSize in 1024..(1024 * 1024)) { "Invalid chunk size" }
        val dataOut = DataOutputStream(BufferedOutputStream(output, chunkSize))
        dataOut.write(STREAM_MAGIC.toByteArray(StandardCharsets.US_ASCII))
        dataOut.writeInt(STREAM_FORMAT_VERSION)
        dataOut.writeInt(chunkSize)

        val buffer = ByteArray(chunkSize)
        var chunkIndex = 0L
        var totalPlainBytes = 0L

        var currentRead = readFullyUpTo(input, buffer)
        while (true) {
            val nextBuffer = if (currentRead == chunkSize) ByteArray(chunkSize) else null
            val nextRead = if (nextBuffer != null) readFullyUpTo(input, nextBuffer) else 0
            val isFinal = nextRead <= 0

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, key)
            val iv = cipher.iv
            cipher.updateAAD(chunkAad(chunkIndex, isFinal, headerAad))
            val plainSlice = if (currentRead > 0) buffer else ByteArray(0)
            val ciphertext = cipher.doFinal(plainSlice, 0, currentRead)

            dataOut.writeByte(if (isFinal) 1 else 0)
            dataOut.writeInt(iv.size)
            dataOut.write(iv)
            dataOut.writeInt(ciphertext.size)
            dataOut.write(ciphertext)

            totalPlainBytes += currentRead
            if (isFinal) break

            System.arraycopy(nextBuffer!!, 0, buffer, 0, nextRead)
            currentRead = nextRead
            chunkIndex++
        }
        Arrays.fill(buffer, 0.toByte())
        dataOut.flush()
        return totalPlainBytes
    }

    /**
     * Streaming chunked AES-256-GCM decryption (`GVS2` format).
     * Verifies chunk index and final-chunk marker to reject truncated or reordered streams.
     */
    fun decryptStream(
        input: InputStream,
        output: OutputStream,
        key: SecretKey,
        headerAad: ByteArray = ByteArray(0)
    ): Long {
        val dataIn = DataInputStream(BufferedInputStream(input, DEFAULT_CHUNK_SIZE))
        val magic = ByteArray(4).also { dataIn.readFully(it) }
        require(String(magic, StandardCharsets.US_ASCII) == STREAM_MAGIC) {
            "Unsupported stream header"
        }
        val version = dataIn.readInt()
        require(version == STREAM_FORMAT_VERSION) { "Unsupported stream version: $version" }
        val chunkSize = dataIn.readInt()
        require(chunkSize in 1024..(1024 * 1024)) { "Invalid stream chunk size" }

        var chunkIndex = 0L
        var totalBytes = 0L
        while (true) {
            val flag = dataIn.readUnsignedByte()
            require(flag == 0 || flag == 1) { "Invalid chunk flag" }
            val isFinal = flag == 1
            val ivLen = dataIn.readInt()
            require(ivLen in 12..32) { "Invalid chunk IV length" }
            val iv = ByteArray(ivLen).also { dataIn.readFully(it) }
            val ctLen = dataIn.readInt()
            require(ctLen in 16..(chunkSize + 64)) { "Invalid chunk ciphertext length" }
            val ciphertext = ByteArray(ctLen).also { dataIn.readFully(it) }

            val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
            val plain = try {
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(chunkAad(chunkIndex, isFinal, headerAad))
                cipher.doFinal(ciphertext)
            } finally {
                Arrays.fill(iv, 0.toByte())
                Arrays.fill(ciphertext, 0.toByte())
            }
            if (plain.isNotEmpty()) {
                output.write(plain)
                totalBytes += plain.size
                Arrays.fill(plain, 0.toByte())
            }
            if (isFinal) {
                if (dataIn.read() != -1) error("Unexpected trailing data after final chunk")
                break
            }
            chunkIndex++
        }
        output.flush()
        return totalBytes
    }

    /**
     * Encrypts a passphrase-protected streaming container (`GVP2`) with salt header bound as AAD.
     */
    fun packPortableVaultStream(payloadInput: InputStream, output: OutputStream, passphrase: String): Long {
        val salt = generateSalt(16)
        val key = deriveAesKeyFromPassphrase(passphrase, salt)
        val header = ByteArrayOutputStream().use { headerOut ->
            DataOutputStream(headerOut).use { headerData ->
                headerData.write(PORTABLE_V2_MAGIC.toByteArray(StandardCharsets.US_ASCII))
                headerData.writeInt(PORTABLE_V2_VERSION)
                headerData.writeInt(salt.size)
                headerData.write(salt)
            }
            headerOut.toByteArray()
        }
        val dataOut = DataOutputStream(BufferedOutputStream(output, DEFAULT_CHUNK_SIZE))
        dataOut.write(header)
        dataOut.flush()
        return encryptStream(payloadInput, dataOut, key, headerAad = header)
    }

    /**
     * Decrypts either a v2 streaming container (`GVP2`) or a legacy v1.0.0 blob (`GVLT`).
     */
    fun unpackPortableVaultStream(input: InputStream, output: OutputStream, passphrase: String): Long {
        val buffered = BufferedInputStream(input, DEFAULT_CHUNK_SIZE)
        buffered.mark(8)
        val magicBytes = ByteArray(4)
        val read = DataInputStream(buffered).let { di ->
            try {
                di.readFully(magicBytes)
                4
            } catch (_: EOFException) {
                0
            }
        }
        require(read == 4) { "Unsupported vault archive header" }
        val magic = String(magicBytes, StandardCharsets.US_ASCII)

        return when (magic) {
            PORTABLE_V2_MAGIC -> {
                val dataIn = DataInputStream(buffered)
                val version = dataIn.readInt()
                require(version == PORTABLE_V2_VERSION) { "Unsupported vault format version: $version" }
                val saltLen = dataIn.readInt()
                require(saltLen in 8..64) { "Invalid salt length" }
                val salt = ByteArray(saltLen).also { dataIn.readFully(it) }
                val header = ByteArrayOutputStream().use { headerOut ->
                    DataOutputStream(headerOut).use { headerData ->
                        headerData.write(magicBytes)
                        headerData.writeInt(version)
                        headerData.writeInt(salt.size)
                        headerData.write(salt)
                    }
                    headerOut.toByteArray()
                }
                val key = deriveAesKeyFromPassphrase(passphrase, salt)
                decryptStream(buffered, output, key, headerAad = header)
            }
            VAULT_MAGIC -> {
                buffered.reset()
                val raw = buffered.readBytes()
                val plain = unpackPortableVaultBlob(raw, passphrase)
                output.write(plain)
                output.flush()
                plain.size.toLong()
            }
            else -> error("Unsupported vault archive header")
        }
    }

    fun packPortableVaultBlob(payload: ByteArray, passphrase: String): ByteArray {
        val salt = generateSalt(16)
        val key = deriveAesKeyFromPassphrase(passphrase, salt)
        val iv = ByteArray(12).also { random.nextBytes(it) }
        val header = ByteArrayOutputStream().use { headerOut ->
            DataOutputStream(headerOut).use { headerData ->
                headerData.write(VAULT_MAGIC.toByteArray(StandardCharsets.US_ASCII))
                headerData.writeInt(VAULT_FORMAT_VERSION)
                headerData.writeInt(salt.size)
                headerData.write(salt)
                headerData.writeInt(iv.size)
                headerData.write(iv)
            }
            headerOut.toByteArray()
        }
        val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.updateAAD(header)
        val ciphertext = cipher.doFinal(payload)
        return ByteArrayOutputStream().use { out ->
            DataOutputStream(out).use { data ->
                data.write(header)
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
            require(saltLen in 8..64 && saltLen <= data.available()) { "Invalid salt length" }
            val salt = ByteArray(saltLen).also { data.readFully(it) }
            val ivLen = data.readInt()
            require(ivLen in 12..32 && ivLen <= data.available()) { "Invalid IV length" }
            val iv = ByteArray(ivLen).also { data.readFully(it) }
            val ctLen = data.readInt()
            require(ctLen in 16..MAX_BLOB_BYTES && ctLen <= data.available()) { "Invalid payload size" }
            val ciphertext = ByteArray(ctLen).also { data.readFully(it) }
            require(data.available() == 0) { "Unexpected trailing bytes in vault archive" }

            val header = ByteArrayOutputStream().use { headerOut ->
                DataOutputStream(headerOut).use { headerData ->
                    headerData.write(magic)
                    headerData.writeInt(version)
                    headerData.writeInt(salt.size)
                    headerData.write(salt)
                    headerData.writeInt(iv.size)
                    headerData.write(iv)
                }
                headerOut.toByteArray()
            }
            return try {
                val key = deriveAesKeyFromPassphrase(passphrase, salt)
                val cipher = Cipher.getInstance(AES_GCM_TRANSFORMATION)
                cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(GCM_TAG_BITS, iv))
                cipher.updateAAD(header)
                cipher.doFinal(ciphertext)
            } finally {
                Arrays.fill(salt, 0.toByte())
                Arrays.fill(iv, 0.toByte())
                Arrays.fill(ciphertext, 0.toByte())
            }
        }
    }

    private fun readFullyUpTo(input: InputStream, target: ByteArray): Int {
        var offset = 0
        while (offset < target.size) {
            val count = input.read(target, offset, target.size - offset)
            if (count <= 0) break
            offset += count
        }
        return offset
    }

    private fun chunkAad(index: Long, isFinal: Boolean, headerAad: ByteArray = ByteArray(0)): ByteArray =
        ByteBuffer.allocate(9 + headerAad.size)
            .putLong(index)
            .put(if (isFinal) 1.toByte() else 0.toByte())
            .put(headerAad)
            .array()

    companion object {
        const val DEFAULT_KEY_ALIAS = "glassvault_master_aes256_gcm"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val AES_GCM_TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PBKDF2_ALGO = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 120_000
        private const val HASH_VERSION_PREFIX = "pbkdf2-sha256"
        private const val GCM_TAG_BITS = 128
        const val DEFAULT_CHUNK_SIZE = 64 * 1024
        private const val MAX_BLOB_BYTES = 16 * 1024 * 1024
        private const val MAX_LEGACY_MEDIA_BYTES = 128 * 1024 * 1024
        private const val VAULT_MAGIC = "GVLT"
        private const val VAULT_FORMAT_VERSION = 1
        private const val STREAM_MAGIC = "GVS2"
        private const val STREAM_FORMAT_VERSION = 2
        private const val PORTABLE_V2_MAGIC = "GVP2"
        private const val PORTABLE_V2_VERSION = 2
    }
}
