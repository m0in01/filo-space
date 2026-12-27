package com.foliospace

import android.content.Context
import android.util.AtomicFile
import androidx.work.*
import com.foliospace.data.FolioDatabase
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONObject
import java.io.*
import java.net.*
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import java.util.Base64
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.net.ssl.*

internal const val MAX_SYNC=16*1024*1024
private const val PORT=37842
private val keyPattern=Regex("[a-zA-Z0-9_-]{43}")
internal fun privateIP(host:String):Boolean{
    val parts=host.split('.')
    if(parts.size!=4)return false
    val ip=parts.map{val n=it.toIntOrNull()?:return false
        if(n !in 0..255 || it!=n.toString())return false
        n}
    return ip[0]==10 || (ip[0]==192 && ip[1]==168) || (ip[0]==172 && ip[1] in 16..31)
}
internal data class Ticket(val url:String,val secret:String,val pin:String){
    init{
        val host=requireNotNull(URI(url).host)
        require(privateIP(host) && url=="https://$host:$PORT")
        require(keyPattern.matches(secret) && keyPattern.matches(pin))
    }
}
internal fun ticket(input:String):Ticket{
    val s=input.trim()
    require(s.length<600 && s.contains("/#"))
    val parts=s.substringAfter("/#").split('.')
    require(parts.size==2)
    return Ticket(s.substringBefore("/#"),parts[1],parts[0])
}

// No credentials in discovery packets. A reply is only a hint. The TLS handshake
// must independently prove ownership of the key we scanned before HTTP starts.
internal fun discover(pin:String):String?{
    DatagramSocket().use{socket->
        socket.broadcast=true
        val probe="FOLIO_DISCOVER_V1".toByteArray()
        val targets=mutableSetOf(InetAddress.getByName("255.255.255.255"))
        runCatching{NetworkInterface.getNetworkInterfaces().toList().forEach{net->
            net.interfaceAddresses.mapNotNullTo(targets){it.broadcast}
        }}
        for(ip in targets)runCatching{socket.send(DatagramPacket(probe,probe.size,ip,PORT))}
        val end=System.nanoTime()+850_000_000L
        while(System.nanoTime()<end){
            socket.soTimeout=((end-System.nanoTime())/1_000_000L).toInt().coerceAtLeast(1)
            val p=DatagramPacket(ByteArray(96),96)
            try{socket.receive(p)}catch(_:SocketTimeoutException){break}
            val host=p.address.hostAddress?:continue
            if(p.port==PORT && privateIP(host) && String(p.data,0,p.length,Charsets.US_ASCII)=="FOLIO_V1 $pin")
                return "https://$host:$PORT"
        }
    }
    return null
}

// Prefer a directly attached Wi-Fi subnet even when Android keeps cellular
// as its Internet default. Do not change the process default or the TLS pin.
private fun localRoute(ctx:Context,host:String):android.net.Network?=runCatching {
    val cm=ctx.getSystemService(android.net.ConnectivityManager::class.java)
    val ip=InetAddress.getByName(host)
    cm.allNetworks.firstOrNull{net->
        val caps=cm.getNetworkCapabilities(net)
        caps!=null && caps.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI) &&
            cm.getLinkProperties(net)?.routes?.any{!it.isDefaultRoute && it.gateway?.isAnyLocalAddress!=false && it.matches(ip)}==true
    }
}.getOrNull()

