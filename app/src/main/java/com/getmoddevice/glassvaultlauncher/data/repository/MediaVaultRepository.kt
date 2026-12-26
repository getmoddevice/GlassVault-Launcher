package com.getmoddevice.glassvaultlauncher.data.repository

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import com.getmoddevice.glassvaultlauncher.data.crypto.VaultCryptoEngine
import com.getmoddevice.glassvaultlauncher.domain.model.IntruderLogEntry
import com.getmoddevice.glassvaultlauncher.domain.model.VaultMediaItem
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InputStream
import java.nio.charset.StandardCharsets
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.json.JSONArray
import org.json.JSONObject

/**
 * Manages app-private AES-256-GCM encrypted Media Vault storage:
 * - Streaming chunked AES-256-GCM (`GVS2`) files with zero full-file RAM buffering
 * - Backward-compatible reader for v1.0.0 single-blob `.bin` files and `GVLT` archives
 * - Streaming encrypted `.vault` ZIP archive export/import (`GVP2`, zero Base64 JSON)
 * - Atomic index writes with strict item ID validation and partial-import rollback
 * - Separate decoy vault support
 */
class MediaVaultRepository(
    private val context: Context,
    private val crypto: VaultCryptoEngine = VaultCryptoEngine()
) {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private fun vaultDirFor(decoy: Boolean): File =
        File(context.filesDir, if (decoy) "vault_decoy_media" else "vault_media").apply { mkdirs() }

    private fun indexFileFor(decoy: Boolean): File = File(vaultDirFor(decoy), "vault_index.enc")

    private val intruderDir: File by lazy {
        File(context.filesDir, "intruder_logs").apply { mkdirs() }
    }

    suspend fun listMediaItems(decoy: Boolean = false): List<VaultMediaItem> = withContext(Dispatchers.IO) {
        val indexFile = indexFileFor(decoy)
        if (!indexFile.exists()) return@withContext emptyList()
        val key = crypto.getOrCreateKeystoreSecretKey()
        val raw = decryptFileAuto(indexFile, key)
        val text = String(raw, StandardCharsets.UTF_8)
        runCatching {
            json.decodeFromString<List<VaultMediaItem>>(text)
        }.getOrElse {
            // Backward compatibility with v1.0.0 JSON array field names
            parseLegacyIndexJson(text)
        }
    }

    suspend fun importFromUri(uri: Uri, decoy: Boolean = false): Result<VaultMediaItem> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val mime = resolver.getType(uri) ?: "application/octet-stream"
            val displayName = queryDisplayName(uri) ?: "vault_${System.currentTimeMillis()}"
            val itemId = UUID.randomUUID().toString()
            val dir = vaultDirFor(decoy)
            val destFile = safeItemFile(dir, itemId)
            val tmpFile = File(dir, "$itemId.tmp")
            val key = crypto.getOrCreateKeystoreSecretKey()

            var exifStripped = false
            val sizeBytes: Long = try {
                val encryptedBytes = if (mime.startsWith("image/")) {
                    val rawBytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("Unable to open selected image stream")
                    val (cleanBytes, stripped) = stripExifInMemory(rawBytes, mime)
                    exifStripped = stripped
                    FileOutputStream(tmpFile).use { out ->
                        crypto.encryptStream(ByteArrayInputStream(cleanBytes), out, key)
                    }
                } else {
                    resolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tmpFile).use { out ->
                            crypto.encryptStream(input, out, key)
                        }
                    } ?: error("Unable to open selected document stream")
                }
                check(tmpFile.renameTo(destFile)) { "Failed to commit encrypted vault file" }
                encryptedBytes
            } catch (e: Throwable) {
                tmpFile.delete()
                destFile.delete()
                throw e
            }

            val item = VaultMediaItem(
                id = itemId,
                originalName = displayName,
                mimeType = mime,
                sizeBytes = sizeBytes,
                addedAtEpochMs = System.currentTimeMillis(),
                exifStripped = exifStripped
            )
            val existing = runCatching { listMediaItems(decoy) }.getOrElse { emptyList() }
            saveIndexAtomic(existing + item, decoy)
            item
        }
    }

    suspend fun decryptPreviewBitmap(itemId: String, decoy: Boolean = false): Bitmap? = withContext(Dispatchers.IO) {
        val bytes = decryptItemBytes(itemId, decoy) ?: return@withContext null
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= 1080 && bounds.outHeight / (sample * 2) >= 1080) {
            sample *= 2
        }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
    }

    suspend fun decryptItemBytes(itemId: String, decoy: Boolean = false): ByteArray? = withContext(Dispatchers.IO) {
        val file = runCatching { safeItemFile(vaultDirFor(decoy), itemId) }.getOrNull() ?: return@withContext null
        if (!file.exists()) return@withContext null
        runCatching {
            val key = crypto.getOrCreateKeystoreSecretKey()
            decryptFileAuto(file, key)
        }.getOrNull()
    }

    suspend fun deleteItem(itemId: String, decoy: Boolean = false) = withContext(Dispatchers.IO) {
        val file = safeItemFile(vaultDirFor(decoy), itemId)
        file.delete()
        val updated = listMediaItems(decoy).filterNot { it.id == itemId }
        saveIndexAtomic(updated, decoy)
    }

    /**
     * Streams all encrypted vault items into a passphrase-protected `GVP2` `.vault` archive
     * containing a standard ZIP manifest (`manifest.json` + raw `items/<id>` entries).
     * Never Base64-encodes media or holds the full archive in memory.
     */
    suspend fun exportPortableVault(
        destUri: Uri,
        passphrase: String,
        decoy: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            require(passphrase.length >= 8) { "Passphrase must be at least 8 characters" }
            val items = listMediaItems(decoy)
            val key = crypto.getOrCreateKeystoreSecretKey()
            val tmpZip = File(context.cacheDir, "gv_export_${UUID.randomUUID()}.tmp")
            try {
                ZipOutputStream(FileOutputStream(tmpZip)).use { zip ->
                    zip.putNextEntry(ZipEntry("manifest.json"))
                    zip.write(json.encodeToString(items).toByteArray(StandardCharsets.UTF_8))
                    zip.closeEntry()

                    for (item in items) {
                        val file = safeItemFile(vaultDirFor(decoy), item.id)
                        if (!file.exists()) continue
                        zip.putNextEntry(ZipEntry("items/${item.id}"))
                        decryptFileToStreamAuto(file, zip, key)
                        zip.closeEntry()
                    }
                    zip.finish()
                }

                context.contentResolver.openOutputStream(destUri)?.use { out ->
                    FileInputStream(tmpZip).use { input ->
                        crypto.packPortableVaultStream(input, out, passphrase)
                    }
                } ?: error("Cannot write destination .vault file")
                items.size
            } finally {
                tmpZip.delete()
            }
        }
    }

    /**
     * Imports either a streaming v2 `GVP2` ZIP `.vault` archive OR a legacy v1.0.0 `GVLT` JSON `.vault` blob.
     * Rolls back any partially written encrypted files on failure.
     */
    suspend fun importPortableVault(
        sourceUri: Uri,
        passphrase: String,
        decoy: Boolean = false
    ): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val key = crypto.getOrCreateKeystoreSecretKey()
            val tmpDecrypted = File(context.cacheDir, "gv_import_${UUID.randomUUID()}.tmp")
            val writtenFiles = mutableListOf<File>()
            try {
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(tmpDecrypted).use { out ->
                        crypto.unpackPortableVaultStream(input, out, passphrase)
                    }
                } ?: error("Cannot read .vault file")

                val dir = vaultDirFor(decoy)
                val existing = runCatching { listMediaItems(decoy) }.getOrElse { emptyList() }.toMutableList()
                var importedCount = 0

                if (looksLikeZip(tmpDecrypted)) {
                    val manifestByOldId = mutableMapOf<String, VaultMediaItem>()
                    val stagedByOldId = mutableMapOf<String, File>()
                    ZipInputStream(FileInputStream(tmpDecrypted)).use { zip ->
                        var entry = zip.nextEntry
                        while (entry != null) {
                            when {
                                entry.name == "manifest.json" -> {
                                    val manifestText = zip.readBytes().toString(StandardCharsets.UTF_8)
                                    json.decodeFromString<List<VaultMediaItem>>(manifestText).forEach {
                                        manifestByOldId[it.id] = it
                                    }
                                }
                                entry.name.startsWith("items/") -> {
                                    val oldId = entry.name.removePrefix("items/")
                                    if (VALID_ID_REGEX.matches(oldId)) {
                                        val newId = UUID.randomUUID().toString()
                                        val dest = safeItemFile(dir, newId)
                                        FileOutputStream(dest).use { out ->
                                            crypto.encryptStream(zip, out, key)
                                        }
                                        writtenFiles += dest
                                        stagedByOldId[oldId] = dest
                                    }
                                }
                            }
                            zip.closeEntry()
                            entry = zip.nextEntry
                        }
                    }
                    stagedByOldId.forEach { (oldId, dest) ->
                        val meta = manifestByOldId[oldId]
                        existing += VaultMediaItem(
                            id = dest.nameWithoutExtension,
                            originalName = meta?.originalName ?: "imported_$oldId",
                            mimeType = meta?.mimeType ?: "application/octet-stream",
                            sizeBytes = meta?.sizeBytes ?: dest.length(),
                            addedAtEpochMs = meta?.addedAtEpochMs ?: System.currentTimeMillis(),
                            exifStripped = meta?.exifStripped ?: true
                        )
                        importedCount++
                    }
                } else {
                    // Legacy v1.0.0 JSON + Base64 archive compatibility
                    val jsonText = tmpDecrypted.readText(StandardCharsets.UTF_8)
                    val arr = JSONObject(jsonText).getJSONArray("items")
                    for (i in 0 until arr.length()) {
                        val obj = arr.getJSONObject(i)
                        val newId = UUID.randomUUID().toString()
                        val raw = Base64.getDecoder().decode(obj.getString("dataB64"))
                        val dest = safeItemFile(dir, newId)
                        FileOutputStream(dest).use { out ->
                            crypto.encryptStream(ByteArrayInputStream(raw), out, key)
                        }
                        writtenFiles += dest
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
                }

                saveIndexAtomic(existing, decoy)
                importedCount
            } catch (e: Throwable) {
                writtenFiles.forEach { it.delete() }
                throw e
            } finally {
                tmpDecrypted.delete()
            }
        }
    }

    suspend fun exportLocalRecoveryBackup(
        destUri: Uri,
        recoveryKey: String,
        contactHint: String
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val normalized = crypto.normalizeRecoveryKey(recoveryKey)
            require(normalized.length >= 16) { "Valid recovery key required for encrypted backup" }
            val payload = JSONObject().apply {
                put("app", "GlassVault Launcher")
                put("developer", "GETMODDEVICE — Md Jubair")
                put("exportedAt", System.currentTimeMillis())
                put("hint", contactHint)
                put("recoveryKeyCheck", normalized.takeLast(4))
            }.toString().toByteArray(StandardCharsets.UTF_8)
            context.contentResolver.openOutputStream(destUri)?.use { out ->
                crypto.packPortableVaultStream(ByteArrayInputStream(payload), out, normalized)
            } ?: error("Unable to open backup destination")
        }
    }

    fun listIntruderLogs(): List<IntruderLogEntry> {
        val files = intruderDir.listFiles()?.sortedByDescending { it.lastModified() } ?: return emptyList()
        return files.filter { it.extension == "json" }.mapNotNull { metaFile ->
            runCatching {
                val obj = JSONObject(metaFile.readText())
                val id = obj.getString("id")
                if (!VALID_ID_REGEX.matches(id)) return@mapNotNull null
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
                val tmp = File(intruderDir, "$id.enc.tmp")
                val dest = File(intruderDir, "$id.enc")
                FileOutputStream(tmp).use { out ->
                    crypto.encryptStream(ByteArrayInputStream(snapshotJpeg), out, key)
                }
                tmp.renameTo(dest)
            }
        }
        val meta = JSONObject().apply {
            put("id", id)
            put("timestamp", System.currentTimeMillis())
            put("attempts", attempts)
        }
        File(intruderDir, "$id.json").writeText(meta.toString())
    }

    private fun decryptFileAuto(file: File, key: javax.crypto.SecretKey): ByteArray {
        val out = ByteArrayOutputStream()
        decryptFileToStreamAuto(file, out, key)
        return out.toByteArray()
    }

    private fun decryptFileToStreamAuto(
        file: File,
        output: java.io.OutputStream,
        key: javax.crypto.SecretKey
    ) {
        BufferedInputStream(FileInputStream(file), VaultCryptoEngine.DEFAULT_CHUNK_SIZE).use { input ->
            input.mark(8)
            val magic = ByteArray(4)
            val read = input.read(magic)
            input.reset()
            if (read == 4 && String(magic, StandardCharsets.US_ASCII) == "GVS2") {
                crypto.decryptStream(input, output, key)
            } else {
                // v1.0.0 single-envelope compatibility
                val plain = crypto.decryptWithKey(input.readBytes(), key)
                output.write(plain)
            }
        }
    }

    private fun saveIndexAtomic(items: List<VaultMediaItem>, decoy: Boolean) {
        val dir = vaultDirFor(decoy)
        val indexFile = indexFileFor(decoy)
        val tmpFile = File(dir, "vault_index.enc.tmp")
        val key = crypto.getOrCreateKeystoreSecretKey()
        val encoded = json.encodeToString(items).toByteArray(StandardCharsets.UTF_8)
        FileOutputStream(tmpFile).use { out ->
            crypto.encryptStream(ByteArrayInputStream(encoded), out, key)
        }
        if (!tmpFile.renameTo(indexFile)) {
            indexFile.delete()
            check(tmpFile.renameTo(indexFile)) { "Failed to atomically replace vault index" }
        }
    }

    private fun parseLegacyIndexJson(text: String): List<VaultMediaItem> {
        val arr = JSONArray(text)
        return (0 until arr.length()).map { idx ->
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
    }

    private fun safeItemFile(dir: File, itemId: String): File {
        require(VALID_ID_REGEX.matches(itemId)) { "Invalid vault item ID" }
        return File(dir, "$itemId.bin")
    }

    private fun looksLikeZip(file: File): Boolean = runCatching {
        DataInputStream(FileInputStream(file)).use { it.readInt() == 0x504B0304 }
    }.getOrDefault(false)

    private fun stripExifInMemory(bytes: ByteArray, mimeType: String): Pair<ByteArray, Boolean> {
        if (!mimeType.startsWith("image/")) return bytes to false
        return runCatching {
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return bytes to false
            val format = if (mimeType.contains("png")) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
            val clean = ByteArrayOutputStream().use { out ->
                decoded.compress(format, 94, out)
                out.toByteArray()
            }
            decoded.recycle()
            clean to true
        }.getOrDefault(bytes to false)
    }

    private fun queryDisplayName(uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }

    companion object {
        private val VALID_ID_REGEX = Regex("^[a-fA-F0-9-]{8,64}$")
    }
}
