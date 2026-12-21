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
    init {
        reader.setOnImageAvailableListener({ r ->
            synchronized(lock) {
                if (!closed) {
                    // Release the previous frame before acquiring, keeping two slots available.
                    latest?.close(); latest = null
                    latest = try { r.acquireLatestImage() } catch (_: IllegalStateException) { null }
                    if (latest != null) { sequence++; received = SystemClock.elapsedRealtime() }
                }
            }
        },handler)
    }
    fun seq(): Long = synchronized(lock) { sequence }
    fun fresh(after: Long = -1): Boolean = synchronized(lock) { latest != null && sequence > after && SystemClock.elapsedRealtime()-received < 750 }
    private fun pixel(buf: ByteBuffer, stride: Int, step: Int, x: Int, y: Int): Int {
        val i = y*stride+x*step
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
        // Hash every RGB pixel, ignoring row padding. No full-screen conversion for OCR.
        var hash = -3750763034362895579L
        for (y in s.y until s.y2) for (x in s.x until s.x2) hash = (hash xor pixel(b,p.rowStride,p.pixelStride,x,y).toLong())*1099511628211L
        if (hash == previousHash) return@synchronized Crop(null,hash,sequence)
        val pixels = IntArray(w*h); var k = 0
        for (y in s.y until s.y2) for (x in s.x until s.x2) pixels[k++] = pixel(b,p.rowStride,p.pixelStride,x,y)
        Crop(Bitmap.createBitmap(pixels,w,h,Bitmap.Config.ARGB_8888),hash,sequence)
    }
    fun snapshot(): Bitmap? = synchronized(lock) {
        val image = latest ?: return@synchronized null
        if (SystemClock.elapsedRealtime()-received >= 750) return@synchronized null
        val p = image.planes[0]; val b = p.buffer
        val pixels = IntArray(width*height)
        var k = 0
        for (y in 0 until height) for (x in 0 until width) pixels[k++] = pixel(b,p.rowStride,p.pixelStride,x,y)
        Bitmap.createBitmap(pixels,width,height,Bitmap.Config.ARGB_8888)
    }
    override fun close() { synchronized(lock) { if (!closed) { closed = true; reader.setOnImageAvailableListener(null,null); latest?.close(); latest = null; reader.close() } } }
}
