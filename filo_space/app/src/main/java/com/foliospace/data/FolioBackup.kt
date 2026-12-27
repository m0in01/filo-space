package com.foliospace.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.net.Uri
import androidx.core.content.FileProvider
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
    private const val ATTACHMENT_PREFIX = "attachments/"
    private const val MAX_BACKUP_DATABASE_BYTES = 512L * 1024L * 1024L
    private const val MAX_ATTACHMENT_BYTES = 512L * 1024L * 1024L
    private const val MAX_BACKUP_MEDIA_BYTES = 1024L * 1024L * 1024L
    private const val MAX_PREFERENCES_BYTES = 1024L * 1024L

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

                var mediaBytes = 0L
                database.openHelper.readableDatabase.query(
                    "SELECT id, uri, name FROM attachments ORDER BY id",
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        val uri = Uri.parse(cursor.getString(1))
                        val name = cursor.getString(2)
                        val input = context.contentResolver.openInputStream(uri)
                            ?: error("Folio could not read attachment “$name” for this backup.")
                        zip.putNextEntry(ZipEntry("$ATTACHMENT_PREFIX$id.bin"))
                        val allowedBytes = minOf(
                            MAX_ATTACHMENT_BYTES,
                            MAX_BACKUP_MEDIA_BYTES - mediaBytes,
                        )
                        val copied = input.use {
                            copyWithLimit(
                                input = it,
                                output = zip,
                                limit = allowedBytes,
                                label = "Attachment “$name”",
                            )
                        }
                        mediaBytes += copied
                        zip.closeEntry()
                    }
                }

                val preferences = context.getSharedPreferences(
                    "folio_preferences",
                    Context.MODE_PRIVATE,
                )
                val cover=preferences.getString("cover","").orEmpty()
                if(cover.startsWith("content://")) {
                    val input=runCatching { context.contentResolver.openInputStream(Uri.parse(cover)) }.getOrNull()
                    input?.use {
                        zip.putNextEntry(ZipEntry("cover.bin"))
                        copyWithLimit(it,zip,minOf(MAX_ATTACHMENT_BYTES,MAX_BACKUP_MEDIA_BYTES-mediaBytes),"Cover image")
                        zip.closeEntry()
                    }
                }
                val preferenceData = JSONObject(preferences.all.filterValues { it is String })
                    .put("theme", preferences.getString("theme", "system"))
                    .put("accent", preferences.getString("accent", "#164C39"))
                    .put("background", preferences.getString("background", "#FFFFFF"))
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
        var mediaBytes = 0L
        val restoredMedia = linkedMapOf<Long, File>()
        val installedMedia = mutableListOf<File>()
        var stagedCover:File?=null
        var restoreCommitted = false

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
                        "cover.bin" -> {
                            require(stagedCover==null)
                            val dir=File(context.filesDir,"attachments")
                            dir.mkdirs()
                            val file=File.createTempFile("folio-cover-",".bin",dir)
                            installedMedia.add(file)
                            stagedCover=file
                            file.outputStream().use {
                                mediaBytes+=copyWithLimit(zip,it,minOf(MAX_ATTACHMENT_BYTES,MAX_BACKUP_MEDIA_BYTES-mediaBytes),"Cover image")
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
                        else -> if (entry.name.startsWith(ATTACHMENT_PREFIX)) {
                            val idText = entry.name
                                .removePrefix(ATTACHMENT_PREFIX)
                                .removeSuffix(".bin")
                            val attachmentId = idText.toLongOrNull()
                            require(attachmentId != null && attachmentId > 0) {
                                "The backup contains an invalid attachment entry."
                            }
                            require(restoredMedia.size < MAX_BACKUP_ATTACHMENT_COUNT) {
                                "The backup contains too many attachments."
                            }
                            require(attachmentId !in restoredMedia) {
                                "The backup contains duplicate attachment data."
                            }
                            val mediaFile = File(
                                context.cacheDir,
                                "folio-restore-attachment-$attachmentId.bin",
                            )
                            restoredMedia[attachmentId] = mediaFile
                            val remainingBytes = MAX_BACKUP_MEDIA_BYTES - mediaBytes
                            FileOutputStream(mediaFile).use { output ->
                                mediaBytes += copyWithLimit(
                                    input = zip,
                                    output = output,
                                    limit = minOf(MAX_ATTACHMENT_BYTES, remainingBytes),
                                    label = "Attachment $attachmentId",
                                )
                            }
                        }
                    }
                    zip.closeEntry()
                    entry = zip.nextEntry
                }
            }
            require(databaseBytes > 0L && stagingFile.isFile) {
                "This file is not a Folio backup."
            }
            val attachmentIds = validateDatabase(stagingFile)
            require(restoredMedia.keys.all { it in attachmentIds }) {
                "The backup contains attachment data that does not match its database."
            }
            require(restoredMedia.isEmpty() || restoredMedia.keys == attachmentIds) {
                "The backup is missing attachment data required by its database."
            }

            if (restoredMedia.isNotEmpty()) {
                val attachmentDirectory = File(context.filesDir, "attachments")
                if (!attachmentDirectory.exists() && !attachmentDirectory.mkdirs()) {
                    error("Folio could not prepare private storage for restored attachments.")
                }
                restoredMedia.forEach { (id, mediaFile) ->
                    val destination = File.createTempFile(
                        "folio-attachment-$id-",
                        ".bin",
                        attachmentDirectory,
                    )
                    FileInputStream(mediaFile).use { sourceStream ->
                        FileOutputStream(destination).use { targetStream ->
                            sourceStream.copyTo(targetStream)
                        }
                    }
                    installedMedia += destination
                    val attachmentUri = FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        destination,
                    )
                    updateStagedAttachmentUri(stagingFile, id, attachmentUri.toString())
                }
            }

            stagedCover?.let { file ->
                val json=requireNotNull(restoredPreferences)
                json.put("cover",FileProvider.getUriForFile(context,"${context.packageName}.fileprovider",file).toString())
            }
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
            restoreCommitted = true
            File(databaseFile.path + "-wal").delete()
            File(databaseFile.path + "-shm").delete()
            previousFile.delete()

            restoredPreferences?.let { json ->
                val editor = context.getSharedPreferences("folio_preferences", Context.MODE_PRIVATE).edit().clear()
                json.keys().forEach { key ->
                    val value = json.optString(key, "")
                    if (key in listOf("accent","background","heat") || key.startsWith("chart") || key.startsWith("wash") || key.startsWith("bundleBg")) {
                        if (value.matches(Regex("#[0-9a-fA-F]{6}"))) editor.putString(key,value)
                    } else if (key != "cover" || value.startsWith("content://")) {
                        editor.putString(key, value)
                    }
                }
                editor.apply()
            }
        } finally {
            stagingFile.delete()
            restoredMedia.values.forEach(File::delete)
            if (!restoreCommitted) installedMedia.forEach(File::delete)
        }
    }

    private fun validateDatabase(file: File): Set<Long> {
        val database = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READONLY,
        )
        try {
            require(database.version in 5..7) {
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
            if (database.version >= 7) {
                database.rawQuery("SELECT entryId, completed, changedAt FROM status_events LIMIT 0", null).use { it.moveToFirst() }
            }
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
            val attachmentIds = mutableSetOf<Long>()
            database.rawQuery("SELECT id FROM attachments", null).use { cursor ->
                while (cursor.moveToNext()) attachmentIds += cursor.getLong(0)
            }
            return attachmentIds
        } finally {
            database.close()
        }
    }

    private fun updateStagedAttachmentUri(file: File, id: Long, uri: String) {
        val database = SQLiteDatabase.openDatabase(
            file.absolutePath,
            null,
            SQLiteDatabase.OPEN_READWRITE,
        )
        try {
            database.rawQuery("PRAGMA wal_checkpoint(FULL)", null).use { cursor ->
                if (cursor.moveToFirst()) cursor.getInt(0)
            }
            database.rawQuery("PRAGMA journal_mode = DELETE", null).use {
                if (it.moveToFirst()) it.getString(0)
            }
            database.beginTransaction()
            try {
                database.execSQL(
                    "UPDATE attachments SET uri = ? WHERE id = ?",
                    arrayOf<Any>(uri, id),
                )
                database.rawQuery("SELECT changes()", null).use { cursor ->
                    require(cursor.moveToFirst() && cursor.getInt(0) == 1) {
                        "Folio could not restore attachment $id."
                    }
                }
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        } finally {
            database.close()
            File(file.path + "-wal").delete()
            File(file.path + "-shm").delete()
        }
    }

    private fun copyWithLimit(
        input: java.io.InputStream,
        output: java.io.OutputStream,
        limit: Long,
        label: String,
    ): Long {
        val buffer = ByteArray(16 * 1024)
        var copied = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            require(copied + count <= limit) {
                "$label exceeds the backup limit. Each attachment is limited to 512 MB and total attachments to 1 GB."
            }
            output.write(buffer, 0, count)
            copied += count
        }
        return copied
    }

    private const val MAX_BACKUP_ATTACHMENT_COUNT = 10_000
}
