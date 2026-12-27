package com.foliospace

import android.app.PendingIntent
import android.appwidget.*
import android.content.*
import android.graphics.*
import android.net.Uri
import android.text.SpannableString
import android.text.style.*
import android.view.View
import android.widget.RemoteViews
import androidx.work.*
import com.foliospace.data.*
import com.foliospace.reminders.FolioReminderWorker
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

internal val widgetScope = CoroutineScope(SupervisorJob()+Dispatchers.IO)
private val serial = Mutex()
private const val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
internal const val WIDGET_ID=AppWidgetManager.EXTRA_APPWIDGET_ID
internal val providers=listOf(TodayWidget::class.java,QuickWidget::class.java,ProgressWidget::class.java,HeatWidget::class.java,ScoreWidget::class.java)
internal fun dayWindow(date:LocalDate, zone:ZoneId = ZoneId.systemDefault()) =
    date.atStartOfDay(zone).toInstant().toEpochMilli() to date.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

internal fun Context.widgetPrefs(id:Int)=getSharedPreferences("widget_$id",0)
internal fun widgetType(ctx:Context,id:Int):Int {
    val manager=AppWidgetManager.getInstance(ctx)
    val component=manager.getAppWidgetInfo(id)?.provider
    return providers.indexOfFirst { val c=ComponentName(ctx,it)
        if(component!=null)c==component else id in manager.getAppWidgetIds(c) }
}

private const val JOB="folio-widget-check"
internal fun scheduleWidgets(ctx:Context) {
    val manager=AppWidgetManager.getInstance(ctx)
    val exists=providers.any{manager.getAppWidgetIds(ComponentName(ctx,it)).isNotEmpty()}
    val work=WorkManager.getInstance(ctx)
    if(!exists)work.cancelUniqueWork(JOB)
    else work.enqueueUniquePeriodicWork(JOB,ExistingPeriodicWorkPolicy.KEEP,
        PeriodicWorkRequestBuilder<WidgetRefresh>(60,TimeUnit.MINUTES,15,TimeUnit.MINUTES)
            .setInitialDelay(1,TimeUnit.HOURS).setConstraints(Constraints.Builder().setRequiresBatteryNotLow(true).build()).build())
}

class WidgetRefresh(ctx:Context,params:WorkerParameters):CoroutineWorker(ctx,params) {
    override suspend fun doWork():Result=withContext(Dispatchers.IO) {
        if(refreshWidgets(applicationContext))Result.success() else Result.retry()
    }
}

open class FolioProvider:AppWidgetProvider(){
    override fun onReceive(context:Context,intent:Intent){
        val pending=goAsync()
        val ctx=context.applicationContext
        widgetScope.launch {
            try {
                if(intent.action==AppWidgetManager.ACTION_APPWIDGET_DELETED){
                    val removed=intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS)
                        ?: intArrayOf(intent.getIntExtra(WIDGET_ID,-1))
                    removed.filter{it>0}.forEach { ctx.widgetPrefs(it).edit().clear().apply() }
                }
                if(intent.action==AppWidgetManager.ACTION_APPWIDGET_RESTORED) {
                    val ids=intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS).orEmptyIds()
                    intent.getIntArrayExtra(AppWidgetManager.EXTRA_APPWIDGET_OLD_IDS)?.zip(ids)?.forEach{(old,new)->
                        val copy=ctx.widgetPrefs(new).edit()
                        ctx.widgetPrefs(old).all.forEach{(k,v)->when(v){
                            is String->copy.putString(k,v)
                            is Int->copy.putInt(k,v)
                            is Long->copy.putLong(k,v)
                            is Boolean->copy.putBoolean(k,v)
                        }}
                        copy.apply()
                    }
                }
                if(intent.action!=AppWidgetManager.ACTION_APPWIDGET_OPTIONS_CHANGED)runCatching{scheduleWidgets(ctx)}
                refreshWidgets(ctx)
            } finally {pending?.finish()}
        }
    }
    private fun IntArray?.orEmptyIds()=this ?: intArrayOf()
}
class TodayWidget:FolioProvider()
class QuickWidget:FolioProvider()
class ProgressWidget:FolioProvider()
class HeatWidget:FolioProvider()
class ScoreWidget:FolioProvider()

