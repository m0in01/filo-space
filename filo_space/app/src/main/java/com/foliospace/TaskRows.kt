package com.foliospace

import android.content.Intent
import android.graphics.Color
import android.text.SpannableString
import android.text.style.*
import android.widget.*
import androidx.core.graphics.ColorUtils
import com.foliospace.data.*
import kotlinx.coroutines.*
import java.time.LocalDate

internal fun against(ink:Int,bg:Int,minimum:Double=4.5):Int {
    val end=if(ColorUtils.calculateLuminance(bg)>.179)Color.BLACK else Color.WHITE
    for(i in 0..20){
        val c=ColorUtils.blendARGB(ink,end,i/20f)
        if(ColorUtils.calculateContrast(c,bg)>=minimum)return c
    }
    return end
}

class TaskRows:RemoteViewsService(){
    override fun onGetViewFactory(intent:Intent):RemoteViewsFactory=object:RemoteViewsFactory{
        val id=intent.getIntExtra(WIDGET_ID,-1)
        val prefs=widgetPrefs(id)
        var rows=listOf<ChecklistItemEntity>()
        override fun onCreate(){}
        override fun onDestroy(){rows=emptyList()}
        override fun onDataSetChanged(){
            val (a,b)=dayWindow(LocalDate.now())
            rows=runBlocking(Dispatchers.IO){
                FolioDatabase.getInstance(applicationContext).folioDao().widgetTasks(prefs.getLong("source",0),applicationContext.taskFrom(a),b)
            }.filter{!prefs.getBoolean("done",false)||it.isComplete}
        }
        override fun getCount()=rows.size
        override fun getItemId(position:Int)=rows.getOrNull(position)?.id?:-1L
        override fun hasStableIds()=true
        override fun getLoadingView():RemoteViews?=null
        override fun getViewTypeCount()=1
        override fun getViewAt(position:Int):RemoteViews?{
            val row=rows.getOrNull(position)?:return null
            fun color(k:String,f:Int)=runCatching{Color.parseColor(prefs.getString(k,null))}.getOrDefault(f)
            val theme=prefs.getInt("theme",defaultSwatch[0]).coerceIn(swatches.indices)
            val bg=color("paper",widgetPapers[theme])
            val fg=against(color("text",Color.WHITE),bg)
            val done=row.isComplete
            return RemoteViews(packageName,R.layout.widget_row).apply{
                val key=R.id.widget_row
                taskLabel(key,row.text,done,bg)
                setTextColor(key,if(done)ColorUtils.blendARGB(bg,fg,.7f) else fg)
                setInt(key,"setMinHeight",intent.getIntExtra("rowHeight",(35*resources.displayMetrics.density).toInt()))
                setInt(key,"setMaxLines",1)
                setTextViewTextSize(key,android.util.TypedValue.COMPLEX_UNIT_SP,15f)
                setContentDescription(key,(if(done)"Reopen " else "Complete ")+openDraft(row.text).text.take(150))
                setOnClickFillInIntent(key,Intent().putExtra("operation",if(done)"reopen" else "complete").putExtra("rowId",row.id))
            }
        }
    }
}

internal fun RemoteViews.taskLabel(key:Int, title:String, checked:Boolean, bg:Int) {
    val dark=ColorUtils.calculateLuminance(bg)<.18
    val icon=if(dark){
        if(checked) R.drawable.box_dark_done else R.drawable.box_dark_open
    }else if(checked) R.drawable.box_light_done else R.drawable.box_light_open
    setTextViewCompoundDrawables(key,icon,0,0,0)
    setInt(key,"setBackgroundResource",if(dark) R.drawable.task_dark else R.drawable.task_light)
    val line=widgetStyled(title.replace("\n"," ").take(220))
    if(checked && line.isNotEmpty())line.setSpan(StrikethroughSpan(),0,line.length,33)
    setTextViewText(key,line)
}
