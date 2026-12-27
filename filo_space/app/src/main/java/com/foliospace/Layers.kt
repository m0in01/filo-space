package com.foliospace

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.*
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.gestures.*
import androidx.compose.ui.input.pointer.*
import kotlinx.coroutines.*

internal fun Modifier.deck(index:Int=0)=composed {
    val visible=PageVisible.current
    val mode=LocalMotion.current
    val a=remember(visible,mode){Animatable(if(visible&&mode!="Reduced")0f else 1f)}
    LaunchedEffect(a){
        if(a.value==0f){
            delay(index.coerceIn(0,6)*MotionTokens.cardDelay.toLong())
            a.animateTo(1f,MotionTokens.drop(mode=="Quick"))
        }
    }
    graphicsLayer{
        val v=a.value
        shape=androidx.compose.foundation.shape.RoundedCornerShape(21.dp)
        
        alpha=v.coerceIn(0f,1f)
        scaleX=.87f+.13f*v;scaleY=scaleX
        translationY=(1-v)*14.dp.toPx()
        rotationZ=(1-v)*-2.4f
    }
}
internal fun Modifier.react(name:String)=composed {
    val mode=LocalMotion.current
    if(mode=="Reduced" || name !in listOf("Back","Find","Book","Edit","Undo","Redo","Create","AddCircle","NoteAdd"))return@composed this
    val a=remember{Animatable(0f)}
    pointerInput(mode){
        coroutineScope{
            val scope=this
            awaitEachGesture{
                awaitFirstDown(false,PointerEventPass.Initial)
                scope.launch{
                    a.snapTo(0f)
                    a.animateTo(1f,tween(if(mode=="Quick")MotionTokens.shortIcon else MotionTokens.icon))
                    a.animateTo(0f,spring(MotionTokens.reactDamping,MotionTokens.settleForce))
                }
            }
        }
    }.graphicsLayer{
        val v=a.value
        shape=androidx.compose.foundation.shape.RoundedCornerShape(21.dp)
        shadowElevation=(1.8f*v).dp.toPx()
        when(name){
            "Back"->translationX=-7.dp.toPx()*v
            "Undo","Redo"->rotationZ=(if(name=="Undo")-62 else 62)*v
            "Book","Edit"->{rotationY=-76*v;cameraDistance=14*density}
            "Find"->{scaleX=1+.22f*v;scaleY=scaleX}
            else->{rotationZ=45*v;scaleX=1+.12f*v;scaleY=scaleX}
        }
    }
}
