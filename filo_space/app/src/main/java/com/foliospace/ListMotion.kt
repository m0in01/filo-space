@file:OptIn(androidx.compose.animation.ExperimentalSharedTransitionApi::class)
package com.foliospace

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.draw.*
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.nestedscroll.*
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.*
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.*
import kotlinx.coroutines.launch
import kotlin.math.*

internal class BarScroll(private val threshold:Float):NestedScrollConnection {
    var hidden by mutableStateOf(false)
    private var travel=0f
    fun reset(){travel=0f;hidden=false}
    override fun onPreScroll(available:Offset,source:NestedScrollSource):Offset {
        if(source==NestedScrollSource.UserInput) {
            val y=available.y
            if(y*travel<0)travel=0f
            travel+=y
            if(abs(travel)>=threshold){hidden=travel<0;travel=0f}
        }
        return Offset.Zero
    }
}
@Composable internal fun rememberBar(key:Any?):BarScroll{
    val threshold=with(LocalDensity.current){10.dp.toPx()}
    return remember(key,threshold){BarScroll(threshold)}
}
@Composable internal fun Modifier.retreat(hide:Boolean):Modifier{
    val a=animateFloatAsState(if(hide)1f else 0f,if(LocalMotion.current=="Reduced")snap() else MotionTokens.dock(),label="Dock travel")
    return graphicsLayer{
        val t=a.value
        translationY=t*(size.height+44.dp.toPx())
        scaleX=1f-.075f*t;scaleY=scaleX;alpha=(1f-.32f*t).coerceIn(0f,1f)
    }
}
@Composable internal fun FlatDock(color:Color,modifier:Modifier,content:@Composable BoxScope.()->Unit){
    Box(modifier.shadow(3.dp,CircleShape).clip(CircleShape).background(color),content=content)
}
@Composable internal fun Modifier.pillClick(action:()->Unit):Modifier{
    val events=remember{MutableInteractionSource()}
    val pressed by events.collectIsPressedAsState()
    val factor=animateFloatAsState(if(pressed && LocalMotion.current!="Reduced")MotionTokens.buttonScale else 1f,MotionTokens.dock(),label="Tab press")
    return graphicsLayer{scaleX=factor.value;scaleY=scaleX}.clickable(events,null,onClick=action)
}
@Composable internal fun ShimmerCards(){
    val c=MaterialTheme.colorScheme
    val t=if(LocalMotion.current=="Reduced")null else rememberInfiniteTransition(label="Notes").animateFloat(-.6f,1.6f,
        infiniteRepeatable(tween(MotionTokens.shimmer,easing=LinearEasing)),label="Loading")
    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
        repeat(3){
            Box(Modifier.fillMaxWidth().height(99.dp).clip(RoundedCornerShape(21.dp)).background(c.surface).drawBehind{
                val x=size.width*(t?.value?:0f)
                val low=c.onSurface.copy(alpha=.07f)
                val b=Brush.linearGradient(listOf(low,c.onSurface.copy(alpha=.15f),low),Offset(x-140f,0f),Offset(x+140f,60f))
                listOf(.46f,.86f,.68f).forEachIndexed{i,w->
                    drawRoundRect(b,Offset(18.dp.toPx(),(18+i*23).dp.toPx()),Size(w*size.width,12.dp.toPx()),CornerRadius(8.dp.toPx()))
                }
            })
        }
    }
}
internal val LocalMorph=compositionLocalOf<SharedTransitionScope?>{null}
internal val LocalOpen=compositionLocalOf<Long?>{null}
@Composable internal fun AnimatedVisibilityScope.NoteBounds(id:Long,content:@Composable ()->Unit){
    val host=LocalMorph.current
    val scope=this
    val m=if(host==null||LocalMotion.current=="Reduced")Modifier else with(host){
        Modifier.sharedBounds(rememberSharedContentState("paper-$id"),scope,
            boundsTransform=BoundsTransform{_,_->MotionTokens.settle()})
    }
    Box(m){content()}
}
@Composable internal fun SwipePaper(id:Long,pinned:Boolean,board:Boolean,pin:()->Unit,delete:()->Unit,content:@Composable ()->Unit){
    val reduced=LocalMotion.current=="Reduced"
    val threshold=with(LocalDensity.current){68.dp.toPx()}
    val d=remember{mutableFloatStateOf(0f)}
    val scope=rememberCoroutineScope()
    val running=remember{arrayOfNulls<kotlinx.coroutines.Job>(1)}
    fun finish(commit:Boolean){
        val start=d.floatValue
        if(commit && abs(start)>=threshold){if(start>0)pin() else delete()}
        if(reduced)d.floatValue=0f else running[0]=scope.launch{animate(start,0f,animationSpec=MotionTokens.dock()){v,_->d.floatValue=v}}
    }
    val hit=if(board)Modifier else Modifier.pointerInput(id,pinned,threshold,reduced){
        var raw=0f
        detectHorizontalDragGestures(onDragStart={running[0]?.cancel();raw=0f},onDragEnd={finish(true)},onDragCancel={finish(false)}){event,step->
            event.consume();raw+=step
            val v=abs(raw)
            d.floatValue=if(v<threshold)raw else sign(raw)*threshold*(1+.45f*(1-exp(1-v/threshold)))
        }
    }
    val open=LocalOpen.current==id && !board
    val h=remember{mutableIntStateOf(0)}
    Box(Modifier.fillMaxWidth().then(hit)){
        if(open)Spacer(Modifier.height(with(LocalDensity.current){h.intValue.toDp()}))
        if(d.floatValue!=0f){
            val right=d.floatValue>0
            Box(Modifier.matchParentSize().padding(bottom=10.dp).background(if(right)MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.errorContainer,RoundedCornerShape(21.dp)).padding(horizontal=10.dp),
                contentAlignment=if(right)Alignment.CenterStart else Alignment.CenterEnd){
                Text(if(!right)"Delete" else if(pinned)"Unpin" else "Pin",fontSize=13.sp,color=if(right)MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onErrorContainer)
            }
        }
        androidx.compose.animation.AnimatedVisibility(!open,Modifier.onSizeChanged{if(it.height>0)h.intValue=it.height}.graphicsLayer{translationX=d.floatValue},
            enter=fadeIn(tween(if(reduced)0 else MotionTokens.quick)),exit=fadeOut(tween(if(reduced)0 else MotionTokens.quick))){
            if(board)content() else NoteBounds(id,content)
        }
    }
}
