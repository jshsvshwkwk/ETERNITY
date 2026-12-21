package com.eternity.app

import android.content.Context
import android.graphics.*
import android.view.MotionEvent
import android.view.View
import kotlin.math.*

internal class TradePanelParticles(context: Context, private val tint: Int) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        paint.color = tint
        paint.alpha = 65
        val t = android.os.SystemClock.uptimeMillis() / 1000.0
        for (i in 0 until 12) {
            val x = ((i * 73.0 + sin(t + i) * 8 + width) % width.coerceAtLeast(1)).toFloat()
            val y = ((i * 47.0 + t * (8 + i % 4)) % height.coerceAtLeast(1)).toFloat()
            canvas.drawCircle(x, y, resources.displayMetrics.density * (0.7f + (i % 3) * 0.3f), paint)
        }
        if (isShown) postInvalidateDelayed(80)
    }
}

internal class PixelPickerView(context: Context, private val bitmap: Bitmap, private val rectangle: () -> Boolean, private val changed: (TradeSelection) -> Unit) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dest = RectF()
    private var anchorX = 0
    private var anchorY = 0
    var selection = TradeSelection(bitmap.width / 2, bitmap.height / 2, color = bitmap.getPixel(bitmap.width / 2, bitmap.height / 2))
        private set
    fun resetRect() {
        selection = TradeSelection(selection.x, selection.y, color = bitmap.getPixel(selection.x, selection.y))
        changed(selection)
        invalidate()
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val scale = min(w.toFloat() / bitmap.width, h.toFloat() / bitmap.height)
        val bw = bitmap.width * scale; val bh = bitmap.height * scale
        dest.set((w-bw)/2, (h-bh)/2, (w+bw)/2, (h+bh)/2)
        changed(selection)
    }
    override fun onDraw(canvas: Canvas) {
        if (bitmap.isRecycled || dest.isEmpty) return
        paint.style = Paint.Style.FILL; paint.color = Color.WHITE; paint.alpha = 255
        canvas.drawBitmap(bitmap, null, dest, paint)
        val sx = dest.width()/bitmap.width; val sy = dest.height()/bitmap.height
        val x = dest.left+(selection.x+0.5f)*sx; val y = dest.top+(selection.y+0.5f)*sy
        paint.color = Color.CYAN; paint.strokeWidth = 2f; paint.style = Paint.Style.STROKE
        if (rectangle()) canvas.drawRect(x,y,dest.left+selection.x2*sx,dest.top+selection.y2*sy,paint)
        else { canvas.drawCircle(x,y,12f,paint); canvas.drawLine(x-20,y,x+20,y,paint); canvas.drawLine(x,y-20,x,y+20,paint) }
        paint.style = Paint.Style.FILL
    }
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (dest.isEmpty || bitmap.isRecycled) return false
        val x = ((event.x-dest.left)/dest.width()*bitmap.width).toInt().coerceIn(0,bitmap.width-1)
        val y = ((event.y-dest.top)/dest.height()*bitmap.height).toInt().coerceIn(0,bitmap.height-1)
        when(event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { anchorX=x; anchorY=y }
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> Unit
            MotionEvent.ACTION_CANCEL -> return true
            else -> return false
        }
        selection = if(rectangle()) TradeSelection(min(anchorX,x),min(anchorY,y),max(anchorX,x)+1,max(anchorY,y)+1,bitmap.getPixel(x,y)) else TradeSelection(x,y,color=bitmap.getPixel(x,y))
        changed(selection); invalidate()
        if(event.actionMasked==MotionEvent.ACTION_UP) performClick()
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }
}
