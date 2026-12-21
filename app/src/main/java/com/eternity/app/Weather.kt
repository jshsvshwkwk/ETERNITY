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
    val fireflyCount: Int = 20, val lightningRate: Float = .5f, val rainCount: Int = 65) {
    val any: Boolean get() = fireflies || lightning || rain
}
internal class WeatherController(private val prefs: SharedPreferences) {
    var options by mutableStateOf(WeatherOptions(prefs.getBoolean("fireflies_on", false), prefs.getBoolean("lightning_on", false), prefs.getBoolean("rain_on", false),
        prefs.getInt("firefly_count", 20).coerceIn(8, 36), prefs.getFloat("lightning_rate", .5f).coerceIn(0f, 1f), prefs.getInt("rain_count", 65).coerceIn(25, 100)))
        private set
    fun change(value: WeatherOptions, save: Boolean = true) { options = value; if (save) persist() }
    fun persist() { val o = options; prefs.edit().putBoolean("fireflies_on", o.fireflies).putBoolean("lightning_on", o.lightning).putBoolean("rain_on", o.rain)
        .putInt("firefly_count", o.fireflyCount).putFloat("lightning_rate", o.lightningRate).putInt("rain_count", o.rainCount).apply() }
}
internal val LocalWeather = staticCompositionLocalOf<WeatherController?> { null }

