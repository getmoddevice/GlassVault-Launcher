package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import androidx.exifinterface.media.ExifInterface
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.util.UUID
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
    private val intruderDir: File by lazy {
        File(context.filesDir, "intruder_logs").apply { mkdirs() }
    }

    suspend fun listMediaItems(decoy: Boolean = false): List<VaultMediaItem> = withContext(Dispatchers.IO) {
        val index = indexFile(decoy)
        if (!index.exists()) return@withContext emptyList()
        runCatching {
            val key = crypto.getOrCreateKeystoreSecretKey()
            val json = String(crypto.decryptWithKey(index.readBytes(), key), StandardCharsets.UTF_8)
            val arr = JSONArray(json)
            (0 until arr.length()).map { idx ->
                val obj = arr.getJSONObject(idx)
                VaultMediaItem(
                    id = obj.getString("id"),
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
            val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: error("Unable to open selected document stream")

            val (cleanBytes, exifStripped) = stripExifInMemory(rawBytes, mime)
            val itemId = UUID.randomUUID().toString()
            val key = crypto.getOrCreateKeystoreSecretKey()
            val encrypted = crypto.encryptWithKey(cleanBytes, key)
            File(vaultDir(decoy), "$itemId.bin").writeBytes(encrypted)

            val item = VaultMediaItem(
                id = itemId,
                originalName = displayName,
                mimeType = mime,
                sizeBytes = cleanBytes.size.toLong(),
                addedAtEpochMs = System.currentTimeMillis(),
                exifStripped = exifStripped
            )
            val updated = listMediaItems(decoy) + item
            saveIndex(updated, decoy)
            item
        }
    }

    /**
     * Decrypts a vaulted item strictly into an in-memory Bitmap without writing temp files to disk.
     */
    suspend fun decryptPreviewBitmap(itemId: String, decoy: Boolean = false): Bitmap? = withContext(Dispatchers.IO) {
        val plainBytes = decryptItemBytes(itemId, decoy) ?: return@withContext null
        BitmapFactory.decodeStream(ByteArrayInputStream(plainBytes))
    }

    suspend fun decryptItemBytes(itemId: String, decoy: Boolean = false): ByteArray? = withContext(Dispatchers.IO) {
        val file = File(vaultDir(decoy), "$itemId.bin")
        if (!file.exists()) return@withContext null
        runCatching {
            val key = crypto.getOrCreateKeystoreSecretKey()
            crypto.decryptWithKey(file.readBytes(), key)
        }.getOrNull()
    }

    suspend fun deleteItem(itemId: String, decoy: Boolean = false) = withContext(Dispatchers.IO) {
        File(vaultDir(decoy), "$itemId.bin").delete()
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
                val items = listMediaItems(decoy)
                val root = JSONObject()
                val arr = JSONArray()
                for (item in items) {
                    val plain = decryptItemBytes(item.id) ?: continue
                    arr.put(
                        JSONObject().apply {
                            put("id", item.id)
                            put("name", item.originalName)
                            put("mime", item.mimeType)
                            put("addedAt", item.addedAtEpochMs)
                            put("exifStripped", item.exifStripped)
                            put("dataB64", java.util.Base64.getEncoder().encodeToString(plain))
                        }
                    )
                }
                root.put("items", arr)
                val packed = crypto.packPortableVaultBlob(
                    root.toString().toByteArray(StandardCharsets.UTF_8),
                    passphrase
                )
                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    out.write(packed)
                    out.flush()
                } ?: error("Cannot write destination .vault file")
                items.size
            }
        }

    suspend fun importPortableVault(sourceUri: Uri, passphrase: String, decoy: Boolean = false): Result<Int> =
        withContext(Dispatchers.IO) {
            runCatching {
                val blob = context.contentResolver.openInputStream(sourceUri)?.use { it.readBytes() }
                    ?: error("Cannot read .vault file")
                val json = String(crypto.unpackPortableVaultBlob(blob, passphrase), StandardCharsets.UTF_8)
                val arr = JSONObject(json).getJSONArray("items")
                val key = crypto.getOrCreateKeystoreSecretKey()
                val existing = listMediaItems(decoy).toMutableList()
                var importedCount = 0

                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val newId = UUID.randomUUID().toString()
                    val raw = java.util.Base64.getDecoder().decode(obj.getString("dataB64"))
                    File(vaultDir(decoy), "$newId.bin").writeBytes(crypto.encryptWithKey(raw, key))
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
                saveIndex(existing, decoy)
                importedCount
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

    /**
     * Strips EXIF metadata in memory without writing temporary plaintext files.
     * Re-encodes JPEG/PNG/WebP images cleanly via BitmapFactory + Bitmap.compress so GPS/camera tags are removed.
     */
    private fun stripExifInMemory(bytes: ByteArray, mimeType: String): Pair<ByteArray, Boolean> {
        if (!mimeType.startsWith("image/")) return bytes to false
        return runCatching {
            val exif = ExifInterface(ByteArrayInputStream(bytes))
            val hadExif = exif.getAttribute(ExifInterface.TAG_DATETIME) != null ||
                exif.getAttribute(ExifInterface.TAG_GPS_LATITUDE) != null ||
                exif.getAttribute(ExifInterface.TAG_MAKE) != null

            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes to hadExif
            val format = if (mimeType.contains("png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val clean = ByteArrayOutputStream().use { out ->
                decoded.compress(format, 94, out)
                out.toByteArray()
            }
            decoded.recycle()
            clean to true
        }.getOrDefault(bytes to false)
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
        indexFile(decoy).writeBytes(
            crypto.encryptWithKey(arr.toString().toByteArray(StandardCharsets.UTF_8), key)
        )
    }

    private fun queryDisplayName(uri: Uri): String? {
        return context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    }
}
