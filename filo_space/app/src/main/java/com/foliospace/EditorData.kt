package com.foliospace

import com.foliospace.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.*

/** Prepare a complete first editor frame before replacing the directory.
 * Subsequent edits only refresh the affected query, not every subscription.
 */
internal data class EditorData(
    val entry: EntryEntity?,
    val owner: BundleEntity?,
    val tags: List<TagEntity>,
    val assigned: List<TagEntity>,
    val tasks: List<ChecklistItemEntity>,
    val reminders: List<ReminderEntity>
)

internal fun FolioRepository.editorData(id: Long): Flow<EditorData> {
    val tags = dao.editorTags(id).distinctUntilChanged()
    val meta = combine(observeEntry(id),dao.editorOwner(id),tags) { entry, owner, available ->
        Triple(entry,owner,available)
    }
    return combine(meta,observeTagsForEntry(id),observeChecklistItems(id),dao.editorReminders(id)) {
        (entry,owner,available),assigned,tasks,reminders ->
        EditorData(entry,owner,available,assigned,tasks,reminders)
    }.distinctUntilChanged().flowOn(Dispatchers.Default)
}
