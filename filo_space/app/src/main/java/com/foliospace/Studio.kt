package com.foliospace

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Base64
import android.webkit.*
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.foliospace.data.*
import kotlinx.coroutines.*
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream

private class MissingPhoto(val source:String):Exception()

private fun photoData(ctx: Context, uri: String): String {
    require(Uri.parse(uri).scheme == "content")
    val image = requireNotNull(boundedImage(ctx,uri,1400))
    return try {
        val bytes = ByteArrayOutputStream()
        check(image.compress(Bitmap.CompressFormat.WEBP,83,bytes))
        "data:image/webp;base64," + Base64.encodeToString(bytes.toByteArray(),Base64.NO_WRAP)
    } finally { image.recycle() }
}

// Earlier releases stored absolute pixels. The web studio uses CSS pixels.
internal fun toBoard(saved: CanvasEntity?, density: Double, photo: (String)->String): JSONObject {
    val json = saved?.objectsJson ?: "[]"
    if (json.trimStart().startsWith("{")) return JSONObject(json)
    val old = JSONArray(json)
    val objects = JSONArray()
    repeat(old.length()) { i ->
        val stroke = old.getJSONObject(i)
        val points = stroke.getJSONArray("points")
        fun x(j:Int) = points.getJSONArray(j).getDouble(0)/density
        fun y(j:Int) = points.getJSONArray(j).getDouble(1)/density
        val color = stroke.getString("color")
        val width = stroke.getDouble("width")/density
        val obj = JSONObject().put("x",x(0)).put("y",y(0)).put("size",width).put("color","#"+color.takeLast(6))
        when {
            stroke.optString("image").isNotBlank() -> obj.put("kind","Image").put("src",photo(stroke.getString("image")))
            stroke.optString("label").isNotBlank() -> obj.put("kind","Text").put("text",stroke.getString("label")).put("y",y(0)-width)
            else -> {
                obj.put("kind",if (color.length==9 && !color.startsWith("#FF",true)) "Marker" else "Paint")
                obj.put("d",buildString {
                    append("M0 0l.01 0")
                    for(j in 1 until points.length()) append(" L${x(j)-x(0)} ${y(j)-y(0)}")
                })
            }
        }
        objects.put(obj)
    }
    return JSONObject().put("objects",objects).put("x",(saved?.viewportX ?: 0f)/density)
        .put("y",(saved?.viewportY ?: 0f)/density).put("z",saved?.zoom ?: 1f)
}

internal fun stageDrawing(cache:java.io.File,encoded:String):java.io.File {
    require(encoded.length in 1..18_000_000)
    val bytes=Base64.decode(encoded,Base64.NO_WRAP)
    val signature=byteArrayOf(-119,80,78,71,13,10,26,10)
    require(bytes.size>32 && signature.indices.all { bytes[it]==signature[it] })
    val file=java.io.File.createTempFile("folio-drawing-",".png",cache)
    try { file.writeBytes(bytes) } catch(e:Exception) { file.delete(); throw e }
    return file
}

private class StudioBridge(
    val cache:java.io.File,
    var initial: String, var shown:String?,val dao:FolioDao, val id:Long, val send:(String)->Unit
) {
    @JavascriptInterface fun load() = initial.also { initial="" }
    @JavascriptInterface fun exportPNG(data:String):Boolean = runCatching {
        val file=stageDrawing(cache,data)
        send("export/"+file.name)
        true
    }.getOrDefault(false)
    @JavascriptInterface fun focusMode(on:Boolean) = send(if(on)"full" else "normal")
    @JavascriptInterface fun ready() = send("ready")
    @JavascriptInterface fun exit() = send("exit")
    @JavascriptInterface fun manage() = send("manage")
    @JavascriptInterface fun pick() = send("pick")
    @JavascriptInterface fun ink(value:String) = send("ink"+value)
    @JavascriptInterface fun paste() = send("paste")
    @JavascriptInterface fun pull():String=runCatching {
        val raw=runBlocking(Dispatchers.IO){dao.readBoard(id)?.objectsJson}
        if(raw!=null && raw!=shown && raw.startsWith("{")){shown=raw;raw}else ""
    }.getOrDefault("")
    // WebView runs interface methods on its private bridge thread. Commit in order.
    @JavascriptInterface fun store(data:String, text:String):Boolean = runCatching {
        require(data.length < 24000000)
        val integrated=runBlocking(Dispatchers.IO) { dao.saveSharedBoard(id,shown,data,text) }
        shown=data
        if(integrated)send("pull")
        true
    }.onFailure { send("failed") }.getOrDefault(false)
}

