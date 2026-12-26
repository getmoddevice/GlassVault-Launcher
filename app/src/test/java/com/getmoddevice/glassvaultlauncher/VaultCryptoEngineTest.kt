package com.getmoddevice.glassvaultlauncher

import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import javax.crypto.KeyGenerator
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VaultCryptoEngineTest {

    private val crypto = VaultCryptoEngine()

    @Test
    fun pinAndPatternHashingVerifiesCorrectly() {
        val pinHash = crypto.hashSecret("2468")
        assertTrue(crypto.verifySecret("2468", pinHash))
        assertFalse(crypto.verifySecret("1357", pinHash))

        val patternHash = crypto.hashSecret("0-1-2-4-7")
        assertTrue(crypto.verifySecret("0-1-2-4-7", patternHash))
        assertFalse(crypto.verifySecret("0-1-2-5-8", patternHash))
    }

    @Test
    fun recoveryKeyFormatAndNormalizationWorks() {
        val key = crypto.generateRecoveryKey()
        val groups = key.split("-")
        assertEquals(6, groups.size)
        assertTrue(groups.all { it.length == 4 })

        val normalized = crypto.normalizeRecoveryKey("  $key ")
        assertEquals(24, normalized.length)
        val hash = crypto.hashSecret(normalized)
        assertTrue(crypto.verifySecret(crypto.normalizeRecoveryKey(key.lowercase()), hash))
    }

    @Test
    fun portableVaultArchiveRoundTripEncryptsAndRejectsWrongPassphraseAndTrailingBytes() {
        val payload = """{"items":[{"name":"secret.jpg","exifStripped":true}]}""".toByteArray(StandardCharsets.UTF_8)
        val blob = crypto.packPortableVaultBlob(payload, "correct-horse-battery")
        val decrypted = crypto.unpackPortableVaultBlob(blob, "correct-horse-battery")
        assertArrayEquals(payload, decrypted)

        assertTrue(runCatching { crypto.unpackPortableVaultBlob(blob, "wrong-passphrase") }.isFailure)
        val tamperedArchive = blob + byteArrayOf(0x01)
        val tamperedResult = runCatching {
            crypto.unpackPortableVaultBlob(tamperedArchive, "correct-horse-battery")
        }
        assertTrue(tamperedResult.isFailure)
    }

    @Test
    fun streamingChunkedAesGcmRoundTripMultiChunkAndDetectsTampering() {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val key = keyGen.generateKey()
        val payload = ByteArray(150_000) { idx -> (idx % 251).toByte() } // spans 3 chunks at 64KB

        val encryptedOut = ByteArrayOutputStream()
        val written = crypto.encryptStream(ByteArrayInputStream(payload), encryptedOut, key)
        assertEquals(payload.size.toLong(), written)

        val encrypted = encryptedOut.toByteArray()
        val decryptedOut = ByteArrayOutputStream()
        val read = crypto.decryptStream(ByteArrayInputStream(encrypted), decryptedOut, key)
        assertEquals(payload.size.toLong(), read)
        assertArrayEquals(payload, decryptedOut.toByteArray())

        // Wrong key must fail
        val wrongKey = keyGen.generateKey()
        assertTrue(
            runCatching {
                crypto.decryptStream(ByteArrayInputStream(encrypted), ByteArrayOutputStream(), wrongKey)
            }.isFailure
        )

        // Truncated stream must fail
        val truncated = encrypted.copyOf(encrypted.size - 16)
        assertTrue(
            runCatching {
                crypto.decryptStream(ByteArrayInputStream(truncated), ByteArrayOutputStream(), key)
            }.isFailure
        )
    }

    @Test
    fun portableStreamReaderSupportsBothV2AndLegacyV1Containers() {
        val payload = "glassvault-portable-v1-and-v2-payload".toByteArray(StandardCharsets.UTF_8)
        val pass = "strong-test-passphrase-123"

        // V2 streaming container
        val v2Out = ByteArrayOutputStream()
        crypto.packPortableVaultStream(ByteArrayInputStream(payload), v2Out, pass)
        val v2Decrypted = ByteArrayOutputStream()
        crypto.unpackPortableVaultStream(ByteArrayInputStream(v2Out.toByteArray()), v2Decrypted, pass)
        assertArrayEquals(payload, v2Decrypted.toByteArray())

        // Legacy V1 blob read via streaming API
        val v1Blob = crypto.packPortableVaultBlob(payload, pass)
        val v1Decrypted = ByteArrayOutputStream()
        crypto.unpackPortableVaultStream(ByteArrayInputStream(v1Blob), v1Decrypted, pass)
        assertArrayEquals(payload, v1Decrypted.toByteArray())
    }
}
