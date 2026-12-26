package com.getmoddevice.glassvaultlauncher.data.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.getmoddevice.glassvaultlauncher.domain.model.AppFolder

/**
 * Lightweight local SQLite database for launcher folders, recent app launches,
 * and indexed metadata without heavy annotation-processor build overhead.
 */
class LauncherLocalDatabase(context: Context) : SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS folders (
                id TEXT PRIMARY KEY NOT NULL,
                name TEXT NOT NULL,
                sort_order INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS folder_items (
                folder_id TEXT NOT NULL,
                package_name TEXT NOT NULL,
                PRIMARY KEY (folder_id, package_name)
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recent_launches (
                package_name TEXT PRIMARY KEY NOT NULL,
                last_launched_ms INTEGER NOT NULL,
                launch_count INTEGER NOT NULL DEFAULT 1
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_recent_time ON recent_launches(last_launched_ms DESC)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onCreate(db)
    }

    fun recordLaunch(packageName: String, timestampMs: Long = System.currentTimeMillis()) {
        val db = writableDatabase
        val cursor = db.rawQuery(
            "SELECT launch_count FROM recent_launches WHERE package_name = ?",
            arrayOf(packageName)
        )
        val nextCount = cursor.use { if (it.moveToFirst()) it.getInt(0) + 1 else 1 }
        val values = ContentValues().apply {
            put("package_name", packageName)
            put("last_launched_ms", timestampMs)
            put("launch_count", nextCount)
        }
        db.insertWithOnConflict("recent_launches", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun loadRecentPackages(limit: Int = 12): List<String> {
        val list = mutableListOf<String>()
        readableDatabase.rawQuery(
            "SELECT package_name FROM recent_launches ORDER BY last_launched_ms DESC LIMIT ?",
            arrayOf(limit.toString())
        ).use { c ->
            while (c.moveToNext()) list += c.getString(0)
        }
        return list
    }

    fun syncFolders(folders: List<AppFolder>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete("folder_items", null, null)
            db.delete("folders", null, null)
            folders.forEachIndexed { idx, folder ->
                val fv = ContentValues().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("sort_order", idx)
                }
                db.insert("folders", null, fv)
                folder.packageNames.distinct().forEach { pkg ->
                    val iv = ContentValues().apply {
                        put("folder_id", folder.id)
                        put("package_name", pkg)
                    }
                    db.insert("folder_items", null, iv)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun loadFolders(): List<AppFolder> {
        val db = readableDatabase
        return db.rawQuery("SELECT id, name FROM folders ORDER BY sort_order ASC", null).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    val id = cursor.getString(0)
                    add(
                        AppFolder(
                            id = id,
                            name = cursor.getString(1),
                            packageNames = loadPackageNames(db, id)
                        )
                    )
                }
            }
        }
    }

    private fun loadPackageNames(db: SQLiteDatabase, folderId: String): List<String> = db.rawQuery(
        "SELECT package_name FROM folder_items WHERE folder_id = ?",
        arrayOf(folderId)
    ).use { cursor ->
        buildList {
            while (cursor.moveToNext()) add(cursor.getString(0))
        }
    }

    companion object {
        private const val DB_NAME = "glassvault_launcher.db"
        private const val DB_VERSION = 1
    }
}
