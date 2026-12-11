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

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insertChecklistItem(item: ChecklistItemEntity): Long

    @Update
    suspend fun updateChecklistItem(item: ChecklistItemEntity)

    @Delete
    suspend fun deleteChecklistItem(item: ChecklistItemEntity)
}
