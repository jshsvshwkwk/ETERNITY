package com.eternity.app

/** Pure timing functions, shared by preview and overlay. */
internal object VisualMotion {
    fun opacity(value:Float):Float = if(value.isFinite())value.coerceIn(.01f,1f) else .92f
    fun lightningGap(rate:Float,jitter:Float):Float {
        val r=rate.coerceIn(0f,1f)
        return .9f+10f*(1f-r)*(1f-r)+jitter.coerceIn(0f,1f)*(.7f+2f*(1f-r))
    }
}