@Composable
internal fun WeatherSettings(controller: WeatherController) {
    val p = LocalPalette.current; val o = controller.options; val shape = RoundedCornerShape(18.dp)
    DisposableEffect(controller) { onDispose { controller.persist() } }
    Column(Modifier.fillMaxWidth().background(p.panel, shape).border(1.dp, p.border, shape).padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
        Text("Атмосферные частицы", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        WeatherSwitch("Светлячки", "Мерцание и посадка на кнопки", o.fireflies) { controller.change(controller.options.copy(fireflies = it)) }
        if (o.fireflies) WeatherSlider("Количество · ${o.fireflyCount}", o.fireflyCount.toFloat(), 8f..36f, { controller.change(controller.options.copy(fireflyCount = it.roundToInt()), false) }, controller::persist)
        HorizontalDivider(color = p.border)
        WeatherSwitch("Молнии", "Редкие разряды и подсветка кнопок", o.lightning) { controller.change(controller.options.copy(lightning = it)) }
        if (o.lightning) {
            WeatherSlider("Частота · ${(o.lightningRate * 100).roundToInt()}%", o.lightningRate, 0f..1f, { controller.change(controller.options.copy(lightningRate = it), false) }, controller::persist)
            Text("Содержит вспышки света. При чувствительности к ним оставь выключенным.", color = p.muted, fontSize = 11.sp)
        }
        HorizontalDivider(color = p.border)
        WeatherSwitch("Дождь", "Капли, мягкая дымка и лужи", o.rain) { controller.change(controller.options.copy(rain = it)) }
        if (o.rain) WeatherSlider("Количество · ${o.rainCount}", o.rainCount.toFloat(), 25f..100f, { controller.change(controller.options.copy(rainCount = it.roundToInt()), false) }, controller::persist)
    }
}
@Composable
private fun WeatherSwitch(title: String, subtitle: String, enabled: Boolean, change: (Boolean) -> Unit) {
    val p = LocalPalette.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) { Text(title, color = p.text, fontWeight = FontWeight.SemiBold, fontSize = 14.sp); Text(subtitle, color = p.muted, fontSize = 11.sp) }
        Switch(enabled, change)
    }
}
@Composable
private fun WeatherSlider(title: String, value: Float, range: ClosedFloatingPointRange<Float>, change: (Float) -> Unit, finish: () -> Unit) {
    Text(title, color = LocalPalette.current.muted, fontSize = 12.sp)
    Slider(value = value, onValueChange = change, valueRange = range, onValueChangeFinished = finish)
}
@Composable
internal fun WeatherOverlay(controller: WeatherController, snow: SnowController, modifier: Modifier = Modifier) {
    val options = controller.options
    if (!options.any) return
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val engine = remember { WeatherEngine() }
    val bottomInset = WindowInsets.navigationBars.getBottom(LocalDensity.current)
    val frame = remember { mutableLongStateOf(0L) }
    val origin = remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(lifecycle, engine) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var next = 0L
            while (true) withFrameNanos { now ->
                if (next == 0L || now + 500_000L >= next) {
                    frame.longValue = now
                    next = if (next == 0L || now - next > 33_333_334L) now + 16_666_667L else next + 16_666_667L
                }
            }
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
    private val puddles = FloatArray(5); private val ripple = FloatArray(5)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bolt = Path(); private val branches = Path()
    private val glow = RadialGradient(0f, 0f, 1f, intArrayOf(0xFFFFF3A0.toInt(), 0xAADDFF6B.toInt(), 0x33A9F75B, 0x00A9F75B), floatArrayOf(0f,.19f,.43f,1f), Shader.TileMode.CLAMP)
    private val mist = RadialGradient(0f, 0f, 1f, intArrayOf(0x5086B7E2, 0x2886B7E2, 0x0086B7E2), floatArrayOf(0f,.45f,1f), Shader.TileMode.CLAMP)
    private var w = 0f; private var h = 0f; private var d = 1f; private var last = 0L; private var time = 0f
    private var nextStrike = 2.5f; private var strikeAge = -1f; private var strikeToken: Any? = null
    private var nextLanding = 1.5f; private var hazeAge = -1f; private var nextHaze = 4f; private var hazeX = .4f; private var hazeY = .4f
    private var hadFireflies = false; private var hadRain = false; private var hadLightning = false
    private fun resetRain(i: Int, initial: Boolean = false) { rx[i] = random.nextFloat() * w; ry[i] = if (initial) random.nextFloat() * h else -random.nextFloat() * 65f * d; depth[i] = .45f + random.nextFloat() * .85f }
    private fun resetFireflies() {
        for (i in fx.indices) { fx[i] = random.nextFloat() * w; fy[i] = random.nextFloat() * h; phase[i] = random.nextFloat() * 6.28f; rest[i] = 0f; target[i] = null }
        nextLanding = time + 1.5f
    }
    private fun resetRain() { for (i in rx.indices) resetRain(i, true); puddles.fill(0f); ripple.fill(0f); hazeAge = -1f; nextHaze = time + 4f }
    fun draw(c: NativeCanvas, width: Float, height: Float, density: Float, now: Long, o: WeatherOptions, registry: LandingRegistry, origin: Offset) {
        if (width <= 0f || height <= 0f || density <= 0f) return
        if (w != width || h != height || d != density) {
            w = width; h = height; d = density; resetFireflies(); resetRain(); strikeAge = -1f; strikeToken = null; nextStrike = time + 2.5f
        }
        val dt = if (last == 0L || now <= last || now - last > 250_000_000L) 0f else ((now - last) / 1e9f).coerceAtMost(.05f)
        last = now; time += dt
        if (o.rain) { if (!hadRain) resetRain(); drawRain(c, dt, o.rainCount.coerceIn(25, 100)) }
        if (o.fireflies) { if (!hadFireflies) resetFireflies(); drawFireflies(c, dt, o.fireflyCount.coerceIn(8, 36), registry, origin) }
        if (o.lightning) {
            if (!hadLightning) { strikeAge = -1f; strikeToken = null; nextStrike = time + 2.5f }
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
            paint.shader = null; paint.color = 0xFFFFF5B0.toInt(); paint.alpha = (intensity * 230).toInt(); c.drawCircle(fx[i], fy[i], 1.2f * d, paint)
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
        if (strikeAge >= .85f) { strikeAge = -1f; strikeToken = null; nextStrike = time + 5f + (1f - rate.coerceIn(0f, 1f)) * 8f + random.nextFloat() * 3f; return }
        // One short pulse, followed by a low-contrast decay; never a full-screen flash.
        val alpha = if (strikeAge < .055f) strikeAge / .055f else (1f - (strikeAge - .055f) / .795f).coerceIn(0f, 1f).pow(2)
        paint.shader = null; paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
        paint.color = 0xFF66A7FF.toInt(); paint.alpha = (alpha * 45).toInt(); paint.strokeWidth = 9f * d; c.drawPath(bolt, paint)
        paint.color = 0xFFB7DCFF.toInt(); paint.alpha = (alpha * 145).toInt(); paint.strokeWidth = 2.4f * d; c.drawPath(bolt, paint)
        paint.color = 0xFFE6F4FF.toInt(); paint.alpha = (alpha * 210).toInt(); paint.strokeWidth = .85f * d; c.drawPath(bolt, paint); c.drawPath(branches, paint)
        val entry = find(registry, strikeToken)
        if (entry != null) {
            val r = entry.rect; val left = r.left - origin.x; val top = r.top - origin.y; val right = r.right - origin.x; val bottom = r.bottom - origin.y
            val pulse = (.72f + .28f * sin(strikeAge * 13f)) * alpha
            paint.color = 0xFF7FB9FF.toInt(); paint.alpha = (pulse * 38).toInt(); paint.style = Paint.Style.FILL
            c.drawRoundRect(left, top, right, bottom, 11f * d, 11f * d, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = 1.6f * d; paint.alpha = (pulse * 170).toInt(); c.drawRoundRect(left, top, right, bottom, 11f * d, 11f * d, paint)
        }
        paint.style = Paint.Style.FILL
    }
    private fun drawRain(c: NativeCanvas, dt: Float, count: Int) {
        paint.shader = null; paint.strokeCap = Paint.Cap.ROUND; paint.style = Paint.Style.STROKE
        for (i in 0 until count) {
            val z = depth[i]; rx[i] += 18f * z * d * dt; ry[i] += (240f + 150f * z) * d * dt
            if (rx[i] > w + 8f * d) rx[i] = -8f * d
            if (ry[i] >= h - 4f * d) {
                val index = (rx[i] / w * puddles.size).toInt().coerceIn(0, puddles.lastIndex)
                puddles[index] = (puddles[index] + .016f * z).coerceAtMost(1f); ripple[index] = 1f
                resetRain(i)
            }
            paint.color = 0xFFACD8FF.toInt(); paint.alpha = (45 + z * 70).toInt().coerceIn(0, 155); paint.strokeWidth = (.55f + z * .45f) * d
            c.drawLine(rx[i], ry[i], rx[i] - 1.5f * z * d, ry[i] - (8f + 12f * z) * d, paint)
        }
        for (i in puddles.indices) {
            puddles[i] = (puddles[i] - dt * .008f).coerceAtLeast(0f); ripple[i] = (ripple[i] - dt * 1.6f).coerceAtLeast(0f)
            val amount = puddles[i]; if (amount < .02f) continue
            val cx = w * (i + .5f) / puddles.size; val cy = h - 5f * d; val half = min(w / puddles.size * .44f, (7f + amount * 31f) * d); val tall = (1.5f + amount * 4f) * d
            paint.style = Paint.Style.FILL; paint.color = 0xFF73B8E5.toInt(); paint.alpha = (40 + amount * 55).toInt(); c.drawOval(cx - half, cy - tall, cx + half, cy + tall, paint)
            paint.style = Paint.Style.STROKE; paint.strokeWidth = .65f * d; paint.color = 0xFFB5E4FF.toInt(); paint.alpha = (ripple[i] * 125).toInt(); val r = half * (1f - ripple[i] * .7f)
            c.drawOval(cx - r, cy - tall * .55f, cx + r, cy + tall * .55f, paint)
        }
        if (hazeAge < 0f && time >= nextHaze) { hazeAge = 0f; hazeX = .15f + random.nextFloat() * .7f; hazeY = .2f + random.nextFloat() * .55f }
        if (hazeAge >= 0f) {
            hazeAge += dt
            if (hazeAge > 2.8f) { hazeAge = -1f; nextHaze = time + 4f + random.nextFloat() * 6f }
            else {
                val alpha = sin(hazeAge / 2.8f * PI).toFloat().coerceAtLeast(0f)
                // Soft wet-glass haze, not a costly backdrop blur/readback of the whole UI.
                paint.style = Paint.Style.FILL; paint.shader = mist; paint.alpha = (alpha * 160).toInt()
                c.save(); c.translate(w * hazeX, h * hazeY); c.scale(70f * d, 105f * d); c.drawCircle(0f, 0f, 1f, paint); c.restore(); paint.shader = null
            }
        }
        paint.style = Paint.Style.FILL
    }
}
