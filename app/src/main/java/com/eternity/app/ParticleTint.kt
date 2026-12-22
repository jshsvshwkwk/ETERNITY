package com.eternity.app

import java.util.Locale
import kotlin.math.roundToInt

/** Shared RGB values for persistence, the editor, and the renderer. */
internal object ParticleTint {
    const val SNOW = -1
    val FIREFLY = 0xFFFFF3A0.toInt()
    val LIGHTNING = 0xFFB7DCFF.toInt()
    val RAIN = 0xFFACD8FF.toInt()

    fun opaque(color: Int): Int = color or 0xff000000.toInt()
    fun alpha(color: Int, alpha: Int): Int = (color and 0xffffff) or (alpha.coerceIn(0,255) shl 24)
    fun hex(color: Int): String = String.format(Locale.ROOT,"#%06X",color and 0xffffff)
    fun parse(value: String): Int? {
        val raw=value.trim().removePrefix("#")
        if(raw.length!=6||raw.any{it !in '0'..'9' && it !in 'a'..'f' && it !in 'A'..'F'})return null
        return opaque(raw.toInt(16))
    }
    fun mix(color: Int, target: Int, amount: Float): Int {
        val t=amount.coerceIn(0f,1f)
        fun channel(shift:Int):Int {
            val a=(color ushr shift) and 255; val b=(target ushr shift) and 255
            return (a+(b-a)*t).roundToInt().coerceIn(0,255)
        }
        return opaque((channel(16) shl 16) or (channel(8) shl 8) or channel(0))
    }
}

/** Constructed only when a configured color changes, never for individual particles. */
internal class WeatherTints(val firefly:Int,val lightning:Int,val rain:Int) {
    private fun light(c:Int,t:Float)=ParticleTint.mix(c,-1,t)
    private fun dark(c:Int,t:Float)=ParticleTint.mix(c,0,t)
    val fireflyCore=if(firefly==ParticleTint.FIREFLY)0xFFFFF5B0.toInt() else firefly
    val glowColors=if(firefly==ParticleTint.FIREFLY) intArrayOf(0xFFFFF3A0.toInt(),0xAADDFF6B.toInt(),0x33A9F75B,0x00A9F75B) else intArrayOf(firefly,ParticleTint.alpha(firefly,170),ParticleTint.alpha(firefly,51),ParticleTint.alpha(firefly,0))
    val boltGlow=if(lightning==ParticleTint.LIGHTNING)0xFF66A7FF.toInt() else lightning
    val boltBody=lightning
    val boltCore=if(lightning==ParticleTint.LIGHTNING)0xFFE6F4FF.toInt() else light(lightning,.40f)
    val boltLanding=if(lightning==ParticleTint.LIGHTNING)0xFF7FB9FF.toInt() else lightning
    val rainDrop=rain
    val rainPuddle=if(rain==ParticleTint.RAIN)0xFF73B8E5.toInt() else dark(rain,.20f)
    val rainRipple=if(rain==ParticleTint.RAIN)0xFFB5E4FF.toInt() else light(rain,.18f)
    val mistColors=if(rain==ParticleTint.RAIN)intArrayOf(0x5086B7E2,0x2886B7E2,0x0086B7E2) else intArrayOf(ParticleTint.alpha(rain,80),ParticleTint.alpha(rain,40),ParticleTint.alpha(rain,0))
}