@Suppress("SetJavaScriptEnabled")
@Composable
internal fun Studio(entry:EntryEntity, repository:FolioRepository, exit:()->Unit, manage:()->Unit) {
    val ctx = LocalContext.current
    val window=(ctx as? android.app.Activity)?.window
    fun immersive(on:Boolean){
        window?.let {
            val bars=androidx.core.view.WindowCompat.getInsetsController(it,it.decorView)
            val mask=androidx.core.view.WindowInsetsCompat.Type.systemBars()
            if(on){
                bars.systemBarsBehavior=androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                bars.hide(mask)
            }else{
                bars.show(mask)
                bars.systemBarsBehavior=androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_DEFAULT
            }
        }
    }
    DisposableEffect(window){onDispose{immersive(false)}}
    val scope = rememberCoroutineScope()
    val dao = repository.dao
    val scheme = MaterialTheme.colorScheme
    var ready by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var web by remember { mutableStateOf<WebView?>(null) }
    var initial by remember { mutableStateOf<Triple<String,String,String?>?>(null) }
    LaunchedEffect(ready,web){
        if(ready)PCLink.boardPulse.collect{web?.evaluateJavascript("window.receiveBoard?.()",null)}
    }
    LaunchedEffect(ready,entry.title){
        if(ready)web?.evaluateJavascript("document.getElementById('title').textContent="+JSONObject.quote(entry.title),null)
    }
    var ink by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf(false) }
    fun notice(msg:String) = Toast.makeText(ctx,msg,Toast.LENGTH_LONG).show()
    var pending by androidx.compose.runtime.saveable.rememberSaveable(entry.id) { mutableStateOf<String?>(null) }
    val saveImage=rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("image/png")) { uri ->
        val name=pending
        pending=null
        if(name!=null) scope.launch {
            val ok=withContext(Dispatchers.IO) {
                val file=java.io.File(ctx.cacheDir,name)
                try {
                    if(uri!=null) file.inputStream().use { input ->
                        requireNotNull(ctx.contentResolver.openOutputStream(uri,"wt")).use { output -> input.copyTo(output) }
                    }
                    true
                } catch (_:Exception) { false } finally { file.delete() }
            }
            if(uri!=null) notice(if(ok) "Drawing exported" else "Couldn't save this PNG. Try another location.")
        }
    }
    fun insert(uri:Uri) {
        scope.launch {
            val data = runCatching { withContext(Dispatchers.IO) { photoData(ctx,uri.toString()) } }.getOrNull()
            if (data==null) notice("Try another photo.") else web?.evaluateJavascript("putPhoto('$data')",null)
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri -> uri?.let { insert(it) } }
    var missing by remember { mutableStateOf<String?>(null) }
    val replacements=remember { mutableMapOf<String,String>() }
    var retry by remember { mutableIntStateOf(0) }
    val repair=rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val original=missing
        if(uri!=null && original!=null) scope.launch {
            val data=withContext(Dispatchers.IO) { runCatching { photoData(ctx,uri.toString()) }.getOrNull() }
            if(data==null) notice("Try another image.") else {
                replacements[original]=data
                missing=null
                retry++
            }
        }
    }
    val quick=LocalMotion.current=="Quick"
    val reduced=LocalMotion.current=="Reduced"
    LaunchedEffect(entry.id,retry) {
        try {
            initial = withContext(Dispatchers.IO) {
                val stored=dao.readBoard(entry.id)
                val board = toBoard(stored,ctx.resources.displayMetrics.density.toDouble()) { source ->
                    replacements[source] ?: try { photoData(ctx,source) } catch (_:Exception) { throw MissingPhoto(source) }
                }
                if(replacements.isNotEmpty()) {
                    val data=board.toString()
                    require(data.length<24000000)
                    dao.saveBoard(entry.id,data,entry.body)
                }
                val face=ctx.getSharedPreferences("folio_preferences",0).getString("face","Rubik")
                val template=ctx.assets.open("studio.html").bufferedReader().use { it.readText() }
                val html=if(face=="System") template else {
                    val bytes=ctx.resources.openRawResource(when(face){"DM Sans"->R.font.dmsans;"Apple Style"->R.font.inter500;else->R.font.rubik500}).use { it.readBytes() }
                    val font=Base64.encodeToString(bytes,Base64.NO_WRAP)
                    template.replace("system-ui","FolioFace,system-ui").replace("<style>","<style>@font-face{font-family:FolioFace;src:url(data:font/ttf;base64,$font)}")
                }
                val colors = listOf(scheme.background,scheme.onBackground,scheme.primary,scheme.onPrimary)
                    .map { "#%06X".format(it.toArgb() and 0xffffff) }
                Triple(JSONObject().put("quick",quick).put("reduced",reduced).put("title",entry.title).put("colors",JSONArray(colors)).put("boardData",board).toString(),html,if(replacements.isEmpty())stored?.objectsJson else board.toString())
            }
        } catch (e:MissingPhoto) { missing=e.source }
        catch (_: Exception) { error=true }
    }
    BackHandler {
        val view=web
        if (view==null || !ready || failed) exit() else view.evaluateJavascript("window.androidBack()",null)
    }
    ink?.let { color ->
        FolioColorPicker(color, { ink=null }) { chosen ->
            web?.evaluateJavascript("applyInk("+JSONObject.quote(chosen)+")",null)
            ink=null
        }
    }
    LaunchedEffect(web) {
        if(web!=null) {
            delay(12000)
            if(!ready) failed=true
        }
    }
    if (failed) {
        AlertDialog(onDismissRequest=exit,title={ Text("Canvas couldn’t start") },text={
            Text("Retry opening this board. If it keeps happening, update Android System WebView or Chrome. Your saved drawing is still in Folio.")
        },confirmButton={PressTextButton(onClick={initial=null;ready=false;failed=false;retry++}){Text("Retry")}},
            dismissButton={PressTextButton(onClick=exit){Text("Back")}})
    } else if (missing!=null) {
        AlertDialog(onDismissRequest=exit,title={Text("Find a canvas photo")},text={
            Text("Folio lost access to "+Uri.parse(missing.orEmpty()).lastPathSegment.orEmpty().takeLast(70)+". Choose an image to replace it. The board will be saved once all photos are available.")
        },confirmButton={PressTextButton(onClick={repair.launch("image/*")}) { Text("Choose photo") }},dismissButton={PressTextButton(onClick=exit){Text("Back")}})
    } else if (error) {
        Column {
            Text("Unable to read this board or a linked photo. Your saved board has been preserved.")
            PressTextButton(onClick=exit) { Text("Back") }
        }
    } else if (initial==null) LinearProgressIndicator(Modifier.fillMaxWidth())
    else Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.navigationBars).imePadding()) {
      AndroidView(modifier=Modifier.fillMaxSize(),
        factory={ context ->
            val browser=try { WebView(context) } catch (_:Exception) { failed=true; return@AndroidView android.view.View(context) }
            val host=android.widget.FrameLayout(context)
            host.addView(browser,android.widget.FrameLayout.LayoutParams(-1,-1))
            browser.apply {
                web=this
                isFocusableInTouchMode=true
                overScrollMode=android.view.View.OVER_SCROLL_NEVER
                setOnTouchListener { v,event ->
                    val end=event.actionMasked==android.view.MotionEvent.ACTION_UP || event.actionMasked==android.view.MotionEvent.ACTION_CANCEL
                    v.parent?.requestDisallowInterceptTouchEvent(!end)
                    false
                }
                settings.javaScriptEnabled=true
                settings.allowFileAccess=false
                settings.allowContentAccess=false
                settings.blockNetworkLoads=true
                webViewClient=object:WebViewClient(){
                    override fun onRenderProcessGone(view:WebView,detail:RenderProcessGoneDetail):Boolean {
                        if(web===view) failed=true
                        return true
                    }
                    override fun shouldOverrideUrlLoading(view:WebView,request:WebResourceRequest)=true
                }
                webChromeClient=WebChromeClient()
                addJavascriptInterface(StudioBridge(context.cacheDir,initial!!.first,initial!!.third,dao,entry.id) { action ->
                    post {
                        if(web!=this) return@post
                        if (action.matches(Regex("ink#[0-9A-Fa-f]{6}"))) ink=action.drop(3)
                        if(action.startsWith("export/")) {
                            val name=action.substringAfter("/")
                            if(pending==null) {
                                pending=name
                                runCatching { saveImage.launch(entry.title.take(72).replace('/','-').ifBlank{"Drawing"}+".png") }
                                    .onFailure { pending=null;java.io.File(context.cacheDir,name).delete();notice("Unable to start the file picker.") }
                            } else java.io.File(context.cacheDir,name).delete()
                        }
                        when(action) {
                            "full" -> immersive(true)
                            "normal" -> immersive(false)
                            "ready" -> ready=true
                            "pull" -> evaluateJavascript("window.receiveBoard?.()",null)
                            "failed" -> notice("Changes could not be saved. Undo or remove large images before leaving.")
                            "exit" -> exit()
                            "manage" -> manage()
                            "pick" -> picker.launch("image/*")
                            "paste" -> {
                                val clip=ctx.getSystemService(android.content.ClipboardManager::class.java).primaryClip
                                val item=clip?.takeIf { it.itemCount>0 }?.getItemAt(0)
                                val image=runCatching { clipImage(ctx) }.getOrNull()
                                val text=item?.text?.toString()
                                if(image!=null) insert(image)
                                else if(!text.isNullOrBlank()) evaluateJavascript("receiveText("+JSONObject.quote(text)+")",null)
                                else notice("Copy text or an image first.")
                            }
                        }
                    }
                },"Board")
                val html=initial!!.second
                var loaded=false
                host.addOnLayoutChangeListener { view,_,_,_,_,_,_,_,_ ->
                    if(!loaded && view.width>0 && view.height>0) {
                        loaded=true
                        loadDataWithBaseURL("https://folio.invalid/",html,"text/html","UTF-8",null)
                    }
                }
            }
            host
        }, onRelease={ container ->
            val browser=(container as? android.widget.FrameLayout)?.getChildAt(0) as? WebView
            if(web===browser) web=null
            if(browser!=null) {
                (container as android.widget.FrameLayout).removeView(browser)
                browser.removeJavascriptInterface("Board")
                browser.destroy()
            }
        })
      if(!ready) LinearProgressIndicator(Modifier.fillMaxWidth())
    }
}