class WidgetAction:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val result=goAsync()
        widgetScope.launch {
            try { refreshWidgets(context.applicationContext,command=intent);PCLink.modified() }
            finally { result?.finish() }
        }
    }
}

internal fun widgetIntent(ctx:Context,id:Int,op:String,ref:Long=0,dialog:Boolean=false):Intent =
    Intent(ctx,if(dialog)WidgetDialog::class.java else WidgetAction::class.java)
        .setAction(op).setData(Uri.parse("folio://controls/$id/$op/$ref"))
        .putExtra(WIDGET_ID,id).putExtra("ref",ref)

private suspend fun act(ctx:Context,repo:FolioRepository,id:Int,type:Int,cmd:Intent) {
    val p=ctx.widgetPrefs(id)
    val ref=cmd.getLongExtra(if(cmd.action=="row")"rowId" else "ref",-1)
    val (start,end)=dayWindow(LocalDate.now())
    when(val op=if(cmd.action=="row")cmd.getStringExtra("operation")?.takeIf{it=="complete" || it=="reopen"} else cmd.action) {
        "complete","reopen"->if(type==0){
            val row=repo.dao.widgetTasks(p.getLong("source",0),ctx.taskFrom(start),end).find{it.id==ref}
            if(row!=null && row.isComplete==(op=="reopen")){
                repo.setChecklistItemCompletion(ref,!row.isComplete)
                p.edit().putInt("page",0).putBoolean("done",false).apply()
            }
        }
        "done"->p.edit().putBoolean("done",!p.getBoolean("done",false)).putInt("page",0).apply()
        "next"->p.edit().putInt("page",p.getInt("page",0)+1).apply()
        "weeks"->p.edit().putInt("span",((ref.toInt().coerceIn(spans.indices))+1)%spans.size).putInt("offset",0).apply()
        "past","future"->p.edit().putInt("offset",(p.getInt("offset",0)+if(op=="past")1 else -1).coerceIn(0,50)).apply()
        "shape"->p.edit().putBoolean("round",!p.getBoolean("round",false)).apply()
        "score"->p.edit().putBoolean("week",!p.getBoolean("week",false)).apply()
        "log"->if(type==2){
            if(p.getLong("source",0)>0&&p.getLong("source",0)!=ref)return
            val t=repo.observeTrackers().first().find { it.id==ref } ?: return
            if(t.bundleId!=null&&repo.searchBundles("").first().none{it.id==t.bundleId})return
            val last=repo.dao.logsBetween(start,end).first().firstOrNull {it.trackerId==ref}
            val value=when(t.kind){
                "boolean"->if(last?.value==1.0)0.0 else 1.0
                "percentage"->((last?.value?:0.0)+1).coerceAtMost(100.0)
                else->1.0
            }
            p.edit().putLong("undo",repo.logTrackerValue(ref,value)).apply()
        }
        "undo"->if(type==2){
            val last=repo.dao.logsBetween(start,end).first().find{it.id==ref}
            if(last!=null && ref==p.getLong("undo",0))repo.deleteTrackerLog(last)
        }
    }
}

internal suspend fun refreshWidgets(ctx:Context,task:Long = -1,command:Intent?=null):Boolean=serial.withLock {
    try{
        val manager=AppWidgetManager.getInstance(ctx)
        val installed=providers.map {manager.getAppWidgetIds(ComponentName(ctx,it))}
        if(installed.all{it.isEmpty()})return@withLock true
        val repo=FolioRepository(FolioDatabase.getInstance(ctx).folioDao())
        if(task>0 && installed[0].isNotEmpty()) {
            val (start,end)=dayWindow(LocalDate.now())
            if(repo.dao.widgetTasks(0,ctx.taskFrom(start),end).any{it.id==task && !it.isComplete})repo.setChecklistItemCompletion(task,true)
        }
        if(command!=null){
            val id=command.getIntExtra(WIDGET_ID,-1)
            val type=installed.indexOfFirst{id in it}
            if(type<0)return@withLock true
            act(ctx,repo,id,type,command)
        }
        val day=LocalDate.now()
        val data=WidgetData(ctx,repo,day)
        // Update the tapped widget first. Presentation-only actions leave other widgets alone.
        val target=command?.getIntExtra(WIDGET_ID,-1)
        val only=command!=null && command.action !in listOf("complete","reopen","row","log","undo")
        val jobs=installed.flatMapIndexed {type,ids->ids.map { it to type }}.sortedBy {it.first!=target}
        var ok=true
        for((id,type) in jobs){
            if(only && id!=target)continue
            try{
                val options=manager.getAppWidgetOptions(id)
                val portrait=ctx.resources.configuration.orientation!=android.content.res.Configuration.ORIENTATION_LANDSCAPE
                val w=options.getInt(if(portrait)AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH,180)
                val h=options.getInt(if(portrait)AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT,180)
                val view=data.render(id,type,w,h)
                manager.updateAppWidget(id,view)
                if(type==0)manager.notifyAppWidgetViewDataChanged(id,R.id.task_scroll)
            }catch(e:Exception){ok=false;android.util.Log.e("Folio","Widget update failed",e)}
        }
        ok
    }catch(e:CancellationException){throw e}
    catch(e:Exception){android.util.Log.e("Folio","Could not refresh widgets",e);false}
}

