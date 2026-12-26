package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.AtomicFile
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.EOFException
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.OutputStream
import java.io.PipedInputStream
import java.io.PipedOutputStream
import java.nio.charset.StandardCharsets
import java.util.UUID
import java.util.concurrent.FutureTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages app-private AES-256-GCM encrypted Media Vault storage, EXIF metadata stripping,
 * streaming in-memory decryption (zero unencrypted temp files), and portable .vault exports.
 */
class MediaVaultRepository(
    private val context: Context,
    private val crypto: VaultCryptoEngine = VaultCryptoEngine()
) {
    private fun vaultDir(decoy: Boolean): File =
        File(context.filesDir, if (decoy) "vault_media/decoy" else "vault_media").apply { mkdirs() }

    private fun indexFile(decoy: Boolean): File = File(vaultDir(decoy), "vault_index.enc")
    private fun mediaFile(id: String, decoy: Boolean): File {
        requireValidMediaId(id)
        return File(vaultDir(decoy), "$id.bin")
    }

    private fun requireValidMediaId(id: String): String {
        val canonicalId = runCatching { UUID.fromString(id).toString() }.getOrNull()
        require(canonicalId == id) { "Invalid vault media ID" }
        return id
    }
    private val intruderDir: File by lazy {
        File(context.filesDir, "intruder_logs").apply { mkdirs() }
    }

    suspend fun listMediaItems(decoy: Boolean = false): List<VaultMediaItem> = withContext(Dispatchers.IO) {
        val index = indexFile(decoy)
        runCatching {
            val encryptedIndex = AtomicFile(index).openRead().use { it.readBytes() }
            val plaintext = try {
                crypto.decryptWithKey(encryptedIndex, crypto.getOrCreateKeystoreSecretKey())
            } finally {
                encryptedIndex.fill(0)
            }
            val json = String(plaintext, StandardCharsets.UTF_8)
            plaintext.fill(0)
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                VaultMediaItem(
                    id = requireValidMediaId(obj.getString("id")),
                    originalName = obj.getString("name"),
                    mimeType = obj.getString("mime"),
                    sizeBytes = obj.getLong("size"),
                    addedAtEpochMs = obj.getLong("addedAt"),
                    exifStripped = obj.optBoolean("exifStripped", true)
                )
            }
        }.getOrDefault(emptyList())
    }

    suspend fun importFromUri(uri: Uri, decoy: Boolean = false): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(uri) ?: "vault_${System.currentTimeMillis()}"
            val itemId = UUID.randomUUID().toString()
            val destination = File(vaultDir(decoy), "$itemId.bin")
            var indexed = false
            try {
                val key = crypto.getOrCreateKeystoreSecretKey()
                val (sizeBytes, exifStripped) = if (mime.startsWith("image/")) {
                    encryptImageWithoutMetadata(uri, mime, destination, key)
                } else {
                    val size = resolver.openInputStream(uri)?.use { input ->
                        destination.outputStream().use { output -> crypto.encryptStream(input, output, key) }
                    } ?: error("Unable to open selected document stream")
                    size to false
                }

                val item = VaultMediaItem(
                    id = itemId,
                    originalName = displayName,
                    mimeType = mime,
                    sizeBytes = sizeBytes,
                    addedAtEpochMs = System.currentTimeMillis(),
                    exifStripped = exifStripped
                )
                saveIndex(listMediaItems(decoy) + item, decoy)
                indexed = true
                item
            } finally {
                if (!indexed) destination.delete()
            }
        }
    }

    /**
     * Decrypts a vaulted item strictly into an in-memory Bitmap without writing temp files to disk.
     */
    suspend fun decryptPreviewBitmap(itemId: String, decoy: Boolean = false): Bitmap? = withContext(Dispatchers.IO) {
        val file = mediaFile(itemId, decoy)
        if (!file.exists()) return@withContext null
        runCatching {
            val key = crypto.getOrCreateKeystoreSecretKey()
            withProducerInputStream(
                producer = { plaintext ->
                    file.inputStream().use { encrypted -> decryptStoredMedia(encrypted, plaintext, key) }
                },
                consumer = { plaintext ->
                    val bitmap = BitmapFactory.decodeStream(plaintext)
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (plaintext.read(buffer) != -1) Unit
                    bitmap
                }
            )
        }.getOrNull()
    }

    suspend fun deleteItem(itemId: String, decoy: Boolean = false) = withContext(Dispatchers.IO) {
        mediaFile(itemId, decoy).delete()
        val updated = listMediaItems(decoy).filterNot { it.id == itemId }
        saveIndex(updated, decoy)
    }

    /**
     * Exports all encrypted media items into a single passphrase-protected `.vault` container.
     */
    suspend fun exportPortableVault(destUri: Uri, passphrase: String, decoy: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(passphrase.length >= 4) { "Passphrase must be at least 4 characters" }
                val items = listMediaItems(decoy).filter { mediaFile(it.id, decoy).isFile }
                require(items.size <= MAX_ARCHIVE_ITEMS) { "Too many media items to export" }
                val destination = context.contentResolver.openOutputStream(destUri)
                    ?: error("Cannot write destination .vault file")
                destination.use { output ->
                    withProducerInputStream(
                        producer = { archiveOutput -> writeArchiveStream(archiveOutput, items, decoy) },
                        consumer = { archiveInput -> crypto.packPortableVaultStream(archiveInput, output, passphrase) }
                    )
                }
                items.size
            }
        }

    suspend fun importPortableVault(sourceUri: Uri, passphrase: String, decoy: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val input = context.contentResolver.openInputStream(sourceUri) ?: error("Cannot read .vault file")
                input.use { source ->
                    val buffered = BufferedInputStream(source)
                    buffered.mark(4)
                    val magic = ByteArray(4)
                    DataInputStream(buffered).readFully(magic)
                    buffered.reset()
                    if (String(magic, StandardCharsets.US_ASCII) == PORTABLE_STREAM_MAGIC) {
                        importStreamingArchive(buffered, passphrase, decoy)
                    } else {
                        importLegacyArchive(buffered, passphrase, decoy)
                    }
                }
            }
        }

    private fun writeArchiveStream(output: OutputStream, items: List<VaultMediaItem>, decoy: Boolean) {
        val data = DataOutputStream(output)
        data.write(STREAM_ARCHIVE_MAGIC.toByteArray(StandardCharsets.US_ASCII))
        data.writeInt(STREAM_ARCHIVE_VERSION)
        data.writeInt(items.size)
        items.forEach { item ->
            data.writeArchiveString(item.originalName)
            data.writeArchiveString(item.mimeType)
            data.writeLong(item.addedAtEpochMs)
            data.writeBoolean(item.exifStripped)
            data.writeLong(item.sizeBytes)
        }
        items.forEach { item ->
            val copied = mediaFile(item.id, decoy).inputStream().buffered().use { encrypted ->
                decryptStoredMedia(encrypted, data, crypto.getOrCreateKeystoreSecretKey())
            }
            check(copied == item.sizeBytes) { "Vault media size does not match its index" }
        }
        data.flush()
    }

    private suspend fun importStreamingArchive(input: InputStream, passphrase: String, decoy: Boolean): Int {
        val key = crypto.getOrCreateKeystoreSecretKey()
        val createdFiles = mutableListOf<File>()
        var indexed = false
        try {
            val imported = withProducerInputStream(
                producer = { decrypted -> crypto.unpackPortableVaultStream(input, decrypted, passphrase) },
                consumer = { plaintext ->
                    val data = DataInputStream(plaintext)
                    val magic = ByteArray(4).also(data::readFully)
                    require(String(magic, StandardCharsets.US_ASCII) == STREAM_ARCHIVE_MAGIC) {
                        "Unsupported streaming archive payload"
                    }
                    require(data.readInt() == STREAM_ARCHIVE_VERSION) { "Unsupported archive payload version" }
                    val count = data.readInt()
                    require(count in 0..MAX_ARCHIVE_ITEMS) { "Invalid archive item count" }
                    val metadata = List(count) {
                        ArchiveItem(
                            name = data.readArchiveString(),
                            mime = data.readArchiveString(),
                            addedAt = data.readLong(),
                            exifStripped = data.readBoolean(),
                            size = data.readLong().also { require(it >= 0) { "Invalid media size" } }
                        )
                    }
                    val directory = vaultDir(decoy)
                    metadata.forEach { item ->
                        val id = UUID.randomUUID().toString()
                        val file = File(directory, "$id.bin")
                        createdFiles += file
                        file.outputStream().use { encrypted ->
                            val bounded = ExactLengthInputStream(data, item.size)
                            val written = crypto.encryptStream(bounded, encrypted, key)
                            check(written == item.size && bounded.remaining == 0L) {
                                "Truncated media in vault archive"
                            }
                        }
                    }
                    require(data.read() == -1) { "Unexpected trailing data in vault archive" }
                    metadata
                }
            )
            val existing = listMediaItems(decoy).toMutableList()
            imported.forEachIndexed { index, item ->
                existing += VaultMediaItem(
                    id = createdFiles[index].nameWithoutExtension,
                    originalName = item.name,
                    mimeType = item.mime,
                    sizeBytes = item.size,
                    addedAtEpochMs = item.addedAt,
                    exifStripped = item.exifStripped
                )
            }
            saveIndex(existing, decoy)
            indexed = true
            return imported.size
        } finally {
            if (!indexed) createdFiles.forEach { it.delete() }
        }
    }

    private suspend fun importLegacyArchive(input: InputStream, passphrase: String, decoy: Boolean): Int {
        val plaintext = ByteArrayOutputStream()
        crypto.unpackPortableVaultStream(input, plaintext, passphrase)
        val items = JSONObject(String(plaintext.toByteArray(), StandardCharsets.UTF_8)).getJSONArray("items")
        val key = crypto.getOrCreateKeystoreSecretKey()
        val createdFiles = mutableListOf<File>()
        var indexed = false
        try {
            val existing = listMediaItems(decoy).toMutableList()
            for (index in 0 until items.length()) {
                val obj = items.getJSONObject(index)
                val bytes = java.util.Base64.getDecoder().decode(obj.getString("dataB64"))
                val id = UUID.randomUUID().toString()
                val file = mediaFile(id, decoy)
                createdFiles += file
                file.outputStream().use { encrypted ->
                    crypto.encryptStream(ByteArrayInputStream(bytes), encrypted, key)
                }
                existing += VaultMediaItem(
                    id = id,
                    originalName = obj.getString("name"),
                    mimeType = obj.getString("mime"),
                    sizeBytes = bytes.size.toLong(),
                    addedAtEpochMs = obj.optLong("addedAt", System.currentTimeMillis()),
                    exifStripped = obj.optBoolean("exifStripped", true)
                )
            }
            saveIndex(existing, decoy)
            indexed = true
            return items.length()
        } finally {
            if (!indexed) createdFiles.forEach { it.delete() }
        }
    }

    private fun decryptStoredMedia(input: InputStream, output: OutputStream, key: javax.crypto.SecretKey): Long {
        val buffered = BufferedInputStream(input)
        buffered.mark(4)
        val header = ByteArray(4)
        val count = buffered.read(header)
        buffered.reset()
        return if (count == 4 && String(header, StandardCharsets.US_ASCII) == STREAM_MEDIA_MAGIC) {
            crypto.decryptStream(buffered, output, key)
        } else {
            crypto.decryptLegacyStream(buffered, output, key)
        }
    }

    private fun encryptImageWithoutMetadata(
        uri: Uri,
        mime: String,
        destination: File,
        key: javax.crypto.SecretKey
    ): Pair<Long, Boolean> {
        val resolver = context.contentResolver
        val bitmap = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        if (bitmap == null) {
            val size = resolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> crypto.encryptStream(input, output, key) }
            } ?: error("Unable to open selected image stream")
            return size to false
        }

        return try {
            val size = FileOutputStream(destination).use { encrypted ->
                withProducerInputStream(
                    producer = { compressed ->
                        val format = if (mime.contains("png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
                        check(bitmap.compress(format, 94, compressed)) { "Could not sanitize image metadata" }
                    },
                    consumer = { image -> crypto.encryptStream(image, encrypted, key) }
                )
            }
            size to true
        } finally {
            bitmap.recycle()
        }
    }

    private fun <T> withProducerInputStream(producer: (OutputStream) -> Unit, consumer: (InputStream) -> T): T {
        val input = PipedInputStream(64 * 1024)
        val output = PipedOutputStream(input)
        val producerTask = FutureTask { output.use(producer) }
        Thread(producerTask, "vault-stream-producer").start()
        var consumerCompleted = false
        val result = try {
            input.use { stream -> consumer(stream).also { consumerCompleted = true } }
        } finally {
            if (!consumerCompleted) producerTask.cancel(true)
        }
        producerTask.get()
        return result
    }

    private data class ArchiveItem(
        val name: String,
        val mime: String,
        val addedAt: Long,
        val exifStripped: Boolean,
        val size: Long
    )

    private class ExactLengthInputStream(input: InputStream, length: Long) : InputStream() {
        private val source = input
        var remaining: Long = length
            private set

        override fun read(): Int {
            if (remaining == 0L) return -1
            val value = source.read()
            if (value < 0) throw EOFException("Truncated media in vault archive")
            remaining--
            return value
        }

        override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
            if (remaining == 0L) return -1
            val count = source.read(buffer, offset, minOf(length.toLong(), remaining).toInt())
            if (count < 0) throw EOFException("Truncated media in vault archive")
            remaining -= count
            return count
        }
    }

    suspend fun exportLocalRecoveryBackup(destUri: Uri, recoveryKey: String, contactHint: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                val payload = JSONObject().apply {
                    put("app", "GlassVault Launcher")
                    put("developer", "GETMODDEVICE — Md Jubair")
                    put("exportedAt", System.currentTimeMillis())
                    put("hint", contactHint)
                    put("recoveryKeyCheck", crypto.normalizeRecoveryKey(recoveryKey).takeLast(4))
                }.toString().toByteArray(StandardCharsets.UTF_8)
                val packed = crypto.packPortableVaultBlob(payload, crypto.normalizeRecoveryKey(recoveryKey))
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(packed)
                    out.flush()
                } ?: error("Unable to open backup destination")
            }
        }

    fun listIntruderLogs(): List<IntruderLogEntry> {
        val files = intruderDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return emptyList()
        return files.filter { it.extension == "json" }.mapNotNull { metaFile ->
            runCatching {
                val obj = JSONObject(metaFile.readText())
                val id = obj.getString("id")
                IntruderLogEntry(
                    id = id,
                    timestampEpochMs = obj.getLong("timestamp"),
                    failedAttemptCount = obj.getInt("attempts"),
                    hasSnapshot = File(intruderDir, "$id.enc").exists()
                )
            }.getOrNull()
        }
    }

    fun recordIntruderEvent(attempts: Int, snapshotJpeg: ByteArray?) {
        val id = UUID.randomUUID().toString()
        if (snapshotJpeg != null) {
            runCatching {
                val key = crypto.getOrCreateKeystoreSecretKey()
                File(intruderDir, "$id.enc").writeBytes(crypto.encryptWithKey(snapshotJpeg, key))
            }
        }
        val meta = JSONObject().apply {
            put("id", id)
            put("timestamp", System.currentTimeMillis())
            put("attempts", attempts)
        }
        File(intruderDir, "$id.json").writeText(meta.toString())
    }

    private fun saveIndex(items: List<VaultMediaItem>, decoy: Boolean = false) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("name", item.originalName)
                    put("mime", item.mimeType)
                    put("size", item.sizeBytes)
                    put("addedAt", item.addedAtEpochMs)
                    put("exifStripped", item.exifStripped)
                }
            )
        }
        val key = crypto.getOrCreateKeystoreSecretKey()
        val plaintext = arr.toString().toByteArray(StandardCharsets.UTF_8)
        val encrypted = try {
            crypto.encryptWithKey(plaintext, key)
        } finally {
            plaintext.fill(0)
        }
        val atomicFile = AtomicFile(indexFile(decoy))
        val output = atomicFile.startWrite()
        var committed = false
        try {
            output.write(encrypted)
            atomicFile.finishWrite(output)
            committed = true
        } finally {
            try {
                if (!committed) atomicFile.failWrite(output)
            } finally {
                encrypted.fill(0)
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }

    private companion object {
        const val STREAM_ARCHIVE_MAGIC = "GVM2"
        const val PORTABLE_STREAM_MAGIC = "GVP2"
        const val STREAM_MEDIA_MAGIC = "GVS2"
        const val STREAM_ARCHIVE_VERSION = 2
        const val MAX_ARCHIVE_ITEMS = 10_000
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

private const val MAX_ARCHIVE_STRING_BYTES = 4_096
