package com.foliospace

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject

internal const val introKey="developerIntroSeen"
internal fun firstLaunch(ctx:Context,intent:Intent?):Boolean =
    intent?.action==Intent.ACTION_MAIN && intent.hasCategory(Intent.CATEGORY_LAUNCHER) &&
    !ctx.getSharedPreferences("folio_about",0).getBoolean(introKey,false)

@Composable internal fun DeveloperIntro(){
    val ctx=LocalContext.current
    var open by rememberSaveable{mutableStateOf(firstLaunch(ctx,(ctx as? android.app.Activity)?.intent))}
    if(open){
        fun close(){open=false}
        Sheet("Welcome to Folio",::close){
            LaunchedEffect(Unit){ctx.getSharedPreferences("folio_about",0).edit().putBoolean(introKey,true).apply()}
            AboutFolio()
            Button(onClick=::close,modifier=Modifier.fillMaxWidth().padding(top=12.dp)){Text("Start using Folio")}
        }
    }
}

@Composable internal fun AboutFolio(){
    val ctx=LocalContext.current
    val uri=LocalUriHandler.current
    val profile=remember{JSONObject(ctx.assets.open("author.json").bufferedReader().use{it.readText()})}
    val link=profile.optString("github")
    var coffee by rememberSaveable{mutableStateOf(false)}
    val photo=profile.optString("portrait")
    val qr=profile.optString("coffee")
    val portrait by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,photo){
        if(photo.isNotBlank())value=withContext(Dispatchers.IO){ctx.assets.open(photo).use{BitmapFactory.decodeStream(it)?.asImageBitmap()}}
    }
    val c=MaterialTheme.colorScheme
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(c.surface).padding(16.dp),
        verticalAlignment=Alignment.CenterVertically){
        Box(Modifier.size(76.dp).clip(CircleShape).background(c.primaryContainer),contentAlignment=Alignment.Center){
            portrait?.let{Image(it,"Developer portrait",Modifier.fillMaxSize(),contentScale=ContentScale.Crop)}
                ?:Text("m0",fontSize=25.sp,fontWeight=FontWeight.Bold)
        }
        Column(Modifier.weight(1f).padding(start=16.dp)){
            Text("m0in.01",fontSize=23.sp,fontWeight=FontWeight.SemiBold)
            Text("Developer of Folio",color=c.onSurfaceVariant,fontSize=14.sp)
        }
    }
    Text("I started Folio as a personal project. I wanted one place for quick notes, sketches and lists that I could use on my phone and my PC.",Modifier.padding(12.dp))
    Text("I decided to share Folio as a free, open-source app so you can use it, read the code and make it your own.",Modifier.padding(horizontal=12.dp))
    Text("Folio was inspired by Bundled Notes on Google Play. It’s an independent project.",Modifier.padding(12.dp),color=c.onSurfaceVariant)
    fun visit(url:String){runCatching{uri.openUri(url)}.onFailure{android.widget.Toast.makeText(ctx,"Could not open link",0).show()}}
    if(link.isNotBlank())ActionRow(0,2,"Book","My GitHub",link.removePrefix("https://")){visit(link)}
    ActionRow(1,2,"Stack","Bundled Notes","Google Play"){visit("https://play.google.com/store/apps/details?id=com.xaviertobin.noted")}
    if(qr.isNotBlank()){
        OutlinedButton(onClick={coffee=true},modifier=Modifier.fillMaxWidth().padding(top=10.dp)){Text("Buy me a coffee")}
        if(coffee)Sheet("Buy me a coffee",{coffee=false}){
            val code by produceState<androidx.compose.ui.graphics.ImageBitmap?>(null,qr){
                value=withContext(Dispatchers.IO){ctx.assets.open(qr).use{BitmapFactory.decodeStream(it)?.asImageBitmap()}}
            }
            code?.let{Image(it,"UPI QR code",Modifier.fillMaxWidth().aspectRatio(it.width.toFloat()/it.height))}
        }
    }
}
