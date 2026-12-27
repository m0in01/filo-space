package com.foliospace

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

internal object Collaboration {
    private data class Edit(val start:Int,val end:Int,val added:String)

    // Compute one changed interval, keeping UTF-16 surrogate pairs together.
    private fun delta(before:String,after:String):Edit{
        var i=0
        while(i<before.length && i<after.length && before[i]==after[i])i++
        if(i>0 && before[i-1].isHighSurrogate())i--
        var j=before.length;var k=after.length
        while(j>i && k>i && before[j-1]==after[k-1]){j--;k--}
        if(j<before.length && before[j].isLowSurrogate()){j++;k++}
        return Edit(i,j,after.substring(i,k))
    }
    fun cursor(old:String,next:String,offset:Int):Int{
        val d=delta(old,next)
        return when{
            offset<=d.start->offset
            offset>=d.end->offset+next.length-old.length
            else->d.start+d.added.length
        }.coerceIn(0,next.length)
    }
    // null signals a genuinely overlapping replacement. The caller keeps a second copy.
    fun text(old:String,local:String,remote:String):String?{
        if(local==remote||old==remote)return local
        if(local==old)return remote
        val a=delta(old,local);val b=delta(old,remote)
        if(a.start==b.start && a.end==a.start && b.end==b.start){
            val sep=if(b.added.endsWith("\n")||a.added.startsWith("\n"))"" else "\n"
            return old.replaceRange(a.start,a.end,b.added+sep+a.added)
        }
        val (first,second)=when{
            a.end<=b.start->a to b
            b.end<=a.start->b to a
            else->return null
        }
        return old.replaceRange(second.start,second.end,second.added).replaceRange(first.start,first.end,first.added)
    }
    fun caption(json:String):String{
        val objects=JSONObject(json).getJSONArray("objects")
        return (0 until objects.length()).asSequence().map{objects.getJSONObject(it)}
            .filter{it.optString("kind")=="Text"}.map{it.optString("text")}.joinToString("\n").take(60000)
    }
    private fun parse(raw:String?):JSONObject{
        if(raw==null||raw.isBlank()||raw=="[]")return JSONObject().put("objects",JSONArray())
        return JSONObject(raw)
    }
    private fun index(board:JSONObject,base:Map<String,JSONObject>?):LinkedHashMap<String,JSONObject>{
        val objects=board.getJSONArray("objects")
        val out=linkedMapOf<String,JSONObject>()
        for(i in 0 until objects.length()){
            val obj=objects.getJSONObject(i)
            var id=obj.optString("fid")
            if(id.isBlank()){
                val oldId="old-$i"
                id=if(base==null)oldId else {
                    // Pre-2.0.1 clients had no stroke IDs. Only reuse an ID for an exact match.
                    val original=base[oldId]
                    if(original!=null && SyncData.equal(JSONObject(original.toString()).apply{remove("fid")},obj))oldId
                    else UUID.randomUUID().toString()
                }
                obj.put("fid",id)
            }
            require(!out.containsKey(id))
            out[id]=obj
        }
        return out
    }
    // Each pen stroke, shape, text block and image has a stable ID. A pan or
    // pinch on one device must never replace another device's drawing.
    fun board(old:String?,local:String,remote:String):String{
        if(local==remote || remote==old)return local
        if(local==old)return remote
        val base=parse(old);val left=parse(local);val right=parse(remote)
        val a=index(base,null);val b=index(left,a);val c=index(right,a)
        val present=a.keys.filter{it in b && it in c}
        val sameOrder=c.keys.filter{it in a && it in b}==present
        val order=if(sameOrder && b.keys.filter{it in a && it in c}!=present)b.keys+c.keys else c.keys+b.keys
        val result=JSONArray()
        for(id in order){
            val x=a[id];val y=b[id];val z=c[id]
            val item=when{
                y==null->if(x==null||z!=null&&!SyncData.equal(x,z))z else null
                z==null->if(x==null||!SyncData.equal(x,y))y else null
                SyncData.equal(y,z) || x!=null && SyncData.equal(x,y)->z
                x!=null && SyncData.equal(x,z)->y
                else->{
                    // Two edits to one object. Keep both editable versions.
                    result.put(z)
                    y.put("fid",UUID.randomUUID().toString())
                }
            }
            if(item!=null)result.put(item)
        }
        right.put("objects",result)
        if(left.has("paper")&&left.opt("paper")!=base.opt("paper"))right.put("paper",left.get("paper"))
        return right.toString()
    }
}
