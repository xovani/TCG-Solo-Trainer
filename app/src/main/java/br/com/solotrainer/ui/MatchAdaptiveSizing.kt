package br.com.solotrainer.ui

import androidx.compose.runtime.staticCompositionLocalOf

internal data class MatchViewport(val width:Float=0f,val height:Float=0f,val fontScale:Float=1f)
internal val LocalMatchViewport=staticCompositionLocalOf{MatchViewport()}
internal data class BoardCardMetrics(val activeWidth:Float,val activeHeight:Float,val benchWidth:Float,val benchHeight:Float)
/** Dimensions are available dp, not raw display pixels; preserve scrolling below minimum usable sizes. */
internal fun boardCardMetrics(width:Float,viewportHeight:Float,rows:Int,slots:Int,fontScale:Float,extraLines:Int):BoardCardMetrics {
    val wide=width>=700f
    val activeWidth=if(wide)184f else (width*.23f).coerceIn(64f,132f)
    val budget=(viewportHeight/rows.coerceAtLeast(1)-(if(wide)132f else 170f)*fontScale-
        (if(wide)0 else extraLines)*18f*fontScale).coerceAtLeast(48f)
    val activeHeight=minOf((activeWidth-if(wide)68f else 0f)*1.4f,budget,220f)
    val benchWidth=((width-activeWidth-25f-(slots-1).coerceAtLeast(0)*4f)/slots.coerceAtLeast(1)).coerceIn(if(wide)128f else 48f,if(wide)196f else 120f)
    val benchHeight=if(wide)minOf((benchWidth-68f)*1.4f,activeHeight) else minOf(benchWidth*1.4f,activeHeight*.82f).coerceAtLeast(40f)
    return BoardCardMetrics(activeWidth,activeHeight,benchWidth,benchHeight)
}
