package com.eternity.app

import android.content.Context
import android.graphics.*
import android.view.View

/** Vector controls, independent of system fonts and font scaling. */
internal class TradeGlyph(context:Context, icon:String, private val tint:Int):View(context){
    var icon=icon
        set(value){if(field!=value){field=value;invalidate()}}
    private val pen=Paint(Paint.ANTI_ALIAS_FLAG).apply{
        color=tint;strokeWidth=2.05f;strokeCap=Paint.Cap.ROUND;strokeJoin=Paint.Join.ROUND
    }
    private val fill=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=tint;style=Paint.Style.FILL}
    private val soft=Paint(Paint.ANTI_ALIAS_FLAG).apply{color=tint;alpha=44;style=Paint.Style.FILL}
    private val path=Path()
    override fun onDraw(c:Canvas){
        super.onDraw(c)
        val size=minOf(width,height)*(if(icon=="snowflake") .98f else .60f)
        if(size<=0)return
        c.save();c.translate((width-size)/2,(height-size)/2);c.scale(size/24,size/24)
        pen.style=Paint.Style.STROKE; pen.color=tint; pen.strokeWidth=2.05f
        fill.color=tint; soft.color=tint
        fun line(x:Float,y:Float,a:Float,b:Float)=c.drawLine(x,y,a,b,pen)
        fun poly(vararg v:Float){path.reset();path.moveTo(v[0],v[1]);for(i in 2 until v.size step 2)path.lineTo(v[i],v[i+1]);c.drawPath(path,pen)}
        fun fillPoly(vararg v:Float){path.reset();path.moveTo(v[0],v[1]);for(i in 2 until v.size step 2)path.lineTo(v[i],v[i+1]);path.close();c.drawPath(path,fill)}
        when(icon){
            "play"->{fillPoly(8f,5f,19f,12f,8f,19f)}
            "stop"->c.drawRoundRect(6f,6f,18f,18f,3f,3f,fill)
            "close"->{line(7f,7f,17f,17f);line(17f,7f,7f,17f)}
            "min"->line(6f,12f,18f,12f)
            "info"->{c.drawCircle(12f,12f,9f,pen);c.drawCircle(12f,7.5f,1.3f,fill);line(12f,11f,12f,16.5f)}
            "controls"->{c.drawRoundRect(3f,5f,21f,19f,2.5f,2.5f,pen);fillPoly(9f,8f,16f,12f,9f,16f)}
            "terminal","document"->{poly(6f,3f,14f,3f,19f,8f,19f,21f,6f,21f,6f,3f);poly(14f,3f,14f,8f,19f,8f);line(9f,12f,16f,12f);line(9f,16f,16f,16f)}
            "power"->{c.drawArc(4f,4f,20f,20f,-55f,290f,false,pen);line(12f,2f,12f,11f)}
            "snowflake"->{
                pen.strokeWidth=2.16f
                for(i in 0 until 6){c.save();c.rotate(i*60f,12f,12f);line(12f,12f,12f,1.68f);pen.strokeWidth=1.69f;poly(9.82f,4.71f,12f,7.05f,14.18f,4.71f);pen.strokeWidth=2.16f;c.restore()}
                c.drawCircle(12f,12f,1.08f,fill)
            }
            "target"->{
                c.drawCircle(12f,12f,7f,pen);c.drawCircle(12f,12f,2.2f,fill)
                line(12f,2f,12f,6.5f);line(12f,17.5f,12f,22f);line(2f,12f,6.5f,12f);line(17.5f,12f,22f,12f)
            }
            "coords"->{
                c.drawRoundRect(4f,5f,20f,19f,3f,3f,pen);line(7f,9f,11f,9f);line(7f,12f,11f,12f);line(7f,15f,11f,15f)
                c.drawCircle(15.5f,12f,3f,soft);c.drawCircle(15.5f,12f,3f,pen);line(15.5f,9f,15.5f,15f);line(12.5f,12f,18.5f,12f)
            }
            "color"->{
                path.reset();path.moveTo(12f,3f);path.cubicTo(9f,7f,5.5f,10.5f,5.5f,15f);path.cubicTo(5.5f,22f,18.5f,22f,18.5f,15f);path.cubicTo(18.5f,10.5f,15f,7f,12f,3f);c.drawPath(path,pen)
                c.drawCircle(14.7f,15.1f,1.8f,fill);line(8.2f,15.2f,12f,18f)
            }
            "prev"->{line(17f,5f,17f,19f);poly(14f,6f,7f,12f,14f,18f)}
            "next"->{line(7f,5f,7f,19f);poly(10f,6f,17f,12f,10f,18f)}
            "copy"->{c.drawRoundRect(8f,7f,19f,18f,2.5f,2.5f,pen);c.drawRoundRect(5f,4f,16f,15f,2.5f,2.5f,pen)}
            "check"->{line(5f,13f,10f,18f);line(10f,18f,19f,7f)}
            "reset"->{poly(8f,5f,3.5f,9.5f,8.5f,9.5f);c.drawArc(4f,4f,20f,20f,210f,275f,false,pen)}
            "list"->{for(y in listOf(6f,12f,18f)){c.drawCircle(5f,y,1.3f,fill);line(9f,y,19f,y)}}
            "move"->{
                line(12f,4f,12f,20f);line(4f,12f,20f,12f)
                fillPoly(12f,2f,9f,6f,15f,6f);fillPoly(12f,22f,9f,18f,15f,18f)
                fillPoly(2f,12f,6f,9f,6f,15f);fillPoly(22f,12f,18f,9f,18f,15f)
                c.drawCircle(12f,12f,2f,fill)
            }
        }
        c.restore()
    }
}
