package com.foliospace

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.*
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import android.content.*
import android.os.*
import android.hardware.biometrics.BiometricPrompt
import android.security.keystore.*
import android.util.AtomicFile
import android.util.Base64
import android.view.WindowManager
import android.webkit.*
import java.io.*
import java.security.KeyStore
import javax.crypto.*
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.*
import org.json.JSONObject

// This store only sees ciphertext. Each installation keeps the last acknowledged
// encrypted snapshot to reconcile offline edits without needing a decryption key.
internal object SealedLibrary {
    val dirty=java.util.concurrent.atomic.AtomicBoolean()
    private fun file(c:Context)=AtomicFile(File(c.noBackupFilesDir,"private-v1"))
    @Synchronized fun read(c:Context):JSONObject{
        val f=file(c)
        return if(f.baseFile.exists())JSONObject(String(f.readFully())) else JSONObject().put("rev",0)
    }
    @Synchronized fun write(c:Context,x:JSONObject){
        val f=file(c);val s=f.startWrite()
        try{s.write(x.toString().toByteArray());f.finishWrite(s)}
        catch(e:Exception){f.failWrite(s);throw e}
    }
    @Synchronized fun edit(c:Context,version:Long,box:JSONObject):Boolean{
        val x=read(c)
        if(x.getLong("rev")!=version)return false
        write(c,x.put("box",box).put("rev",version+1).put("pending",true))
        dirty.set(true);PCLink.modified()
        return true
    }
    fun exchange(c:Context,pc:RemotePC,id:String){
        val old=read(c)
        val rev=if(old.optString("pc")==id)old.optLong("version",-1) else -1L
        val remote=pc.call("private",revision=if(old.optBoolean("pending"))-1 else rev)?:return
        val server=remote.optJSONObject("box")
        val local=old.optJSONObject("box")
        val base=old.optJSONObject("base")
        var next=server
        var version=remote.getLong("rev")
        if(local!=null && (old.optBoolean("pending")||rev<0||server==null)){
            next=JSONObject(local.toString())
            if(server!=null){
                require(server.getString("salt")==local.getString("salt")){"Different private libraries"}
                val items=next.getJSONObject("items")
                val incoming=server.getJSONObject("items")
                for(k in incoming.keys()){
                    val before=base?.optString(k).orEmpty()
                    val here=items.optString(k)
                    val there=incoming.getString(k)
                    if(here==there || before==there)continue
                    if(here.isNotEmpty() && here!=before)items.put(java.util.UUID.randomUUID().toString(),here)
                    items.put(k,there)
                }
            }
            version=pc.call("private","PUT",JSONObject().put("rev",version).put("box",next))!!.getLong("rev")
        }
        synchronized(this){
            val current=read(c)
            val changed=current.getLong("rev")!=old.getLong("rev")
            if(!changed){
                if(current.optJSONObject("box")?.toString()!=next?.toString())current.put("rev",current.getLong("rev")+1)
                current.put("box",next).put("pending",false)
            }
            current.put("version",version).put("pc",id).put("base",if(changed)old.optJSONObject("box")?.optJSONObject("items") else next?.optJSONObject("items"))
            write(c,current)
        }
    }
}

