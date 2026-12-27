@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
package com.foliospace



import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.*
import kotlinx.coroutines.*

/** Observe the pointer before scroll containers can defer a PressInteraction.
 * Clickable still owns hit testing, cancellation, semantics and long presses.
 */
internal fun pressProgress(startMs:Long,frameNs:Long,durationMs:Int):Float {
    val elapsed=frameNs/1_000_000L-startMs
    // Android frame time and pointer uptime share a monotonic clock.
    return (elapsed.toFloat()/durationMs).coerceIn(0f,1f)
}

private class PressMotion(mode:String) {
    private val quick=mode=="Quick"
    private var depth by mutableFloatStateOf(0f)

    fun watch(pass:PointerEventPass)=Modifier.pointerInput(this@PressMotion){
        coroutineScope {
            var running: Job?=null
            fun move(to:Float, ms:Int, eventTime:Long){
                running?.cancel()
                // Write the first visible step in the input event, even for down/up in one frame.
                if(to==1f) depth=maxOf(depth,.37f)
                val from=depth
                var firstFrame=-1L
                running=launch {
                    var t=0f
                    while(t<1f) {
                        t=withFrameNanos { frame ->
                            if(firstFrame<0)firstFrame=frame
                            // Virtual frame clocks can have a different epoch.
                            val start=minOf(eventTime,firstFrame/1_000_000L)
                            pressProgress(start,frame,ms)
                        }
                        val r=1f-t
                        depth=to+(from-to)*r*r*r
                    }
                }
            }
            try {
                awaitEachGesture {
                    val down=awaitFirstDown(requireUnconsumed=true,pass=pass)
                    move(1f,if(quick)MotionTokens.fastPress else MotionTokens.press,down.uptimeMillis)
                    val up=waitForUpOrCancellation(pass)
                    move(0f,if(up==null)MotionTokens.cancel else if(quick)MotionTokens.fastRelax else MotionTokens.relax,up?.uptimeMillis ?: android.os.SystemClock.uptimeMillis())
                }
            } finally { running?.cancel();depth=0f }
        }
    }

    fun layer()=Modifier.graphicsLayer {
        val v=depth
        val amount=(6.dp.toPx()/size.width.coerceAtLeast(1f)).coerceIn(.027f,.087f)
        scaleX=1f-amount*v
        scaleY=scaleX
        compositingStrategy=androidx.compose.ui.graphics.CompositingStrategy.ModulateAlpha
        alpha=1f-.075f*v
    }
}

@Composable private fun rememberMotion(enabled:Boolean):PressMotion? {
    val mode=LocalMotion.current
    if(mode=="Reduced" || !enabled)return null
    return remember(mode){PressMotion(mode)}
}

internal fun Modifier.pressClick(enabled:Boolean=true,onClick:()->Unit):Modifier =
    touchTarget(enabled,onClick,null,null)
internal fun Modifier.pressHold(onClick:()->Unit,onLongClick:()->Unit,onLongClickLabel:String?=null):Modifier =
    touchTarget(true,onClick,onLongClick,onLongClickLabel)

private fun Modifier.touchTarget(enabled:Boolean,action:()->Unit,hold:(()->Unit)?,label:String?):Modifier {
    val base=this
    return Modifier.composed {
        val motion=rememberMotion(enabled)
        val target=(motion?.layer()?:Modifier).then(base)
        val hit=if(hold==null)target.clickable(enabled=enabled,onClick=action)
            else target.combinedClickable(onClick=action,onLongClick=hold,onLongClickLabel=label)
        // Innermost hit wins the Main pass, so a child button never presses its parent.
        hit.then(motion?.watch(PointerEventPass.Main)?:Modifier)
    }
}

// Material controls install their own gesture handlers inside the supplied modifier.
internal fun Modifier.touchFeedback(enabled:Boolean=true):Modifier=composed {
    val motion=rememberMotion(enabled)
    if(motion==null) Modifier else motion.layer().then(motion.watch(PointerEventPass.Initial))
}

@Composable private fun animatedControl(enabled:Boolean,modifier:Modifier,action:()->Unit,
    content:@Composable (Modifier,()->Unit)->Unit) {
    val m=rememberMotion(enabled)
    if(m==null)content(modifier,action)
    else content(modifier.then(m.layer()).then(m.watch(PointerEventPass.Initial)),action)
}

@Composable internal fun PressButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,
    shape:Shape=ButtonDefaults.shape,colors:ButtonColors=ButtonDefaults.buttonColors(),content:@Composable RowScope.()->Unit) {
    animatedControl(enabled,modifier,onClick){m,click->Button(click,m,enabled,shape,colors,content=content)}
}
@Composable internal fun PressTextButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,
    contentPadding:PaddingValues=ButtonDefaults.TextButtonContentPadding,content:@Composable RowScope.()->Unit) {
    animatedControl(enabled,modifier,onClick){m,click->TextButton(click,m,enabled,contentPadding=contentPadding,content=content)}
}
@Composable internal fun PressOutlinedButton(onClick:()->Unit,modifier:Modifier=Modifier,enabled:Boolean=true,
    shape:Shape=ButtonDefaults.outlinedShape,content:@Composable RowScope.()->Unit) {
    animatedControl(enabled,modifier,onClick){m,click->OutlinedButton(click,m,enabled,shape,content=content)}
}
@Composable internal fun PressFilterChip(selected:Boolean,onClick:()->Unit,label:@Composable ()->Unit,
    shape:Shape=FilterChipDefaults.shape) {
    animatedControl(true,Modifier,onClick){m,click->FilterChip(selected,click,label,modifier=m,shape=shape)}
}
@Composable internal fun PressDropdownMenuItem(text:@Composable ()->Unit,onClick:()->Unit) {
    animatedControl(true,Modifier,onClick){m,click->DropdownMenuItem(text,click,modifier=m)}
}
