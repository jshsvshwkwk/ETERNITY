package com.eternity.app

import android.content.Context
import android.graphics.*
import android.view.View
import androidx.compose.ui.geometry.Offset

internal class TradePanelParticles(context: Context, private val options: SnowOptions, private val unit: Float) : View(context) {
    private val engine=SnowEngine(false, particlesOnly=true)
    override fun onDraw(canvas: Canvas) {
        if(!options.enabled)return
        engine.draw(canvas,width.toFloat(),height.toFloat(),unit,System.nanoTime(),options,null,Offset.Zero)
        if(isShown)postInvalidateDelayed(33)
    }
}

/** Magnifies the current compositor patch without a second screen overlay or bitmap allocations. */
internal class PixelZoomView(context:Context,private val side:Int,private val pixels:IntArray):View(context){
    private val pen=Paint()
    var available=false
        set(v){if(field!=v){field=v;invalidate()}}
    override fun onDraw(c:Canvas){
        if(!available)return
        val step=minOf(width,height).toFloat()/side
        if(step<=0)return
        pen.style=Paint.Style.FILL
        for(j in 0 until side)for(i in 0 until side){pen.color=pixels[j*side+i];c.drawRect(i*step,j*step,(i+1)*step,(j+1)*step,pen)}
        val x=width/2f;val y=height/2f
        pen.isAntiAlias=true;pen.color=Color.BLACK;c.drawCircle(x,y,step*.65f,pen)
        pen.color=Color.WHITE;c.drawCircle(x,y,step*.43f,pen);pen.isAntiAlias=false
    }
}

internal object TradeParticleSettings {
    fun controller(c:Context)=SnowController(c.getSharedPreferences("eternity_trade_particles",Context.MODE_PRIVATE))
    fun read(c:Context)=controller(c).options
}
