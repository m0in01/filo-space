package com.foliospace.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FolioDao {
    @Query(
        "SELECT * FROM bundles " +
            "WHERE parentId IS :parentId AND archived = 0 " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun observeBundles(parentId: Long?): Flow<List<BundleEntity>>

    @Query("SELECT * FROM bundles WHERE id = :id LIMIT 1")
    fun observeBundle(id: Long): Flow<BundleEntity?>

    @Query(
        "SELECT * FROM bundles WHERE archived = 0 " +
            "AND title LIKE '%' || :query || '%' COLLATE NOCASE " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun searchBundles(query: String): Flow<List<BundleEntity>>

    @Insert
    suspend fun insertBundle(bundle: BundleEntity): Long

    @Update
    suspend fun updateBundle(bundle: BundleEntity)

    @Delete
    suspend fun deleteBundle(bundle: BundleEntity)

    @Query("SELECT * FROM tags WHERE bundleId = :bundleId ORDER BY position, id")
    fun observeTags(bundleId: Long): Flow<List<TagEntity>>

    @Insert
    suspend fun insertTag(tag: TagEntity): Long

    @Delete
    suspend fun deleteTag(tag: TagEntity)

    @Query("SELECT t.* FROM tags t INNER JOIN entry_tags et ON et.tagId = t.id WHERE et.entryId = :entryId ORDER BY t.position, t.id")
    fun observeTagsForEntry(entryId: Long): Flow<List<TagEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEntryTags(tags: List<EntryTagCrossRef>)

    @Query("DELETE FROM entry_tags WHERE entryId = :entryId")
    suspend fun deleteEntryTags(entryId: Long)

    @Transaction
    suspend fun setEntryTags(entryId: Long, tags: List<TagEntity>) {
        deleteEntryTags(entryId)
        if (tags.isNotEmpty()) {
            insertEntryTags(tags.map { EntryTagCrossRef(entryId, it.id) })
        }
    }

    @Query(
        "SELECT * FROM entries " +
            "WHERE bundleId IS :bundleId AND archived = 0 " +
            "AND (:tagId IS NULL OR id IN (SELECT entryId FROM entry_tags WHERE tagId = :tagId)) " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun observeEntries(bundleId: Long?, tagId: Long?): Flow<List<EntryEntity>>

    @Query("SELECT * FROM entries WHERE id = :id LIMIT 1")
    fun observeEntry(id: Long): Flow<EntryEntity?>

    @Query(
        "SELECT * FROM entries WHERE archived = 0 " +
            "AND (title LIKE '%' || :query || '%' COLLATE NOCASE " +
            "OR body LIKE '%' || :query || '%' COLLATE NOCASE) " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun searchEntries(query: String): Flow<List<EntryEntity>>

    @Insert
    suspend fun insertEntry(entry: EntryEntity): Long

    @Update
    suspend fun updateEntry(entry: EntryEntity)

    @Delete
    suspend fun deleteEntry(entry: EntryEntity)

    @Query(
        "SELECT * FROM checklist_items " +
            "WHERE entryId = :entryId ORDER BY position, id",
    )
    fun observeChecklistItems(entryId: Long): Flow<List<ChecklistItemEntity>>

    @Query(
        "SELECT checklist_items.id AS checklistItemId, checklist_items.entryId AS entryId, " +
            "checklist_items.text AS text, checklist_items.dueAt AS dueAt, " +
            "entries.title AS entryTitle, COALESCE(bundles.title, 'Home') AS sourceTitle " +
            "FROM checklist_items INNER JOIN entries ON entries.id = checklist_items.entryId " +
            "LEFT JOIN bundles ON bundles.id = entries.bundleId " +
            "WHERE checklist_items.dueAt >= :dayStart AND checklist_items.dueAt < :nextDay " +
            "AND checklist_items.isComplete = 0 AND entries.archived = 0 " +
            "ORDER BY checklist_items.dueAt, checklist_items.position",
    )
    fun observeTodayTasks(dayStart: Long, nextDay: Long): Flow<List<TodayTaskRow>>

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChecklistItem(item: ChecklistItemEntity): Long

    @Update
    suspend fun updateChecklistItem(item: ChecklistItemEntity)

    @Query("UPDATE checklist_items SET dueAt = :dueAt WHERE id = :itemId")
    suspend fun updateChecklistItemDue(itemId: Long, dueAt: Long?)

    @Query(
        "UPDATE checklist_items SET isComplete = :complete, completedAt = :completedAt " +
            "WHERE id = :itemId",
    )
    suspend fun updateChecklistItemCompletion(
        itemId: Long,
        complete: Boolean,
        completedAt: Long?,
    )

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItemEntity)

    @Query("SELECT * FROM reminders ORDER BY scheduledAt")
    fun observeReminders(): Flow<List<ReminderEntity>>

    @Insert
    suspend fun insertReminder(reminder: ReminderEntity): Long

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Delete
    suspend fun deleteReminder(reminder: ReminderEntity)

    @Query("SELECT * FROM attachments ORDER BY addedAt DESC")
    fun observeAttachments(): Flow<List<AttachmentEntity>>

    @Insert
    suspend fun insertAttachment(attachment: AttachmentEntity): Long

    @Delete
    suspend fun deleteAttachment(attachment: AttachmentEntity)

    @Query("SELECT * FROM trackers ORDER BY createdAt DESC")
    fun observeTrackers(): Flow<List<TrackerEntity>>

    @Insert
    suspend fun insertTracker(tracker: TrackerEntity): Long

    @Delete
    suspend fun deleteTracker(tracker: TrackerEntity)

    @Query("SELECT * FROM tracker_logs WHERE trackerId = :trackerId ORDER BY loggedAt DESC")
    fun observeTrackerLogs(trackerId: Long): Flow<List<TrackerLogEntity>>

    @Insert
    suspend fun insertTrackerLog(log: TrackerLogEntity): Long

    @Delete
    suspend fun deleteTrackerLog(log: TrackerLogEntity)

    @Query("SELECT * FROM canvases WHERE entryId = :entryId LIMIT 1")
    fun observeCanvas(entryId: Long): Flow<CanvasEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCanvas(canvas: CanvasEntity)
}
