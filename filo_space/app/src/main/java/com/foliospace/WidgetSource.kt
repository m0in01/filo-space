package com.foliospace

import android.content.Context
import com.foliospace.data.*
import kotlinx.coroutines.flow.first

internal data class WidgetSource(val label:String,val item:Long=0,val stack:Long=0,val create:Boolean=false)

internal suspend fun FolioRepository.widgetChoices(type:Int):List<WidgetSource>{
    val stacks=searchBundles("").first().associate{it.id to it.title}
    val kind=when(type){0->EntryTypes.CHECKLIST;1->EntryTypes.NOTE;else->"tracker"}
    val entries=if(type<2)dao.dashboardEntries().first().filter{it.type==kind} else emptyList()
    val metrics=if(type>=2)observeTrackers().first().filter{(it.bundleId==null||it.bundleId in stacks) && (type!=4||it.goal>0)} else emptyList()
    return buildList{
        add(WidgetSource(listOf("Today · all due tasks","Recent notes","Latest tracker","All activity","All goals")[type]))
        add(WidgetSource("Create new "+listOf("checklist","note","tracker","activity tracker","goal")[type],create=true))
        for((id,title) in mapOf(0L to "Home")+stacks){
            if(id!=0L && type in listOf(1,3,4))add(WidgetSource(title+" / "+when(type){1->"All notes";3->"All activity";else->"All goals"},stack=id))
            entries.filter{(it.bundleId?:0L)==id}.forEach{add(WidgetSource(title+" / "+it.title.take(70),it.id,id))}
            metrics.filter{(it.bundleId?:0L)==id}.forEach{add(WidgetSource(title+" / "+it.name.take(70),it.id,id))}
        }
    }
}

internal suspend fun FolioRepository.linkSource(ctx:Context,id:Int,type:Int,choice:WidgetSource,name:String,goal:Double?){
    val stack=choice.stack.takeIf{it>0}
    val item=if(choice.create){
        require(name.isNotBlank()){"Enter a name"}
        if(stack!=null)require(searchBundles("").first().any{it.id==stack}){"Stack no longer available"}
        when(type){
            0->createEntry(stack,EntryTypes.CHECKLIST,name)
            1->createEntry(stack,EntryTypes.NOTE,name)
            else->{require(goal!=null && goal.isFinite() && goal>0){"Enter a positive goal"};addTracker(name,"counter","",goal,stack)}
        }
    }else{
        require(widgetChoices(type).any{!it.create&&it.item==choice.item&&it.stack==choice.stack}){"Choose an available source"}
        choice.item
    }
    ctx.widgetPrefs(id).edit().putLong("source",item).putLong("stackId",choice.stack)
        .remove("undo").putBoolean("done",false).putInt("page",0).apply()
}