internal class RemotePC(private val link:Ticket,private val ctx:Context?=null){
    companion object{
        private var cached:Pair<String,SSLSocketFactory>?=null
        @Synchronized private fun factory(pin:String):SSLSocketFactory{
            cached?.let{if(it.first==pin)return it.second}
            val expected=Base64.getUrlDecoder().decode(pin)
            val trust=object:X509TrustManager{
                override fun getAcceptedIssuers()=emptyArray<X509Certificate>()
                override fun checkClientTrusted(chain:Array<X509Certificate>,authType:String){throw CertificateException()}
                override fun checkServerTrusted(chain:Array<X509Certificate>,authType:String){
                    val leaf=chain.firstOrNull()?:throw CertificateException()
                    leaf.checkValidity()
                    if(!MessageDigest.isEqual(expected,MessageDigest.getInstance("SHA-256").digest(leaf.publicKey.encoded)))
                        throw CertificateException("Different PC")
                }
            }
            val ssl=SSLContext.getInstance("TLS")
            ssl.init(null,arrayOf<TrustManager>(trust),null)
            return ssl.socketFactory.also{cached=pin to it}
        }
    }
    fun call(path:String,method:String="GET",data:JSONObject?=null,revision:Long=-1):JSONObject?{
        val url=URI(link.url+"/v1/"+path).toURL()
        val net=ctx?.let{localRoute(it,url.host)}
        val c=(net?.openConnection(url,Proxy.NO_PROXY)?:url.openConnection(Proxy.NO_PROXY)) as HttpsURLConnection
        try{
            c.sslSocketFactory=factory(link.pin)
            c.instanceFollowRedirects=false
            c.useCaches=false
            c.connectTimeout=if(path=="pair")5000 else 3000;c.readTimeout=16000
            c.requestMethod=method
            c.setRequestProperty("Authorization","Bearer "+link.secret)
            if(revision>=0)c.setRequestProperty("X-Revision",revision.toString())
            if(method=="POST" || data!=null)c.doOutput=true
            if(data==null && method=="POST"){ c.setFixedLengthStreamingMode(0);c.outputStream.close() }
            if(data!=null){
                val bytes=data.toString().toByteArray()
                require(bytes.size<=MAX_SYNC)
                c.setRequestProperty("Content-Type","application/json")
                c.setFixedLengthStreamingMode(bytes.size)
                c.outputStream.use{it.write(bytes)}
            }
            when(c.responseCode){
                200->Unit
                304->return null
                401,403->throw Denied()
                409->throw SyncData.Changed()
                400->throw Rejected()
                507->throw Storage()
                413->throw IllegalArgumentException()
                else->throw IOException()
            }
            val bytes=ByteArrayOutputStream()
            c.inputStream.use { stream->
                val buf=ByteArray(16384)
                while(true){
                    val n=stream.read(buf)
                    if(n<0)break
                    require(bytes.size()+n<=MAX_SYNC)
                    bytes.write(buf,0,n)
                }
            }
            return JSONObject(bytes.toString("UTF-8"))
        }finally{c.disconnect()}
    }
    class Denied:Exception()
    class Storage:Exception()
    class Rejected:Exception()
}

