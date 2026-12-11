package com.foliospace.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONObject

object FolioBackup {
    private const val DATABASE_ENTRY = "folio.db"
    private const val PREFERENCES_ENTRY = "preferences.json"
    private const val MAX_BACKUP_DATABASE_BYTES = 512L * 1024L * 1024L
    private const val MAX_PREFERENCES_BYTES = 16L * 1024L

    fun export(context: Context, destination: Uri) {
        val databaseFile = context.getDatabasePath("folio.db")
        val snapshotFile = File(context.cacheDir, "folio-backup-snapshot.db")
        val database = FolioDatabase.getInstance(context)
        database.openHelper.writableDatabase.query("PRAGMA wal_checkpoint(FULL)").use {
            it.moveToFirst()
        }
        database.runInTransaction {
            FileInputStream(databaseFile).use { input ->
                FileOutputStream(snapshotFile).use { output -> input.copyTo(output) }
            }
        }

        try {
            val output = context.contentResolver.openOutputStream(destination)
                ?: error("Android could not open the selected backup destination.")
            ZipOutputStream(output.buffered()).use { zip ->
                zip.putNextEntry(ZipEntry(DATABASE_ENTRY))
                FileInputStream(snapshotFile).use { it.copyTo(zip) }
                zip.closeEntry()

                val preferences = context.getSharedPreferences(
                    "folio_preferences",
                    Context.MODE_PRIVATE,
                )
                val preferenceData = JSONObject()
                    .put("theme", preferences.getString("theme", "system"))
                    .put("accent", preferences.getString("accent", "#164C39"))
                    .put("background", preferences.getString("background", "#F7F8F6"))
                    .toString()
                    .toByteArray(Charsets.UTF_8)
                zip.putNextEntry(ZipEntry(PREFERENCES_ENTRY))
                zip.write(preferenceData)
                zip.closeEntry()
            }
        } finally {
            snapshotFile.delete()
        }
    }

    fun restore(context: Context, source: Uri) {
        val databaseFile = context.getDatabasePath("folio.db")
        val stagingFile = File(context.cacheDir, "folio-restore-staging.db")
        var restoredPreferences: JSONObject? = null
        var databaseBytes = 0L

        try {
            val input = context.contentResolver.openInputStream(source)
                ?: error("Android could not open the selected backup.")
            ZipInputStream(input.buffered()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        DATABASE_ENTRY -> {
                            FileOutputStream(stagingFile).use { output ->
                                val buffer = ByteArray(16 * 1024)
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    databaseBytes += count
                                    require(databaseBytes <= MAX_BACKUP_DATABASE_BYTES) {
                                        "This backup database is larger than Folio's 512 MB restore limit."
                                    }
                                    output.write(buffer, 0, count)
                                }
                            }
                        }
                        PREFERENCES_ENTRY -> {
                            val bytes = ByteArrayOutputStream()
                            val buffer = ByteArray(1024)
                            while (true) {
                                val count = zip.read(buffer)
                                if (count < 0) break
                                require(bytes.size() + count <= MAX_PREFERENCES_BYTES) {
                                    "The backup contains invalid preference data."
                                }
                                bytes.write(buffer, 0, count)
                            }
                            restoredPreferences = JSONObject(bytes.toString(Charsets.UTF_8.name()))
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            require(databaseBytes > 0L && stagingFile.isFile) {
                "This file is not a Folio backup."
            }
            validateDatabase(stagingFile)

            val parent = databaseFile.parentFile
                ?: error("Folio could not locate its private database directory.")
            val previousFile = File(parent, "folio.db.restore-previous")
            if (previousFile.exists() && !previousFile.delete()) {
                error("Folio could not prepare the database restore.")
            }
            FolioDatabase.closeForRestore()
            if (databaseFile.exists() && !databaseFile.renameTo(previousFile)) {
                error("Folio could not safely replace the current database.")
            }
            if (!stagingFile.renameTo(databaseFile)) {
                previousFile.renameTo(databaseFile)
                error("Folio could not install the restored database.")
            }
            File(databaseFile.path + "-wal").delete()
            File(databaseFile.path + "-shm").delete()
            previousFile.delete()

            restoredPreferences?.let { json ->
                context.getSharedPreferences("folio_preferences", Context.MODE_PRIVATE)
                    .edit()
                    .putString("theme", json.optString("theme", "system"))
                    .putString("accent", json.optString("accent", "#164C39"))
                    .putString("background", json.optString("background", "#F7F8F6"))
                    .apply()
            }
        } finally {
            stagingFile.delete()
        }
    }

    private fun validateDatabase(file: File) {
        val database = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
        try {
            require(database.version == 5) {
                "This backup was made by an incompatible Folio database version."
            }
            database.rawQuery("PRAGMA integrity_check", null).use { cursor ->
                require(cursor.moveToFirst() && cursor.getString(0) == "ok") {
                    "Folio found database errors in this backup."
                }
            }
            val requiredTables = setOf(
                "bundles",
                "entries",
                "checklist_items",
                "tags",
                "entry_tags",
                "reminders",
                "attachments",
                "trackers",
                "tracker_logs",
                "canvases",
            )
            val foundTables = mutableSetOf<String>()
            database.rawQuery(
                "SELECT name FROM sqlite_master WHERE type = 'table'",
                null,
            ).use { cursor ->
                while (cursor.moveToNext()) foundTables += cursor.getString(0)
            }
            require(foundTables.containsAll(requiredTables)) {
                "This file is missing data required by Folio."
            }
        } finally {
            database.close()
        }
    }
}