internal data class Swatch(val name:String,val ink:Int,val bg:Int,val pill:Int)
internal val swatches=listOf(
    Swatch("Jade",0xff89f2c6.toInt(),R.drawable.widget_card,R.drawable.widget_mint),
    Swatch("Orchid",0xffdfb9ff.toInt(),R.drawable.widget_plum,R.drawable.widget_iris),
    Swatch("Apricot",0xffffbf87.toInt(),R.drawable.widget_umber,R.drawable.widget_peach),
    Swatch("Glacier",0xffabd7ff.toInt(),R.drawable.widget_blue,R.drawable.widget_sky))
internal val widgetPapers=listOf("#152429","#251D35","#2D2121","#172539").map{Color.parseColor(it)}
internal val defaultSwatch=listOf(2,1,3,0,1)
internal val spans=listOf(11,6,16,22)
internal fun Double.pretty()=if(this==toLong().toDouble())toLong().toString() else "%.1f".format(this)
internal fun widgetChart(counts:List<Int>,ink:Int,round:Boolean,heat:Boolean,end:LocalDate,percent:Boolean):Bitmap{
    val cols=if(heat)counts.size/7 else counts.size
    val pitch=if(heat)30 else 56
    val height=if(heat)210 else 157
    val bmp=Bitmap.createBitmap(cols*pitch,height,Bitmap.Config.ARGB_8888)
    val canvas=Canvas(bmp)
    val brush=Paint(Paint.ANTI_ALIAS_FLAG)
    val peak=if(percent)100 else (counts.maxOrNull()?:1).coerceAtLeast(1)
    counts.forEachIndexed {i,n->
        brush.color=ink
        val level=(n.toFloat()/peak).coerceIn(0f,1f)
        if(heat){
            val x=i/7*30f+2
            val y=i%7*30f+2
            brush.alpha=if(n==0)30 else 85+(170*level).roundToInt()
            if(round) canvas.drawCircle(x+13,y+13,12f,brush)
            else canvas.drawRoundRect(x,y,x+26,y+26,6f,6f,brush)
        }else{
            val x=i*pitch+9f
            brush.alpha=36
            canvas.drawRoundRect(x,1f,x+38,121f,12f,12f,brush)
            brush.alpha=255
            if(n>0)canvas.drawRoundRect(x,121-(level*118).coerceAtLeast(5f),x+38,121f,12f,12f,brush)
            brush.textSize=21f
            brush.textAlign=Paint.Align.CENTER
            brush.typeface=Typeface.DEFAULT_BOLD
            brush.alpha=if(i==6)255 else 174
            val day=end.minusDays(6L-i).dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW,java.util.Locale.getDefault())
            canvas.drawText(day,x+19,151f,brush)
        }
    }
    return bmp
}

internal class WidgetData(private val ctx:Context,private val repo:FolioRepository,private val day:LocalDate){
    private val app=ctx.getSharedPreferences("folio_preferences",0)
    private val dao=repo.dao
    private val date=day.format(DateTimeFormatter.ofPattern("EEE, d MMM")).uppercase()
    private val range=dayWindow(day)
    private var cached:List<EntryEntity>?=null
    private suspend fun entries()=cached?:dao.dashboardEntries().first().also{cached=it}
    private var visible:List<TrackerEntity>?=null
    private suspend fun trackers()=visible?:run{
        val bundles=repo.searchBundles("").first().map{it.id}.toSet()
        repo.observeTrackers().first().filter{it.bundleId==null || it.bundleId in bundles}.also{visible=it}
    }

