package com.foliospace

import androidx.room.Room
import com.foliospace.data.FolioDatabase
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class SyncTest {
    private val ctx=RuntimeEnvironment.getApplication()
    private val db=Room.inMemoryDatabaseBuilder(ctx,FolioDatabase::class.java).allowMainThreadQueries().build()
    @After fun end(){db.close()}
    private fun rows()=JSONObject("""{
    "bundles/281474976710655":{"id":281474976710655,"parentId":null,"title":"Ideas","description":"","color":"#dddddd","pinned":0,"archived":0,"createdAt":1,"updatedAt":2,"workflowTagId":null,"completionTagId":null},
    "entries/3":{"id":3,"bundleId":281474976710655,"type":"checklist","title":"Buy","body":"","pinned":0,"archived":0,"createdAt":1,"updatedAt":2,"textSizeSp":17},
    "checklist_items/4":{"id":4,"entryId":3,"text":"Milk","isComplete":0,"position":0,"createdAt":1,"completedAt":null,"dueAt":null},
    "canvases/3":{"entryId":3,"objectsJson":"[]","viewportX":0,"viewportY":0,"zoom":1,"updatedAt":1}
    }""")
    @Test fun roundTripAndSafeDelete(){
        val a=rows()
        a.getJSONObject("canvases/3").put("objectsJson","🍏".repeat(80001))
        SyncData.apply(db,JSONObject(),a)
        assertTrue(SyncData.equal(a,SyncData.read(db)))
        val b=rows()
        b.remove("checklist_items/4")
        b.getJSONObject("entries/3").put("title","Shopping")
        SyncData.apply(db,a,b)
        assertTrue(SyncData.equal(b,SyncData.read(db)))
        assertThrows(SyncData.Changed::class.java){SyncData.apply(db,a,b)}
        assertThrows(IllegalArgumentException::class.java){SyncData.apply(db,b,JSONObject())}
        assertTrue(SyncData.equal(b,SyncData.read(db)))
    }
    @Test fun independentChangesAndConflict(){
        val l=rows()
        val r=rows()
        l.getJSONObject("entries/3").put("title","Phone")
        r.getJSONObject("entries/3").put("body","PC")
        val result=SyncData.merge(rows(),l,r).getJSONObject("entries/3")
        assertEquals("Phone",result.getString("title"));assertEquals("PC",result.getString("body"))
        r.getJSONObject("entries/3").put("title","Computer")
        assertThrows(SyncData.Clash::class.java){SyncData.merge(rows(),l,r)}
        assertEquals("Computer",SyncData.merge(rows(),l,r,"pc").getJSONObject("entries/3").getString("title"))
        assertEquals("Phone",SyncData.merge(rows(),l,r,"phone").getJSONObject("entries/3").getString("title"))
    }
    @Test fun badRecords(){
        val b=rows()
        b.getJSONObject("entries/3").put("bundleId",1)
        assertThrows(IllegalArgumentException::class.java){SyncData.validate(b)}
        assertThrows(IllegalArgumentException::class.java){SyncData.validate(rows().put("attachments/1",JSONObject()))}
    }
    @Test fun securePairing(){
        val fragment=":37842/#"+"Q".repeat(43)+"."+"P".repeat(43)
        val link="https://192.168.1.22"+fragment
        for(bad in listOf("http://test"+fragment,"https://someone@test"+fragment,"https://test/#bad",link+"!","https://sync.example.org"+fragment,"https://127.0.0.1"+fragment,"https://8.8.8.8"+fragment,"https://10.0.0.1:37842/#public."+"P".repeat(43),link.replace("37842","443"))){
            assertTrue(runCatching{ticket(bad)}.isFailure)
        }
        val qr=com.google.zxing.qrcode.QRCodeWriter().encode(link,com.google.zxing.BarcodeFormat.QR_CODE,500,500)
        val bmp=android.graphics.Bitmap.createBitmap(IntArray(500*500){if(qr[it%500,it/500])-16777216 else -1},500,500,android.graphics.Bitmap.Config.ARGB_8888)
        val file=File(ctx.cacheDir,"test.png")
        file.outputStream().use{bmp.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it)}
        assertEquals(link,readPairPhoto(file))
    }
}
