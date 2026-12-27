package com.foliospace

import androidx.compose.animation.core.spring

/** UI timing is in milliseconds, blur in dp. Web and Private use the generated motion.js. */
internal object MotionTokens {
    const val damping=.75f
    const val stiffness=380f
    const val settle=.84f
    const val settleForce=510f
    const val dropDamping=.65f
    const val dropForce=440f
    const val layerDelay=61
    const val maxStagger=325
    const val dropTime=560
    const val cardDelay=28
    const val blur=16
    const val tint=.19f
    const val selected=.23f
    const val highlight=.52f
    const val ambient=.085f
    const val neutral=.56f
    const val quick=170
    const val normal=325
    const val navigation=210
    const val expand=215
    const val entrance=380
    const val chart=300
    const val toggle=145
    const val focus=4300
    const val shimmer=1150
    const val pulse=200
    const val shortPulse=110
    const val section=365
    const val shortSection=190
    const val icon=108
    const val shortIcon=72
    const val press=72
    const val fastPress=42
    const val relax=185
    const val fastRelax=118
    const val cancel=54
    const val buttonScale=.94f
    const val rapid=1.65f
    const val lensDamping=.48f
    const val reactDamping=.55f
    const val pageForce=680f
    const val panelForce=580f
    fun <T> dock()=spring<T>(damping,stiffness)
    fun <T> settle()=spring<T>(settle,settleForce)
    fun <T> drop(fast:Boolean)=spring<T>(dropDamping,if(fast)dropForce*rapid else dropForce)
    fun <T> panel(fast:Boolean)=spring<T>(settle,if(fast)panelForce*rapid else panelForce)
    fun <T> page(fast:Boolean)=spring<T>(settle,if(fast)pageForce*rapid else pageForce)
}
