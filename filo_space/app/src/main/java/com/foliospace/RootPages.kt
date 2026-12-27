package com.foliospace

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import kotlinx.coroutines.launch
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight

internal val PageVisible=compositionLocalOf { true }

// Keep a bounded number of roots. No layout, drawing or hit testing of hidden pages.
// Detail routes are evicted as soon as the user leaves. Editors never run in the background.
@Composable internal fun RootPages(active:Int, roots:Int, content:@Composable (Int)->Unit) {
    val visited=remember { mutableSetOf<Int>() }
    val pages=(visited+active).sorted()
    SideEffect { if(active in 0 until roots)visited.add(active) }
    val focus=LocalFocusManager.current
    DisposableEffect(active){onDispose{focus.clearFocus(force=true)}}
    Layout(content={
        pages.forEach { page -> key(page) {
            val showing=page==active
            CompositionLocalProvider(PageVisible provides showing) {
                Box(if(showing) Modifier else Modifier.clearAndSetSemantics { hideFromAccessibility() }) {
                    content(page)
                }
            }
        } }
    },modifier=Modifier.fillMaxSize()) { items,c ->
        val child=items[pages.indexOf(active)].measure(c)
        layout(c.maxWidth,c.maxHeight){child.place(0,0)}
    }
}

internal class Panel(val close:()->Unit,val body:@Composable ColumnScope.()->Unit)
private val LocalPanel=staticCompositionLocalOf<MutableState<Panel?>>{error("Missing dashboard host")}

// Lightweight Home overlays share the Activity surface, keyboard insets and frame clock.
@Composable internal fun DashboardPanel(close:()->Unit,body:@Composable ColumnScope.()->Unit) {
    val slot=LocalPanel.current
    val latestClose by rememberUpdatedState(close)
    val latestBody by rememberUpdatedState(body)
    DisposableEffect(slot){
        val p=Panel({latestClose()}){latestBody(this)}
        slot.value=p
        onDispose{if(slot.value===p)slot.value=null}
    }
}

@Composable internal fun PanelHost(content:@Composable ()->Unit){
    val slot=remember{mutableStateOf<Panel?>(null)}
    CompositionLocalProvider(LocalPanel provides slot){
        Box(Modifier.fillMaxSize()) {
            val p=slot.value
            Box(if(p==null)Modifier else Modifier.clearAndSetSemantics {hideFromAccessibility()}){content()}
            if(p!=null) key(p) {

                val mode=LocalMotion.current
                val reveal=remember {Animatable(if(mode=="Reduced")1f else 0f)}
                val drag=remember{mutableFloatStateOf(0f)}
                val scope=rememberCoroutineScope()
                var closing by remember{mutableStateOf(false)}
                fun close(){
                    if(closing)return
                    closing=true
                    if(mode=="Reduced")p.close() else scope.launch{
                        reveal.animateTo(0f,tween(if(mode=="Quick")MotionTokens.shortPulse else MotionTokens.quick,easing=FastOutLinearInEasing))
                        p.close()
                    }
                }
                BackHandler {close()}
                LaunchedEffect(mode) { if(!closing && reveal.value<1)reveal.animateTo(1f,MotionTokens.panel(mode=="Quick")) }
                Box(Modifier.fillMaxSize().graphicsLayer{alpha=reveal.value*.40f}
                    .background(Color.Black).clickable(interactionSource=null,indication=null,onClickLabel="Dismiss",onClick={close()}))
                Surface(Modifier.align(Alignment.BottomCenter).statusBarsPadding().imePadding()
                    .widthIn(max=540.dp).fillMaxWidth()
                    .graphicsLayer { val progress=reveal.value
                        translationY=(1f-progress)*(if(closing)size.height else 64.dp.toPx())+drag.floatValue
                        alpha=(progress*1.4f).coerceIn(0f,1f) }
                    .semantics { paneTitle="Dashboard details";dismiss {close();true} },
                    color=MaterialTheme.colorScheme.background,
                    shape=RoundedCornerShape(topStart=32.dp,topEnd=32.dp)) {
                    Column(Modifier.navigationBarsPadding()) {
                        Box(Modifier.fillMaxWidth().height(38.dp)
                            .pointerInput(p,mode){
                              var reset:kotlinx.coroutines.Job?=null
                              fun settle(){
                                  if(mode=="Reduced")drag.floatValue=0f
                                  else reset=scope.launch{animate(drag.floatValue,0f,animationSpec=MotionTokens.dock()){v,_->drag.floatValue=v}}
                              }
                              detectVerticalDragGestures(
                                onDragStart={reset?.cancel()},
                                onDragCancel={settle()},
                                onDragEnd={ if(drag.floatValue>42.dp.toPx())close() else settle() }
                            ){_,y->drag.floatValue=(drag.floatValue+y).coerceAtLeast(0f)} },
                            contentAlignment=Alignment.Center){
                            Box(Modifier.size(40.dp,5.dp).background(MaterialTheme.colorScheme.onSurface.copy(alpha=.25f),RoundedCornerShape(50)))
                        }
                        p.body(this)
                    }
                }
            }
        }
    }
}

@Composable internal fun DashboardSheet(title:String,close:()->Unit,content:@Composable ColumnScope.()->Unit) {
    DashboardPanel(close){
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start=20.dp,end=20.dp,bottom=22.dp)){
            Text(title,Modifier.padding(start=8.dp,bottom=16.dp),fontWeight=FontWeight.Bold,fontSize=27.sp,lineHeight=32.sp)
            content()
        }
    }
}
