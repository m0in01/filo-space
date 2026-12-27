package com.foliospace

import com.foliospace.data.FolioDatabase
import kotlinx.coroutines.*
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.*
import org.robolectric.annotation.Config
import java.io.File
import java.net.*

@RunWith(RobolectricTestRunner::class)
@Config(sdk=[34])
class ReconnectTest {
    private fun note(text:String)=JSONObject("""{"entries/7":{"id":7,"bundleId":null,"type":"note","title":"Offline","body":"$text","pinned":0,"archived":0,"createdAt":1,"updatedAt":2,"textSizeSp":17}}""")
    @Test fun offlineCollision(){
        val pc=note("PC")
        val phone=note("phone")
        val merged=SyncData.joinOffline(phone,pc)
        assertEquals(2,merged.length())
        assertEquals("phone",merged.getJSONObject("entries/7").getString("body"))
        assertTrue(SyncData.equal(merged,SyncData.joinOffline(phone,merged)))
    }
    // Opt in with the path to a native Folio host built for the test machine.
    // Only contact the child that successfully bound the isolated library.
    @Test fun phoneAndHost(){
        val bin=System.getenv("FOLIO_TEST_HOST")
        Assume.assumeTrue(!bin.isNullOrBlank())
        val ctx=RuntimeEnvironment.getApplication()
        if(runCatching{androidx.work.WorkManager.getInstance(ctx)}.isFailure){
            androidx.work.WorkManager.initialize(ctx,androidx.work.Configuration.Builder().build())
        }
        val dir=java.nio.file.Files.createTempDirectory(ctx.cacheDir.toPath(),"pc").toFile()
        fun start():Process{
            val proc=ProcessBuilder(bin!!,"-no-browser","-data",dir.absolutePath).redirectErrorStream(true).start()
            val reader=proc.inputStream.bufferedReader()
            while(true){
                val line=reader.readLine()?:error("Host unavailable. Both test ports must be free.")
                if("Library folder" in line && dir.absolutePath in line)return proc
            }
        }
        fun api(endpoint:String,data:String?=null):JSONObject{
            val c=URL("http://127.0.0.1:37841/v1/$endpoint").openConnection(Proxy.NO_PROXY) as HttpURLConnection
            c.setRequestProperty("X-Folio-Key","desktop")
            c.readTimeout=4000
            if(data!=null){
                c.requestMethod=if(endpoint=="invite")"POST" else "PUT"
                c.doOutput=true
                c.outputStream.use{it.write(data.toByteArray())}
            }
            return c.inputStream.bufferedReader().use{JSONObject(it.readText())}
        }
        var host=start()
        try{
            FolioDatabase.closeForRestore()
            runBlocking(Dispatchers.IO){
                val db=FolioDatabase.getInstance(ctx)
                SyncData.apply(db,JSONObject(),note("phone"))
                api("library",JSONObject().put("rev",0).put("rows",note("computer")).toString())
                val offer=api("invite","")
                val ip=offer.getJSONArray("adapters").getJSONObject(0).getString("ip")
                PCLink.sync(ctx,"https://$ip:37842/#"+offer.getString("pin")+"."+offer.getString("invite"))
                fun synced(){val msg=PCLink.state.value.message;assertTrue(msg,msg.startsWith("Up to date"))}
                synced()
                val first=SyncData.read(db)
                assertEquals(2,first.length())
                assertTrue(SyncData.equal(first,api("library").getJSONObject("rows")))
                host.destroy();host.waitFor()
                val changed=JSONObject(first.toString())
                changed.getJSONObject("entries/7").put("body","phone after")
                SyncData.apply(db,first,changed)
                PCLink.modified()
                PCLink.sync(ctx,manual=true)
                assertTrue(PCLink.state.value.message.startsWith("Offline"))
                host=start()
                val snapshot=api("library")
                val remote=snapshot.getJSONObject("rows")
                remote.getJSONObject(remote.keys().asSequence().first{it!="entries/7"}).put("body","PC after")
                api("library",snapshot.toString())
                PCLink.sync(ctx)
                synced()
                val joined=SyncData.read(db)
                assertTrue(SyncData.equal(joined,api("library").getJSONObject("rows")))
                assertEquals(setOf("PC after","phone after"),joined.keys().asSequence().map{joined.getJSONObject(it).getString("body")}.toSet())
            }
        }finally{host.destroy();host.waitFor();FolioDatabase.closeForRestore()}
    }
}
