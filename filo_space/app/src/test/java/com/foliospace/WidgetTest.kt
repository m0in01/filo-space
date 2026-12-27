package com.foliospace

import android.appwidget.AppWidgetManager
import android.graphics.*
import android.view.View
import android.widget.*
import com.foliospace.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk=[34],qualifiers="w390dp-h844dp-xxhdpi")
class WidgetTest {
    private val ctx=RuntimeEnvironment.getApplication()
    private val manager=Shadows.shadowOf(AppWidgetManager.getInstance(ctx))
    @Before fun clear(){FolioDatabase.closeForRestore()}
    @After fun end(){FolioDatabase.closeForRestore()}

    @Test fun checklistAndUndoAreScoped() {
        val id=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        val other=manager.createWidget(TodayWidget::class.java,R.layout.widget)
        runBlocking(Dispatchers.IO){
            val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
            val list=repo.createEntry(null,EntryTypes.CHECKLIST,"My list")
            ctx.widgetPrefs(id).edit().putString("text","#E1C2A0").putString("paper","#121314").putString("accent","#BE56DE").commit()
            repo.dao.addWidgetTask(list,0,"One",System.currentTimeMillis())
            repo.dao.addWidgetTask(list,0,"Two",System.currentTimeMillis())
            val t=repo.dao.tasks(list).last().id
            ctx.widgetPrefs(id).edit().putLong("source",list).putString("title","Studio").commit()
            suspend fun send(w:Int,action:String,ref:Long=0){
                assertTrue(refreshWidgets(ctx,command=widgetIntent(ctx,w,action,ref)))
            }
            send(other,"complete",t)
            assertFalse(repo.dao.tasks(list).last().isComplete)
            val scrollTap=widgetIntent(ctx,id,"row").putExtra("rowId",t).putExtra("operation","complete")
            assertTrue(refreshWidgets(ctx,command=scrollTap))
            assertTrue(repo.dao.tasks(list).last().isComplete)
            val root=manager.getViewFor(id)
            assertTrue(root.findViewById<TextView>(R.id.widget_body).text.contains("One"))
            val last=root.findViewById<LinearLayout>(R.id.widget_rows).getChildAt(0) as TextView
            assertEquals(Color.parseColor("#E1C2A0"),root.findViewById<TextView>(R.id.widget_body).currentTextColor)
            assertEquals(Color.parseColor("#BE56DE"),root.findViewById<TextView>(R.id.widget_action).currentTextColor)
            assertTrue(last.text.contains("Two"))
            assertTrue((last.text as android.text.Spanned).getSpans(0,last.text.length,android.text.style.StrikethroughSpan::class.java).isNotEmpty())
            send(id,"done")
            fun view(w:Int,k:Int)=manager.getViewFor(w).findViewById<TextView>(k).text.toString()
            assertTrue(view(id,R.id.widget_body).contains("Two"))
            assertEquals("Studio",view(id,R.id.widget_title))
            assertFalse(view(other,R.id.widget_body).contains("Two"))
            assertTrue(refreshWidgets(ctx,command=widgetIntent(ctx,id,"row").putExtra("rowId",t).putExtra("operation","reopen")))
            assertFalse(repo.dao.tasks(list).last().isComplete)
            val inbox=repo.dao.addWidgetTask(0,0,"Lunch",System.currentTimeMillis())
            assertEquals(inbox,repo.dao.addWidgetTask(0,inbox,"Plan",System.currentTimeMillis()))
            val range=dayWindow(LocalDate.now())
            assertEquals(2,repo.dao.widgetTasks(0,range.first,range.second).size)
        }
    }

