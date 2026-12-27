package com.foliospace

import android.appwidget.AppWidgetManager
import android.widget.TextView
import com.foliospace.data.*
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class StackSourceTest {
    val ctx=RuntimeEnvironment.getApplication()
    @Before fun before(){FolioDatabase.closeForRestore()}
    @After fun after(){FolioDatabase.closeForRestore()}
    @Test fun ringUsesDistinctColoursAndStarterTags()=runBlocking {
        val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
        val colors=(1..12).map{
            val id=repo.createBundle(null,"Stack "+it)
            repo.observeTags(id).first().single().color
        }
        assertEquals(12,colors.distinct().size)
        val red=Color.Red
        assertEquals(listOf(red,Color.Blue),segments(listOf(red,Color.Blue,red),Color.White))
        assertEquals(5,segments(colors.take(5).map{safeColor(it)},Color.Black).size)
    }
    @Test fun rolloverChangesOnlyTodayProjection()=runBlocking {
        val dao=FolioDatabase.getInstance(ctx).folioDao()
        val today=dayWindow(LocalDate.now())
        val id=dao.addWidgetTask(0,0,"Yesterday",today.first-1)
        dao.addWidgetTask(0,id,"Today",today.first)
        assertEquals(1,dao.widgetTasks(0,taskStart("Refresh Every Day",today.first),today.second).size)
        assertEquals(2,dao.widgetTasks(0,taskStart("Keep Forever",today.first),today.second).size)
        assertEquals(2,dao.widgetTasks(id,today.first,today.second).size)
        assertEquals(2,dao.observeTodayTasks(Long.MIN_VALUE,today.second).first().size)
    }
    @Test fun perWidgetSourceAndMissingLink()=runBlocking {
        val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
        val manager=Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
        val widget=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        val stack=repo.createBundle(null,"Kitchen")
        repo.createEntry(stack,EntryTypes.NOTE,"Recipe")
        val id=repo.createEntry(stack,EntryTypes.CHECKLIST,"Shopping")
        val t=repo.addTracker("Water","counter","",8.0,stack)
        val picker=repo.widgetChoices(0)
        assertEquals(listOf("Kitchen / Shopping"),picker.filter{it.item>0}.map{it.label})
        assertEquals(1,repo.widgetChoices(1).count{it.item>0})
        for(type in 2..4)assertTrue(repo.widgetChoices(type).any{it.item==t &&it.stack==stack})
        repo.linkSource(ctx,widget,0,picker.single{it.item==id},"",null)
        assertEquals(stack,ctx.widgetPrefs(widget).getLong("stackId",0))
        repo.dao.addWidgetTask(id,0,"Carrots",System.currentTimeMillis())
        assertTrue(refreshWidgets(ctx))
        val row=repo.dao.tasks(id).single()
        assertTrue(refreshWidgets(ctx,command=widgetIntent(ctx,widget,"complete",row.id)))
        assertTrue(repo.dao.tasks(id).single().isComplete)
        repo.dao.archiveBundle(stack,true,System.currentTimeMillis())
        assertTrue(refreshWidgets(ctx))
        assertTrue(manager.getViewFor(widget).findViewById<TextView>(R.id.relink).text.contains("relink"))
        assertTrue(repo.widgetChoices(1).none{it.stack==stack})
    }
    @Test fun configureAndEditLinkedWidget(){
        // The test application does not start AndroidX Startup's WorkManager provider.
        val work=try { androidx.work.WorkManager.getInstance(ctx) } catch(_:IllegalStateException) {
            androidx.work.WorkManager.initialize(ctx,androidx.work.Configuration.Builder().build())
            androidx.work.WorkManager.getInstance(ctx)
        }
        val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
        val manager=Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
        val widget=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        val (stack,item)=runBlocking(Dispatchers.IO){
            val kitchen=repo.createBundle(null,"Kitchen")
            kitchen to repo.createEntry(kitchen,EntryTypes.CHECKLIST,"Groceries")
        }
        val launch=android.content.Intent(ctx,WidgetSetup::class.java)
            .setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).putExtra(WIDGET_ID,widget)
        fun waitFor(predicate:()->Boolean) {
            repeat(500){
                Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
                if(predicate())return
                Thread.sleep(10)
            }
            fail("Widget configuration did not settle")
        }
        fun controls(v:android.view.View):List<android.view.View> = listOf(v)+
            if(v is android.view.ViewGroup)(0 until v.childCount).flatMap{controls(v.getChildAt(it))} else emptyList()
        val setup=Robolectric.buildActivity(WidgetSetup::class.java,launch).setup()
        val a=setup.get()
        fun fields()=controls(a.window.decorView)
        waitFor{fields().filterIsInstance<android.widget.Button>().any{it.text=="Save"}}
        val source=fields().filterIsInstance<android.widget.Spinner>().first()
        source.setSelection((0 until source.count).single{source.getItemAtPosition(it)=="Kitchen / Groceries"})
        fields().filterIsInstance<android.widget.Button>().first{it.text=="Save"}.performClick()
        waitFor{a.isFinishing}
        assertEquals(android.app.Activity.RESULT_OK,Shadows.shadowOf(a as android.app.Activity).resultCode)
        assertEquals(stack,ctx.widgetPrefs(widget).getLong("stackId",0))
        assertEquals(item,ctx.widgetPrefs(widget).getLong("source",0))
        waitFor{work.getWorkInfosForUniqueWork("folio-widget-check").get().any{!it.state.isFinished}}
        setup.pause().stop().destroy()
        val editor=Robolectric.buildActivity(WidgetDialog::class.java,widgetIntent(ctx,widget,"edit",dialog=true)).setup()
        fun spinners()=controls(editor.get().window.decorView).filterIsInstance<android.widget.Spinner>()
        waitFor{spinners().isNotEmpty()}
        assertEquals("Kitchen / Groceries",spinners().first().selectedItem)
        editor.pause().stop().destroy()
    }
}
