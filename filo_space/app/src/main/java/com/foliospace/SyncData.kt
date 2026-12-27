package com.foliospace

import android.content.ContentValues
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.foliospace.data.FolioDatabase
import org.json.JSONObject

// Corresponding PC objects have identical keys and integer IDs. The PC allocates
// downwards from 2^48. SQLite continues upwards after seeing the first PC ID.
internal object SyncData {
    val schema=linkedMapOf(
        "bundles" to "id parentId title description color pinned archived createdAt updatedAt workflowTagId completionTagId",
        "entries" to "id bundleId type title body pinned archived createdAt updatedAt textSizeSp",
        "checklist_items" to "id entryId text isComplete position createdAt completedAt dueAt",
        "tags" to "id bundleId name color position createdAt",
        "entry_tags" to "entryId tagId",
        "trackers" to "id bundleId name kind unit goal color createdAt",
        "tracker_logs" to "id trackerId value loggedAt note",
        "status_events" to "id entryId completed changedAt",
        "canvases" to "entryId objectsJson viewportX viewportY zoom updatedAt"
    ).mapValues{it.value.split(' ')}
    private fun ids(table:String)=when(table){
        "entry_tags"->listOf("entryId","tagId")
        "canvases"->listOf("entryId")
        else->listOf("id")
    }
    private fun key(table:String,row:JSONObject)=table+"/"+ids(table).joinToString("/"){
        val id=row.getLong(it)
        require(id in 1..9007199254740991L && row.get(it).toString()==id.toString())
        id.toString()
    }
    private fun Cursor.field(i:Int):Any=when(getType(i)){
        Cursor.FIELD_TYPE_NULL->JSONObject.NULL
        Cursor.FIELD_TYPE_FLOAT->getDouble(i)
        Cursor.FIELD_TYPE_INTEGER->getLong(i)
        else->getString(i)
    }
    private fun snapshot(db:SupportSQLiteDatabase):JSONObject{
        val rows=JSONObject()
        for((table,columns) in schema){
            val select=columns.joinToString(","){if(it=="objectsJson")"length(CAST(objectsJson AS BLOB))" else it}
            db.query("SELECT $select FROM $table").use{c->
                while(c.moveToNext()){
                    val row=JSONObject()
                    columns.forEachIndexed{i,name->row.put(name,c.field(i))}
                    if(table=="canvases"){
                        val n=row.getInt("objectsJson")
                        require(n in 0..12000000){"Canvas exceeds sync limit"}
                        val bytes=java.io.ByteArrayOutputStream()
                        for(start in 1..n step 262144){
                            db.query("SELECT substr(CAST(objectsJson AS BLOB),?,262144) FROM canvases WHERE entryId=?",arrayOf<Any>(start,row.getLong("entryId"))).use{
                                check(it.moveToFirst());bytes.write(it.getBlob(0))
                            }
                        }
                        row.put("objectsJson",bytes.toString("UTF-8"))
                    }
                    rows.put(key(table,row),row)
                }
            }
        }
        return rows
    }
    fun read(room:FolioDatabase)=room.runInTransaction(java.util.concurrent.Callable {snapshot(room.openHelper.writableDatabase)})
    private fun same(a:Any?,b:Any?):Boolean{
        if(a is JSONObject && b is JSONObject)return a.length()==b.length() && a.keys().asSequence().all{b.has(it)&&same(a.opt(it),b.opt(it))}
        if(a is Number && b is Number)return a.toDouble()==b.toDouble()
        return a==b
    }
    class Clash(val record:String):Exception()
    fun merge(base:JSONObject,local:JSONObject,pc:JSONObject,choice:String="",live:Boolean=false):JSONObject{
        val out=JSONObject()
        val backups=mutableSetOf<Long>()
        val drawings=mutableSetOf<Long>()
        for(k in (base.keys().asSequence()+local.keys().asSequence()+pc.keys().asSequence()).toSet()){
            val old=base.optJSONObject(k)
            val left=local.optJSONObject(k)
            val right=pc.optJSONObject(k)
            fun pick(a:Any?,b:Any?,c:Any?,field:String=""):Any?=when{
                same(b,c)||same(a,c)->b
                same(a,b)->c
                choice=="phone"->b
                choice=="pc"->c
                live && k.startsWith("entries/") && field=="body" && left?.optString("type")=="canvas"->b
                live && k.startsWith("entries/") && field in setOf("title","body") && a is String && b is String && c is String->{
                    val merged=if(field=="body")Collaboration.text(a,b,c) else null
                    merged ?: b.also{backups.add(k.substringAfter('/').toLong())}
                }
                else->throw Clash(k)
            }
            if(live && k.startsWith("canvases/") && left!=null && right!=null &&
                !same(left,right) && !same(old,left) && !same(old,right) && choice.isEmpty()){
                val drawing=try{Collaboration.board(old?.getString("objectsJson"),left.getString("objectsJson"),right.getString("objectsJson"))}
                    catch(e:Exception){throw Clash(k)}
                val row=JSONObject(right.toString()).put("objectsJson",drawing)
                    .put("updatedAt",maxOf(left.getLong("updatedAt"),right.getLong("updatedAt")))
                drawings.add(row.getLong("entryId"))
                out.put(k,row)
            }else if(old!=null && left!=null && right!=null){
                val row=JSONObject()
                for(field in old.keys()){
                    if(field=="updatedAt")row.put(field,maxOf(left.getLong(field),right.getLong(field)))
                    else row.put(field,pick(old.get(field),left.get(field),right.get(field),field))
                }
                out.put(k,row)
            }else out.put(k,pick(old,left,right))
        }
        for(id in drawings){
            val drawing=out.getJSONObject("canvases/$id").getString("objectsJson")
            if(drawing.startsWith("{"))out.getJSONObject("entries/$id").put("body",Collaboration.caption(drawing))
        }
        for(id in backups){
            val remote=pc.getJSONObject("entries/$id")
            val copy=JSONObject(remote.toString())
            // Separate range above PC-generated IDs, below Number.MAX_SAFE_INTEGER.
            var next:Long
            do{next=java.util.concurrent.ThreadLocalRandom.current().nextLong(1L shl 49,1L shl 50)}while(out.has("entries/$next"))
            copy.put("id",next).put("title",remote.getString("title").ifBlank{"Untitled"}+" · PC copy")
            if(!copy.isNull("bundleId")&&!out.has("bundles/"+copy.getLong("bundleId")))copy.put("bundleId",JSONObject.NULL)
            out.put("entries/$next",copy)
            pc.optJSONObject("canvases/$id")?.let{out.put("canvases/$next",JSONObject(it.toString()).put("entryId",next))}
            if(remote.optString("type")=="checklist")for(key in pc.keys())if(key.startsWith("checklist_items/")){
                val task=pc.getJSONObject(key)
                if(task.getLong("entryId")==id){
                    val newTask=java.util.concurrent.ThreadLocalRandom.current().nextLong(1L shl 49,1L shl 50)
                    out.put("checklist_items/$newTask",JSONObject(task.toString()).put("id",newTask).put("entryId",next))
                }
            }
        }
        validate(out)
        return out
    }
    // Without a common ancestor, overlapping IDs are not proof of a deletion.
    // Preserve phone IDs (including links to device-only data), and move conflicting
    // PC rows and their dependent references together, including canvas keys.
    fun joinOffline(phone:JSONObject, pc:JSONObject):JSONObject {
        val refs=mapOf("entryId" to "entries","parentId" to "bundles","bundleId" to "bundles",
            "trackerId" to "trackers","tagId" to "tags","workflowTagId" to "tags","completionTagId" to "tags")
        val children=mutableMapOf<String,MutableList<String>>()
        val moved=linkedMapOf<String,Long>()
        val pending=java.util.ArrayDeque<String>()
        for(k in pc.keys()){
            val row=pc.getJSONObject(k)
            if(phone.has(k)&&!same(phone.get(k),row)){
                pending.add(if(k.startsWith("canvases/"))"entries/"+row.getLong("entryId") else k)
            }
            for((field,table) in refs)if(!row.isNull(field)){
                children.getOrPut("$table/"+row.getLong(field)){mutableListOf()}.add(k)
            }
        }
        var id=1L shl 50
        while(pending.isNotEmpty()){
            val k=pending.removeFirst()
            if(k in moved||!phone.has(k)||!pc.has(k)||!pc.getJSONObject(k).has("id"))continue
            val table=k.substringBefore('/')
            do{id++}while(pc.has("$table/$id")||phone.has("$table/$id"))
            moved[k]=id
            children[k]?.let{pending.addAll(it)}
        }
        val out=JSONObject()
        for(k in phone.keys())out.put(k,phone.get(k))
        for(k in pc.keys()){
            val table=k.substringBefore('/')
            val row=JSONObject(pc.getJSONObject(k).toString())
            moved[k]?.let{row.put("id",it)}
            for((field,parent) in refs)if(!row.isNull(field)){
                moved["$parent/"+row.getLong(field)]?.let{row.put(field,it)}
            }
            val target=key(table,row)
            require(!out.has(target)||same(out.get(target),row))
            out.put(target,row)
        }
        validate(out)
        return out
    }
    fun validate(rows:JSONObject){
        for(k in rows.keys()){
            val table=k.substringBefore('/')
            val cols=requireNotNull(schema[table])
            val row=rows.getJSONObject(k)
            require(key(table,row)==k && row.length()==cols.size)
            for(col in cols){
                val v=row.get(col)
                require(v is String || v is Number || v==JSONObject.NULL)
            }
            fun link(field:String,to:String){
                if(!row.isNull(field))require(rows.has("$to/"+row.getLong(field)))
            }
            link("parentId","bundles");link("bundleId","bundles")
            link("entryId","entries");link("tagId","tags");link("trackerId","trackers")
            if(table=="entries")require(row.getString("type") in listOf("note","checklist","numbered_list","canvas"))
            if(table=="bundles"){
                var cur=row
                val seen=hashSetOf<Long>()
                while(!cur.isNull("parentId")){
                    val id=cur.getLong("parentId")
                    require(seen.add(id))
                    cur=rows.getJSONObject("bundles/$id")
                }
            }
        }
    }
    fun apply(room:FolioDatabase,expected:JSONObject,next:JSONObject){
        validate(next)
        room.runInTransaction {
            val db=room.openHelper.writableDatabase
            if(!same(snapshot(db),expected))throw Changed()
            // Never REPLACE parent rows. SQLite REPLACE cascades to all children.
            db.execSQL("PRAGMA defer_foreign_keys=ON")
            for(table in schema.keys.reversed()){
                for(k in expected.keys())if(k.startsWith("$table/")&&!next.has(k)){
                    require(table in listOf("checklist_items","entry_tags","tracker_logs")){"Archive on desktop instead"}
                    db.delete(table,ids(table).joinToString(" AND "){"$it=?"},k.split('/').drop(1).toTypedArray())
                }
            }
            for((table,cols) in schema)for(k in next.keys())if(k.startsWith("$table/")){
                val row=next.getJSONObject(k)
                if(same(expected.opt(k),row))continue
                val values=ContentValues()
                for(field in cols)when(val v=row.get(field)){
                    JSONObject.NULL->values.putNull(field)
                    is String->values.put(field,v)
                    is Number->if(v is Double||v is Float)values.put(field,v.toDouble()) else values.put(field,v.toLong())
                }
                if(!expected.has(k))check(db.insert(table,SQLiteDatabase.CONFLICT_ABORT,values)!=-1L)
                else check(db.update(table,SQLiteDatabase.CONFLICT_ABORT,values,ids(table).joinToString(" AND "){"$it=?"},k.split('/').drop(1).toTypedArray())==1)
            }
        }
    }
    class Changed:Exception()
    fun equal(a:JSONObject,b:JSONObject)=same(a,b)
}
