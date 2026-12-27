package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.AtomicFile
import androidx.exifinterface.media.ExifInterface
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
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

    suspend fun listMediaItemsResult(decoy: Boolean = false): Result<List<VaultMediaItem>> =
        withContext(Dispatchers.IO) {
            val index = indexFile(decoy)
            if (!index.exists()) return@withContext Result.success(emptyList())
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
                        exifStripped = obj.optBoolean("exifStripped", false)
                    )
                }
            }
        }

    suspend fun listMediaItems(decoy: Boolean = false): List<VaultMediaItem> =
        listMediaItemsResult(decoy).getOrDefault(emptyList())

    suspend fun importFromUri(uri: Uri, decoy: Boolean = false): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val existing = listMediaItemsResult(decoy).getOrThrow()
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(uri) ?: "vault_${System.currentTimeMillis()}"
            val itemId = UUID.randomUUID().toString()
            val destination = File(vaultDir(decoy), "$itemId.bin")
            var indexed = false
            try {
                val key = crypto.getOrCreateKeystoreSecretKey()
                val (sizeBytes, exifStripped, storedMime) = if (mime.startsWith("image/")) {
                    encryptImageWithoutMetadata(uri, mime, destination, key)
                } else {
                    val size = resolver.openInputStream(uri)?.use { input ->
                        destination.outputStream().use { output -> crypto.encryptStream(input, output, key) }
                    } ?: error("Unable to open selected document stream")
                    Triple(size, false, mime)
                }

                val item = VaultMediaItem(
                    id = itemId,
                    originalName = displayName,
                    mimeType = storedMime,
                    sizeBytes = sizeBytes,
                    addedAtEpochMs = System.currentTimeMillis(),
                    exifStripped = exifStripped
                )
                saveIndex(existing + item, decoy)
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
        val current = listMediaItemsResult(decoy).getOrThrow()
        mediaFile(itemId, decoy).delete()
        val updated = current.filterNot { it.id == itemId }
        saveIndex(updated, decoy)
    }

    /**
     * Exports all encrypted media items into a single passphrase-protected `.vault` container.
     */
    suspend fun exportPortableVault(destUri: Uri, passphrase: String, decoy: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                require(passphrase.length >= MIN_EXPORT_PASSPHRASE_LENGTH) {
                    "Passphrase must be at least $MIN_EXPORT_PASSPHRASE_LENGTH characters"
                }
                val items = listMediaItemsResult(decoy).getOrThrow().filter { mediaFile(it.id, decoy).isFile }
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
        val records = items.map { item ->
            VaultArchiveRecord(
                name = item.originalName,
                mime = item.mimeType,
                addedAt = item.addedAtEpochMs,
                exifStripped = item.exifStripped,
                size = item.sizeBytes
            )
        }
        VaultArchivePayloadCodec.writeMetadata(output, records)
        items.forEach { item ->
            val copied = mediaFile(item.id, decoy).inputStream().buffered().use { encrypted ->
                decryptStoredMedia(encrypted, output, crypto.getOrCreateKeystoreSecretKey())
            }
            check(copied == item.sizeBytes) { "Vault media size does not match its index" }
        }
        output.flush()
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
                    val metadata = VaultArchivePayloadCodec.readMetadata(data)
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
            val existing = listMediaItemsResult(decoy).getOrThrow().toMutableList()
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
        val legacyPlaintext = plaintext.toByteArray()
        val items = try {
            decodeLegacyVaultArchive(legacyPlaintext)
        } finally {
            legacyPlaintext.fill(0)
            plaintext.reset()
        }
        val key = crypto.getOrCreateKeystoreSecretKey()
        val createdFiles = mutableListOf<File>()
        var indexed = false
        try {
            val existing = listMediaItemsResult(decoy).getOrThrow().toMutableList()
            items.forEach { item ->
                existing += encryptLegacyArchiveItem(item, decoy, key, createdFiles)
            }
            saveIndex(existing, decoy)
            indexed = true
            return items.size
        } finally {
            if (!indexed) createdFiles.forEach { it.delete() }
        }
    }

    private fun encryptLegacyArchiveItem(
        item: LegacyVaultArchiveItem,
        decoy: Boolean,
        key: javax.crypto.SecretKey,
        createdFiles: MutableList<File>
    ): VaultMediaItem {
        val id = UUID.randomUUID().toString()
        val file = mediaFile(id, decoy)
        createdFiles += file
        val mediaSize = item.bytes.size.toLong()
        try {
            file.outputStream().use { encrypted ->
                crypto.encryptStream(ByteArrayInputStream(item.bytes), encrypted, key)
            }
        } finally {
            item.bytes.fill(0)
        }
        return VaultMediaItem(
            id = id,
            originalName = item.name,
            mimeType = item.mime,
            sizeBytes = mediaSize,
            addedAtEpochMs = item.addedAt,
            exifStripped = item.exifStripped
        )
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
    ): Triple<Long, Boolean, String> {
        val isPassthrough = mime.equals("image/gif", ignoreCase = true) ||
            mime.equals("image/svg+xml", ignoreCase = true)
        val decoded = if (isPassthrough) {
            null
        } else {
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
        }
        return if (decoded == null) {
            val size = context.contentResolver.openInputStream(uri)?.use { input ->
                destination.outputStream().use { output -> crypto.encryptStream(input, output, key) }
            } ?: error("Unable to open selected image stream")
            Triple(size, false, mime)
        } else {
            reencodeAndEncryptBitmap(uri, mime, decoded, destination, key)
        }
    }

    private fun reencodeAndEncryptBitmap(
        uri: Uri,
        mime: String,
        decoded: Bitmap,
        destination: File,
        key: javax.crypto.SecretKey
    ): Triple<Long, Boolean, String> {
        val orientation = readExifOrientation(uri)
        val bitmap = applyExifOrientation(decoded, orientation)
        val (format, outMime) = resolveImageFormat(mime)
        return try {
            val size = FileOutputStream(destination).use { encrypted ->
                withProducerInputStream(
                    producer = { compressed ->
                        check(bitmap.compress(format, 94, compressed)) { "Could not sanitize image metadata" }
                    },
                    consumer = { image -> crypto.encryptStream(image, encrypted, key) }
                )
            }
            Triple(size, true, outMime)
        } finally {
            if (bitmap !== decoded) decoded.recycle()
            bitmap.recycle()
        }
    }

    private fun readExifOrientation(uri: Uri): Int = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            ExifInterface(stream).getAttributeInt(
                ExifInterface.TAG_ORIENTATION,
                ExifInterface.ORIENTATION_NORMAL
            )
        }
    }.getOrNull() ?: ExifInterface.ORIENTATION_NORMAL

    private fun resolveImageFormat(mime: String): Pair<Bitmap.CompressFormat, String> = when {
        mime.contains("png", ignoreCase = true) -> Bitmap.CompressFormat.PNG to "image/png"
        mime.contains("webp", ignoreCase = true) -> webpCompressFormat() to "image/webp"
        else -> Bitmap.CompressFormat.JPEG to "image/jpeg"
    }

    private fun webpCompressFormat(): Bitmap.CompressFormat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Bitmap.CompressFormat.WEBP_LOSSY
    } else {
        @Suppress("DEPRECATION")
        Bitmap.CompressFormat.WEBP
    }

    private fun applyExifOrientation(source: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.setRotate(-90f)
            else -> return source
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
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
        const val PORTABLE_STREAM_MAGIC = "GVP2"
        const val STREAM_MEDIA_MAGIC = "GVS2"
        const val MIN_EXPORT_PASSPHRASE_LENGTH = 10
    }
}
