package com.foliospace.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

// Hide descendants implicitly so restoring an ancestor preserves individual archives.
private const val HIDDEN = "WITH RECURSIVE hidden(id) AS (" +
    "SELECT id FROM bundles WHERE archived=1 UNION " +
    "SELECT b.id FROM bundles b JOIN hidden h ON b.parentId=h.id) "

@Dao
interface FolioDao {
    @Query("SELECT bundleId, count(*) AS total FROM entries WHERE archived=0 AND bundleId IS NOT NULL GROUP BY bundleId")
    fun stackCounts():Flow<List<StackCount>>
    // List zero means the Today widget. Also fetch completed rows for undo.
    @Query(HIDDEN + "SELECT c.* FROM checklist_items c JOIN entries e ON e.id=c.entryId " +
        "WHERE e.archived=0 AND (e.bundleId IS NULL OR e.bundleId NOT IN (SELECT id FROM hidden)) " +
        "AND ((:listId=0 AND c.dueAt>=:start AND c.dueAt<:end) OR (e.id=:listId AND :listId>0)) " +
        "ORDER BY c.isComplete, c.completedAt DESC, c.dueAt, c.position, c.id")
    suspend fun widgetTasks(listId:Long,start:Long,end:Long):List<ChecklistItemEntity>

    @Query(HIDDEN + "SELECT id,bundleId,type,title,substr(body,1,440) AS body,pinned,archived,createdAt,updatedAt,textSizeSp " +
        "FROM entries WHERE archived=0 AND (bundleId IS NULL OR bundleId NOT IN (SELECT id FROM hidden)) ORDER BY updatedAt DESC, id DESC")
    fun dashboardEntries():Flow<List<EntryEntity>>

    @Query("SELECT * FROM checklist_items WHERE isComplete=1 AND completedAt>=:start AND completedAt<:end")
    fun completedBetween(start:Long,end:Long):Flow<List<ChecklistItemEntity>>

    @Query("SELECT * FROM status_events WHERE completed=1 AND changedAt>=:start AND changedAt<:end")
    fun eventsBetween(start:Long,end:Long):Flow<List<StatusEvent>>

    @Query("SELECT * FROM tracker_logs WHERE loggedAt>=:start AND loggedAt<:end ORDER BY loggedAt DESC, id DESC")
    fun logsBetween(start:Long,end:Long):Flow<List<TrackerLogEntity>>

    @Query(HIDDEN + "SELECT EXISTS(SELECT 1 FROM entries WHERE id=:id AND type=:type AND archived=0 AND (bundleId IS NULL OR bundleId NOT IN (SELECT id FROM hidden)))")
    suspend fun widgetVisible(id:Long,type:String):Boolean

    @Transaction
    suspend fun addWidgetTask(target:Long, inbox:Long, text:String, now:Long):Long {
        val list=if(target!=0L)target else inbox.takeIf { widgetVisible(it,EntryTypes.CHECKLIST) }
            ?: insertEntry(EntryEntity(type=EntryTypes.CHECKLIST,title="Today"))
        require(widgetVisible(list,EntryTypes.CHECKLIST))
        insertChecklistItem(ChecklistItemEntity(entryId=list,text=text,position=(tasks(list).maxOfOrNull{it.position}?:-1)+1,
            dueAt=if(target==0L) now else null))
        return list
    }
    @Query("SELECT * FROM reminders WHERE entryId=:id ORDER BY scheduledAt")
    fun editorReminders(id:Long):Flow<List<ReminderEntity>>

    @Query("SELECT * FROM bundles WHERE id=(SELECT bundleId FROM entries WHERE id=:id)")
    fun editorOwner(id:Long):Flow<BundleEntity?>

    @Query("SELECT * FROM tags WHERE bundleId=(SELECT bundleId FROM entries WHERE id=:id) ORDER BY position,id")
    fun editorTags(id:Long):Flow<List<TagEntity>>

    @Query("SELECT * FROM checklist_items WHERE entryId=:id ORDER BY position,id LIMIT 3")
    fun previewTasks(id:Long):Flow<List<ChecklistItemEntity>>

