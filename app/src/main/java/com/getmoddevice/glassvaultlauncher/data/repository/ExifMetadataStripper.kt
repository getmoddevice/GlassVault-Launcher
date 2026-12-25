package com.getmoddevice.glassvaultlauncher.data.repository

import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets

/**
 * Removes EXIF containers from JPEG, PNG and WebP without decoding/re-encoding pixels.
 * Unsupported or malformed formats are returned unchanged and explicitly marked unprocessed.
 */
internal object ExifMetadataStripper {
    private val jpegExifHeader = byteArrayOf(0x45, 0x78, 0x69, 0x66, 0, 0)
    private val pngSignature = byteArrayOf(
        0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A
    )

    fun strip(bytes: ByteArray, mimeType: String): Pair<ByteArray, Boolean> =
        when (mimeType.lowercase()) {
            "image/jpeg", "image/jpg" -> stripJpeg(bytes)
            "image/png" -> stripPng(bytes)
            "image/webp" -> stripWebp(bytes)
            else -> bytes to false
        }

    private fun stripJpeg(bytes: ByteArray): Pair<ByteArray, Boolean> {
        if (bytes.size < 4 || u8(bytes[0]) != 0xFF || u8(bytes[1]) != 0xD8) return bytes to false
        val out = ByteArrayOutputStream(bytes.size)
        out.write(bytes, 0, 2)
        var offset = 2
        var removed = false

        while (offset < bytes.size) {
            val markerStart = offset
            if (u8(bytes[offset]) != 0xFF) return bytes to false
            while (offset < bytes.size && u8(bytes[offset]) == 0xFF) offset++
            if (offset >= bytes.size) return bytes to false
            val marker = u8(bytes[offset++])

            if (marker == 0xDA || marker == 0xD9) {
                out.write(bytes, markerStart, bytes.size - markerStart)
                return out.toByteArray() to true
            }
            if (marker == 0xD8 || marker == 0x01 || marker in 0xD0..0xD7) {
                out.write(bytes, markerStart, offset - markerStart)
                continue
            }
            if (offset + 2 > bytes.size) return bytes to false
            val length = (u8(bytes[offset]) shl 8) or u8(bytes[offset + 1])
            if (length < 2 || offset + length > bytes.size) return bytes to false
            val dataStart = offset + 2
            val dataLength = length - 2
            val isExif = marker == 0xE1 && dataLength >= jpegExifHeader.size &&
                jpegExifHeader.indices.all { bytes[dataStart + it] == jpegExifHeader[it] }
            if (isExif) {
                removed = true
            } else {
                out.write(bytes, markerStart, offset + length - markerStart)
            }
            offset += length
        }
        return bytes to false
    }

    private fun stripPng(bytes: ByteArray): Pair<ByteArray, Boolean> {
        if (bytes.size < pngSignature.size || !pngSignature.indices.all { bytes[it] == pngSignature[it] }) {
            return bytes to false
        }
        val out = ByteArrayOutputStream(bytes.size)
        out.write(bytes, 0, pngSignature.size)
        var offset = pngSignature.size
        var removed = false
        while (offset + 12 <= bytes.size) {
            val length = readU32Be(bytes, offset) ?: return bytes to false
            if (length > Int.MAX_VALUE || length + 12L > (bytes.size - offset).toLong()) return bytes to false
            val chunkLength = length.toInt()
            val type = String(bytes, offset + 4, 4, StandardCharsets.US_ASCII)
            val total = chunkLength + 12
            if (type == "eXIf") {
                removed = true
            } else {
                out.write(bytes, offset, total)
            }
            offset += total
            if (type == "IEND") {
                if (offset != bytes.size) out.write(bytes, offset, bytes.size - offset)
                return out.toByteArray() to true
            }
        }
        return bytes to false
    }

    private fun stripWebp(bytes: ByteArray): Pair<ByteArray, Boolean> {
        if (bytes.size < 12 || ascii(bytes, 0, 4) != "RIFF" || ascii(bytes, 8, 4) != "WEBP" ||
            readU32Le(bytes, 4) != (bytes.size - 8).toLong()) {
            return bytes to false
        }
        val out = ByteArrayOutputStream(bytes.size)
        out.write(bytes, 0, 12)
        var offset = 12
        var removed = false
        while (offset + 8 <= bytes.size) {
            val type = ascii(bytes, offset, 4)
            val length = readU32Le(bytes, offset + 4) ?: return bytes to false
            if (length > Int.MAX_VALUE) return bytes to false
            val paddedLength = length + (length and 1L)
            if (paddedLength + 8L > (bytes.size - offset).toLong()) return bytes to false
            val total = (8L + paddedLength).toInt()
            if (type == "EXIF") {
                removed = true
            } else {
                out.write(bytes, offset, total)
            }
            offset += total
        }
        if (offset != bytes.size) return bytes to false
        if (!removed) return bytes to true
        val result = out.toByteArray()
        var chunkOffset = 12
        while (chunkOffset + 18 <= result.size) {
            val type = ascii(result, chunkOffset, 4)
            val chunkLength = readU32Le(result, chunkOffset + 4) ?: break
            if (type == "VP8X" && chunkLength >= 10) {
                result[chunkOffset + 8] = (u8(result[chunkOffset + 8]) and 0xF7).toByte()
                break
            }
            val step = 8L + chunkLength + (chunkLength and 1L)
            if (step > (result.size - chunkOffset).toLong()) break
            chunkOffset += step.toInt()
        }
        writeU32Le(result, 4, result.size - 8)
        return result to true
    }

    private fun u8(value: Byte) = value.toInt() and 0xFF
    private fun ascii(bytes: ByteArray, offset: Int, length: Int) =
        String(bytes, offset, length, StandardCharsets.US_ASCII)

    private fun readU32Be(bytes: ByteArray, offset: Int): Long? {
        if (offset < 0 || offset + 4 > bytes.size) return null
        return (u8(bytes[offset]).toLong() shl 24) or
            (u8(bytes[offset + 1]).toLong() shl 16) or
            (u8(bytes[offset + 2]).toLong() shl 8) or
            u8(bytes[offset + 3]).toLong()
    }

    private fun readU32Le(bytes: ByteArray, offset: Int): Long? {
        if (offset < 0 || offset + 4 > bytes.size) return null
        return u8(bytes[offset]).toLong() or
            (u8(bytes[offset + 1]).toLong() shl 8) or
            (u8(bytes[offset + 2]).toLong() shl 16) or
            (u8(bytes[offset + 3]).toLong() shl 24)
    }

    private fun writeU32Le(bytes: ByteArray, offset: Int, value: Int) {
        bytes[offset] = value.toByte()
        bytes[offset + 1] = (value ushr 8).toByte()
        bytes[offset + 2] = (value ushr 16).toByte()
        bytes[offset + 3] = (value ushr 24).toByte()
    }
}
