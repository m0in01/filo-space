package com.foliospace.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class FolioRepository(internal val dao: FolioDao) {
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

    fun observeTodayTasks(dayStart: Long, nextDay: Long) =
        dao.observeTodayTasks(dayStart, nextDay)

    fun observeReminders(): Flow<List<ReminderEntity>> = dao.observeReminders()
    suspend fun snapshotReminders() = dao.observeReminders().first()

    fun observeAttachments(): Flow<List<AttachmentEntity>> = dao.observeAttachments()

    fun observeTrackers(): Flow<List<TrackerEntity>> = dao.observeTrackers()

    fun observeTrackerLogs(trackerId: Long): Flow<List<TrackerLogEntity>> =
        dao.observeTrackerLogs(trackerId)

    fun observeCanvas(entryId: Long): Flow<CanvasEntity?> = dao.observeCanvas(entryId)

    suspend fun createBundle(parentId: Long?, title: String, description:String=""): Long =
        dao.newStack(BundleEntity(parentId=parentId,title=title.trim(),description=description))

    suspend fun createEntry(bundleId: Long?, type: String, title: String): Long =
        dao.insertEntry(
            EntryEntity(
                bundleId = bundleId,
                type = type,
                title = title.trim(),
            ),
        )

    suspend fun saveEntry(entry: EntryEntity) {
        dao.saveContent(entry.id, entry.title, entry.body, entry.textSizeSp, System.currentTimeMillis())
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

    suspend fun setChecklistItemDue(item: ChecklistItemEntity, dueAt: Long?) {
        dao.updateChecklistItemDue(item.id, dueAt)
    }

    suspend fun setChecklistItemCompletion(itemId: Long, complete: Boolean) {
        dao.updateChecklistItemCompletion(
            itemId = itemId,
            complete = complete,
            completedAt = if (complete) System.currentTimeMillis() else null,
        )
    }

    suspend fun renameTask(id: Long, text: String) = dao.renameTask(id, text.trim())

    suspend fun deleteChecklistItem(item: ChecklistItemEntity) {
        dao.deleteChecklistItem(item)
    }

    suspend fun addReminder(entryId: Long, scheduledAt: Long, message: String): Long =
        dao.insertReminder(
            ReminderEntity(
                entryId = entryId,
                scheduledAt = scheduledAt,
                message = message.trim(),
            ),
        )

    suspend fun updateReminder(reminder: ReminderEntity) {
        dao.updateReminder(reminder)
    }

    suspend fun deleteReminder(reminder: ReminderEntity) {
        dao.deleteReminder(reminder)
    }

    suspend fun addAttachment(attachment: AttachmentEntity): Long =
        dao.insertAttachment(attachment)

    suspend fun deleteAttachment(attachment: AttachmentEntity) {
        dao.deleteAttachment(attachment)
    }

    suspend fun addTracker(
        name: String,
        kind: String,
        unit: String,
        goal: Double,
        bundleId: Long? = null,
    ): Long = dao.insertTracker(
        TrackerEntity(
            bundleId = bundleId,
            name = name.trim(),
            kind = kind,
            unit = unit.trim(),
            goal = goal,
        ),
    )

    suspend fun deleteTracker(tracker: TrackerEntity) {
        dao.deleteTracker(tracker)
    }

    suspend fun logTrackerValue(
        trackerId: Long,
        value: Double,
        loggedAt: Long = System.currentTimeMillis(),
        note: String = "",
    ): Long = dao.insertTrackerLog(
        TrackerLogEntity(
            trackerId = trackerId,
            value = value,
            loggedAt = loggedAt,
            note = note.trim(),
        ),
    )

    suspend fun deleteTrackerLog(log: TrackerLogEntity) {
        dao.deleteTrackerLog(log)
    }

    suspend fun saveCanvas(canvas: CanvasEntity) {
        dao.saveCanvas(canvas.copy(updatedAt = System.currentTimeMillis()))
    }

    fun observeArchivedBundles() = dao.archivedBundles()
    fun observeArchivedEntries() = dao.archivedEntries()
    suspend fun setEntryArchived(item: EntryEntity, value: Boolean) =
        dao.archiveEntry(item.id, value, System.currentTimeMillis())
    suspend fun setBundleArchived(item: BundleEntity, value: Boolean) =
        dao.archiveBundle(item.id, value, System.currentTimeMillis())
    suspend fun moveBundle(item: BundleEntity, target: Long?) = dao.moveBundle(item.id, target)
    suspend fun moveEntry(item: EntryEntity, target: Long?) {
        if (target != item.bundleId) dao.moveEntry(item.id, target)
    }
    suspend fun duplicateBundle(item: BundleEntity) = dao.copyTree(item)
    suspend fun duplicateEntry(item: EntryEntity) =
        dao.copyEntry(item, item.bundleId, null, item.title + " (copy)")
}