    @Test fun alphaAffectsOnlyBackground(){
        val id=manager.createWidget(HeatWidget::class.java,R.layout.widget_heat)
        runBlocking(Dispatchers.IO){
            for(value in listOf(100,50,0)){
                ctx.widgetPrefs(id).edit().putInt("opacity",value).commit()
                assertTrue(refreshWidgets(ctx))
                val root=manager.getViewFor(id)
                val drawable=root.findViewById<ImageView>(R.id.card_paper).drawable
                val bg=(drawable as android.graphics.drawable.BitmapDrawable).bitmap
                assertEquals((value*255+50)/100,Color.alpha(bg.getPixel(bg.width/2,bg.height/2)))
                assertEquals(255,Color.alpha(root.findViewById<TextView>(R.id.heat_title).currentTextColor))
            }
        }
    }

    @Test fun progressAndHeatActions(){
        val tracker=manager.createWidget(ProgressWidget::class.java,R.layout.widget)
        val heat=manager.createWidget(HeatWidget::class.java,R.layout.widget_heat)
        runBlocking(Dispatchers.IO){
            val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
            val t=repo.addTracker("Breaks","counter","",4.0)
            suspend fun send(id:Int,op:String,ref:Long=0)=assertTrue(refreshWidgets(ctx,command=widgetIntent(ctx,id,op,ref)))
            send(tracker,"log",t)
            val log=repo.dao.allLogs().first().single()
            assertEquals(1.0,log.value,0.0)
            assertTrue(manager.getViewFor(heat).findViewById<ImageView>(R.id.widget_map).contentDescription.contains("1 active"))
            ctx.getSharedPreferences("folio_preferences",0).edit().putString("heat","#E246A2").commit()
            assertTrue(refreshWidgets(ctx))
            val map=manager.getViewFor(heat).findViewById<ImageView>(R.id.widget_map)
            assertFalse(map.isClickable)
            val image=(map.drawable as android.graphics.drawable.BitmapDrawable).bitmap
            assertEquals(Color.parseColor("#E246A2"),image.getPixel(image.width-16,image.height-16))
            send(tracker,"undo",log.id)
            assertTrue(repo.dao.allLogs().first().isEmpty())
        }
    }

