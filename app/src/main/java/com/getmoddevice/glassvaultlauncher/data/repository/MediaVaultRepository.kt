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
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import java.util.concurrent.CancellationException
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
    private val vaultDir: File by lazy {
        File(context.filesDir, "vault_media").apply { mkdirs() }
    }
    private val indexFile: File by lazy { File(vaultDir, "vault_index.enc") }
    private val atomicIndex: AtomicFile by lazy { AtomicFile(indexFile) }
    private val intruderDir: File by lazy {
        File(context.filesDir, "intruder_logs").apply { mkdirs() }
    }

    suspend fun listMediaItems(): List<VaultMediaItem> = withContext(Dispatchers.IO) {
        if (!indexFile.exists() && !File(indexFile.path + ".bak").exists()) return@withContext emptyList()
        val key = crypto.getOrCreateKeystoreSecretKey()
        val json = atomicIndex.openRead().use { input ->
            String(crypto.decryptWithKey(input.readBytes(), key), StandardCharsets.UTF_8)
        }
        val arr = JSONArray(json)
        (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            val id = obj.getString("id")
            requireValidItemId(id)
            VaultMediaItem(
                id = id,
                originalName = obj.getString("name"),
                mimeType = obj.getString("mime"),
                sizeBytes = obj.getLong("size"),
                addedAtEpochMs = obj.getLong("addedAt"),
                exifStripped = obj.optBoolean("exifStripped", true)
            )
        }
    }

    suspend fun importFromUri(uri: Uri): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatchingSafely {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(uri) ?: "vault_${System.currentTimeMillis()}"
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to open selected document stream")

            val (cleanBytes, exifStripped) = stripExifInMemory(rawBytes, mime)
            val itemId = UUID.randomUUID().toString()
            val key = crypto.getOrCreateKeystoreSecretKey()
            val encrypted = crypto.encryptWithKey(cleanBytes, key)
            val itemFile = File(vaultDir, "$itemId.bin")
            try {
                itemFile.writeBytes(encrypted)
                val item = VaultMediaItem(
                id = itemId,
                originalName = displayName,
                mimeType = mime,
                sizeBytes = cleanBytes.size.toLong(),
                addedAtEpochMs = System.currentTimeMillis(),
                exifStripped = exifStripped
            )
                val updated = listMediaItems() + item
                saveIndex(updated)
                item
            } catch (error: Throwable) {
                itemFile.delete()
                throw error
            }
        }
    }

    /**
     * Decodes only bounded image previews in memory; large source files and unsupported formats are not decoded.
     */
    suspend fun decryptPreviewBitmap(itemId: String): Bitmap? = withContext(Dispatchers.IO) {
        val item = runCatchingSafely { listMediaItems().firstOrNull { it.id == itemId } }.getOrNull()
            ?: return@withContext null
        if (item.sizeBytes > MAX_PREVIEW_SOURCE_BYTES) return@withContext null
        val plainBytes = decryptItemBytes(itemId) ?: return@withContext null
        try {
            runCatchingSafely {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(plainBytes, 0, plainBytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    null
                } else {
                    var sampleSize = 1
                    while (bounds.outWidth / sampleSize > MAX_PREVIEW_DIMENSION ||
                        bounds.outHeight / sampleSize > MAX_PREVIEW_DIMENSION
                    ) {
                        sampleSize *= 2
                    }
                    val options = BitmapFactory.Options().apply {
                        inSampleSize = sampleSize
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    BitmapFactory.decodeByteArray(plainBytes, 0, plainBytes.size, options)
                }
            }.getOrNull()
        } finally {
            plainBytes.fill(0)
        }
    }

    suspend fun decryptItemBytes(itemId: String): ByteArray? = withContext(Dispatchers.IO) {
        requireValidItemId(itemId)
        val file = File(vaultDir, "$itemId.bin")
        if (!file.exists()) return@withContext null
        runCatchingSafely {
            val key = crypto.getOrCreateKeystoreSecretKey()
            crypto.decryptWithKey(file.readBytes(), key)
        }.getOrNull()
    }

    suspend fun deleteItem(itemId: String) = withContext(Dispatchers.IO) {
        requireValidItemId(itemId)
        val updated = listMediaItems().filterNot { it.id == itemId }
        saveIndex(updated)
        File(vaultDir, "$itemId.bin").delete()
    }

    /**
     * Exports all encrypted media items into a single passphrase-protected `.vault` container.
     */
    suspend fun exportPortableVault(destUri: Uri, passphrase: String, backupHint: String? = null): Result<Int> = withContext(Dispatchers.IO) {
        runCatchingSafely {
            require(passphrase.trim().length >= 12) { "Passphrase must be at least 12 characters or use the 24-character recovery key" }
            val items = listMediaItems()
            val root = JSONObject()
            val arr = JSONArray()
            for (item in items) {
                val plain = decryptItemBytes(item.id)
                    ?: error("Vault item could not be decrypted: ${item.originalName}")
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("name", item.originalName)
                    put("mime", item.mimeType)
                    put("addedAt", item.addedAtEpochMs)
                    put("exifStripped", item.exifStripped)
                    put("dataB64", java.util.Base64.getEncoder().encodeToString(plain))
                })
            }
            root.put("items", arr)
            if (!backupHint.isNullOrBlank()) root.put("recoveryHint", backupHint.take(160))
            val packed = crypto.packPortableVaultBlob(
                root.toString().toByteArray(StandardCharsets.UTF_8),
                passphrase
            )
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                out.write(packed)
                out.flush()
            } ?: error("Cannot write destination .vault file")
            arr.length()
        }
    }

    suspend fun importPortableVault(sourceUri: Uri, passphrase: String): Result<Int> = withContext(Dispatchers.IO) {
        runCatchingSafely {
            val blob = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                ?: error("Cannot read .vault file")
            val json = String(crypto.unpackPortableVaultBlob(blob, passphrase), StandardCharsets.UTF_8)
            val arr = JSONObject(json).getJSONArray("items")
            val key = crypto.getOrCreateKeystoreSecretKey()
            val existing = listMediaItems().toMutableList()
            val createdFiles = mutableListOf<File>()
            var importedCount = 0

            try {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val newId = UUID.randomUUID().toString()
                    val raw = java.util.Base64.getDecoder().decode(obj.getString("dataB64"))
                    val itemFile = File(vaultDir, "$newId.bin")
                    createdFiles += itemFile
                    itemFile.writeBytes(crypto.encryptWithKey(raw, key))
                    existing += VaultMediaItem(
                        id = newId,
                        originalName = obj.getString("name"),
                        mimeType = obj.getString("mime"),
                        sizeBytes = raw.size.toLong(),
                        addedAtEpochMs = obj.optLong("addedAt", System.currentTimeMillis()),
                        exifStripped = obj.optBoolean("exifStripped", true)
                    )
                    importedCount++
                }
                saveIndex(existing)
                importedCount
            } catch (error: Throwable) {
                createdFiles.forEach { it.delete() }
                throw error
            }
        }
    }

    suspend fun exportLocalRecoveryBackup(
        destUri: Uri,
        recoveryKey: String,
        contactHint: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        return@withContext exportPortableVault(
            destUri,
            recoveryKey,
            contactHint.trim()
        ).map { Unit }
    }

    fun listIntruderLogs(): List<IntruderLogEntry> {
        val files = intruderDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return emptyList()
        return files.filter { it.extension == "json" }.mapNotNull { metaFile ->
            runCatchingSafely {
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
            runCatchingSafely {
                val cleanJpeg = stripExifInMemory(snapshotJpeg, "image/jpeg").first
                val key = crypto.getOrCreateKeystoreSecretKey()
                val encrypted = crypto.encryptWithKey(cleanJpeg, key)
                val target = File(intruderDir, "$id.enc")
                val temporary = File(intruderDir, "$id.tmp")
                try {
                    temporary.writeBytes(encrypted)
                    check(temporary.renameTo(target)) { "Unable to commit encrypted intruder snapshot" }
                } catch (error: Exception) {
                    temporary.delete()
                    target.delete()
                    throw error
                }
            }
        }
        val meta = JSONObject().apply {
            put("id", id)
            put("timestamp", System.currentTimeMillis())
            put("attempts", attempts)
        }
        File(intruderDir, "$id.json").writeText(meta.toString())
    }

    /**
     * Removes EXIF containers in memory without decoding/re-encoding pixels or writing plaintext files.
     * JPEG, PNG, and WebP are supported; other formats are preserved unchanged.
     */
    private fun stripExifInMemory(bytes: ByteArray, mimeType: String): Pair<ByteArray, Boolean> =
        ExifMetadataStripper.strip(bytes, mimeType)

    private fun requireValidItemId(id: String) {
        require(id.matches(Regex("[0-9a-fA-F]{8}(-[0-9a-fA-F]{4}){3}-[0-9a-fA-F]{12}"))) {
            "Invalid vault item identifier"
        }
    }

    private fun saveIndex(items: List<VaultMediaItem>) {
        val arr = JSONArray()
        items.forEach { item ->
            arr.put(JSONObject().apply {
                put("id", item.id)
                put("name", item.originalName)
                put("mime", item.mimeType)
                put("size", item.sizeBytes)
                put("addedAt", item.addedAtEpochMs)
                put("exifStripped", item.exifStripped)
            })
        }
        val key = crypto.getOrCreateKeystoreSecretKey()
        val encrypted = crypto.encryptWithKey(arr.toString().toByteArray(StandardCharsets.UTF_8), key)
        val stream = atomicIndex.startWrite()
        try {
            stream.write(encrypted)
            stream.fd.sync()
            atomicIndex.finishWrite(stream)
        } catch (error: Throwable) {
            atomicIndex.failWrite(stream)
            throw error
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }
}

private const val MAX_PREVIEW_SOURCE_BYTES = 32L * 1024L * 1024L
private const val MAX_PREVIEW_DIMENSION = 2048

private inline fun <T> runCatchingSafely(block: () -> T): Result<T> =
    try {
        Result.success(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        Result.failure(error)
    }
