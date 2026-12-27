package com.getmoddevice.glassvaultlauncher.data.repository

import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

internal data class VaultArchiveRecord(
    val name: String,
    val mime: String,
    val addedAt: Long,
    val exifStripped: Boolean,
    val size: Long
)

internal data class LegacyVaultArchiveItem(
    val name: String,
    val mime: String,
    val addedAt: Long,
    val exifStripped: Boolean,
    val bytes: ByteArray
)

internal object VaultArchivePayloadCodec {
    private const val MAGIC = "GVM2"
    private const val VERSION = 2
    private const val MAX_ARCHIVE_ITEMS = 10_000
    private const val MAX_ARCHIVE_STRING_BYTES = 4_096

    fun writeMetadata(output: OutputStream, items: List<VaultArchiveRecord>) {
        require(items.size <= MAX_ARCHIVE_ITEMS) { "Too many media items to export" }
        val data = DataOutputStream(output)
        data.write(MAGIC.toByteArray(StandardCharsets.US_ASCII))
        data.writeInt(VERSION)
        data.writeInt(items.size)
        items.forEach { item ->
            data.writeArchiveString(item.name)
            data.writeArchiveString(item.mime)
            data.writeLong(item.addedAt)
            data.writeBoolean(item.exifStripped)
            require(item.size >= 0) { "Invalid media size" }
            data.writeLong(item.size)
        }
        data.flush()
    }

    fun readMetadata(input: InputStream): List<VaultArchiveRecord> {
        val data = DataInputStream(input)
        val magic = ByteArray(4).also { data.readFully(it) }
        require(String(magic, StandardCharsets.US_ASCII) == MAGIC) { "Unsupported archive payload" }
        require(data.readInt() == VERSION) { "Unsupported archive payload version" }
        val count = data.readInt()
        require(count in 0..MAX_ARCHIVE_ITEMS) { "Invalid archive item count" }
        return List(count) {
            VaultArchiveRecord(
                name = data.readArchiveString(),
                mime = data.readArchiveString(),
                addedAt = data.readLong(),
                exifStripped = data.readBoolean(),
                size = data.readLong().also { require(it >= 0) { "Invalid media size" } }
            )
        }
    }

    private fun DataOutputStream.writeArchiveString(value: String) {
        val bytes = value.toByteArray(StandardCharsets.UTF_8)
        require(bytes.size <= MAX_ARCHIVE_STRING_BYTES) { "Archive metadata field is too large" }
        writeInt(bytes.size)
        write(bytes)
    }

    private fun DataInputStream.readArchiveString(): String {
        val length = readInt()
        require(length in 0..MAX_ARCHIVE_STRING_BYTES) { "Invalid archive metadata field length" }
        return String(ByteArray(length).also { readFully(it) }, StandardCharsets.UTF_8)
    }
}

internal fun decodeLegacyVaultArchive(payload: ByteArray): List<LegacyVaultArchiveItem> {
    val decoded = legacyArchiveJson.decodeFromString<LegacyVaultArchiveJson>(
        String(payload, StandardCharsets.UTF_8)
    )
    return decoded.items.map { item ->
        LegacyVaultArchiveItem(
            name = item.name,
            mime = item.mime,
            addedAt = item.addedAt ?: System.currentTimeMillis(),
            exifStripped = item.exifStripped ?: true,
            bytes = Base64.getDecoder().decode(item.dataB64)
        )
    }
}

private val legacyArchiveJson = Json { ignoreUnknownKeys = true }

@Serializable
private data class LegacyVaultArchiveJson(val items: List<LegacyVaultArchiveItemJson>)

@Serializable
private data class LegacyVaultArchiveItemJson(
    val name: String,
    val mime: String,
    val addedAt: Long? = null,
    val exifStripped: Boolean? = null,
    val dataB64: String
)
