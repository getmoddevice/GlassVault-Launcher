package com.getmoddevice.glassvaultlauncher

import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import java.nio.charset.StandardCharsets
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
    fun portableVaultArchiveRoundTripEncryptsAndRejectsWrongPassphrase() {
        val payload = """{"items":[{"name":"secret.jpg","exifStripped":true}]}""".toByteArray(StandardCharsets.UTF_8)
        val blob = crypto.packPortableVaultBlob(payload, "correct-horse-battery")
        val decrypted = crypto.unpackPortableVaultBlob(blob, "correct-horse-battery")
        assertArrayEquals(payload, decrypted)

        val failed = runCatching {
            crypto.unpackPortableVaultBlob(blob, "wrong-passphrase")
        }.isFailure
        assertTrue(failed)
    }

    @Test
    fun portableVaultArchiveRejectsTrailingBytes() {
        val blob = crypto.packPortableVaultBlob("payload".toByteArray(), "correct-horse-battery")
        val tampered = blob + byteArrayOf(0x01)
        assertTrue(runCatching {
            crypto.unpackPortableVaultBlob(tampered, "correct-horse-battery")
        }.isFailure)
    }


    @Test
    fun jpegExifSegmentIsRemovedWithoutReencodingImageData() {
        val prefix = byteArrayOf(
            0xFF.toByte(), 0xD8.toByte(),
            0xFF.toByte(), 0xE1.toByte(), 0x00, 0x08,
            0x45, 0x78, 0x69, 0x66, 0x00, 0x00
        )
        val imageTail = byteArrayOf(0xFF.toByte(), 0xDA.toByte(), 0x00, 0x02, 0x11, 0x22, 0xFF.toByte(), 0xD9.toByte())
        val original = prefix + imageTail
        val (clean, processed) = com.getmoddevice.glassvaultlauncher.data.repository.ExifMetadataStripper.strip(original, "image/jpeg")
        assertTrue(processed)
        assertArrayEquals(byteArrayOf(0xFF.toByte(), 0xD8.toByte()) + imageTail, clean)
    }

    @Test
    fun pngExifChunkIsRemovedWithoutChangingOtherChunks() {
        val signature = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val exifChunk = byteArrayOf(
            0, 0, 0, 1, 'e'.code.toByte(), 'X'.code.toByte(), 'I'.code.toByte(), 'f'.code.toByte(),
            0x01, 0, 0, 0, 0
        )
        val iend = byteArrayOf(
            0, 0, 0, 0, 'I'.code.toByte(), 'E'.code.toByte(), 'N'.code.toByte(), 'D'.code.toByte(),
            0, 0, 0, 0
        )
        val original = signature + exifChunk + iend
        val (clean, processed) = com.getmoddevice.glassvaultlauncher.data.repository.ExifMetadataStripper.strip(original, "image/png")
        assertTrue(processed)
        assertArrayEquals(signature + iend, clean)
    }

    @Test
    fun webpExifChunkIsRemovedAndContainerFlagsAreUpdated() {
        val vp8x = byteArrayOf(
            'V'.code.toByte(), 'P'.code.toByte(), '8'.code.toByte(), 'X'.code.toByte(),
            10, 0, 0, 0, 0x08, 0, 0, 0, 0, 0, 0, 0, 0, 0
        )
        val exif = byteArrayOf(
            'E'.code.toByte(), 'X'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(),
            1, 0, 0, 0, 0x01, 0
        )
        val body = "WEBP".toByteArray() + vp8x + exif
        val riffHeader = byteArrayOf(
            'R'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), 'F'.code.toByte(),
            body.size.toByte(), (body.size ushr 8).toByte(), (body.size ushr 16).toByte(), (body.size ushr 24).toByte()
        )
        val original = riffHeader + body
        val (clean, processed) = com.getmoddevice.glassvaultlauncher.data.repository.ExifMetadataStripper.strip(original, "image/webp")
        assertTrue(processed)
        val riffSize = (clean[4].toInt() and 0xFF) or
            ((clean[5].toInt() and 0xFF) shl 8) or
            ((clean[6].toInt() and 0xFF) shl 16) or
            ((clean[7].toInt() and 0xFF) shl 24)
        assertEquals(clean.size - 8, riffSize)
        assertEquals(0, clean[20].toInt() and 0x08)
        assertFalse(String(clean, Charsets.ISO_8859_1).contains("EXIF"))
    }

    @Test
    fun unsupportedImageTypesArePreservedExactly() {
        val original = byteArrayOf(1, 2, 3, 4)
        val (clean, processed) = com.getmoddevice.glassvaultlauncher.data.repository.ExifMetadataStripper.strip(original, "image/gif")
        assertFalse(processed)
        assertArrayEquals(original, clean)
    }

    @Test
    fun portableVaultArchiveRejectsTruncatedCiphertext() {
        val blob = crypto.packPortableVaultBlob("payload".toByteArray(), "correct-horse-battery")
        assertTrue(runCatching {
            crypto.unpackPortableVaultBlob(blob.copyOf(blob.size - 1), "correct-horse-battery")
        }.isFailure)
    }

    @Test
    fun malformedCredentialHashesAreRejected() {
        assertFalse(crypto.verifySecret("candidate", "not-a-valid-hash"))
        assertFalse(crypto.verifySecret("candidate", "c2FsdA==:c2hvcnQ="))
    }

    @Test
    fun mediaCipherBlobRejectsTrailingBytes() {
        val key = javax.crypto.spec.SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
        val blob = crypto.encryptWithKey("payload".toByteArray(), key)
        assertArrayEquals("payload".toByteArray(), crypto.decryptWithKey(blob, key))
        assertTrue(runCatching {
            crypto.decryptWithKey(blob + byteArrayOf(0x01), key)
        }.isFailure)
    }
}
