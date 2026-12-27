package com.foliospace

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.*
import android.widget.*
import com.foliospace.data.*
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first

/** Transient launcher form. No MainActivity, navigation stack or foreground service. */
class WidgetSetup:WidgetDialog()
open class WidgetDialog:Activity() {
    private val scope=CoroutineScope(SupervisorJob()+Dispatchers.Main.immediate)
    private val id by lazy {intent.getIntExtra(WIDGET_ID,-1)}
    private val ref by lazy {intent.getLongExtra("ref",0)}
    private val opts by lazy {widgetPrefs(id)}
    private val repo by lazy {FolioRepository(FolioDatabase.getInstance(applicationContext).folioDao())}
    private val form by lazy {LinearLayout(this).apply {orientation=LinearLayout.VERTICAL;setPadding(dp(23),dp(22),dp(23),dp(19))}}
    private fun dp(n:Int)=(n*resources.displayMetrics.density).toInt()
    private fun round(color:Int)=GradientDrawable().apply{setColor(color);cornerRadius=dp(23).toFloat()}
    private fun text(label:String,big:Boolean=false){
        form.addView(TextView(this).apply{
            text=label
            typeface=resources.getFont(if(big)R.font.rubik700 else R.font.rubik500)
            textSize=if(big)23f else 14f
            setTextColor(if(big)Color.WHITE else 0xffa7c5c7.toInt())
            setPadding(0,dp(if(big)0 else 13),0,dp(5))
        })
    }
    private fun field(name:String,initial:String="",lines:Int=1):EditText {
        text(name)
        return EditText(this).apply{
            typeface=resources.getFont(R.font.rubik400)
            setSingleLine(lines==1)
            minLines=lines
            maxLines=maxOf(1,lines*2)
            setText(initial)
            setTextColor(Color.WHITE)
            setPadding(dp(15),dp(11),dp(15),dp(11))
            background=round(0xff343b48.toInt())
            form.addView(this)
        }
    }
    private fun select(name:String,items:List<String>,index:Int):Spinner{
        text(name)
        return Spinner(this).apply{
            adapter=ArrayAdapter(this@WidgetDialog,android.R.layout.simple_spinner_dropdown_item,items)
            setSelection(index.coerceIn(items.indices))
            minimumHeight=dp(48)
            form.addView(this)
        }
    }
    private fun save(label:String="Save",write:suspend ()->Unit){
        val row=LinearLayout(this).apply{gravity=Gravity.END;setPadding(0,dp(21),0,0)}
        row.addView(Button(this).apply{text="Cancel";setTextColor(Color.WHITE);isAllCaps=false;background=null;setOnClickListener{finish()}})
        row.addView(Button(this).apply{
            text=label;isAllCaps=false;typeface=resources.getFont(R.font.rubik600)
            background=round(0xff89f2c6.toInt());setTextColor(0xff112727.toInt())
            setPadding(dp(21),0,dp(21),0)
            setOnClickListener{
                isEnabled=false
                scope.launch{
                    try{
                        write()
                        val ctx=applicationContext
                        widgetScope.launch {refreshWidgets(ctx);PCLink.modified()}
                        if(this@WidgetDialog is WidgetSetup){
                            setResult(RESULT_OK,android.content.Intent().putExtra(WIDGET_ID,id))
                            widgetScope.launch {scheduleWidgets(ctx)}
                        }
                        finish()
                    }catch(e:CancellationException){throw e}
                    catch(e:Exception){
                        isEnabled=true
                        Toast.makeText(this@WidgetDialog,if(e is IllegalArgumentException)e.message else "Could not save. Please try again.",Toast.LENGTH_SHORT).show()
                    }
                }
            }
        })
        form.addView(row)
    }
    override fun onCreate(savedInstanceState:Bundle?){
        super.onCreate(savedInstanceState)
        if(this is WidgetSetup){
            setResult(RESULT_CANCELED)
            if(intent.action!=android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE || id<=0){finish();return}
        }
        setFinishOnTouchOutside(true)
        window.setBackgroundDrawable(round(0xff1e252f.toInt()))
        setContentView(ScrollView(this).apply{addView(form)})
        window.setLayout(minOf(resources.displayMetrics.widthPixels-dp(32),dp(400)),ViewGroup.LayoutParams.WRAP_CONTENT)
        scope.launch{
            try{
                val type=withContext(Dispatchers.IO){widgetType(applicationContext,id)}
                if(type<0){finish();return@launch}
                when(intent.action){
                    android.appwidget.AppWidgetManager.ACTION_APPWIDGET_CONFIGURE,"edit"->settings(type)
                    "task"->{
                        text("New task",true)
                        val input=field(if(ref==0L)"Due today" else "Add to checklist")
                        window.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE or WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE)
                        input.requestFocus()
                        input.post { androidx.core.view.WindowCompat.getInsetsController(window,input).show(androidx.core.view.WindowInsetsCompat.Type.ime()) }
                        save("Add"){
                            val value=input.text.toString().trim()
                            require(value.isNotEmpty()){"Enter a task"}
                            require(opts.getLong("source",0)==ref){"List changed. Try again."}
                            val dest=repo.dao.addWidgetTask(ref,opts.getLong("inbox",0),value,System.currentTimeMillis())
                            opts.edit().apply{if(ref==0L)putLong("inbox",dest)}.putBoolean("done",false).putInt("page",0).apply()
                        }
                    }
                    "note"->{
                        val original=if(ref==0L)null else repo.dao.liveEntry(ref)
                        if(ref!=0L && original?.type!=EntryTypes.NOTE){finish();return@launch}
                        text(if(original==null)"New note" else "Edit note",true)
                        val heading=field("Title",original?.title.orEmpty())
                        val body=field("Note","",4).apply{setText(widgetStyled(original?.body.orEmpty()))}
                        save{
                            val value=widgetStored(body.text)
                            val name=heading.text.toString().trim().ifBlank{body.text.toString().trim().lineSequence().first().take(70)}
                            require(name.isNotBlank()){"Write a title or some text"}
                            if(original==null){
                                val stack=opts.getLong("stackId",0).takeIf{it>0}
                                if(stack!=null)require(repo.searchBundles("").first().any{it.id==stack}){"Choose an available stack"}
                                val newId=repo.dao.insertEntry(EntryEntity(bundleId=stack,title=name,body=value,type=EntryTypes.NOTE))
                                if(opts.getLong("source",0)>0)opts.edit().putLong("source",newId).apply()
                                opts.edit().putInt("page",0).apply()
                            }else{
                                require(repo.dao.liveEntry(ref)==original && repo.dao.widgetVisible(ref,EntryTypes.NOTE)){"Note changed. Reopen it first."}
                                repo.dao.saveContent(ref,name,value,original.textSizeSp,System.currentTimeMillis())
                            }
                        }
                    }
                    "counter"->{
                        text("New counter",true)
                        val name=field("Name")
                        val goal=field("Daily goal","1")
                        save("Create"){
                            val n=name.text.toString().trim()
                            val g=goal.text.toString().toDoubleOrNull()
                            require(n.isNotEmpty() && g!=null && g.isFinite() && g>0){"Enter a name and positive goal"}
                            val newId=repo.addTracker(n,"counter","",g,opts.getLong("stackId",0).takeIf{it>0})
                            if(type==2||opts.getLong("source",0)>0)opts.edit().putLong("source",newId).apply()
                        }
                    }
                    "amount"->{
                        val tracker=repo.observeTrackers().first().find{it.id==ref}?:run{finish();return@launch}
                        text(tracker.name,true)
                        val amount=field(when(tracker.kind){"rating"->"Rating (0–5)";"percentage"->"Percent (0–100)";"boolean"->"0 or 1";else->"Log value "+tracker.unit})
                        save("Log"){
                            val n=amount.text.toString().toDoubleOrNull()
                            require(n!=null && n.isFinite() && kotlin.math.abs(n)<1e20 && when(tracker.kind){
                                "rating"->n in 0.0..5.0
                                "percentage"->n in 0.0..100.0
                                "boolean"->n==0.0 || n==1.0
                                "counter","duration"->n>=0
                                else->true
                            }){"Check the value"}
                            opts.edit().putLong("undo",repo.logTrackerValue(ref,n)).apply()
                        }
                    }
                    else->finish()
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){Toast.makeText(this@WidgetDialog,"Could not open this widget.",Toast.LENGTH_SHORT).show();finish()}
        }
    }
    private suspend fun settings(type:Int){
        text("Edit widget",true)
        val title=field("Custom title",opts.getString("title","").orEmpty())
        title.hint="Automatic"
        
        val choices=repo.widgetChoices(type)
        val app=getSharedPreferences("folio_preferences",0)
        val fallback=when(type){1->"widgetNote";2->"widgetTracker";else->""}
        val initial=opts.getLong("source",app.getString(fallback,"")?.toLongOrNull()?:0)
        val stack=opts.getLong("stackId",0)
        val index=choices.indexOfFirst{!it.create&&it.item==initial&&(initial>0||stack==it.stack)}
        if(index<0)text("Previous source unavailable. Choose a new one.")
        val source=select("Source",choices.map{it.label},index)
        val stacks=listOf(0L to "Home")+repo.searchBundles("").first().map{it.id to it.title}
        val start=form.childCount
        val destination=select("Create in",stacks.map{it.second},stacks.indexOfFirst{it.first==stack})
        val name=field("New item name")
        val goal=if(type>=2)field("Daily goal","1")else null
        val end=form.childCount
        fun showCreation(enabled:Boolean){
            for(i in start until end)form.getChildAt(i).visibility=if(enabled)View.VISIBLE else View.GONE
        }
        showCreation(false)
        source.onItemSelectedListener=object:AdapterView.OnItemSelectedListener{
            override fun onItemSelected(parent:AdapterView<*>?,v:View?,position:Int,rowId:Long)=showCreation(choices[position].create)
            override fun onNothingSelected(parent:AdapterView<*>?)=showCreation(false)
        }
        val modes=listOf("Keep Forever","Refresh Every Day")
        val rollover=if(type==0)select("Today reset · all Today widgets",modes,modes.indexOf(app.getString("rollover",modes.last())))else null
        if(type==0)text("Linked checklists always retain their tasks.")
        val shape=if(type==3)select("Cell shape",listOf("Rounded squares","Dots"),if(opts.getBoolean("round",false))1 else 0)else null
        val span=if(type==3)select("Range",listOf("Fit width")+spans.map{"$it weeks"},opts.getInt("span",-1)+1)else null
        val period=if(type==4)select("Score",listOf("Today","7-day average"),if(opts.getBoolean("week",false))1 else 0)else null
        save{
            val edit=opts.edit().putString("title",title.text.toString().trim().take(70))
                .putInt("page",0).putBoolean("done",false).putInt("offset",0)
            val picked=choices[source.selectedItemPosition]
            repo.linkSource(applicationContext,id,type,if(picked.create)picked.copy(stack=stacks[destination.selectedItemPosition].first) else picked,name.text.toString().trim(),goal?.text?.toString()?.toDoubleOrNull())
            rollover?.let{app.edit().putString("rollover",modes[it.selectedItemPosition]).apply()}
            shape?.let{edit.putBoolean("round",it.selectedItemPosition==1)}
            span?.let{if(it.selectedItemPosition==0)edit.remove("span") else edit.putInt("span",it.selectedItemPosition-1)}
            period?.let{edit.putBoolean("week",it.selectedItemPosition==1)}
            edit.apply()
        }
    }
    override fun onDestroy(){scope.cancel();super.onDestroy()}
}
