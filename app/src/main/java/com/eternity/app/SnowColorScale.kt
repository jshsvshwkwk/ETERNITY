package com.eternity.app

import kotlin.math.roundToInt

/** Continuous opaque RGB scale. Its equally spaced stops also define the visible slider track. */
internal object SnowColorScale {
    val anchors = intArrayOf(
        0xFFFFFF, 0xFFB5B5, 0xFF3030, 0xFF8C00, 0xFFD700,
        0xFFFF00, 0xA8EF45, 0x18C75B, 0x008B72, 0x00E5FF,
        0x78C8FF, 0x245BFF, 0x5135BF, 0xA34FFF, 0xE642D6,
        0xFF9ACD, 0xB67A50, 0x888888, 0x000000
    ).map { it or 0xFF000000.toInt() }

    private fun channel(color: Int, shift: Int): Int = (color ushr shift) and 255

    fun colorAt(position: Float): Int {
        val scaled = position.coerceIn(0f, 1f) * (anchors.size - 1)
        val i = scaled.toInt().coerceAtMost(anchors.lastIndex - 1)
        val t = scaled - i
        val a = anchors[i]; val b = anchors[i + 1]
        fun mix(shift: Int): Int = (channel(a, shift) + (channel(b, shift) - channel(a, shift)) * t).roundToInt()
        return 0xFF000000.toInt() or (mix(16) shl 16) or (mix(8) shl 8) or mix(0)
    }

    /** Project a previously saved arbitrary HEX color onto the closest point of the scale. */
    fun positionOf(color: Int): Float {
        var best = Float.POSITIVE_INFINITY
        var result = 0f
        for (i in 0 until anchors.lastIndex) {
            val a = anchors[i]; val b = anchors[i + 1]
            val dr = (channel(b, 16) - channel(a, 16)).toFloat()
            val dg = (channel(b, 8) - channel(a, 8)).toFloat()
            val db = (channel(b, 0) - channel(a, 0)).toFloat()
            val r = (channel(color, 16) - channel(a, 16)).toFloat()
            val g = (channel(color, 8) - channel(a, 8)).toFloat()
            val blue = (channel(color, 0) - channel(a, 0)).toFloat()
            val t = ((r * dr + g * dg + blue * db) / (dr * dr + dg * dg + db * db)).coerceIn(0f, 1f)
            val er = r - t * dr; val eg = g - t * dg; val eb = blue - t * db
            val error = er * er + eg * eg + eb * eb
            if (error < best) { best = error; result = (i + t) / anchors.lastIndex }
        }
        return result
    }
}
