package com.eternity.app

import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.media.Image
import android.media.ImageReader
import android.os.Handler
import android.os.SystemClock
import java.nio.ByteBuffer

internal class TradeFrames(val width: Int, val height: Int, handler: Handler) : AutoCloseable {
    val reader = ImageReader.newInstance(width,height,PixelFormat.RGBA_8888,3)
    private val lock = Any()
    private var latest: Image? = null
    private var sequence = 0L
    private var received = 0L
    private var closed = false
    private var cropPixels = IntArray(0)
    init {
        reader.setOnImageAvailableListener({ r ->
            synchronized(lock) {
                if (!closed) {
                    // With three slots, acquireLatestImage can discard queued frames while one is held.
                    val next = try { r.acquireLatestImage() } catch (_: IllegalStateException) { null }
                    if (next != null) { latest?.close(); latest=next; sequence++; received=SystemClock.elapsedRealtime() }
                }
            }
        },handler)
    }
    fun seq(): Long = synchronized(lock) { sequence }
    fun fresh(after: Long = -1): Boolean = synchronized(lock) { latest != null && sequence > after && SystemClock.elapsedRealtime()-received < 750 }
    private fun pixel(buf: ByteBuffer, stride: Int, step: Int, x: Int, y: Int): Int {
        val i = buf.position()+y*stride+x*step
        return (0xff shl 24) or ((buf.get(i).toInt() and 255) shl 16) or ((buf.get(i+1).toInt() and 255) shl 8) or (buf.get(i+2).toInt() and 255)
    }
    fun matches(s: TradeSelection): Boolean = synchronized(lock) {
        val image = latest ?: return@synchronized false
        if (SystemClock.elapsedRealtime()-received >= 750 || s.x !in 0 until width || s.y !in 0 until height) return@synchronized false
        val p = image.planes[0]; val c = pixel(p.buffer,p.rowStride,p.pixelStride,s.x,s.y)
        val d = { shift: Int -> kotlin.math.abs(((c shr shift) and 255)-((s.color shr shift) and 255)) }
        d(16)<=10 && d(8)<=10 && d(0)<=10
    }
    data class Crop(val bitmap: Bitmap?, val hash: Long, val seq: Long)
    fun crop(s: TradeSelection, previousHash: Long? = null): Crop? = synchronized(lock) {
        val image = latest ?: return@synchronized null
        if (SystemClock.elapsedRealtime()-received >= 750 || s.x<0 || s.y<0 || s.x2>width || s.y2>height || s.x2<=s.x || s.y2<=s.y) return@synchronized null
        val p = image.planes[0]; val b = p.buffer; val w = s.x2-s.x; val h = s.y2-s.y
        // One pass over the OCR region, reuse the scratch buffer; Bitmap copies the pixels.
        val count=w*h
        if(count>300_000)return@synchronized null
        if(cropPixels.size<count)cropPixels=IntArray(count)
        var hash = -3750763034362895579L;var k=0
        for (y in s.y until s.y2) for (x in s.x until s.x2) {
            val color=pixel(b,p.rowStride,p.pixelStride,x,y);cropPixels[k++]=color
            hash=(hash xor color.toLong())*1099511628211L
        }
        if (hash == previousHash) return@synchronized Crop(null,hash,sequence)
        Crop(Bitmap.createBitmap(cropPixels,0,w,w,h,Bitmap.Config.ARGB_8888),hash,sequence)
    }
    // Picker reads only a tiny patch of the latest compositor frame. No full-screen bitmap.
    fun sampleFrame(x: Int, y: Int, side: Int, out: IntArray): Long = synchronized(lock) {
        val image = latest ?: return@synchronized -1L
        if (side <= 0 || side % 2 == 0 || out.size < side*side) return@synchronized -1L
        val p = image.planes[0]; val b = p.buffer; val half = side/2
        for (j in 0 until side) for (i in 0 until side) {
            out[j*side+i] = pixel(b,p.rowStride,p.pixelStride,(x+i-half).coerceIn(0,width-1),(y+j-half).coerceIn(0,height-1))
        }
        sequence
    }
    override fun close() { synchronized(lock) { if (!closed) { closed = true; reader.setOnImageAvailableListener(null,null); latest?.close(); latest = null; reader.close() } } }
}
