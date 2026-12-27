package com.foliospace

import android.appwidget.AppWidgetManager
import android.view.View
import android.view.ViewGroup
import android.widget.*
import com.foliospace.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34],qualifiers="w390dp-h844dp-mdpi")
class WidgetDialogTest {
    private fun children(root:View):List<View> = listOf(root)+if(root is ViewGroup)
        (0 until root.childCount).flatMap{children(root.getChildAt(it))} else emptyList()
    private fun until(done:()->Boolean){
        val main=Shadows.shadowOf(android.os.Looper.getMainLooper())
        for(n in 1..200){
            main.idle()
            if(done())return
            Thread.sleep(15)
        }
        fail("Timed out in widget form")
    }
    @Test fun plusAddsTaskAndRowBroadcastsWithoutOpeningMain(){
        val ctx=RuntimeEnvironment.getApplication()
        FolioDatabase.closeForRestore()
        val manager=Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
        val id=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        try {
            runBlocking(Dispatchers.IO){assertTrue(refreshWidgets(ctx))}
            val app=Shadows.shadowOf(ctx)
            val widget=manager.getViewFor(id)
            assertTrue(widget.findViewById<View>(R.id.widget_add).performClick())
            val intent=app.nextStartedActivity
            assertEquals(WidgetDialog::class.java.name,intent.component?.className)
            assertEquals("task",intent.action)
            Robolectric.buildActivity(WidgetDialog::class.java,intent).setup().use { controller->
                val activity=controller.get()
                fun views()=children(activity.window.decorView)
                until{views().filterIsInstance<EditText>().isNotEmpty()}
                assertTrue(views().filterIsInstance<EditText>().single().isFocused)
                views().filterIsInstance<EditText>().single().setText("Read a chapter")
                views().filterIsInstance<Button>().first{it.text=="Add"}.performClick()
                until{activity.isFinishing}
            }
            val dao=FolioDatabase.getInstance(ctx).folioDao()
            val day=dayWindow(LocalDate.now())
            val row=runBlocking(Dispatchers.IO){
                refreshWidgets(ctx)
                dao.widgetTasks(0,day.first,day.second).single()
            }
            assertEquals("Read a chapter",row.text)
            val body=manager.getViewFor(id).findViewById<TextView>(R.id.widget_body)
            assertTrue(body.performClick())
            until{app.broadcastIntents.any{it.component?.className==WidgetAction::class.java.name}}
            assertNull(app.nextStartedActivity)
            val broadcast=app.broadcastIntents.last{it.component?.className==WidgetAction::class.java.name}
            assertEquals("complete",broadcast.action)
            assertEquals(row.id,broadcast.getLongExtra("ref",-1))
            runBlocking(Dispatchers.IO){refreshWidgets(ctx,command=broadcast)}
            assertTrue(runBlocking(Dispatchers.IO){dao.tasks(row.entryId).single().isComplete})
        }finally{FolioDatabase.closeForRestore()}
    }
}
