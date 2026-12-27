package com.foliospace

import androidx.room.Room
import com.foliospace.data.*
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class CollaborationTest{
    private fun drawing(vararg ids:String,x:Int=0) =
        """{"x":$x,"y":0,"z":1,"objects":["""+ids.joinToString(","){"""{"fid":"$it","kind":"Text","text":"$it"}"""}+"]}"
    private fun rows(vararg strokes:String):JSONObject{
        val result=JSONObject("""{"entries/1":{"id":1,"bundleId":null,"type":"canvas","title":"Art","body":"","pinned":0,"archived":0,"createdAt":1,"updatedAt":3,"textSizeSp":17}}""")
        if(strokes.isNotEmpty()){
            result.getJSONObject("entries/1").put("body",strokes.joinToString("\n"))
            result.put("canvases/1",JSONObject("""{"entryId":1,"viewportX":0,"viewportY":0,"zoom":1,"updatedAt":3}""").put("objectsJson",drawing(*strokes)))
        }
        return result
    }
    @Test fun simultaneousFirstStrokesAndFurtherEdits(){
        val result=SyncData.merge(rows(),rows("pen"),rows("mouse"),live=true)
        assertEquals("mouse\npen",result.getJSONObject("entries/1").getString("body"))
        val left=rows("mouse","pen","stroke")
        val right=rows("mouse","pen","stamp")
        val next=SyncData.merge(result,left,right,live=true)
        assertEquals("mouse\npen\nstamp\nstroke",next.getJSONObject("entries/1").getString("body"))
        assertTrue(SyncData.equal(next,SyncData.merge(result,next,right,live=true)))
    }
    @Test fun panDoesNotRemovePeerEdits(){
        val raw=Collaboration.board(drawing("base"),drawing("base",x=120),drawing("base","peer"))
        assertEquals("base\npeer",Collaboration.caption(raw))
    }
    @Test fun undoAndRemoteAddition(){
        val raw=Collaboration.board(drawing("a","b"),drawing("a"),drawing("a","b","c"))
        assertEquals("a\nc",Collaboration.caption(raw))
    }
    @Test fun gestureRacingWithPull() {
        val room=Room.inMemoryDatabaseBuilder(RuntimeEnvironment.getApplication(),FolioDatabase::class.java).allowMainThreadQueries().build()
        try{
            SyncData.apply(room,JSONObject(),rows("a","pc"))
            val dao=room.folioDao()
            runBlocking{
                assertTrue(dao.saveSharedBoard(1,drawing("a"),drawing("a","mobile"),"a\nmobile"))
                assertEquals("a\npc\nmobile",Collaboration.caption(dao.readBoard(1)!!.objectsJson))
            }
        }finally{room.close()}
    }
    @Test fun optimisticTextMerge(){
        assertEquals("A 📝 B",Collaboration.text("📝","A 📝","📝 B"))
        assertEquals("One\nTwo",Collaboration.text("","Two","One"))
        assertEquals("ABC",Collaboration.text("ABC","ABC","ABC"))
        assertNull(Collaboration.text("old","this","that"))
        assertEquals(5,Collaboration.cursor("abc","12abc",3))
    }
    @Test fun overlappingReplacementKeepsBothVersions(){
        fun note(text:String)=rows().also{it.getJSONObject("entries/1").put("type","note").put("body",text)}
        val out=SyncData.merge(note("old"),note("phone"),note("desktop"),live=true)
        assertEquals(2,out.length())
        assertEquals(setOf("phone","desktop"),out.keys().asSequence().map{out.getJSONObject(it).getString("body")}.toSet())
    }
}