class PrivateActivity:ComponentActivity(){
    private var library by mutableStateOf<VaultIndex?>(null)
    private var stopped=false
    private lateinit var web:WebView
    private var signal:CancellationSignal?=null
    private val prefs by lazy{getSharedPreferences("bio-v1",0)}
    private val alias="folio-local-private"
    override fun onCreate(state:Bundle?){
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        web=WebView(this)
        web.isSaveEnabled=false
        web.isSaveFromParentEnabled=false
        web.webChromeClient=WebChromeClient()
        setContent {
            Box(Modifier.fillMaxSize()){
                AndroidView(factory={web},modifier=Modifier.fillMaxSize())
                BackHandler {web.evaluateJavascript("window.goBack ? (goBack(),true) : null"){if(it=="null")finish()}}
                library?.let{snapshot->
                    val motion=if(android.animation.ValueAnimator.areAnimatorsEnabled())
                        getSharedPreferences("folio_preferences",0).getString("motion","Smooth")?:"Smooth" else "Reduced"
                    CompositionLocalProvider(LocalMotion provides motion,androidx.compose.runtime.saveable.LocalSaveableStateRegistry provides null){
                        PrivateStacks(snapshot){cmd->
                            if(!stopped)web.evaluateJavascript("window.vaultAction("+JSONObject.quote(cmd.toString())+")",null)
                        }
                    }
                }
            }
        }
        web.settings.apply{javaScriptEnabled=true;allowFileAccess=false;allowContentAccess=false;blockNetworkLoads=false;saveFormData=false}
        web.webViewClient=object:WebViewClient(){
            override fun shouldOverrideUrlLoading(v:WebView,r:WebResourceRequest)=r.isForMainFrame || r.url.toString()!="https://appassets.androidplatform.net/private-studio.html"
            override fun shouldInterceptRequest(v:WebView,r:WebResourceRequest):WebResourceResponse{
                if(r.url.host=="appassets.androidplatform.net"&&r.url.path=="/inter.ttf")
                    return WebResourceResponse("font/ttf",null,resources.openRawResource(R.font.inter400))
                val name=r.url.path?.removePrefix("/").orEmpty()
                if(r.url.host!="appassets.androidplatform.net"||name !in setOf("private.html","private.js","private.css","private-studio.html","prism.js","motion.js","unicons.js","mark.svg","prism.css"))
                    return WebResourceResponse("text/plain","UTF-8",ByteArrayInputStream(byteArrayOf()))
                val type=when(name.substringAfterLast('.')){"svg"->"image/svg+xml";"js"->"application/javascript";"css"->"text/css";else->"text/html"}
                return WebResourceResponse(type,"UTF-8",assets.open(name))
            }
        }
        web.addJavascriptInterface(object{
            @JavascriptInterface fun browse(json:String){
                val next=if(json.isBlank())null else VaultIndex(json)
                runOnUiThread {
                    if(!stopped&&!isFinishing){
                        web.importantForAccessibility=if(next==null) android.view.View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
                            else android.view.View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
                        library=next
                    }
                }
            }
            @JavascriptInterface fun appearance():String {
                val ui=getSharedPreferences("folio_preferences",0)
                val scale=android.provider.Settings.Global.getFloat(contentResolver,android.provider.Settings.Global.ANIMATOR_DURATION_SCALE,1f)
                return JSONObject().put("motion",if(scale==0f)"Reduced" else ui.getString("motion","Smooth"))
                    .put("durationScale",scale.toDouble()).put("accent",ui.getString("accent","#6656AE"))
                    .put("font",ui.getString("face","Rubik")).put("paper",ui.getString("background","#FFFFFF")).put("mode",ui.getString("theme","system")).toString()
            }
            @JavascriptInterface fun load():String{
                val x=SealedLibrary.read(applicationContext)
                x.remove("base")
                return x.toString()
            }
            @JavascriptInterface fun save(rev:String,json:String)=runCatching{
                require(json.toByteArray().size<MAX_SYNC-256)
                SealedLibrary.edit(applicationContext,rev.toLong(),JSONObject(json))
            }.getOrDefault(false)
            @JavascriptInterface fun close(){runOnUiThread{finish()}}
            @JavascriptInterface fun supported()=Build.VERSION.SDK_INT>=28 && (Build.VERSION.SDK_INT<29 || getSystemService(android.hardware.biometrics.BiometricManager::class.java).canAuthenticate()==0)
            @JavascriptInterface fun enrolled()=prefs.contains("wrapped")
            @JavascriptInterface fun auth(key:String){runOnUiThread{if(Build.VERSION.SDK_INT>=28)biometric(key)}}
        },"Device")
        web.loadUrl("https://appassets.androidplatform.net/private.html")
    }
    @android.annotation.TargetApi(28)
    private fun biometric(raw:String){
        fun reply(s:String){if(!isFinishing)web.evaluateJavascript("window.bioResult("+JSONObject.quote(s)+")",null)}
        try{
            val enc=raw.isNotEmpty()
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            if(enc){
                val gen=KeyGenerator.getInstance("AES","AndroidKeyStore")
                gen.init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").setUserAuthenticationRequired(true).build())
                cipher.init(Cipher.ENCRYPT_MODE,gen.generateKey())
            }else{
                val store=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
                cipher.init(Cipher.DECRYPT_MODE,store.getKey(alias,null),GCMParameterSpec(128,Base64.decode(prefs.getString("iv",""),2)))
            }
            val cancel=CancellationSignal();signal=cancel
            BiometricPrompt.Builder(this).setTitle("Folio Private").setNegativeButton("Cancel",mainExecutor){_,_->reply("")}.build()
                .authenticate(BiometricPrompt.CryptoObject(cipher),cancel,mainExecutor,object:BiometricPrompt.AuthenticationCallback(){
                    override fun onAuthenticationError(code:Int,msg:CharSequence){reply("")}
                    override fun onAuthenticationSucceeded(result:BiometricPrompt.AuthenticationResult){
                        runCatching{
                            val c=result.cryptoObject!!.cipher!!
                            if(enc){
                                val data=c.doFinal(raw.toByteArray())
                                prefs.edit().putString("wrapped",Base64.encodeToString(data,2)).putString("iv",Base64.encodeToString(c.iv,2)).apply()
                                reply("enabled")
                            }else reply(String(c.doFinal(Base64.decode(prefs.getString("wrapped",""),2))))
                        }.onFailure{reply("")}
                    }
                })
        }catch(e:Exception){reply("")}
    }
    override fun onUserInteraction(){
        super.onUserInteraction()
        if(library!=null)web.evaluateJavascript("window.vaultActive?.()",null)
    }
    override fun onStop(){stopped=true;library=null;super.onStop();if(!isChangingConfigurations&&!isFinishing){web.visibility=android.view.View.INVISIBLE;web.evaluateJavascript("window.lockNow && lockNow()",null);web.postDelayed({if(!isFinishing)finish()},1800)}}
    override fun onDestroy(){signal?.cancel();web.removeJavascriptInterface("Device");web.destroy();super.onDestroy()}
}
