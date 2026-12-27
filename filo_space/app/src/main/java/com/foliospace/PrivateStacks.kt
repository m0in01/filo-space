package com.foliospace

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import com.foliospace.data.TagEntity
import org.json.JSONObject

// A projection held only while the authenticated library is visible. No public DAO,
// preference key, intent or saved-state entry carries titles, page IDs or tag text.
internal class VaultIndex(json:String){
    private val data=JSONObject(json)
    val scope=data.optString("scope")
    val bio=data.optBoolean("bio")
    val rows=data.getJSONArray("rows").run { List(length()){getJSONObject(it)} }
    val stacks=rows.filter{it.optString("kind")=="stack"}
    val parent=stacks.find{it.getString("id")==scope}
    fun tags(id:String)=rows.filter{it.optString("kind")=="tag"&&it.optString("stackId")==id}
    val labels=tags(scope)
    val colors=labels.map{safeColor(it.getString("color"))}
    val chips=labels.mapIndexed{i,x->TagEntity(id=i+1L,bundleId=0,name=x.getString("name"),color=x.getString("color"),position=i)}
    fun ordered(items:List<JSONObject>,sort:String)=StackModel.order(items,sort,
        {it.optLong("created",it.optLong("time"))},{it.optLong("time")},{it.optString("name")},{it.optBoolean("pinned")})
}

