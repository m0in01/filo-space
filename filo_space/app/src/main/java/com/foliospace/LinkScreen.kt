package com.foliospace

import android.graphics.BitmapFactory
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.google.zxing.*
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import java.io.File
import kotlinx.coroutines.*

internal fun readPairPhoto(file:File):String {
    val opts=BitmapFactory.Options().apply{inJustDecodeBounds=true}
    BitmapFactory.decodeFile(file.path,opts)
    require(opts.outWidth>0 && opts.outHeight>0)
    while(maxOf(opts.outWidth,opts.outHeight)/opts.inSampleSize.coerceAtLeast(1)>2000)
        opts.inSampleSize=opts.inSampleSize.coerceAtLeast(1)*2
    opts.inJustDecodeBounds=false
    val b=requireNotNull(BitmapFactory.decodeFile(file.path,opts))
    try{
        val pixels=IntArray(b.width*b.height)
        b.getPixels(pixels,0,b.width,0,0,b.width,b.height)
        val image=BinaryBitmap(HybridBinarizer(RGBLuminanceSource(b.width,b.height,pixels)))
        return QRCodeReader().decode(image,mapOf(DecodeHintType.TRY_HARDER to true)).text.also{ticket(it)}
    }finally{b.recycle()}
}

@Composable internal fun LinkScreen(){
    val context=LocalContext.current
    val ctx=context.applicationContext
    val scope=rememberCoroutineScope()
    val status by PCLink.state.collectAsState()
    var code by remember{mutableStateOf("")}
    var repair by remember{mutableStateOf(false)}
    var confirm by remember{mutableStateOf(false)}
    var unlink by remember{mutableStateOf(false)}
    val file=remember{File(ctx.cacheDir,"pairing/pc.jpg")}
    val camera=rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()){ok->
        scope.launch {
            if(ok){
                val found=withContext(Dispatchers.IO){runCatching{readPairPhoto(file)}.getOrNull()}
                if(found==null)Toast.makeText(ctx,"Fill the photo with the QR code or paste the link.",Toast.LENGTH_LONG).show()
                else{code=found;confirm=true}
            }
            file.delete()
        }
    }
    val c=MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().background(c.surface,RoundedCornerShape(24.dp)).padding(19.dp),verticalArrangement=Arrangement.spacedBy(11.dp)){
        Text(status.host.ifBlank{"Folio for PC"}.removePrefix("https://"),style=MaterialTheme.typography.titleMedium,fontWeight=FontWeight.SemiBold)
        Text(status.message,color=c.onSurfaceVariant)
        if(status.busy)LinearProgressIndicator(Modifier.fillMaxWidth())
        if(status.host.isNotEmpty()){
            if(status.conflict){
                PressButton(onClick={scope.launch{PCLink.sync(ctx,choice="phone")}}){Text("Prefer phone edits")}
                PressButton(onClick={scope.launch{PCLink.sync(ctx,choice="pc")}}){Text("Prefer PC edits")}
            }
            Row{
                PressButton(enabled=!status.busy,onClick={scope.launch{PCLink.sync(ctx,manual=true)}}){Text("Sync now")}
                PressTextButton(enabled=!status.busy,onClick={unlink=true}){Text("Disconnect")}
            }
            Text("Keep Folio running on your PC. Notes and canvases update automatically while open. Background checks may be delayed by Android. If both devices replace the same text, look for a second copy.",style=MaterialTheme.typography.bodyMedium)
            PressTextButton(enabled=!status.busy,onClick={repair=!repair}){Text(if(repair)"Cancel re-pairing" else "Pair again")}
        }
        if(status.host.isEmpty()||repair){
            Text("Open Folio.exe on your PC. Join the same Wi-Fi or connect one device to the other’s hotspot. Select Pair phone on the PC, then photograph the QR code. No internet needed.")
            PressButton(enabled=!status.busy,onClick={
                runCatching {
                    file.parentFile?.mkdirs()
                    camera.launch(FileProvider.getUriForFile(ctx,ctx.packageName+".fileprovider",file))
                }.onFailure{Toast.makeText(ctx,"Camera unavailable. Paste the link instead.",Toast.LENGTH_SHORT).show()}
            }){Text("Photograph QR code")}
            OutlinedTextField(code,{code=it.trim().take(600)},singleLine=true,label={Text("Or paste pairing link")},
                visualTransformation=PasswordVisualTransformation(),shape=RoundedCornerShape(18.dp),modifier=Modifier.fillMaxWidth())
            PressOutlinedButton(enabled=!status.busy && runCatching{ticket(code)}.isSuccess,onClick={confirm=true}){Text("Review connection")}
        }
    }
    LaunchedEffect(status.message){
        if(status.message.startsWith("Up to date")){code="";repair=false}
    }
    Text("Saved offline",Modifier.padding(top=20.dp,bottom=6.dp),fontWeight=FontWeight.SemiBold)
    Text("You can write on either device while apart. Folio combines saved notes when both apps reconnect. No export or import needed.",color=c.onSurfaceVariant)
    Text("What's shared",Modifier.padding(top=22.dp,bottom=8.dp),fontWeight=FontWeight.SemiBold)
    Text("Stacks, notes, tasks, numbered lists, tags, drawings and tracker data, including archived items. Files, reminders and appearance stay on this phone. Sync is limited to 16 MiB of records.",color=c.onSurfaceVariant)
    if(confirm){
        val target=ticket(code).url
        AlertDialog(onDismissRequest={confirm=false},title={Text("Connect this library?")},text={Text("Check that $target is your PC. It will receive and be able to edit your library. The connection is encrypted. Export a backup first.")},
            confirmButton={PressButton(onClick={confirm=false;val copy=code;widgetScope.launch{PCLink.sync(ctx,invite=copy)}}){Text("Connect")}},
            dismissButton={PressTextButton(onClick={confirm=false;code=""}){Text("Cancel")}})
    }
    if(unlink)AlertDialog(onDismissRequest={unlink=false},title={Text("Disconnect from PC?")},text={Text("Both copies will remain. Revoke the phone on the PC to invalidate its access.")},
        confirmButton={PressButton(onClick={unlink=false;scope.launch{PCLink.disconnect(ctx)}}){Text("Disconnect")}},
        dismissButton={PressTextButton(onClick={unlink=false}){Text("Cancel")}})
}
