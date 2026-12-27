package com.foliospace

import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.view.FrameMetrics
import android.view.MotionEvent
import android.view.ViewConfiguration
import android.view.Window
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** In-memory only. Associate each rendered frame with at most one recent release. */
internal class TapSamples {
    private data class Bin(var frames:Int=0,var late:Int=0,var peak:Long=0,var phase:String="")
    private val bins=linkedMapOf<String,Bin>()
    private var released=-1L
    private var origin=""
    @Synchronized fun release(time:Long,screen:String){released=time;origin=screen}
    @Synchronized fun record(vsync:Long,duration:Long,budget:Long,stages:Map<String,Long> = emptyMap()){
        if(released<0 || vsync-released !in 0L..500_000_000L || duration<=0 || budget<=0)return
        val bin=bins.getOrPut(origin){Bin()}
        bin.frames++
        if(duration>budget)bin.late++
        if(duration>bin.peak){
            bin.peak=duration
            bin.phase=stages.maxByOrNull{it.value}?.takeIf{it.value>0}?.let{" · ${it.key} ${(it.value/1e6).roundToInt()} ms"}.orEmpty()
        }
    }
    @Synchronized fun report():String = if(bins.isEmpty()) "No frames captured. Try tapping a few controls." else
        bins.map { (label,b)-> "$label · ${b.late}/${b.frames} over budget · ${(b.peak/1e6).roundToInt()} ms worst${b.phase}" }.joinToString("\n")
}

internal class TapCheck(private val window:Window) {
    var screen="Home"
    var running by mutableStateOf(false)
        private set
    var result by mutableStateOf("")
        private set
    private var samples:TapSamples?=null
    private var thread:HandlerThread?=null
    private var listener:Window.OnFrameMetricsAvailableListener?=null
    private val main=Handler(Looper.getMainLooper())
    private val stop=Runnable{finish()}
    private val slop=ViewConfiguration.get(window.context).scaledTouchSlop
    private var x=0f
    private var y=0f
    private var single=false

    fun touch(event:MotionEvent){
        val session=samples ?: return
        when(event.actionMasked){
            MotionEvent.ACTION_DOWN->{x=event.x;y=event.y;single=true}
            MotionEvent.ACTION_POINTER_DOWN,MotionEvent.ACTION_CANCEL->single=false
            MotionEvent.ACTION_MOVE,MotionEvent.ACTION_UP->{
                if(kotlin.math.abs(x-event.x)>slop || kotlin.math.abs(y-event.y)>slop)single=false
                if(single && event.actionMasked==MotionEvent.ACTION_UP)session.release(System.nanoTime(),screen)
            }
        }
    }
    fun start(){
        if(running)return
        val session=TapSamples()
        val worker=HandlerThread("FolioFrameCheck").apply{start()}
        val hz=window.decorView.display?.refreshRate?.takeIf{it>0} ?: 60f
        val fallback=(1e9/hz).toLong()
        val callback=Window.OnFrameMetricsAvailableListener { _,m,_ ->
            val deadline=if(android.os.Build.VERSION.SDK_INT>=31)m.getMetric(FrameMetrics.DEADLINE) else -1L
            session.record(m.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP),m.getMetric(FrameMetrics.TOTAL_DURATION),
                if(deadline>0)deadline else fallback,mapOf(
                "main queue" to m.getMetric(FrameMetrics.UNKNOWN_DELAY_DURATION),
                "input" to m.getMetric(FrameMetrics.INPUT_HANDLING_DURATION),
                "animation" to m.getMetric(FrameMetrics.ANIMATION_DURATION),
                "layout" to m.getMetric(FrameMetrics.LAYOUT_MEASURE_DURATION),
                "draw" to m.getMetric(FrameMetrics.DRAW_DURATION),
                "sync" to m.getMetric(FrameMetrics.SYNC_DURATION),
                "render" to m.getMetric(FrameMetrics.COMMAND_ISSUE_DURATION),
                "swap" to m.getMetric(FrameMetrics.SWAP_BUFFERS_DURATION),
                "GPU" to if(android.os.Build.VERSION.SDK_INT>=31)m.getMetric(FrameMetrics.GPU_DURATION) else -1L))
        }
        try {window.addOnFrameMetricsAvailableListener(callback,Handler(worker.looper))}
        catch(_:RuntimeException){worker.quitSafely();result="Frame timing unavailable on this device.";return}
        samples=session;thread=worker;listener=callback;running=true;result="";single=false
        main.postDelayed(stop,30_000)
    }
    fun finish(){
        val session=samples ?: return
        samples=null
        main.removeCallbacks(stop)
        listener?.let{window.removeOnFrameMetricsAvailableListener(it)}
        thread?.quitSafely()
        listener=null;thread=null;running=false;result=session.report()
    }
}

@Composable internal fun TapCheckControl(check:TapCheck) {
    PressTextButton(onClick={if(check.running)check.finish() else check.start()}){
        Text(if(check.running)"Stop tap check" else "Check tap performance")
    }
    Text(if(check.running)"Tap around Folio, then return here. The check stops after 30 seconds."
        else if(check.result.isBlank())"Optional 30-second check. Timing stays on this device."
        else check.result+"\nFrames within half a second of taps, grouped by starting screen. Each line includes the longest frame and its largest measured stage.",
        fontSize=13.sp,color=MaterialTheme.colorScheme.onSurfaceVariant)
}
