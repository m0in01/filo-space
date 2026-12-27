package com.foliospace

import androidx.compose.animation.core.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp

// A single clock per section. Only the layer properties change between frames.
@Composable internal fun sectionArrival(key:Any):State<Float>{
    val mode=LocalMotion.current
    val visible=PageVisible.current
    val amount=remember(key,mode,visible){Animatable(if(mode=="Reduced"||!visible)1f else 0f)}
    LaunchedEffect(amount){
        if(amount.value<1f)amount.animateTo(1f,tween(if(mode=="Quick")MotionTokens.shortSection else MotionTokens.section,easing=LinearEasing))
    }
    return amount.asState()
}
internal fun Modifier.arrive(clock:State<Float>,index:Int=0)=graphicsLayer {
    val start=index.coerceIn(0,5)*.055f
    val time=((clock.value-start)/(1f-start)).coerceIn(0f,1f)
    val remaining=(1f-time)*(1f-time)*(1f-time)
    translationY=remaining*12.dp.toPx()
    alpha=1f-.42f*remaining
}

internal class TypingLight {
    val pulse=Animatable(0f)
    var layout:TextLayoutResult?=null
    var end=0
    fun layer(color:Color)=Modifier.drawBehind {
        val strength=pulse.value
        if(strength<=0f)return@drawBehind
        val text=layout?:return@drawBehind
        if(end !in 1..text.layoutInput.text.length)return@drawBehind
        val glyph=text.getBoundingBox(end-1)
        if(glyph.width<=0f || glyph.bottom>size.height+1)return@drawBehind
        val pad=2.dp.toPx()*(1f-strength)
        drawRoundRect(color.copy(alpha=.19f*strength),Offset(glyph.left-pad,glyph.top),
            Size(glyph.width+pad*2,glyph.height),CornerRadius(4.dp.toPx()))
    }
}

@Composable internal fun typingLight(value:TextFieldValue):TypingLight{
    val mode=LocalMotion.current
    val light=remember(mode){TypingLight()}
    if(mode!="Reduced"){
        var previous by remember(mode){mutableIntStateOf(value.text.length)}
        LaunchedEffect(light,value.text){
            val growth=value.text.length-previous
            previous=value.text.length
            if(growth in 1..6 && value.selection.collapsed && value.text.getOrNull(value.selection.end-1)?.isWhitespace()==false){
                light.end=value.selection.end
                light.pulse.snapTo(1f)
                light.pulse.animateTo(0f,tween(if(mode=="Quick")MotionTokens.shortPulse else MotionTokens.pulse,easing=LinearOutSlowInEasing))
            }else light.pulse.snapTo(0f)
        }
    }
    return light
}
