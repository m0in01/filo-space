package com.foliospace.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "bundles",
    foreignKeys = [
        ForeignKey(
            entity = BundleEntity::class,
            parentColumns = ["id"],
            childColumns = ["parentId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("parentId")],
)
data class BundleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val parentId: Long? = null,
    val title: String,
    val description: String = "",
    val color: String = "#164C39",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val workflowTagId: Long? = null,
    val completionTagId: Long? = null,
)

@Entity(
    tableName = "entries",
    foreignKeys = [
        ForeignKey(
            entity = BundleEntity::class,
            parentColumns = ["id"],
            childColumns = ["bundleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bundleId")],
)
data class EntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bundleId: Long? = null,
    val type: String,
    val title: String,
    val body: String = "",
    val pinned: Boolean = false,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
    val textSizeSp: Int = 17,
)

@Entity(
    tableName = "checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("entryId")],
)
data class ChecklistItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val text: String,
    val isComplete: Boolean = false,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val dueAt: Long? = null,
)

@Entity(
    tableName = "tags",
    foreignKeys = [
        ForeignKey(
            entity = BundleEntity::class,
            parentColumns = ["id"],
            childColumns = ["bundleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bundleId")],
)
data class TagEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bundleId: Long,
    val name: String,
    val color: String,
    val position: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "entry_tags",
    primaryKeys = ["entryId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = TagEntity::class,
            parentColumns = ["id"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("tagId")],
)
data class EntryTagCrossRef(
    val entryId: Long,
    val tagId: Long,
)

@Entity(
    tableName = "reminders",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("entryId"), Index("scheduledAt")],
)
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long,
    val scheduledAt: Long,
    val message: String = "",
    val enabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "attachments",
    indices = [Index("entryId"), Index("sourceBundleId"), Index("addedAt")],
)
data class AttachmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long? = null,
    val sourceBundleId: Long? = null,
    val uri: String,
    val name: String,
    val mimeType: String,
    val sizeBytes: Long,
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "trackers",
    foreignKeys = [
        ForeignKey(
            entity = BundleEntity::class,
            parentColumns = ["id"],
            childColumns = ["bundleId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("bundleId")],
)
data class TrackerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bundleId: Long? = null,
    val name: String,
    val kind: String = "number",
    val unit: String = "",
    val goal: Double = 0.0,
    val color: String = "#164C39",
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "tracker_logs",
    foreignKeys = [
        ForeignKey(
            entity = TrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("trackerId"), Index("loggedAt")],
)
data class TrackerLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackerId: Long,
    val value: Double,
    val loggedAt: Long = System.currentTimeMillis(),
    val note: String = "",
)

@Entity(
    tableName = "canvases",
    foreignKeys = [
        ForeignKey(
            entity = EntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["entryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("entryId")],
)
data class CanvasEntity(
    @PrimaryKey val entryId: Long,
    val objectsJson: String = "[]",
    val viewportX: Float = 0f,
    val viewportY: Float = 0f,
    val zoom: Float = 1f,
    val updatedAt: Long = System.currentTimeMillis(),
)

object EntryTypes {
    const val NOTE = "note"
    const val CHECKLIST = "checklist"
    const val NUMBERED_LIST = "numbered_list"
    const val CANVAS = "canvas"
}

data class TodayTaskRow(
    val checklistItemId: Long,
    val entryId: Long,
    val text: String,
    val dueAt: Long,
    val entryTitle: String,
    val sourceTitle: String,
)

data class EntryWithTags(
    val entry: EntryEntity,
    val tags: List<TagEntity>,
)

@Entity(tableName = "status_events", indices = [Index("entryId")],
    foreignKeys = [ForeignKey(entity = EntryEntity::class, parentColumns = ["id"],
        childColumns = ["entryId"], onDelete = ForeignKey.CASCADE)])
data class StatusEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val entryId: Long, val completed: Boolean,
    val changedAt: Long = System.currentTimeMillis(),
)
