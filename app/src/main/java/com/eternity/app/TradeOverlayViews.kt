package com.eternity.app

import android.content.Context
import android.graphics.*
import android.view.View
import androidx.compose.ui.geometry.Offset

internal class TradePanelParticles(context: Context, private var options: SnowOptions, private val unit: Float, private var weather:WeatherOptions=WeatherOptions()) : View(context) {
    private val engine=SnowEngine(false, particlesOnly=true)
    private val weatherEngine=WeatherEngine()
    private val registry=LandingRegistry()
    private fun scaled(o:SnowOptions)=o.copy(count=(o.count*.30f).toInt().coerceIn(12,48))
    private var renderOptions=scaled(options)
    fun update(snow:SnowOptions, atmospheric:WeatherOptions){
        if(options==snow&&weather==atmospheric)return
        options=snow;renderOptions=scaled(snow);weather=atmospheric;invalidate()
    }
    override fun onDraw(canvas: Canvas) {
        if(!options.enabled&&!weather.any)return
        val now=System.nanoTime();val w=width.toFloat();val h=height.toFloat()
        if(options.enabled)engine.draw(canvas,w,h,unit,now,renderOptions,null,Offset.Zero)
        if(weather.any)weatherEngine.draw(canvas,w,h,unit,now,weather,registry,Offset.Zero)
        if(isShown && windowVisibility==VISIBLE && isAttachedToWindow)postInvalidateOnAnimation()
    }
    override fun onWindowVisibilityChanged(visibility:Int){super.onWindowVisibilityChanged(visibility);if(visibility==VISIBLE)invalidate()}
}

/** Magnifies the current compositor patch without a second screen overlay or bitmap allocations. */
internal class PixelZoomView(context:Context,private val side:Int,private val pixels:IntArray):View(context){
    private val pen=Paint().apply{isFilterBitmap=false}
    private val bitmap=Bitmap.createBitmap(side,side,Bitmap.Config.ARGB_8888)
    private val destination=RectF()
    var available=false
        set(v){if(field!=v){field=v;invalidate()}}
    fun refresh(){bitmap.setPixels(pixels,0,side,0,0,side,side);invalidate()}
    override fun onDraw(c:Canvas){
        if(!available)return
        val size=minOf(width,height).toFloat()
        if(size<=0)return
        val step=size/side
        destination.set(0f,0f,size,size)
        pen.isAntiAlias=false;pen.isFilterBitmap=false
        c.drawBitmap(bitmap,null,destination,pen)
        val x=size/2;val y=size/2
        pen.isAntiAlias=true;pen.color=Color.BLACK;c.drawCircle(x,y,step*.65f,pen)
        pen.color=Color.WHITE;c.drawCircle(x,y,step*.43f,pen)
    }
}

internal object TradeParticleSettings {
    fun controller(c:Context)=SnowController(c.getSharedPreferences("eternity_trade_particles",Context.MODE_PRIVATE))
    fun read(c:Context)=controller(c).options
    fun weather(c:Context)=WeatherController(c.getSharedPreferences("eternity_trade_particles",Context.MODE_PRIVATE))
}
