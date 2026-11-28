package br.com.solotrainer.ui

import androidx.compose.runtime.staticCompositionLocalOf

internal data class MatchViewport(val width:Float=0f,val height:Float=0f,val fontScale:Float=1f)
internal val LocalMatchViewport=staticCompositionLocalOf{MatchViewport()}
internal data class BoardCardMetrics(val activeWidth:Float,val activeHeight:Float,val benchWidth:Float,val benchHeight:Float)
/** Dimensions are available dp, not raw display pixels; preserve scrolling below minimum usable sizes. */
internal fun boardCardMetrics(width:Float,viewportHeight:Float,rows:Int,slots:Int,fontScale:Float,extraLines:Int):BoardCardMetrics {
    val activeWidth=(width*.23f).coerceIn(64f,132f)
    val budget=(viewportHeight/rows.coerceAtLeast(1)-80f*fontScale-extraLines*12f*fontScale).coerceAtLeast(48f)
    val activeHeight=minOf(activeWidth*1.4f,budget,180f)
    val benchWidth=((width-activeWidth-25f-(slots-1).coerceAtLeast(0)*4f)/slots.coerceAtLeast(1)).coerceIn(48f,120f)
    return BoardCardMetrics(activeWidth,activeHeight,benchWidth,minOf(benchWidth*1.4f,activeHeight*.82f).coerceAtLeast(40f))
}