internal data class Connection(val host:String="",val message:String="Not connected",val busy:Boolean=false,val conflict:Boolean=false)
internal object PCLink {
    val state=MutableStateFlow(Connection())
    val lock=Mutex()
    val alerts=kotlinx.coroutines.flow.MutableSharedFlow<String>(extraBufferCapacity=4)
    val boardPulse=MutableStateFlow(0L)
    val wake=kotlinx.coroutines.channels.Channel<Unit>(kotlinx.coroutines.channels.Channel.CONFLATED)
    @Volatile var activeId:Long?=null
    @Volatile private var watching:Pair<Ticket,Long>?=null
    private var nextVault=0L
    private var nextDiscovery=0L
    // Waiting must never occupy the sync mutex. Phone edits can upload at once.
    @Volatile var foreground=false
    suspend fun watch(ctx:Context,background:Boolean=false){
        while(currentCoroutineContext().isActive){
            val target=watching
            if(background && (foreground||target==null)){delay(2300);continue}
            if(target==null){delay(350);continue}
            try{
                val updated=RemotePC(target.first,ctx).call("wait",revision=target.second)
                if(updated!=null && watching==target){
                    wake.trySend(Unit)
                    delay(350)
                }
            }catch(e:IOException){delay(1800)}
            catch(e:Exception){delay(3000)}
        }
    }
    private val dirty=AtomicLong(1)
    private var seen=0L
    private var choiceRev=-1L
    private var choiceGeneration=-1L
    private fun file(ctx:Context)=AtomicFile(File(ctx.noBackupFilesDir,"folio-local-link.json"))
    private fun baseline(ctx:Context)=AtomicFile(File(ctx.noBackupFilesDir,"folio-local-baseline.json"))
    private fun save(file:AtomicFile,obj:JSONObject){
        val stream=file.startWrite()
        try{stream.write(obj.toString().toByteArray());file.finishWrite(stream)}
        catch(e:Exception){file.failWrite(stream);throw e}
    }
    fun linked(ctx:Context)=file(ctx).baseFile.exists()
    fun modified(){dirty.incrementAndGet();wake.trySend(Unit)}
    private fun schedule(ctx:Context){
        val constraints=Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).setRequiresBatteryNotLow(true).build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork("folio-PC",ExistingPeriodicWorkPolicy.KEEP,
            PeriodicWorkRequestBuilder<LinkWorker>(15,TimeUnit.MINUTES).setConstraints(constraints).build())
    }
    suspend fun disconnect(ctx:Context)=withContext(Dispatchers.IO){
        lock.withLock{
            watching=null
            ctx.stopService(android.content.Intent(ctx,LocalService::class.java))
            file(ctx).delete()
            WorkManager.getInstance(ctx).cancelUniqueWork("folio-PC")
            state.value=Connection(message="Disconnected. Both devices keep their copies.")
        }
    }
    suspend fun sync(ctx:Context,invite:String?=null,choice:String="",manual:Boolean=false)=withContext(Dispatchers.IO){
        lock.withLock {
            if(invite==null && !linked(ctx))return@withLock
            try{
                if(manual||invite!=null||choice.isNotBlank())state.value=state.value.copy(busy=true,message="Connecting…")
                if(invite!=null){
                    var t=ticket(invite)
                    val result=try{RemotePC(t,ctx).call("pair","POST")!!}catch(e:IOException){
                        // A multi-adapter PC can advertise a virtual or stale address.
                        val found=runCatching{discover(t.pin)}.getOrNull()?:throw e
                        if(found==t.url)throw e
                        t=Ticket(found,t.secret,t.pin)
                        RemotePC(t,ctx).call("pair","POST")!!
                    }
                    watching=null
                    val config=JSONObject().put("pin",t.pin).put("url",t.url).put("token",result.getString("token")).put("id",result.getString("id"))
                    save(file(ctx),config)
                    state.value=Connection(t.url,"Paired. Checking library…",true)
                    schedule(ctx);launchLink(ctx)
                    modified()
                }
                val cfg=JSONObject(String(file(ctx).readFully()))
                val host=cfg.getString("url")
                if(state.value.host!=host){seen=0L;state.value=Connection(host,"Connecting…",true)}
                val key=Ticket(host,cfg.getString("token"),cfg.getString("pin"))
                val remote=RemotePC(key,ctx)
                fun synced(){
                    watching=key to cfg.getLong("rev")
                    state.value=Connection(host,"Up to date · Local Wi-Fi")
                }
                val library=cfg.getString("id")
                if(invite!=null||manual||System.currentTimeMillis()>nextVault||SealedLibrary.dirty.getAndSet(false)){
                    nextVault=System.currentTimeMillis()+12000
                    runCatching{SealedLibrary.exchange(ctx,remote,library)}.onFailure{if(manual||invite!=null)alerts.tryEmit("Private sync unavailable. Check that the same private library is used on both devices.")}
                }
                // Rebase immediately on a racing writer. Never mark an unacknowledged
                // local snapshot as the common ancestor.
                for(attempt in 0..3){
                    val generation=dirty.get()
                    val rev=cfg.optLong("rev",-1)
                    try{
                        val poll=rev>=0 && attempt==0 && seen==generation && !manual && choice.isEmpty() && invite==null
                        val pc=if(poll)remote.call("library",revision=rev) else null
                        if(poll && pc==null){
                            synced()
                            break
                        }
                        val prev=if(baseline(ctx).baseFile.exists())JSONObject(String(baseline(ctx).readFully())) else JSONObject()
                        val sameLibrary=prev.optString("id")==library
                        val base=if(sameLibrary)prev.getJSONObject("rows") else JSONObject()
                        val room=FolioDatabase.getInstance(ctx)
                        val local=SyncData.read(room)
                        fun checkpoint(version:Long,rows:JSONObject){
                            save(baseline(ctx),JSONObject().put("id",library).put("rev",version).put("rows",rows))
                            save(file(ctx),cfg.put("rev",version))
                        }
                        fun upload(version:Long,rows:JSONObject)=remote.call("library","PUT",
                            JSONObject().put("rev",version).put("rows",rows))!!.getLong("rev")
                        // Use our last confirmed revision as the write precondition. No
                        // download is needed on the normal phone-to-PC editing path.
                        val known=sameLibrary && rev>=0 && prev.optLong("rev",-1)==rev
                        if(!poll && known && attempt==0 && !manual && choice.isEmpty() && invite==null &&
                            !SyncData.equal(local,base) && !state.value.conflict){
                            checkpoint(upload(rev,local),local)
                            seen=generation
                            synced()
                            break
                        }
                        val current=pc?:remote.call("library",revision=if(known && attempt==0 && !manual && choice.isEmpty())rev else -1)
                        if(current==null){
                            seen=generation
                            synced()
                            break
                        }
                        val revision=current.getLong("rev")
                        val incoming=current.getJSONObject("rows")
                        SyncData.validate(incoming)
                        if(!sameLibrary && incoming.keys().asSequence().any{local.has(it)}){
                            val combined=SyncData.joinOffline(local,incoming)
                            // Commit the union at the expected PC revision before importing.
                            // A racing PC edit restarts the merge without inserting duplicates.
                            val confirmed=if(SyncData.equal(combined,incoming))revision else upload(revision,combined)
                            checkpoint(-1L,local)
                            if(!SyncData.equal(combined,local)){
                                try{SyncData.apply(room,local,combined)}catch(e:SyncData.Changed){
                                    // Force a fresh pull even if the local database changed.
                                    save(file(ctx),cfg.put("rev",-1L))
                                    throw e
                                }
                                boardPulse.value++
                                widgetScope.launch{runCatching{refreshWidgets(ctx)}}
                            }
                            checkpoint(confirmed,combined)
                            seen=generation
                            synced()
                            break
                        }
                        val resolution=if(revision==choiceRev && generation==choiceGeneration)choice else ""
                        val result=try{SyncData.merge(base,local,incoming,resolution,live=true)}catch(e:SyncData.Clash){
                            watching=null
                            choiceRev=revision;choiceGeneration=generation
                            if(!state.value.conflict)alerts.tryEmit("Review overlapping changes in Settings → Connect PC")
                            state.value=Connection(host,"Both devices edited "+e.record+". Choose which device wins overlapping edits. Other edits will merge.",conflict=true)
                            break
                        }
                        val pull=!SyncData.equal(local,result)
                        if(pull){
                            SyncData.apply(room,local,result)
                            if(result.keys().asSequence().any{it.startsWith("canvases/") && result.optJSONObject(it)?.optString("objectsJson")!=local.optJSONObject(it)?.optString("objectsJson")})
                                boardPulse.value++
                            if(result.keys().asSequence().any{it.startsWith("entries/")&&!local.has(it)&&!incoming.has(it)})
                                alerts.tryEmit("Both versions saved. Look for the PC copy.")
                            widgetScope.launch{runCatching{refreshWidgets(ctx)}}
                        }
                        // If the next PUT loses a race, compare the integrated local
                        // data with the server version we just received, not a stale base.
                        if(!known || revision!=rev)checkpoint(revision,incoming)
                        if(!SyncData.equal(incoming,result))checkpoint(upload(revision,result),result)
                        seen=generation
                        synced()
                        break
                    }catch(e:SyncData.Changed){
                        if(attempt==3)throw e
                        delay(60L*(attempt+1))
                    }
                }
            }catch(e:CancellationException){throw e}
            catch(e:Exception){
                watching=null
                if(invite==null && e is IOException && linked(ctx) && System.currentTimeMillis()>=nextDiscovery){
                    nextDiscovery=System.currentTimeMillis()+12000
                    runCatching{
                        val old=JSONObject(String(file(ctx).readFully()))
                        val pin=old.getString("pin")
                        val found=discover(pin)
                        if(found!=null && found!=old.getString("url")){
                            val recovered=Ticket(found,old.getString("token"),pin)
                            RemotePC(recovered,ctx).call("library",revision=old.optLong("rev",-1))
                            save(file(ctx),old.put("url",found))
                            modified()
                        }
                    }
                }
                val msg=when(e){
                    is RemotePC.Storage->"The PC could not save the library. Check free space and folder permissions. Your phone copy is safe."
                    is RemotePC.Rejected->"The PC rejected a record. Update Folio on both devices. Your local notes are safe."
                    is RemotePC.Denied->"Pairing expired or access revoked. Get a new code on the PC."
                    is SSLException->"Could not verify this PC. Check the address and pair again."
                    is SyncData.Changed->"Library changed. Retrying shortly…"
                    is IOException->{
                        val why=when(e){
                            is SocketTimeoutException->"Connection timed out"
                            is ConnectException->"PC port 37842 is unreachable"
                            is NoRouteToHostException->"No local route to the PC"
                            else->"PC connection interrupted"
                        }
                        val retry=if(linked(ctx))"Local changes saved. Retrying automatically." else "Retry with the same unexpired code."
                        "Offline. $why. Check the PC network in Pair phone and allow Folio through Windows Firewall on your trusted private network. $retry"
                    }
                    is IllegalArgumentException->"Cannot sync these records. Check the link and size (16 MiB maximum)."
                    else->"Could not sync. Retrying automatically."
                }
                state.value=Connection(if(linked(ctx))state.value.host else "",msg)
            }
        }
    }
}
class LinkWorker(ctx:Context,p:WorkerParameters):CoroutineWorker(ctx,p){
    override suspend fun doWork():Result{
        launchLink(applicationContext);PCLink.modified()
        PCLink.sync(applicationContext)
        return if(PCLink.state.value.message.startsWith("Offline")) Result.retry() else Result.success()
    }
}