    @Query(
        "SELECT * FROM bundles " +
            "WHERE parentId IS :parentId AND archived = 0 " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun observeBundles(parentId: Long?): Flow<List<BundleEntity>>

    @Query("SELECT * FROM bundles WHERE id = :id LIMIT 1")
    fun observeBundle(id: Long): Flow<BundleEntity?>

    @Query(
        HIDDEN + "SELECT * FROM bundles WHERE id NOT IN (SELECT id FROM hidden) " +
            "AND title LIKE '%' || :query || '%' COLLATE NOCASE " +
            "ORDER BY pinned DESC, updatedAt DESC",
    )
    fun searchBundles(query: String): Flow<List<BundleEntity>>

    @Query("SELECT DISTINCT upper(color) FROM tags")
    suspend fun usedTagColors(): List<String>

    @Transaction
    suspend fun newStack(bundle:BundleEntity):Long {
        val id=insertBundle(bundle)
        insertTag(TagEntity(bundleId=id,name="General",color=com.foliospace.freshColor(usedTagColors())))
        return id
    }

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
        HIDDEN + "SELECT * FROM entries WHERE archived = 0 " +
            "AND (bundleId IS NULL OR bundleId NOT IN (SELECT id FROM hidden)) " +
            "AND (title LIKE '%' || :query || '%' COLLATE NOCASE " +
            "OR body LIKE '%' || :query || '%' COLLATE NOCASE " +
            "OR id IN (SELECT entryId FROM checklist_items WHERE text LIKE '%' || :query || '%')) " +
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
        HIDDEN + "SELECT checklist_items.id AS checklistItemId, checklist_items.entryId AS entryId, " +
            "checklist_items.text AS text, checklist_items.dueAt AS dueAt, " +
            "entries.title AS entryTitle, COALESCE(bundles.title, 'Home') AS sourceTitle " +
            "FROM checklist_items INNER JOIN entries ON entries.id = checklist_items.entryId " +
            "LEFT JOIN bundles ON bundles.id = entries.bundleId " +
            "WHERE checklist_items.dueAt >= :dayStart AND checklist_items.dueAt < :nextDay " +
            "AND checklist_items.isComplete = 0 AND entries.archived = 0 " +
            "AND (entries.bundleId IS NULL OR entries.bundleId NOT IN (SELECT id FROM hidden)) " +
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

    @Query("SELECT * FROM attachments WHERE entryId=:id")
    suspend fun entryMedia(id:Long):List<AttachmentEntity>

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

    @Query("UPDATE checklist_items SET text=:text WHERE id=:id")
    suspend fun renameTask(id: Long, text: String)

    @Query("UPDATE entries SET title=:title, body=:body, textSizeSp=:size, updatedAt=:now WHERE id=:id")
    suspend fun saveContent(id: Long, title: String, body: String, size: Int, now: Long)

    @Query("SELECT * FROM bundles WHERE archived=1 ORDER BY updatedAt DESC")
    fun archivedBundles(): Flow<List<BundleEntity>>

    @Query("SELECT * FROM entries WHERE archived=1 ORDER BY updatedAt DESC")
    fun archivedEntries(): Flow<List<EntryEntity>>

    @Query("UPDATE entries SET archived=:value, updatedAt=:now WHERE id=:id")
    suspend fun archiveEntry(id: Long, value: Boolean, now: Long)

    @Query("UPDATE bundles SET archived=:value, updatedAt=:now WHERE id=:id")
    suspend fun archiveBundle(id: Long, value: Boolean, now: Long)

    @Query("SELECT * FROM bundles WHERE id=:id")
    suspend fun bundle(id: Long): BundleEntity

    @Query("SELECT * FROM bundles WHERE parentId=:id")
    suspend fun children(id: Long): List<BundleEntity>

    @Query("SELECT * FROM entries WHERE bundleId=:id")
    suspend fun contents(id: Long): List<EntryEntity>

    @Query("SELECT * FROM checklist_items WHERE entryId=:id")
    suspend fun tasks(id: Long): List<ChecklistItemEntity>

    @Query("SELECT * FROM canvases WHERE entryId=:id")
    suspend fun canvas(id: Long): CanvasEntity?

    @Query("SELECT * FROM tags WHERE bundleId=:id")
    suspend fun tags(id: Long): List<TagEntity>

    @Query("SELECT tagId FROM entry_tags WHERE entryId=:id")
    suspend fun tagIds(id: Long): List<Long>

    @Query("UPDATE entries SET bundleId=:target, updatedAt=:now WHERE id=:id")
    suspend fun relocate(id: Long, target: Long?, now: Long)

    @Transaction
    suspend fun moveEntry(id: Long, target: Long?) {
        deleteEntryTags(id)
        relocate(id, target, System.currentTimeMillis())
    }

    @Transaction
    suspend fun moveBundle(id: Long, target: Long?) {
        val seen = mutableSetOf(id)
        var ancestor = target
        while (ancestor != null) {
            require(seen.add(ancestor))
            ancestor = bundle(ancestor).parentId
        }
        updateBundle(bundle(id).copy(parentId = target, updatedAt = System.currentTimeMillis()))
    }

    @Transaction
    suspend fun copyEntry(source: EntryEntity, target: Long?, mapping: Map<Long, Long>?, title: String) {
        val now = System.currentTimeMillis()
        val id = insertEntry(source.copy(id = 0, bundleId = target, title = title, createdAt = now, updatedAt = now))
        val mediaIds=entryMedia(source.id).associate { file ->
            file.id to insertAttachment(file.copy(id=0,entryId=id,sourceBundleId=target))
        }
        if(mediaIds.isNotEmpty() && source.type==EntryTypes.NOTE) {
            val updated=inlineFile.replace(source.body) { match ->
                mediaIds[match.groupValues[1].toLongOrNull()]?.let { "![[file:$it]]" } ?: match.value
            }
            saveContent(id,title,updated,source.textSizeSp,now)
        }
        tasks(source.id).forEach { insertChecklistItem(it.copy(id = 0, entryId = id)) }
        readBoard(source.id)?.let { saveCanvas(it.copy(entryId = id)) }
        insertEntryTags(tagIds(source.id).mapNotNull { old ->
            val tag = if (mapping == null) old else mapping[old]
            tag?.let { EntryTagCrossRef(id, it) }
        })
    }

    @Transaction
    suspend fun copyTree(root: BundleEntity) {
        val pending = java.util.ArrayDeque<Pair<BundleEntity, Long?>>()
        val seen = mutableSetOf<Long>()
        pending.add(root to root.parentId)
        while (pending.isNotEmpty()) {
            val (old, parent) = pending.removeFirst()
            require(seen.add(old.id))
            val title = if (old.id == root.id) old.title + " (copy)" else old.title
            val fresh = old.copy(id = 0, parentId = parent, title = title,
                workflowTagId = null, completionTagId = null, createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis())
            val id = if(tags(old.id).isEmpty())newStack(fresh) else insertBundle(fresh)
            val mapping = tags(old.id).associate { it.id to insertTag(it.copy(id = 0, bundleId = id)) }
            updateBundle(fresh.copy(id = id, workflowTagId = old.workflowTagId?.let(mapping::get),
                completionTagId = old.completionTagId?.let(mapping::get)))
            contents(old.id).forEach { copyEntry(it, id, mapping, it.title) }
            children(old.id).forEach { pending.add(it to id) }
        }
    }
    @Query("SELECT * FROM reminders WHERE id=:id AND enabled=1")
    suspend fun reminder(id: Long): ReminderEntity?

    @Query("SELECT * FROM entries WHERE id=:id AND archived=0")
    suspend fun liveEntry(id: Long): EntryEntity?

    @Update suspend fun editTag(tag: TagEntity)
    @Update suspend fun editLog(log: TrackerLogEntity)
    @Query("SELECT * FROM tracker_logs ORDER BY loggedAt DESC")
    fun allLogs(): Flow<List<TrackerLogEntity>>
    @Query("SELECT * FROM entry_tags")
    fun assignments(): Flow<List<EntryTagCrossRef>>
    @Query("SELECT * FROM status_events ORDER BY changedAt DESC")
    fun history(): Flow<List<StatusEvent>>
    @Insert suspend fun record(event: StatusEvent)
    @Query("UPDATE bundles SET workflowTagId=:start, completionTagId=:end WHERE id=:id")
    suspend fun configure(id: Long, start: Long?, end: Long?)
    @Query("DELETE FROM entry_tags WHERE entryId=:id AND tagId IN (:start,:end)")
    suspend fun clearStatus(id: Long, start: Long, end: Long)
    @Transaction
    suspend fun transition(id: Long, bundleId: Long, done: Boolean) {
        val b = bundle(bundleId)
        val start = b.workflowTagId ?: return
        val end = b.completionTagId ?: return
        require(contents(bundleId).any { it.id == id })
        val target = if (done) end else start
        if (target in tagIds(id)) return
        clearStatus(id, start, end)
        insertEntryTags(listOf(EntryTagCrossRef(id, target)))
        record(StatusEvent(entryId = id, completed = done))
    }
    @Transaction
    suspend fun swapTags(a: TagEntity, b: TagEntity) {
        editTag(a.copy(position = b.position))
        editTag(b.copy(position = a.position))
    }
    @Query("SELECT * FROM checklist_items WHERE dueAt IS NOT NULL")
    fun datedTasks(): Flow<List<ChecklistItemEntity>>
    @Query("SELECT * FROM checklist_items WHERE isComplete = 1 AND completedAt IS NOT NULL")
    fun completedTasks(): Flow<List<ChecklistItemEntity>>

    @Query("SELECT count(*) FROM bundles WHERE parentId IS NULL AND archived=0")
    suspend fun rootCount(): Int

    @Transaction
    suspend fun setupDashboard() {
        if (rootCount() > 0) return
        val daily = newStack(BundleEntity(title="Daily Tasks", pinned=true))
        listOf("Personal", "Shopping", "Workout").forEachIndexed { index, name ->
            val tag = insertTag(TagEntity(bundleId=daily,name=name,
                color=listOf("#308B62","#F6924E","#8566CB")[index],position=index+1))
            val list = insertEntry(EntryEntity(bundleId=daily,type=EntryTypes.CHECKLIST,title=name))
            insertEntryTags(listOf(EntryTagCrossRef(list,tag)))
        }
        val cover = newStack(BundleEntity(title="Entertainment",description="Movies · Anime · Games"))
        listOf("Movies","Anime","Games").forEach { name ->
            val child = newStack(BundleEntity(parentId=cover,title=name))
            val start = insertTag(TagEntity(bundleId=child,name="Planned",color="#8566CB",position=1))
            val done = insertTag(TagEntity(bundleId=child,name="Completed",color="#308B62",position=2))
            configure(child,start,done)
        }
    }

    // Read large image boards in slices smaller than the Android CursorWindow.
    @Query("SELECT entryId, '' AS objectsJson, viewportX, viewportY, zoom, updatedAt FROM canvases WHERE entryId=:id")
    suspend fun boardHeader(id:Long): CanvasEntity?
    @Query("SELECT substr(CAST(objectsJson AS BLOB),:offset,262144) FROM canvases WHERE entryId=:id")
    suspend fun boardPart(id:Long,offset:Int):ByteArray
    @Transaction
    suspend fun readBoard(id:Long):CanvasEntity? {
        val header=boardHeader(id) ?: return null
        val out=java.io.ByteArrayOutputStream()
        do {
            val part=boardPart(id,out.size()+1)
            out.write(part)
        } while(part.size==262144)
        return header.copy(objectsJson=out.toString("UTF-8"))
    }
    @Query("UPDATE entries SET body=:text, updatedAt=:now WHERE id=:id")
    suspend fun updateBoardText(id:Long,text:String,now:Long)
    @Transaction
    suspend fun saveBoard(id:Long,json:String,text:String) {
        val canvas=CanvasEntity(entryId=id,objectsJson=json)
        saveCanvas(canvas)
        updateBoardText(id,text,canvas.updatedAt)
    }
    @Query("SELECT EXISTS(SELECT 1 FROM canvases WHERE entryId=:id AND objectsJson=:raw)")
    suspend fun matchesBoard(id:Long,raw:String):Boolean

    @Transaction
    suspend fun saveSharedBoard(id:Long,shown:String?,data:String,text:String):Boolean{
        // A pull can finish between pointer-down and pointer-up. Compare and
        // integrate in this Room transaction so the last gesture cannot undo it.
        if(shown==null || !matchesBoard(id,shown)){
            val current=readBoard(id)?.objectsJson
            if(current!=null && current!=shown && current.startsWith("{")){
                val joined=com.foliospace.Collaboration.board(shown,data,current)
                saveBoard(id,joined,com.foliospace.Collaboration.caption(joined))
                return joined!=data
            }
        }
        saveBoard(id,data,text.take(60000))
        return false
    }
    @Query("SELECT * FROM tags ORDER BY name")
    fun allTags(): Flow<List<TagEntity>>

    @Query("UPDATE attachments SET uri=:uri,name=:name,sizeBytes=:bytes,mimeType=:mime WHERE id=:id")
    suspend fun relink(id:Long,uri:String,name:String,bytes:Long,mime:String)

    @Query("UPDATE checklist_items SET position=:position WHERE id=:id")
    suspend fun setPosition(id:Long,position:Int)

    @Transaction
    suspend fun moveTask(item:ChecklistItemEntity,step:Int) {
        val rows=tasks(item.entryId).sortedWith(compareBy<ChecklistItemEntity>{it.position}.thenBy{it.id}).toMutableList()
        val peers=rows.indices.filter { rows[it].isComplete==item.isComplete }
        val from=peers.indexOfFirst { rows[it].id==item.id }
        if(from<0 || step !in listOf(-1,1)) return
        val to=peers.getOrNull(from+step) ?: return
        java.util.Collections.swap(rows,peers[from],to)
        rows.forEachIndexed { i,row -> if(row.position!=i) setPosition(row.id,i) }
    }
}

internal val inlineFile=Regex("""(?m)^!\[\[file:(\d+)]]$""")

data class StackCount(val bundleId:Long,val total:Int)