    @Test fun contrastRecovery(){
        for(bg in listOf(Color.BLACK,Color.WHITE,Color.BLUE,Color.YELLOW)){
            assertTrue(androidx.core.graphics.ColorUtils.calculateContrast(against(bg,bg),bg)>=4.5)
        }
    }
    @Test fun renderedSizes(){
        val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
        val day=LocalDate.now()
        val data=WidgetData(ctx,repo,day)
        val px=ctx.resources.displayMetrics.density
        assertEquals(3f,px,.01f)
        runBlocking(Dispatchers.IO) {
            val list=repo.createEntry(null,EntryTypes.CHECKLIST,"Wednesday")
            listOf("Morning walk","Review the draft","Water the basil","Pick up film","Call Jules","Pack for Friday","Send the deck").forEachIndexed{i,label->
                repo.dao.insertChecklistItem(ChecklistItemEntity(entryId=list,text=label,position=i,dueAt=dayWindow(day).first+i,isComplete=i>=5))
            }
            repo.dao.insertEntry(EntryEntity(title="Studio ideas",type=EntryTypes.NOTE,body="Try a warmer paper for the new prints. Start with the small coastal series."))
            val t=repo.addTracker("Reading","duration","min",45.0)
            for(i in 0..76) {
                val start=dayWindow(day.minusDays(i.toLong())).first
                val n=if(i==0)3 else ((i*31+i*i*7+3)%13-3).coerceIn(0,6)
                repeat(n){repo.logTrackerValue(t,10.0,start+it*60000)}
            }
        }
        fun draw(type:Int,name:String,w:Int=160,h:Int=160) {
            val views=runBlocking(Dispatchers.IO){data.render(100+type,type,w,h)}
            val root=views.apply(ctx,FrameLayout(ctx))
            if(type==0){
                val list=root.findViewById<ListView>(R.id.task_scroll)
                if(list.visibility==View.VISIBLE){
                    val service=Robolectric.buildService(TaskRows::class.java).create().get()
                    val factory=service.onGetViewFactory(android.content.Intent().putExtra(WIDGET_ID,100))
                    factory.onDataSetChanged()
                    assertEquals(7,factory.count)
                    list.adapter=object:BaseAdapter(){
                        override fun getCount()=factory.count
                        override fun getItem(i:Int)=i
                        override fun getItemId(i:Int)=factory.getItemId(i)
                        override fun getView(i:Int,recycled:View?,parent:android.view.ViewGroup)=factory.getViewAt(i)!!.apply(ctx,parent)
                    }
                }
            }
            val x=(px*w).toInt()
            val y=(px*h).toInt()
            root.measure(View.MeasureSpec.makeMeasureSpec(x,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(y,View.MeasureSpec.EXACTLY))
            root.layout(0,0,x,y)
            if(w>h*1.2f){
                val card=root.findViewById<View>(R.id.card_paper)
                assertTrue(card.width<=x*.85f)
                assertTrue(card.height<=(if(type==0)160 else 144)*px)
                assertEquals((x-card.width)/2,card.left)
            }
            if(type!=3)assertTrue(root.findViewById<View>(R.id.widget_add).height>0) else assertNull(root.findViewById<View>(R.id.widget_add))
            if(type!=3){
                val card=root.findViewById<View>(R.id.card_paper)
                assertTrue(card.width<x && card.height<y)
                if(name=="tasks" || name=="compact")assertEquals(card.width,card.height)
                if(name=="wideTasks")assertTrue(card.width>card.height*1.65)
                if(name=="tall")assertTrue(card.height>card.width*1.5)
            }
            if(type==0){
                val list=root.findViewById<ListView>(R.id.task_scroll)
                if(list.visibility==View.VISIBLE){
                    val first=list.getChildAt(0) as TextView
                    assertTrue(first.compoundDrawables[0].intrinsicWidth>=16*px)
                    assertFalse(first.text.contains("○"))
                }
            }
            if(type==3){
                assertTrue(root.findViewById<TextView>(R.id.heat_count).text.toString().toInt()>0)
                assertTrue(root.findViewById<View>(R.id.card_paper).width<x)
                val image=root.findViewById<ImageView>(R.id.widget_map)
                assertEquals(ImageView.ScaleType.FIT_CENTER,image.scaleType)
                val matrix=FloatArray(9)
                image.imageMatrix.getValues(matrix)
                assertEquals(matrix[0],matrix[4],.001f)
                assertTrue(image.height>0)
            }
            val bitmap=Bitmap.createBitmap(x,y,Bitmap.Config.ARGB_8888)
            root.draw(Canvas(bitmap))
            assertEquals(0,Color.alpha(bitmap.getPixel(0,0)))
            assertEquals(255,Color.alpha(bitmap.getPixel(x/2,y/2)))
            val file=java.io.File("build/reports/widget-$name.png")
            file.parentFile!!.mkdirs()
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }
            if(name=="tasks"){
                val first=root.findViewById<ListView>(R.id.task_scroll).getChildAt(0)
                val area=Rect(0,0,(18*px).toInt(),first.height)
                (root as android.view.ViewGroup).offsetDescendantRectToMyCoords(first,area)
                val row=area.centerY()
                val bright=(area.left until area.right).filter{Color.green(bitmap.getPixel(it,row))>190}
                assertTrue("Both sides of square must be visible",bright.size>=4 && bright.last()-bright.first()>12*px)
            }
        }
        listOf("tasks","notes","progress","heat","score").forEachIndexed{i,name->draw(i,name)}
        draw(0,"compact",160,192)
        draw(0,"tall",240,390)
        draw(0,"wideTasks",320,164)
        draw(0,"large",330,330)
        draw(1,"wideNotes",322,167)
        draw(2,"wideProgress",320,166)
        draw(4,"tallScore",156,210)
        draw(3,"wide",390,186)
        draw(4,"wideScore",360,188)
        draw(3,"tablet",620,212)
        draw(3,"small",156,156)
        draw(0,"smalltasks",156,156)
    }
}