@Composable internal fun PrivateStacks(model:VaultIndex,send:(JSONObject)->Unit){
    val prefs=LocalContext.current.getSharedPreferences("folio_preferences",0)
    fun action(op:String,id:String="",value:String="",color:String=""){
        send(JSONObject().put("op",op).put("id",id).put("value",value).put("color",color).put("scope",model.scope))
    }
    FolioTheme(prefs.getString("theme","system")!!,prefs.getString("accent","#6656AE")!!,prefs.getString("background","#FFFFFF")!!){
        val c=MaterialTheme.colorScheme
        var sort by remember{mutableStateOf("Newest")}
        var panel by remember(model.scope){mutableStateOf("")}
        var query by remember(model.scope){mutableStateOf("")}
        var filter by remember(model.scope){mutableStateOf("")}
        val selected=model.labels.indexOfFirst{it.getString("id")==filter}.takeIf{it>=0}
        val parent=model.parent
        val root=parent==null
        val goBack={action(if(root)"lock" else "openStack")}
        BackHandler{if(query.isNotEmpty())query="" else goBack()}
        val stacks=if(root)model.ordered(model.stacks.filter{it.optString("name").contains(query,true)},sort) else emptyList()
        val pages=model.ordered(model.rows.filter{item->
            item.optString("kind")=="" && (if(root)model.stacks.none{it.getString("id")==item.optString("stackId")} else item.optString("stackId")==model.scope) &&
                (item.optString("name").contains(query,true)||item.optString("text").contains(query,true)) &&
                StackModel.matches(selected?.let{filter},item.optJSONArray("tagIds")?.let{a->List(a.length()){a.getString(it)}}.orEmpty())
        },sort)
        val scroll=key(model.scope){rememberLazyListState()}
        val tint=selected?.let{model.colors[it]} ?: parent?.optString("color")?.takeIf{it.isNotBlank()}?.let{safeColor(it).copy(alpha=1f)}
        val paper=if(selected!=null)stackTint(c.background,tint) else if(tint!=null)blendColors(tint,c.background,.055f) else c.background
        MaterialTheme(colorScheme=c.copy(background=paper)){
        Surface(Modifier.fillMaxSize(),color=paper,contentColor=c.onBackground){
          StackScreen(Modifier.paperLight(tint!=null,paper).systemBarsPadding(),scroll,false,model.scope){
            item{
              if(parent==null)Row(Modifier.fillMaxWidth().padding(vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
                Text("Private",Modifier.weight(1f),fontSize=26.sp,fontWeight=FontWeight.SemiBold)
                Tool("Private","Lock Private"){action("lock")}
              }else{
                StackHeading(parent.getString("name"),model.colors,goBack){action("manage",model.scope)}
                StackFilters(model.chips,selected?.plus(1)?.toLong(),{id->filter=if(id==null)"" else model.labels[id.toInt()-1].getString("id")},
                    {action("manage",model.scope)},{panel="tags"})
              }
              OutlinedTextField(query,{query=it},Modifier.fillMaxWidth().padding(vertical=10.dp),singleLine=true,
                shape=androidx.compose.foundation.shape.CircleShape,placeholder={Text(if(root)"Search Private" else "Search this stack")})
              Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){
                PressTextButton(onClick={panel="sort"}){Text(sort);Mark("Down")}
                Spacer(Modifier.weight(1f))
                if(root)Tool("Stack","New stack"){action("createStack")}
                else Tool("Tag","Manage tags"){panel="tags"}
                Tool("Create","New entry"){panel="add"}
              }
              Spacer(Modifier.height(12.dp))
            }
            itemsIndexed(stacks,key={_,o->o.getString("id")}){i,s->
              val id=s.getString("id")
              StackRow(s.getString("name"),model.tags(id).map{safeColor(it.getString("color"))},i,stacks.size,
                {action("openStack",id)},{action("manage",id)},{panel="add:"+id})
              Spacer(Modifier.height(3.dp))
            }
            if(root&&pages.isNotEmpty())item{Text("Unfiled",Modifier.padding(vertical=14.dp),fontWeight=FontWeight.Medium)}
            itemsIndexed(pages,key={_,o->o.getString("id")}){i,page->
              val ids=page.optJSONArray("tagIds")
              val ix=selected?:model.labels.indexOfFirst{tag->ids!=null&&(0 until ids.length()).any{ids.getString(it)==tag.getString("id")}}
              val id=page.getString("id")
              StackCard(model.colors.getOrNull(ix),groupShape(i,pages.size),i,false,Modifier,{action("edit",id)},{panel="item:"+id}){
                Text(page.optString("name").ifBlank{"Untitled"},fontSize=17.sp,fontWeight=FontWeight.SemiBold)
                Text(if(page.optBoolean("drawing"))"Canvas" else page.optString("text"),maxLines=2,fontSize=14.sp,lineHeight=19.sp)
                Text(editedAt(page.optLong("time")),fontSize=12.sp)
              }
            }
            if(stacks.isEmpty()&&pages.isEmpty())item{ActionRow(0,1,"Create",if(root)"Create a private stack" else "Add to this stack"){
                if(root)action("createStack")else panel="add"}}
            if(root&&model.bio)item{PressTextButton(onClick={action("bio")}){Text("Enable biometric unlock")}}
            item{Spacer(Modifier.height(40.dp))}
          }
        }
        }
        when{
            panel=="sort"->Sheet("Sort by",{panel=""}){SortList(sort){sort=it;panel=""}}
            panel.startsWith("add")->Sheet("Add to Private",{panel=""}){
                val dest=panel.substringAfter(':',model.scope)
                listOf("Note","Canvas").forEachIndexed{i,v->ActionRow(i,2,if(i==0)"NoteAdd" else "Board",v){panel="";action(v.lowercase(),dest,selected?.let{filter}.orEmpty())}}
            }
            panel.startsWith("item:")->Sheet("Page actions",{panel=""}){
                val id=panel.substringAfter(':')
                ActionRow(0,3,"Edit","Edit"){panel="";action("edit",id)}
                ActionRow(1,3,"Pin",if(pages.find{it.getString("id")==id}?.optBoolean("pinned")==true)"Unpin" else "Pin"){panel="";action("pin",id)}
                ActionRow(2,3,"Close","Delete"){panel="";action("delete",id)}
            }
            panel=="tags"->{
                fun keyOf(tag:TagEntity)=model.labels[tag.id.toInt()-1].getString("id")
                TagManagerDialog(null,null,model.chips,{panel=""},{name,color->action("label","",name,color)},
                    {action("removeTag",keyOf(it))},{action("label",keyOf(it),it.name,it.color)},{a,b->action("swap",keyOf(a),keyOf(b))})
            }
        }
    }
}
