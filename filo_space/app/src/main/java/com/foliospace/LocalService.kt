package com.foliospace

import android.app.*
import android.content.*
import android.os.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.*

internal fun auto(ctx:Context)=ctx.createDeviceProtectedStorageContext().getSharedPreferences("startup",0)
internal fun launchLink(ctx:Context){
    if(auto(ctx).getBoolean("enabled",false) && ctx.getSystemService(UserManager::class.java).isUserUnlocked && PCLink.linked(ctx)){
        runCatching{ctx.startForegroundService(Intent(ctx,LocalService::class.java))}
    }
}
class LocalBoot:BroadcastReceiver(){
    override fun onReceive(ctx:Context,i:Intent){
        // Credentials and Room must wait for the unlocked BOOT_COMPLETED broadcast.
        if(i.action!=Intent.ACTION_LOCKED_BOOT_COMPLETED)launchLink(ctx)
    }
}
class LocalService:Service(){
    private val jobs=CoroutineScope(SupervisorJob()+Dispatchers.IO)
    override fun onBind(intent:Intent?)=null
    override fun onCreate(){
        super.onCreate()
        val nm=getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("local","Local device sync",NotificationManager.IMPORTANCE_LOW))
        val open=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
        startForeground(361,Notification.Builder(this,"local").setContentTitle("Folio · Local sync")
            .setContentText("Listening for your paired PC").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setOngoing(true).setContentIntent(open).build())
        jobs.launch{
            while(isActive && PCLink.linked(applicationContext) && auto(applicationContext).getBoolean("enabled",false)){
                if(PCLink.foreground){delay(2000);continue}
                PCLink.sync(applicationContext)
                val signal=withTimeoutOrNull(if(PCLink.state.value.message.startsWith("Up to date"))16000L else 45000L){PCLink.wake.receive()}
                if(signal!=null)delay(180)
            }
            stopSelf()
        }
        jobs.launch{PCLink.watch(applicationContext,true)}
    }
    override fun onStartCommand(i:Intent?,flags:Int,id:Int)=START_STICKY
    override fun onDestroy(){jobs.cancel();super.onDestroy()}
}
@Composable internal fun AutoLinkControl(){
    val c=LocalContext.current
    val linked by PCLink.state.collectAsState()
    var enabled by remember{mutableStateOf(auto(c).getBoolean("enabled",false))}
    Text("Auto-launch local sync")
    Switch(enabled,{
        enabled=it
        auto(c).edit().putBoolean("enabled",it).apply()
        if(it)launchLink(c) else c.stopService(Intent(c,LocalService::class.java))
    },enabled=enabled||linked.host.isNotEmpty())
    Text("Starts after unlock with a quiet notification. Android may delay background activity. To allow longer connections, choose Unrestricted in Folio’s battery settings.")
    PressTextButton(onClick={c.startActivity(Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+c.packageName)))}){Text("App and battery settings")}
}
