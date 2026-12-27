package com.foliospace.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        BundleEntity::class,
        EntryEntity::class,
        ChecklistItemEntity::class,
        TagEntity::class,
        EntryTagCrossRef::class,
        ReminderEntity::class,
        AttachmentEntity::class,
        TrackerEntity::class,
        TrackerLogEntity::class,
        CanvasEntity::class,
        StatusEvent::class,
    ],
    version = 7,
    exportSchema = false,
)
abstract class FolioDatabase : RoomDatabase() {
    abstract fun folioDao(): FolioDao

    companion object {
        @Volatile
        private var instance: FolioDatabase? = null

        fun getInstance(context: Context): FolioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    FolioDatabase::class.java,
                    "folio.db",
                ).addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                ).build().also { instance = it }
            }

        fun closeForRestore() {
            synchronized(this) {
                instance?.close()
                instance = null
            }
        }

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tags` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`bundleId` INTEGER NOT NULL, " +
                        "`name` TEXT NOT NULL, " +
                        "`color` TEXT NOT NULL, " +
                        "`position` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`bundleId`) REFERENCES `bundles`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_tags_bundleId` ON `tags` (`bundleId`)",
                )
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `entry_tags` (" +
                        "`entryId` INTEGER NOT NULL, " +
                        "`tagId` INTEGER NOT NULL, " +
                        "PRIMARY KEY(`entryId`, `tagId`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `entries`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE, " +
                        "FOREIGN KEY(`tagId`) REFERENCES `tags`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_entry_tags_tagId` ON `entry_tags` (`tagId`)",
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `reminders` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`entryId` INTEGER NOT NULL, `scheduledAt` INTEGER NOT NULL, " +
                        "`message` TEXT NOT NULL, `enabled` INTEGER NOT NULL, " +
                        "`createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`entryId`) REFERENCES `entries`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_entryId` ON `reminders` (`entryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_reminders_scheduledAt` ON `reminders` (`scheduledAt`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `attachments` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                        "`entryId` INTEGER, `sourceBundleId` INTEGER, `uri` TEXT NOT NULL, " +
                        "`name` TEXT NOT NULL, `mimeType` TEXT NOT NULL, " +
                        "`sizeBytes` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_entryId` ON `attachments` (`entryId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_sourceBundleId` ON `attachments` (`sourceBundleId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attachments_addedAt` ON `attachments` (`addedAt`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `trackers` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bundleId` INTEGER, " +
                        "`name` TEXT NOT NULL, `kind` TEXT NOT NULL, `unit` TEXT NOT NULL, " +
                        "`goal` REAL NOT NULL, `color` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, " +
                        "FOREIGN KEY(`bundleId`) REFERENCES `bundles`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_trackers_bundleId` ON `trackers` (`bundleId`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `tracker_logs` (" +
                        "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `trackerId` INTEGER NOT NULL, " +
                        "`value` REAL NOT NULL, `loggedAt` INTEGER NOT NULL, `note` TEXT NOT NULL, " +
                        "FOREIGN KEY(`trackerId`) REFERENCES `trackers`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_trackerId` ON `tracker_logs` (`trackerId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_tracker_logs_loggedAt` ON `tracker_logs` (`loggedAt`)")
                db.execSQL(
                    "CREATE TABLE IF NOT EXISTS `canvases` (" +
                        "`entryId` INTEGER NOT NULL, `objectsJson` TEXT NOT NULL, " +
                        "`viewportX` REAL NOT NULL, `viewportY` REAL NOT NULL, " +
                        "`zoom` REAL NOT NULL, `updatedAt` INTEGER NOT NULL, PRIMARY KEY(`entryId`), " +
                        "FOREIGN KEY(`entryId`) REFERENCES `entries`(`id`) " +
                        "ON UPDATE NO ACTION ON DELETE CASCADE)",
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_canvases_entryId` ON `canvases` (`entryId`)")
            }

        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `checklist_items` ADD COLUMN `dueAt` INTEGER")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "ALTER TABLE `entries` ADD COLUMN `textSizeSp` INTEGER NOT NULL DEFAULT 17",
                )
            }
        }

        private val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE status_events (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, entryId INTEGER NOT NULL, completed INTEGER NOT NULL, changedAt INTEGER NOT NULL, FOREIGN KEY(entryId) REFERENCES entries(id) ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX index_status_events_entryId ON status_events(entryId)")
            }
        }
        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE bundles ADD COLUMN workflowTagId INTEGER")
                db.execSQL("ALTER TABLE bundles ADD COLUMN completionTagId INTEGER")
            }
        }
    }
}
