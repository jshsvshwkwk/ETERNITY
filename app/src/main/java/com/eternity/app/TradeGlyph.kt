package com.eternity.app

import android.content.Context
import android.graphics.*
import android.view.View

/** Vector controls, independent of system fonts and font scaling. */
internal class TradeGlyph(context:Context, icon:String, private val tint:Int):View(context){
    var icon=icon
        set(value){if(field!=value){field=value;invalidate()}}
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=tint;strokeWidth=1.8f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND}
    private val path=Path()
    override fun onDraw(c:Canvas){
        super.onDraw(c);val size=minOf(width,height)*.58f; if(size<=0)return
        c.save();c.translate((width-size)/2,(height-size)/2);c.scale(size/24,size/24)
        pen.style=Paint.Style.STROKE
        fun line(x:Float,y:Float,a:Float,b:Float)=c.drawLine(x,y,a,b,pen)
        fun poly(vararg v:Float){path.reset();path.moveTo(v[0],v[1]);for(i in 2 until v.size step 2)path.lineTo(v[i],v[i+1]);c.drawPath(path,pen)}
        when(icon){
            "play"->{pen.style=Paint.Style.FILL;poly(7f,4f,20f,12f,7f,20f,7f,4f)}
            "stop"->{pen.style=Paint.Style.FILL;c.drawRoundRect(5f,5f,19f,19f,2f,2f,pen)}
            "close"->{line(6f,6f,18f,18f);line(18f,6f,6f,18f)}
            "min"->line(5f,12f,19f,12f)
            "target"->{c.drawCircle(12f,12f,7f,pen);line(12f,2f,12f,8f);line(12f,16f,12f,22f);line(2f,12f,8f,12f);line(16f,12f,22f,12f)}
            "coords"->{c.drawRoundRect(6f,6f,20f,20f,2f,2f,pen);poly(3f,15f,3f,3f,15f,3f);line(10f,13f,16f,13f);line(13f,10f,13f,16f)}
            "color"->{poly(5f,19f,7f,13f,16f,4f,20f,8f,11f,17f,5f,19f);line(12f,8f,16f,12f)}
            "copy"->{c.drawRoundRect(8f,8f,21f,21f,2f,2f,pen);poly(4f,16f,3f,16f,3f,3f,16f,3f,16f,5f)}
            "check"->poly(4f,12f,10f,18f,20f,6f)
            "reset"->{poly(3f,4f,3f,11f,10f,11f);c.drawArc(3f,4f,21f,22f,210f,290f,false,pen)}
            "list"->{for(y in listOf(5f,12f,19f)){c.drawCircle(4f,y,1f,pen);line(9f,y,21f,y)}}
            "move"->{line(12f,3f,12f,21f);line(3f,12f,21f,12f);poly(8f,7f,12f,3f,16f,7f);poly(8f,17f,12f,21f,16f,17f);poly(7f,8f,3f,12f,7f,16f);poly(17f,8f,21f,12f,17f,16f)}
        };c.restore()
    }
}
