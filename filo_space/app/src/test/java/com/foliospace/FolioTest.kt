package com.foliospace

import androidx.room.Room
import com.foliospace.data.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FolioTest {
    @Test fun launchHome() {
        Robolectric.buildActivity(MainActivity::class.java).setup().use {
            assertFalse(it.get().isFinishing)
        }
    }

    @Test fun backupRoundTrip() {
        val context = RuntimeEnvironment.getApplication()
        val uri = android.net.Uri.fromFile(java.io.File(context.cacheDir, "test.zip"))
        fun repo() = FolioRepository(FolioDatabase.getInstance(context).folioDao())
        try {
            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                val id = repo().createEntry(null, EntryTypes.NOTE, "Backup test")
                val note = repo().observeEntry(id).first()!!
                repo().saveEntry(note.copy(body = "**Saved**", textSizeSp = 22))
                val cover=java.io.File(context.filesDir,"attachments/cover.bin")
                cover.parentFile!!.mkdirs()
                cover.writeText("cover-data")
                val prefs=context.getSharedPreferences("folio_preferences",0)
                prefs.edit().putString("cover",androidx.core.content.FileProvider.getUriForFile(context,context.packageName+".fileprovider",cover).toString()).commit()
                FolioBackup.export(context, uri)
                repo().deleteEntry(note)
                FolioBackup.restore(context, uri)
                cover.delete()
                assertEquals("cover-data",context.contentResolver.openInputStream(android.net.Uri.parse(prefs.getString("cover","")))!!.bufferedReader().use{it.readText()})
                val restored = repo().observeEntry(id).first()!!
                assertEquals("**Saved**", restored.body)
                assertEquals(22, restored.textSizeSp)
            }
        } finally { FolioDatabase.closeForRestore() }
    }

    @Test fun nestedCopyAndMove() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), FolioDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            runBlocking {
                val dao = db.folioDao()
                val repo = FolioRepository(dao)
                val root = repo.createBundle(null, "Daily")
                val child = repo.createBundle(root, "Personal")
                val list = repo.createEntry(child, EntryTypes.CHECKLIST, "Packing")
                val tag = repo.createTag(child, "Travel", "#123456", 0)
                dao.insertEntryTags(listOf(EntryTagCrossRef(list, tag)))
                repo.addChecklistItem(list, "Passport", 0)
                val task = dao.tasks(list).single()
                repo.renameTask(task.id, "Ticket")
                repo.setChecklistItemDue(task, 100)
                assertEquals(list, repo.searchEntries("ticket").first().single().id)
                assertEquals(1, repo.observeTodayTasks(0, 200).first().size)
                assertTrue(runCatching { repo.moveBundle(dao.bundle(root), child) }.isFailure)
                repo.setBundleArchived(dao.bundle(root), true)
                assertTrue(repo.searchEntries("Ticket").first().isEmpty())
                assertTrue(repo.observeTodayTasks(0, 200).first().isEmpty())
                repo.setBundleArchived(dao.bundle(root), false)
                repo.duplicateBundle(dao.bundle(root))
                val copy = repo.observeBundles(null).first().single { it.id != root }
                val nested = dao.children(copy.id).single()
                val entry = dao.contents(nested.id).single()
                assertEquals("Ticket", dao.tasks(entry.id).single().text)
                assertNotEquals(tag, dao.tagIds(entry.id).single())
                repo.setEntryArchived(entry, true)
                assertEquals(entry.id, repo.observeArchivedEntries().first().single().id)
                repo.setEntryArchived(entry, false)
                repo.moveEntry(entry, null)
                assertTrue(dao.tagIds(entry.id).isEmpty())
                assertEquals(listOf(tag), dao.tagIds(list))
                assertEquals(entry.id, repo.observeEntries(null).first().single().id)
            }
        } finally { db.close() }
    }
    @Test fun workflowKeepsHistoryAndUnrelatedTags() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), FolioDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            runBlocking {
                val dao = db.folioDao()
                val repo = FolioRepository(dao)
                val b = repo.createBundle(null, "Films")
                val e = repo.createEntry(b, EntryTypes.NOTE, "Watch this")
                val first = repo.createTag(b, "Watchlist", "#000000", 0)
                val last = repo.createTag(b, "Watched", "#558855", 1)
                val extra = repo.createTag(b, "Comedy", "#222222", 2)
                dao.configure(b,first,last)
                dao.insertEntryTags(listOf(EntryTagCrossRef(e,first),EntryTagCrossRef(e,extra)))
                dao.transition(e,b,true)
                dao.transition(e,b,true)
                assertEquals(setOf(last,extra),dao.tagIds(e).toSet())
                dao.transition(e,b,false)
                assertEquals(setOf(first,extra),dao.tagIds(e).toSet())
                assertEquals(2,dao.history().first().size)
                assertEquals(1,dao.history().first().count { it.completed })
                assertEquals(e,repo.observeEntries(b,first).first().single().id)
            }
        } finally { db.close() }
    }

    @Test fun migrationFromSix() {
        FolioDatabase.closeForRestore() // Use this test’s own temporary database directory.
        val context = RuntimeEnvironment.getApplication()
        try {
            runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                val dao = FolioDatabase.getInstance(context).folioDao()
                val id = dao.insertBundle(BundleEntity(title = "Retained"))
                FolioDatabase.closeForRestore()
                android.database.sqlite.SQLiteDatabase.openDatabase(context.getDatabasePath("folio.db").path,null,0).use {
                    it.execSQL("DROP TABLE status_events")
                    it.version = 6
                }
                val migrated = FolioDatabase.getInstance(context).folioDao()
                assertEquals("Retained", migrated.bundle(id).title)
                assertTrue(migrated.history().first().isEmpty())
            }
        } finally { FolioDatabase.closeForRestore() }
    }

    @Test fun analyticsRespectType() {
        val logs = listOf(TrackerLogEntity(trackerId=1,value=1.0,loggedAt=2),
            TrackerLogEntity(trackerId=1,value=3.0,loggedAt=1))
        assertEquals(4.0,daily("counter",logs),0.0001)
        assertEquals(2.0,daily("rating",logs),0.0001)
        assertEquals(1.0,daily("percentage",logs),0.0001)
    }
    @Test fun heatmapCalendarAndSources() {
        val today = java.time.LocalDate.of(2026,3,9)
        fun stamp(back: Long) = today.minusDays(back).atTime(12,30).atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
        val note = EntryEntity(id=1,type=EntryTypes.NOTE,title="Notes",createdAt=stamp(2),updatedAt=stamp(1))
        val list = EntryEntity(id=2,type=EntryTypes.CHECKLIST,title="Tasks")
        val task = ChecklistItemEntity(entryId=2,text="Pack",isComplete=true,completedAt=stamp(0))
        val tracker = TrackerEntity(id=3,name="Study")
        fun feed(notes: Boolean) = activityDays(today,listOf(note,list),
            listOf(task, task.copy(isComplete=false), task.copy(entryId=999)),
            listOf(StatusEvent(entryId=1,completed=true,changedAt=stamp(0)),
                StatusEvent(entryId=1,completed=false,changedAt=stamp(1))),
            listOf(tracker),listOf(0L,76L,77L).map { TrackerLogEntity(trackerId=3,value=2.0,loggedAt=stamp(it)) },notes)
        val days = feed(false)
        assertEquals(77,days.size)
        assertEquals(1,days.first().second.size)
        assertEquals(3,days.last().second.size)
        assertEquals(4,days.sumOf { it.second.size })
        assertEquals(1,feed(true)[74].second.size)
        assertEquals(0,days[75].second.size)
    }
    @Test fun heatmapAppliesColourToActiveCells() {
        val empty = androidx.compose.ui.graphics.Color.LightGray
        val chosen = androidx.compose.ui.graphics.Color.Magenta
        assertEquals(empty,heatColor(empty,chosen,0,10))
        assertEquals(chosen,heatColor(empty,chosen,10,10))
        assertNotEquals(chosen,heatColor(empty,chosen,2,10))
        assertNotEquals(empty,heatColor(empty,chosen,2,10))
    }
    @Test fun dashboardReceivesUndatedTasksAndLogs() {
        val db = Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(), FolioDatabase::class.java)
            .allowMainThreadQueries().build()
        try {
            runBlocking {
                val dao = db.folioDao()
                val repo = FolioRepository(dao)
                val id = repo.createEntry(null,EntryTypes.CHECKLIST,"Shopping")
                repo.addChecklistItem(id,"Apples",0)
                val task = dao.tasks(id).single()
                val tracker = repo.addTracker("Walk","counter","km",5.0)
                fun today() = java.time.LocalDate.now()
                suspend fun count() = activityDays(today(),repo.searchEntries("").first(),
                    dao.completedTasks().first(),dao.history().first(),repo.observeTrackers().first(),
                    dao.allLogs().first(),false).last().second.size
                assertEquals(0,count())
                repo.setChecklistItemComplete(task,true)
                assertEquals(1,count())
                repo.logTrackerValue(tracker,3.0)
                assertEquals(2,count())
                repo.setChecklistItemCompletion(task.id,false)
                assertEquals(1,count())
                repo.deleteTrackerLog(dao.allLogs().first().single())
                assertEquals(0,count())
            }
        } finally { db.close() }
    }

    @Test fun canvasConversionAndLargeBoard() {
        val old = CanvasEntity(entryId=1, viewportX=50f, viewportY=-10f, zoom=2f,
            objectsJson="""[{"points":[[30,40],[70,100]],"color":"#885B7CFA","width":18},{"points":[[20,60]],"color":"#FF112233","width":32,"label":"Study"}]""")
        val board = toBoard(old,2.0) { error("unexpected photo") }
        assertEquals(25.0,board.getDouble("x"),0.01)
        assertEquals(-5.0,board.getDouble("y"),0.01)
        val objects = board.getJSONArray("objects")
        assertEquals("Marker",objects.getJSONObject(0).getString("kind"))
        assertEquals("Study",objects.getJSONObject(1).getString("text"))
        val db=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),FolioDatabase::class.java)
            .allowMainThreadQueries().build()
        try { runBlocking {
            val dao=db.folioDao()
            val repo=FolioRepository(dao)
            val id=repo.createEntry(null, EntryTypes.CANVAS, "Studio")
            val bytes=board.put("sample","🎨".repeat(550000)).toString()
            dao.saveBoard(id,bytes,"Study")
            assertEquals(bytes,dao.readBoard(id)!!.objectsJson)
            val entry=repo.searchEntries("Study").first().single()
            repo.duplicateEntry(entry)
            val copy=repo.searchEntries("Study").first().single { it.id!=id }
            assertEquals(bytes,dao.readBoard(copy.id)!!.objectsJson)
        } } finally { db.close() }
    }

    @Test fun accentReadability() {
        for (bg in listOf(androidx.compose.ui.graphics.Color.White,androidx.compose.ui.graphics.Color.Black,
            androidx.compose.ui.graphics.Color(0xFFF8EEDD))) {
            val result=readableAccent(bg,bg)
            assertNotEquals(bg,result)
        }
        val original=androidx.compose.ui.graphics.Color(0xFF164C39)
        assertEquals(original,readableAccent(original,androidx.compose.ui.graphics.Color.White))
    }
    @Test fun reorderAndRelink() {
        val db=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),FolioDatabase::class.java).allowMainThreadQueries().build()
        try { runBlocking {
            val dao=db.folioDao()
            val repo=FolioRepository(dao)
            val list=repo.createEntry(null,EntryTypes.CHECKLIST,"Today")
            listOf("First","Done","Last").forEachIndexed { i,text -> repo.addChecklistItem(list,text,i) }
            val rows=dao.observeChecklistItems(list).first()
            repo.setChecklistItemCompletion(rows[1].id,true)
            repo.renameTask(rows[2].id,"Changed")
            dao.moveTask(rows[2],-1)
            val result=dao.observeChecklistItems(list).first()
            assertEquals(listOf("Changed","Done","First"),result.map{it.text})
            assertTrue(result[1].isComplete)
            val id=dao.insertAttachment(AttachmentEntity(entryId=list,uri="content://old",name="old",mimeType="text/plain",sizeBytes=3))
            dao.relink(id,"content://new","file",65,"image/jpeg")
            val file=dao.observeAttachments().first().single()
            assertEquals(list,file.entryId)
            assertEquals(65L,file.sizeBytes)
            assertEquals("content://new",file.uri)
        } } finally { db.close() }
    }
    @Test fun widgetCalendarBoundaries() {
        val zone=java.time.ZoneId.of("America/New_York")
        for((date,hours) in listOf("2026-03-08" to 23,"2026-11-01" to 25)) {
            val day=java.time.LocalDate.parse(date)
            val (start,end)=dayWindow(day,zone)
            assertEquals(hours*3600000L,end-start)
            assertEquals(dayWindow(day.plusDays(1),zone).first,end)
        }
    }
    @Test fun todayWidgetCompletesOnlyDueTask() {
        val ctx=RuntimeEnvironment.getApplication()
        val manager=org.robolectric.Shadows.shadowOf(android.appwidget.AppWidgetManager.getInstance(ctx))
        val widget=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        try { runBlocking(kotlinx.coroutines.Dispatchers.IO) {
            val dao=FolioDatabase.getInstance(ctx).folioDao()
            val repo=FolioRepository(dao)
            val id=repo.createEntry(null,EntryTypes.CHECKLIST,"Today")
            repo.addChecklistItem(id,"Buy rice",0)
            val task=dao.tasks(id).single()
            refreshWidgets(ctx,task.id)
            assertFalse(dao.tasks(id).single().isComplete)
            repo.setChecklistItemDue(task,System.currentTimeMillis())
            refreshWidgets(ctx)
            fun body()=manager.getViewFor(widget).findViewById<android.widget.TextView>(R.id.widget_body).text.toString()
            assertTrue(body().contains("Buy rice"))
            refreshWidgets(ctx,task.id)
            assertTrue(dao.tasks(id).single().isComplete)
            val finished=manager.getViewFor(widget).findViewById<android.widget.TextView>(R.id.widget_body)
            assertEquals("Buy rice",body())
            assertNotNull(finished.compoundDrawables[0])
            assertEquals("Reopen Buy rice",finished.contentDescription.toString())
            assertTrue((finished.text as android.text.Spanned).getSpans(0,finished.length(),android.text.style.StrikethroughSpan::class.java).isNotEmpty())
        } } finally { FolioDatabase.closeForRestore() }
    }
    @Test fun duplicateInlineMedia() {
        val db=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),FolioDatabase::class.java).allowMainThreadQueries().build()
        try { runBlocking {
            val dao=db.folioDao()
            val repo=FolioRepository(dao)
            val id=repo.createEntry(null,EntryTypes.NOTE,"Photo")
            val file=dao.insertAttachment(AttachmentEntity(entryId=id,uri="content://photo",name="image",mimeType="image/jpeg",sizeBytes=500))
            val note=repo.observeEntry(id).first()!!.copy(body="Before\n![[file:$file]]\nAfter")
            repo.saveEntry(note)
            repo.duplicateEntry(note)
            val copy=repo.searchEntries("Photo").first().single { it.id!=id }
            val newFile=dao.entryMedia(copy.id).single()
            assertNotEquals(file,newFile.id)
            assertEquals("Before\n![[file:${newFile.id}]]\nAfter",copy.body)
            assertEquals("content://photo",newFile.uri)
        } } finally { db.close() }
    }

    @Test fun linksInNotes() {
        assertEquals(listOf("https://example.org/abc","http://example.net/a_(b)"),
          noteLinks("See (https://example.org/abc). https://example.org/abc and http://example.net/a_(b)!"))
    }
    @Test fun drawingExportRejectsInvalidDataAndPreservesPng() {
        val cache=RuntimeEnvironment.getApplication().cacheDir
        val png="iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+jRZkAAAAASUVORK5CYII="
        assertTrue(runCatching { stageDrawing(cache,"aGVsbG8=") }.isFailure)
        val file=stageDrawing(cache,png)
        try { assertArrayEquals(android.util.Base64.decode(png,0),file.readBytes()) }
        finally { file.delete() }
    }
}
