package com.eternity.app

import android.content.SharedPreferences
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.*
import kotlin.random.Random

internal data class WeatherOptions(val fireflies: Boolean = false, val lightning: Boolean = false, val rain: Boolean = false,
    val fireflyCount: Int = 20, val lightningRate: Float = .5f, val rainCount: Int = 65,
    val fireflyColor: Int = ParticleTint.FIREFLY, val lightningColor: Int = ParticleTint.LIGHTNING,
    val rainColor: Int = ParticleTint.RAIN) {
    val any: Boolean get() = fireflies || lightning || rain
}
internal class WeatherController(private val prefs: SharedPreferences) {
    var options by mutableStateOf(WeatherOptions(prefs.getBoolean("fireflies_on", false), prefs.getBoolean("lightning_on", false), prefs.getBoolean("rain_on", false),
        prefs.getInt("firefly_count", 20).coerceIn(8, 36), prefs.getFloat("lightning_rate", .5f).coerceIn(0f, 1f), prefs.getInt("rain_count", 65).coerceIn(25, 100),
        ParticleTint.opaque(prefs.getInt("firefly_color",ParticleTint.FIREFLY)),
        ParticleTint.opaque(prefs.getInt("lightning_color",ParticleTint.LIGHTNING)),
        ParticleTint.opaque(prefs.getInt("rain_color",ParticleTint.RAIN))))
        private set
    fun change(value: WeatherOptions, save: Boolean = true) { options = value; if (save) persist() }
    fun persist() { val o = options; prefs.edit().putBoolean("fireflies_on", o.fireflies).putBoolean("lightning_on", o.lightning).putBoolean("rain_on", o.rain)
        .putInt("firefly_count", o.fireflyCount).putFloat("lightning_rate", o.lightningRate).putInt("rain_count", o.rainCount).putInt("firefly_color",o.fireflyColor)
        .putInt("lightning_color",o.lightningColor).putInt("rain_color",o.rainColor).apply() }
}
internal val LocalWeather = staticCompositionLocalOf<WeatherController?> { null }

@Composable
internal fun WeatherOverlay(controller: WeatherController, snow: SnowController, modifier: Modifier = Modifier) {
    val options = controller.options
    if (!options.any || snow.previewVisible) return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val engine = remember { WeatherEngine() }
    val bottomInset = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    val frame = remember { mutableLongStateOf(0L) }
    val origin = remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(lifecycle, engine) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) withFrameNanos { now -> frame.longValue = now }
        }
    }
    Canvas(modifier.graphicsLayer().onGloballyPositioned { origin.value = it.positionInRoot() }) {
        val now = frame.longValue; val offset = origin.value
        drawIntoCanvas { engine.draw(it.nativeCanvas, size.width, (size.height - bottomInset).coerceAtLeast(1f), density, now, options, snow.registry, offset) }
    }
}

