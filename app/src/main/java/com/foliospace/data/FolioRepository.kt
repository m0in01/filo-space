package com.foliospace.data

import kotlinx.coroutines.flow.Flow

class FolioRepository(private val dao: FolioDao) {
    fun observeBundles(parentId: Long?): Flow<List<BundleEntity>> =
        dao.observeBundles(parentId)

    fun observeBundle(id: Long): Flow<BundleEntity?> = dao.observeBundle(id)

    fun searchBundles(query: String): Flow<List<BundleEntity>> =
        dao.searchBundles(query.trim())

    fun observeEntries(bundleId: Long?, tagId: Long? = null): Flow<List<EntryEntity>> =
        dao.observeEntries(bundleId, tagId)

    fun observeTags(bundleId: Long): Flow<List<TagEntity>> =
        dao.observeTags(bundleId)

    fun observeTagsForEntry(entryId: Long): Flow<List<TagEntity>> =
        dao.observeTagsForEntry(entryId)

    suspend fun createTag(bundleId: Long, name: String, color: String, position: Int): Long =
        dao.insertTag(
            TagEntity(
                bundleId = bundleId,
                name = name.trim(),
                color = color,
                position = position,
            ),
        )

    suspend fun deleteTag(tag: TagEntity) {
        dao.deleteTag(tag)
    }

    suspend fun setEntryTags(entryId: Long, tags: List<TagEntity>) {
        dao.setEntryTags(entryId, tags)
    }

    fun observeEntry(id: Long): Flow<EntryEntity?> = dao.observeEntry(id)

    fun searchEntries(query: String): Flow<List<EntryEntity>> =
        dao.searchEntries(query.trim())

    fun observeChecklistItems(entryId: Long): Flow<List<ChecklistItemEntity>> =
        dao.observeChecklistItems(entryId)

    suspend fun createBundle(parentId: Long?, title: String): Long =
        dao.insertBundle(BundleEntity(parentId = parentId, title = title.trim()))

    suspend fun createEntry(bundleId: Long?, type: String, title: String): Long =
        dao.insertEntry(
            EntryEntity(
                bundleId = bundleId,
                type = type,
                title = title.trim(),
            ),
        )

    suspend fun saveEntry(entry: EntryEntity) {
        dao.updateEntry(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun updateBundle(bundle: BundleEntity) {
        dao.updateBundle(bundle.copy(title = bundle.title.trim(), updatedAt = System.currentTimeMillis()))
    }

    suspend fun setBundlePinned(bundle: BundleEntity, pinned: Boolean) {
        dao.updateBundle(bundle.copy(pinned = pinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun setEntryPinned(entry: EntryEntity, pinned: Boolean) {
        dao.updateEntry(entry.copy(pinned = pinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteEntry(entry: EntryEntity) {
        dao.deleteEntry(entry)
    }

    suspend fun deleteBundle(bundle: BundleEntity) {
        dao.deleteBundle(bundle)
    }

    suspend fun addChecklistItem(entryId: Long, text: String, position: Int) {
        dao.insertChecklistItem(
            ChecklistItemEntity(
                entryId = entryId,
                text = text.trim(),
                position = position,
            ),
        )
    }

    suspend fun setChecklistItemComplete(item: ChecklistItemEntity, complete: Boolean) {
        dao.updateChecklistItem(
            item.copy(
                isComplete = complete,
                completedAt = if (complete) System.currentTimeMillis() else null,
            ),
        )
    }

    suspend fun deleteChecklistItem(item: ChecklistItemEntity) {
        dao.deleteChecklistItem(item)
    }
}