    suspend fun render(id:Int,type:Int,width:Int,height:Int):RemoteViews {
        val p=ctx.widgetPrefs(id)
        val v=RemoteViews(ctx.packageName,if(type==3)R.layout.widget_heat else R.layout.widget)
        val home=PendingIntent.getActivity(ctx,id,Intent(ctx,MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        v.setOnClickPendingIntent(R.id.widget_slot,home)
        val theme=swatches[p.getInt("theme",defaultSwatch[type]).coerceIn(swatches.indices)]
        fun colour(key:String,fallback:Int)=runCatching{Color.parseColor(p.getString(key,null))}.getOrDefault(fallback)
        val bg=colour("paper",if(type==3)Color.WHITE else widgetPapers[swatches.indexOf(theme)])
        val fg=against(colour("text",Color.WHITE),bg)
        val rawAccent=if(type==3)runCatching{Color.parseColor(app.getString("heat","#397C61"))}.getOrDefault(theme.ink) else colour("accent",theme.ink)
        val accent=against(rawAccent,bg,if(type==3)2.5 else 4.5)
        // Android grids often have taller rows. Square up a compact 2x2,
        // then let the longer axis grow without scaling the shorter one.
        val compact=maxOf(width,height)<=214 && maxOf(width,height)<=minOf(width,height)*1.35f
        val side=(minOf(width,height)-10).coerceAtLeast(110)
        val wide=width>height*1.2f
        val tall=height>width*1.2f
        val w=when{
            compact->side
            tall->(width-12).coerceIn(110,150)
            else->(width*.84f).roundToInt().coerceIn(110,360)
        }
        val h=if(compact)side else if(wide && type==0)(height-4).coerceIn(110,160) else (height-12).coerceIn(110,if(wide)144 else 640)
        val density=ctx.resources.displayMetrics.density
        val dx=((width-w).coerceAtLeast(0)*density).roundToInt()
        val dy=((height-h).coerceAtLeast(0)*density).roundToInt()
        v.setViewPadding(R.id.widget_slot,dx/2,dy/2,dx-dx/2,dy-dy/2)
        val scale=ctx.resources.configuration.fontScale.coerceAtLeast(1f)
        val narrow=w<202 || scale>1.25f
        val body=R.id.widget_body
        val chart=R.id.widget_map
        val step=R.id.widget_step
        val add=R.id.widget_add
        val action=R.id.widget_action
        val source=p.getLong("source",when(type){
            1->app.getString("widgetNote","")?.toLongOrNull()?:0L
            2->app.getString("widgetTracker","")?.toLongOrNull()?:0L
            else->0L
        })
        val stackId=p.getLong("stackId",0)
        val bound=if(source>0&&type<2)entries().find{it.id==source&&it.type==if(type==0)EntryTypes.CHECKLIST else EntryTypes.NOTE} else null
        val metric=if(source>0&&type>=2)trackers().find{it.id==source&&(type!=4||it.goal>0)}else null
        val byStack=stackId>0 && source==0L
        val gone=if(source>0)bound==null&&metric==null else byStack && repo.searchBundles("").first().none{it.id==stackId}
        if(!gone&&source>0){
            val actual=bound?.bundleId?:metric?.bundleId?:0L
            if(actual!=stackId)p.edit().putLong("stackId",actual).apply()
        }
        if(gone){
            val relink=RemoteViews(ctx.packageName,R.layout.widget_relink)
            relink.setOnClickPendingIntent(R.id.relink,PendingIntent.getActivity(ctx,id,widgetIntent(ctx,id,"edit",dialog=true),FLAGS))
            return relink
        }
        fun openEntry(entry:EntryEntity){
            val route=Intent(ctx,MainActivity::class.java).setData(Uri.parse("folio://widget/$id/entry/"+entry.id))
                .putExtra("folioEntry",entry.id).putExtra("folioStack",entry.bundleId?:0L)
            val open=PendingIntent.getActivity(ctx,id,route,FLAGS)
            v.setOnClickPendingIntent(R.id.widget_slot,open)
            v.setOnClickPendingIntent(R.id.widget_title,open)
        }
        bound?.let{openEntry(it)}
        if(type>=2 && (byStack||metric!=null)){
            val route=Intent(ctx,MainActivity::class.java).setData(Uri.parse("folio://widget/$id/metric/$source"))
                .putExtra("route","insights").putExtra("metric",source)
            v.setOnClickPendingIntent(R.id.widget_slot,PendingIntent.getActivity(ctx,id,route,FLAGS))
        }
        val page=p.getInt("page",0).coerceAtLeast(0)
        fun text(key:Int,s:CharSequence)=v.setTextViewText(key,s)
        fun hide(key:Int)=v.setViewVisibility(key,View.GONE)
        fun label(key:Int,desc:String)=v.setContentDescription(key,desc)
        fun target(op:String,ref:Long=0,dialog:Boolean=false):PendingIntent {
            val i=widgetIntent(ctx,id,op,ref,dialog)
            return if(dialog)PendingIntent.getActivity(ctx,id,i,FLAGS) else PendingIntent.getBroadcast(ctx,id,i,FLAGS)
        }
        fun tap(key:Int,op:String,ref:Long=0,dialog:Boolean=false)=v.setOnClickPendingIntent(key,target(op,ref,dialog))
        fun edit(key:Int,op:String,ref:Long=0)=tap(key,op,ref,true)
        fun title(name:String,info:String=date){
            text(R.id.widget_kicker,info)
            text(R.id.widget_title,p.getString("title","").orEmpty().ifBlank{name})
        }
        fun graph(values:List<Int>,desc:String,heat:Boolean=false){
            hide(body)
            v.setViewVisibility(chart,View.VISIBLE)
            v.setImageViewBitmap(chart,widgetChart(values,accent,p.getBoolean("round",false),heat,day,type==4))
            label(chart,desc)
        }
        fun size(key:Int,sp:Float)=v.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_DIP,sp*scale.coerceAtMost(1.14f))
        // Alpha belongs to the actual pixels, even on launchers without outline clipping.
        val paper=Bitmap.createBitmap(w.coerceAtMost(540),h.coerceAtMost(540),Bitmap.Config.ARGB_8888)
        val radius=(minOf(w,h)*.18f).coerceIn(21f,36f)
        Canvas(paper).drawRoundRect(0f,0f,paper.width.toFloat(),paper.height.toFloat(),radius,radius,Paint(Paint.ANTI_ALIAS_FLAG).apply{color=bg;alpha=(p.getInt("opacity",100).coerceIn(0,100)*255+50)/100})
        v.setImageViewBitmap(R.id.card_paper,paper)
        if(type==3){
            val weeks=spans.getOrNull(p.getInt("span",-1))?:((w-24)*7f/(h-53)).roundToInt().coerceIn(5,52)
            val start=dayWindow(day.minusDays(365)).first
            val scopedEntries=when{source>0->emptyList();byStack->entries().filter{it.bundleId==stackId};else->entries()}
            val scopedMetrics=trackers().filter{if(source>0)it.id==source else !byStack||it.bundleId==stackId}
            text(R.id.heat_title,p.getString("title","").orEmpty().ifBlank{metric?.name?:"Activity"})
            val days=activityDays(day,scopedEntries,dao.completedBetween(start,range.second).first(),dao.eventsBetween(start,range.second).first(),
                scopedMetrics,dao.logsBetween(start,range.second).first(),app.getString("includeNotes","off")=="on",366)
            val history=days.map{it.second.size}
            val streak=history.asReversed().takeWhile{it>0}.size
            val values=history.takeLast(weeks*7)
            val peak=values.maxOrNull()?.coerceAtLeast(1)?:1
            val bitmap=Bitmap.createBitmap(weeks*32,224,Bitmap.Config.ARGB_8888)
            val canvas=Canvas(bitmap)
            val paint=Paint(Paint.ANTI_ALIAS_FLAG)
            val dark=androidx.core.graphics.ColorUtils.calculateLuminance(bg)<.18
            val warm=!app.contains("heat")
            val tone=if(warm)against(Color.parseColor("#8F4326"),bg,3.0) else accent
            val neutral=androidx.core.graphics.ColorUtils.blendARGB(bg,if(dark)Color.WHITE else Color.rgb(66,48,32),if(dark).15f else .125f)
            val dots=p.getBoolean("round",false)
            values.forEachIndexed{i,n->
                val x=i/7*32f+16
                val y=i%7*32f+16
                val level=n.toFloat()/peak
                paint.color=when{
                    n==0->neutral
                    warm && !dark->androidx.core.graphics.ColorUtils.blendARGB(0xffedc99a.toInt(),tone,level)
                    else->androidx.core.graphics.ColorUtils.blendARGB(neutral,tone,.25f+.75f*level)
                }
                val radius=if(dots)12.5f else 5.5f
                canvas.drawRoundRect(x-12.5f,y-12.5f,x+12.5f,y+12.5f,radius,radius,paint)
            }
            val ink=against(tone,bg)
            val flame=Bitmap.createBitmap(48,48,Bitmap.Config.ARGB_8888)
            paint.color=ink
            val path=androidx.core.graphics.PathParser.createPathFromPathData("M25 2C27 15 43 18 43 30Q43 40 32 45Q37 34 24 26Q12 36 17 45Q5 41 5 29Q5 20 14 13L15 21Q24 13 25 2Z M24 32Q36 44 24 46Q12 44 24 32Z")
            Canvas(flame).drawPath(path!!,paint)
            v.setImageViewBitmap(R.id.heat_flame,flame)
            v.setTextColor(R.id.heat_title,against(Color.rgb(30,29,27),bg))
            v.setTextColor(R.id.heat_count,ink)
            text(R.id.heat_count,if(streak==366)"366+" else streak.toString())
            label(R.id.heat_count,"Current streak, $streak days")
            v.setImageViewBitmap(chart,bitmap)
            label(chart,"${values.count{it>0}} active days in $weeks weeks")
            return v
        }
        v.setTextViewCompoundDrawables(body,0,0,0,0)
        v.setInt(body,"setBackgroundResource",0)
        hide(R.id.task_scroll)
        v.setTextColor(R.id.widget_title,fg)
        v.setTextColor(step,fg)
        v.setInt(add,"setBackgroundResource",if(p.contains("accent"))R.drawable.widget_pill else theme.pill)
        v.setTextColor(add,if(p.contains("accent"))accent else Color.rgb(22,25,30))
        v.setTextColor(R.id.widget_kicker,accent)
        v.setTextColor(action,accent)
        v.removeAllViews(R.id.widget_rows)
        v.setViewVisibility(chart,View.GONE)
        v.setViewVisibility(body,View.VISIBLE)
        v.setTextColor(body,fg)
        v.setInt(body,"setMinHeight",0)
        v.setInt(body,"setMaxLines",maxOf(1,(h-105)/23))
        v.setViewVisibility(step,View.VISIBLE)
        v.setViewVisibility(add,View.VISIBLE)
        size(R.id.widget_title,if(narrow)16f else 20f)
        size(R.id.widget_kicker,if(narrow)9f else 10f)
        size(action,if(narrow)13f else 15f)
        size(body,if(narrow)15f else 18f)
        v.setOnClickPendingIntent(body,home)
        when(type){
            0->{
                val rows=dao.widgetTasks(source,ctx.taskFrom(range.first),range.second)
                val selected=if(source==0L)null else entries().find {it.id==source && it.type==EntryTypes.CHECKLIST}
                val missing=source!=0L && selected==null
                val done=p.getBoolean("done",false)
                val active=if(done)rows.filter{it.isComplete} else rows
                val count=rows.count{it.isComplete}
                val capacity=((h-90)/(35*scale.coerceAtMost(1.25f))).toInt().coerceAtLeast(1)
                val rowHeight=(ctx.resources.displayMetrics.density*((h-90)/capacity).coerceIn(29,48)).roundToInt()
                title(selected?.title?:"Today",if(done)"COMPLETED  ·  $count" else if(narrow)date else "$date   ·   $count / ${rows.size}")
                text(action,when{
                    w<185 && done->"○ ${rows.size-count}"
                    w<185->"✓ $count"
                    done->"Open  ${rows.size-count}"
                    else->"Done  $count"
                })
                label(action,if(done)"Show open tasks" else "Show completed tasks")
                tap(action,"done")
                hide(step)
                val scroll=active.size>capacity
                if(scroll){
                    hide(body)
                    v.setViewVisibility(R.id.task_scroll,View.VISIBLE)
                    val binding=Intent(ctx,TaskRows::class.java).setData(Uri.parse("folio://tasks/$id/$rowHeight")).putExtra(WIDGET_ID,id).putExtra("rowHeight",rowHeight)
                    v.setRemoteAdapter(R.id.task_scroll,binding)
                    val base=widgetIntent(ctx,id,"row")
                    val flags=PendingIntent.FLAG_UPDATE_CURRENT or (if(android.os.Build.VERSION.SDK_INT>=31)PendingIntent.FLAG_MUTABLE else 0)
                    v.setPendingIntentTemplate(R.id.task_scroll,PendingIntent.getBroadcast(ctx,id,base,flags))
                }
                label(add,if(missing)"Choose list" else "Add task")
                if(missing)hide(add) else edit(add,"task",source)
                if(active.isEmpty()){
                    v.setContentDescription(body,null)
                    text(body,when{missing->"Choose a list in Settings";done->"No completed tasks";count>0->"All caught up";else->"Add your first task"})
                    if(!missing)edit(body,"task",source)
                }
                if(!scroll)active.forEachIndexed{index,row->
                    val checked=row.isComplete
                    val pending=target(if(checked)"reopen" else "complete",row.id)
                    val view=if(index==0)v else RemoteViews(ctx.packageName,R.layout.widget_row)
                    val key=if(index==0)body else R.id.widget_row
                    view.taskLabel(key,row.text,checked,bg)
                    view.setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_DIP,(if(narrow)16f else 17f)*scale.coerceAtMost(1.14f))
                    view.setTextColor(key,if(checked)androidx.core.graphics.ColorUtils.blendARGB(bg,fg,.64f) else fg)
                    view.setInt(key,"setMaxLines",1)
                    view.setInt(key,"setMinHeight",rowHeight)
                    view.setContentDescription(key,(if(checked)"Reopen " else "Complete ")+row.text.take(150))
                    view.setOnClickPendingIntent(key,pending)
                    if(index>0)v.addView(R.id.widget_rows,view)
                }
            }
            1->{
                val notes=entries().filter{it.type==EntryTypes.NOTE && (source==0L||it.id==source) && (!byStack||it.bundleId==stackId)}
                val selected=if(p.contains("source"))source else app.getString("widgetNote","")?.toLongOrNull()?:0L
                val first=notes.indexOfFirst{it.id==selected}.coerceAtLeast(0)
                val index=(first+page)%maxOf(1,notes.size)
                val note=notes.getOrNull(index)
                note?.let{openEntry(it)}
                title(note?.title?.ifBlank{"Untitled"}?:"Notes",if(note==null)"QUICK NOTE" else "NOTES   ·   ${index+1} / ${notes.size}")
                v.setTextViewText(body,widgetStyled(note?.body?.ifBlank{"Tap to write"}?:if(selected>0)"Choose a note in Settings" else "Capture an idea"))
                v.setInt(body,"setMaxLines",((h-90)/(21*scale)).toInt().coerceIn(1,16))
                if(note!=null)edit(body,"note",note.id) else if(selected==0L)edit(body,"note")
                text(action,if(note==null){if(narrow)"New" else "New note"} else if(narrow)"Write" else "Continue writing")
                edit(action,"note",note?.id?:0L)
                if(notes.size<2 || note==null)hide(step) else {label(step,"Next note");tap(step,"next")}
                if(source>0){
                    label(add,"Edit linked note")
                    text(add,"Edit")
                    size(add,12f)
                    edit(add,"note",source)
                }else{
                    label(add,"New note")
                    edit(add,"note")
                }
            }
            2,4->{
                val all=trackers().filter{if(source>0)it.id==source else !byStack||it.bundleId==stackId}
                val start=dayWindow(day.minusDays(6)).first
                val logs=dao.logsBetween(start,range.second).first().groupBy{dayOf(it.loggedAt)}
                val week=(6 downTo 0).map{day.minusDays(it.toLong())}
                fun value(t:TrackerEntity,d:LocalDate)=daily(t.kind,logs[d].orEmpty().filter{it.trackerId==t.id})
                if(type==2){
                    val pinned=if(p.contains("source"))source else app.getString("widgetTracker","")?.toLongOrNull()?:0L
                    val t=if(pinned>0)all.find{it.id==pinned} else all.firstOrNull()
                    if(t==null){
                        title("Progress")
                        text(body,if(pinned>0)"Choose a tracker in Settings" else "Start a daily counter")
                        text(action,"Create")
                        hide(step)
                        edit(action,"counter")
                        edit(add,"counter")
                        label(add,"Create counter")
                    }else{
                        val amounts=week.map{value(t,it)}
                        val today=amounts.last()
                        title(t.name,if(narrow)"TODAY" else "TODAY   ·   "+date)
                        val top=maxOf(t.goal,amounts.maxOrNull()?:1.0,.001)
                        graph(amounts.map{((it/top).coerceIn(0.0,1.0)*1000).roundToInt()},"Weekly totals "+amounts.joinToString{it.pretty()})
                        text(action,today.pretty()+(if(t.goal>0 && !narrow)" / "+t.goal.pretty() else "")+if(narrow)"" else " "+t.unit)
                        edit(action,"amount",t.id)
                        edit(chart,"amount",t.id)
                        val last=p.getLong("undo",0)
                        if(logs[day].orEmpty().none{it.id==last && it.trackerId==t.id})hide(step)
                        else {text(step,"↶");tap(step,"undo",last);label(step,"Undo last widget log")}
                        when(t.kind){
                            "rating","status"->{edit(add,"amount",t.id);label(add,"Enter value")}
                            "boolean"->{text(add,if(today==1.0)"−" else "✓");tap(add,"log",t.id);label(add,"Toggle status")}
                            else->{text(add,"+1");size(add,16f);tap(add,"log",t.id);label(add,"Log one")}
                        }
                    }
                }else{
                    val goals=all.filter{it.goal>0}
                    val weights=goals.associateWith{app.getString("weight"+it.id,"0")?.toIntOrNull()?.coerceIn(0,5)?:0}
                    val sum=weights.values.sum()
                    val scores=week.map{d->(100*goals.sumOf{t->(if(sum==0)1 else weights.getValue(t))*(value(t,d)/t.goal).coerceIn(0.0,1.0)}/maxOf(1,if(sum==0)goals.size else sum)).roundToInt()}
                    val weekly=p.getBoolean("week",false)
                    val score=if(weekly)scores.average().roundToInt() else scores.last()
                    title(if(narrow)"$score%" else if(weekly)"$score% average" else "$score% today",
                        if(narrow){if(weekly)"7 DAYS" else "TODAY"} else if(sum==0)"DAILY GOALS" else "WEIGHTED GOALS")
                    if(goals.isEmpty()){
                        text(body,"Set a goal to begin")
                        edit(body,"counter")
                    }else{graph(scores,"Daily scores "+scores.joinToString());tap(chart,"score")}
                    hide(step)
                    text(action,if(narrow){if(weekly)"Today" else "Week"}else if(weekly)"Show today" else "7-day average")
                    tap(action,"score")
                    if(metric!=null){label(add,"Log "+metric.name);edit(add,"amount",metric.id)}
                    else{label(add,"Create counter");edit(add,"counter")}
                }
            }
        }
        return v
    }
}

class FolioClock:BroadcastReceiver() {
    override fun onReceive(context:Context,intent:Intent) {
        val pending=goAsync()
        widgetScope.launch {
            try {
                runCatching{scheduleWidgets(context)}
                refreshWidgets(context)
                if(intent.action!=Intent.ACTION_DATE_CHANGED){
                    val dao=FolioDatabase.getInstance(context).folioDao()
                    dao.observeReminders().first().filter { it.enabled && it.scheduledAt>System.currentTimeMillis() }.forEach { r ->
                        dao.liveEntry(r.entryId)?.let { FolioReminderWorker.schedule(context,r.id,r.scheduledAt,it.title.take(500),r.message.take(500)) }
                    }
                }
            } finally { pending?.finish() }
        }
    }
}

internal fun taskStart(mode:String?,dayStart:Long)=if(mode=="Keep Forever")Long.MIN_VALUE else dayStart
internal fun Context.taskFrom(dayStart:Long)=taskStart(getSharedPreferences("folio_preferences",0).getString("rollover","Refresh Every Day"),dayStart)