/** Fixed pools, one draw node for all three new effects, no per-particle Compose state. */
internal class WeatherEngine(private val random: Random = Random.Default) {
    private val fx = FloatArray(36); private val fy = FloatArray(36); private val phase = FloatArray(36)
    private val rest = FloatArray(36); private val target = arrayOfNulls<Any>(36)
    private val rx = FloatArray(100); private val ry = FloatArray(100); private val depth = FloatArray(100)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bolt = Path(); private val branches = Path()
    private var tints=WeatherTints(ParticleTint.FIREFLY,ParticleTint.LIGHTNING,ParticleTint.RAIN)
    private val glowStops=floatArrayOf(0f,.19f,.43f,1f)
    private var glow=RadialGradient(0f,0f,1f,tints.glowColors,glowStops,Shader.TileMode.CLAMP)
    private fun updateTints(o:WeatherOptions) {
        val fireflyChanged=tints.firefly!=o.fireflyColor
        val rainChanged=tints.rain!=o.rainColor
        if(!fireflyChanged&&!rainChanged&&tints.lightning==o.lightningColor)return
        tints=WeatherTints(o.fireflyColor,o.lightningColor,o.rainColor)
        if(fireflyChanged)glow=RadialGradient(0f,0f,1f,tints.glowColors,glowStops,Shader.TileMode.CLAMP)
    }
    private var w = 0f; private var h = 0f; private var d = 1f; private var last = 0L; private var time = 0f
    private var nextStrike = 2.5f; private var strikeAge = -1f; private var strikeToken: Any? = null
    private var nextLanding = 1.5f
    private var lastRate = -1f
    private var hadFireflies = false; private var hadRain = false; private var hadLightning = false
    private fun resetRain(i: Int, initial: Boolean = false) { rx[i] = random.nextFloat() * w; ry[i] = if (initial) random.nextFloat() * h else -random.nextFloat() * 65f * d; depth[i] = .45f + random.nextFloat() * .85f }
    private fun resetFireflies() {
        for (i in fx.indices) { fx[i] = random.nextFloat() * w; fy[i] = random.nextFloat() * h; phase[i] = random.nextFloat() * 6.28f; rest[i] = 0f; target[i] = null }
        nextLanding = time + 1.5f
    }
    private fun resetRain() { for (i in rx.indices) resetRain(i, true) }
    fun draw(c: NativeCanvas, width: Float, height: Float, density: Float, now: Long, o: WeatherOptions, registry: LandingRegistry, origin: Offset) {
        if (width <= 0f || height <= 0f || density <= 0f) return
        updateTints(o)
        if (w != width || h != height || d != density) {
            w = width; h = height; d = density; resetFireflies(); resetRain(); strikeAge = -1f; strikeToken = null; nextStrike = time + 2.5f
        }
        val dt = if (last == 0L || now <= last || now - last > 250_000_000L) 0f else ((now - last) / 1e9f).coerceAtMost(.05f)
        last = now; time += dt
        if (o.rain) { if (!hadRain) resetRain(); drawRain(c, dt, o.rainCount.coerceIn(25, 100)) }
        if (o.fireflies) { if (!hadFireflies) resetFireflies(); drawFireflies(c, dt, o.fireflyCount.coerceIn(8, 36), registry, origin) }
        if (o.lightning) {
            if (!hadLightning) { strikeAge = -1f; strikeToken = null; nextStrike = time + .35f }
            if(lastRate!=o.lightningRate){nextStrike=min(nextStrike,time+VisualMotion.lightningGap(o.lightningRate,0f));lastRate=o.lightningRate}
            drawLightning(c, dt, o.lightningRate, registry, origin)
        } else { strikeAge = -1f; strikeToken = null }
        hadRain = o.rain; hadFireflies = o.fireflies; hadLightning = o.lightning
    }
    private fun find(registry: LandingRegistry, token: Any?): LandingRegistry.Landing? {
        if (token == null) return null
        for (entry in registry.snapshot) if (entry.token === token) return entry
        return null
    }
    private fun choose(registry: LandingRegistry, origin: Offset): LandingRegistry.Landing? {
        val entries = registry.snapshot
        if (entries.isEmpty()) return null
        val start = random.nextInt(entries.size)
        for (i in entries.indices) {
            val entry = entries[(start + i) % entries.size]; val r = entry.rect
            if (r.left - origin.x >= 0f && r.right - origin.x <= w && r.top - origin.y > 16f * d && r.bottom - origin.y <= h) return entry
        }
        return null
    }
    private fun drawFireflies(c: NativeCanvas, dt: Float, count: Int, registry: LandingRegistry, origin: Offset) {
        if (time >= nextLanding) {
            nextLanding = time + 1.8f + random.nextFloat() * 2f
            val i = random.nextInt(count)
            if (target[i] == null) { target[i] = choose(registry, origin)?.token; rest[i] = 0f }
        }
        paint.style = Paint.Style.FILL
        for (i in 0 until count) {
            val entry = find(registry, target[i])
            if (entry == null) { target[i] = null; rest[i] = 0f }
            if (entry != null) {
                val r = entry.rect; val tx = r.left - origin.x + r.width * (.3f + (i % 5) * .1f); val ty = r.top - origin.y - 2f * d
                val dx = tx - fx[i]; val dy = ty - fy[i]; val dist = sqrt(dx * dx + dy * dy)
                if (dist < 4f * d || rest[i] > 0f) {
                    fx[i] = tx; fy[i] = ty; rest[i] += dt
                    if (rest[i] > 2.5f + (i % 3)) { target[i] = null; rest[i] = 0f }
                } else {
                    val step = min(dist, 105f * d * dt); fx[i] += dx / dist * step; fy[i] += dy / dist * step
                }
            } else {
                fx[i] += sin(time * .65f + phase[i]) * (19f + i % 7) * d * dt
                fy[i] += cos(time * .48f + phase[i] * 1.7f) * 21f * d * dt
                if (fx[i] < -12f * d) fx[i] = w + 12f * d else if (fx[i] > w + 12f * d) fx[i] = -12f * d
                if (fy[i] < -12f * d) fy[i] = h + 12f * d else if (fy[i] > h + 12f * d) fy[i] = -12f * d
            }
            val intensity = .3f + .7f * (.5f + .5f * sin(time * (1.1f + i % 4 * .2f) + phase[i]))
            val radius = (7f + i % 4 * 1.2f) * d
            paint.shader = glow; paint.alpha = (intensity * 210).toInt()
            c.save(); c.translate(fx[i], fy[i]); c.scale(radius, radius); c.drawCircle(0f, 0f, 1f, paint); c.restore()
            paint.shader = null; paint.color = tints.fireflyCore; paint.alpha = (intensity * 230).toInt(); c.drawCircle(fx[i], fy[i], 1.2f * d, paint)
        }
    }
    private fun startStrike(registry: LandingRegistry, origin: Offset) {
        val entry = choose(registry, origin); strikeToken = entry?.token
        val ex = entry?.rect?.let { (it.left + it.right) * .5f - origin.x } ?: w * (.2f + random.nextFloat() * .6f)
        val ey = entry?.rect?.let { it.top - origin.y } ?: h * (.35f + random.nextFloat() * .45f)
        val sx = (ex + (random.nextFloat() - .5f) * w * .5f).coerceIn(0f, w)
        bolt.rewind(); branches.rewind(); bolt.moveTo(sx, 0f)
        val segments = 10
        for (i in 1..segments) {
            val t = i.toFloat() / segments
            val x = if (i == segments) ex else (sx + (ex - sx) * t + (random.nextFloat() - .5f) * 45f * d).coerceIn(0f, w)
            val y = ey * t; bolt.lineTo(x, y)
            if (i in 2..7 && i % 2 == 0) {
                val sign = if (random.nextBoolean()) 1f else -1f
                branches.moveTo(x, y)
                var bx = x; var by = y
                for (j in 0..2) { bx = (bx + sign * (10f + random.nextFloat() * 16f) * d).coerceIn(0f, w); by += (7f + random.nextFloat() * 13f) * d; branches.lineTo(bx, by) }
            }
        }
        strikeAge = 0f
    }
    private fun drawLightning(c: NativeCanvas, dt: Float, rate: Float, registry: LandingRegistry, origin: Offset) {
        if (strikeAge < 0f && time >= nextStrike) startStrike(registry, origin)
        if (strikeAge < 0f) return
        strikeAge += dt
        if (strikeAge >= .85f) { strikeAge = -1f; strikeToken = null; nextStrike = time + VisualMotion.lightningGap(rate,random.nextFloat()); return }
        // One short pulse, followed by a low-contrast decay; never a full-screen flash.
        val alpha = if (strikeAge < .055f) strikeAge / .055f else (1f - (strikeAge - .055f) / .795f).coerceIn(0f, 1f).pow(2)
        paint.shader = null; paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
        paint.color = tints.boltGlow; paint.alpha = (alpha * 45).toInt(); paint.strokeWidth = 9f * d; c.drawPath(bolt, paint)
        paint.color = tints.boltBody; paint.alpha = (alpha * 145).toInt(); paint.strokeWidth = 2.4f * d; c.drawPath(bolt, paint)
        paint.color = tints.boltCore; paint.alpha = (alpha * 210).toInt(); paint.strokeWidth = .85f * d; c.drawPath(bolt, paint); c.drawPath(branches, paint)
        val entry = find(registry, strikeToken)
        if (entry != null) {
            val r = entry.rect; val left = r.left - origin.x; val top = r.top - origin.y; val right = r.right - origin.x; val bottom = r.bottom - origin.y
            val pulse = (.72f + .28f * sin(strikeAge * 13f)) * alpha
            paint.color = tints.boltLanding; paint.alpha = (pulse * 38).toInt(); paint.style = Paint.Style.FILL
            c.drawRoundRect(left, top, right, bottom, 11f * d, 11f * d, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.6f * d; paint.alpha = (pulse * 170).toInt(); c.drawRoundRect(left, top, right, bottom, 11f * d, 11f * d, paint)
        }
        paint.style = Paint.Style.FILL
    }
    private fun drawRain(c: NativeCanvas, dt: Float, count: Int) {
        // Fine diagonal rain, with a translucent tapered tail and a bright short tip.
        // Drops leave the bottom of the viewport: no puddles, haze or accumulation.
        paint.shader=null; paint.style=Paint.Style.STROKE; paint.strokeCap=Paint.Cap.ROUND
        val wind=38f*d
        for(i in 0 until count){
            val z=depth[i]
            val speed=(200f+210f*z)*d
            rx[i]+=wind*z*dt; ry[i]+=speed*dt
            if(ry[i]>h+18f*d)resetRain(i)
            if(rx[i]>w+12f*d)rx[i]=-12f*d
            val x=rx[i];val y=ry[i];val len=(9f+15f*z)*d
            val lean=len*wind*z/speed
            paint.color=tints.rainDrop
            paint.alpha=(20f+24f*z).toInt();paint.strokeWidth=(.65f+.35f*z)*d
            c.drawLine(x-lean,y-len,x-lean*.40f,y-len*.40f,paint)
            paint.alpha=(55f+52f*z).toInt();paint.strokeWidth=(.55f+.40f*z)*d
            c.drawLine(x-lean*.40f,y-len*.40f,x,y,paint)
        }
        paint.style=Paint.Style.FILL
    }
}
