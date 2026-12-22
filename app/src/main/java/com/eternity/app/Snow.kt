package com.eternity.app

import android.content.SharedPreferences
import android.graphics.Canvas as NativeCanvas
import android.graphics.Paint
import android.graphics.Path
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.*
import kotlin.random.Random

private const val MAX_FLAKES = 160
private const val FRAME_NS = 16_666_667L

internal data class SnowOptions(
    val enabled: Boolean = false,
    val storm: Boolean = false,
    val piles: Boolean = false,
    val color: Int = -1,
    val radius: Float = 3f,
    val count: Int = 70,
    val speed: Float = 1f
)

internal class SnowController(private val prefs: SharedPreferences) {
    var options by mutableStateOf(SnowOptions(
        prefs.getBoolean("snow_on", false), prefs.getBoolean("snow_wind", false),
        prefs.getBoolean("snow_piles", false), prefs.getInt("snow_color", -1),
        prefs.getFloat("snow_size", 3f).coerceIn(1.5f, 6f),
        prefs.getFloat("snow_count", 70f).roundToInt().coerceIn(20, MAX_FLAKES),
        prefs.getFloat("snow_speed", 1f).coerceIn(.4f, 2.5f)
    ))
        private set
    var previewVisible by mutableStateOf(false)
    internal val registry = LandingRegistry()
    fun change(value: SnowOptions, save: Boolean = true) {
        options = value
        if (save) persist()
    }
    fun persist() {
        val o = options
        prefs.edit().putBoolean("snow_on", o.enabled).putBoolean("snow_wind", o.storm)
            .putBoolean("snow_piles", o.piles).putInt("snow_color", o.color)
            .putFloat("snow_size", o.radius).putFloat("snow_count", o.count.toFloat()).putFloat("snow_speed", o.speed).apply()
    }
}

internal val LocalSnowController = staticCompositionLocalOf<SnowController?> { null }

internal class LandingRegistry {
    internal data class Landing(val token: Any, val rect: Rect, val navigation: Boolean, val snowEligible: Boolean)
    private val entries = LinkedHashMap<Any, Landing>()
    private var activeNavigationKey: String? = null

    var revision = 0L
        private set
    var snapshot: Array<Landing> = emptyArray()
        private set
    fun selectNavigation(key: String?) {
        if (activeNavigationKey == key) return
        activeNavigationKey = key
        if (entries.entries.removeAll { it.value.navigation }) refresh()
    }
    fun update(token: Any, key: String, rect: Rect) {
        val navigation = key.startsWith("nav-")
        // Ignore a delayed layout callback from a tab that has already closed.
        if (navigation && key != activeNavigationKey) return
        val snowEligible = navigation || (key.hashCode() and Int.MAX_VALUE) % 100 < 72
        if (rect.width < 12f || rect.height < 12f) { remove(token); return }
        // The active navigation cell is always eligible, never randomly skipped.
        // Remove the previous cell even if its disposal callback has not run yet.
        val removed = navigation && entries.entries.removeAll { it.key !== token && it.value.navigation }
        val next = Landing(token, rect, navigation, snowEligible)
        if (!removed && entries[token] == next) return
        entries[token] = next
        refresh()
    }
    fun remove(token: Any) { if (entries.remove(token) != null) refresh() }
    private fun refresh() {
        // Keep the active tab within the engine's bounded landing budget.
        snapshot = entries.values.sortedByDescending { it.navigation }.toTypedArray()
        revision++
    }
}

@Composable
internal fun Modifier.snowLanding(key: String, active: Boolean = true): Modifier {
    val controller = LocalSnowController.current ?: return this
    // No geometry callbacks at all when accumulation is disabled or this tab is inactive.
    val weather = LocalWeather.current
    val enabled by remember(controller, weather) { derivedStateOf {
        controller.options.let { it.enabled && it.piles } || weather?.options?.let { it.fireflies || it.lightning } == true
    } }
    if (!enabled || !active) return this
    val token = remember(key) { Any() }
    DisposableEffect(controller, token) {
        onDispose { controller.registry.remove(token) }
    }
    return this.onGloballyPositioned { controller.registry.update(token, key, it.boundsInRoot()) }
}

@Composable
internal fun GlobalSnowOverlay(controller: SnowController, modifier: Modifier = Modifier) {
    val options = controller.options
    if (options.enabled && !controller.previewVisible) {
        SnowCanvas(options, controller.registry, false, modifier)
    }
}

@Composable
private fun SnowCanvas(options: SnowOptions, registry: LandingRegistry?, preview: Boolean,
                       modifier: Modifier = Modifier, particlesOnly: Boolean = false) {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val engine = remember(preview, particlesOnly) { SnowEngine(preview, particlesOnly) }
    val origin = remember { mutableStateOf(Offset.Zero) }
    val frame = remember { mutableLongStateOf(0L) }
    LaunchedEffect(lifecycle, engine) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var next = 0L
            while (true) {
                withFrameNanos { now ->
                    if (next == 0L || now + 500_000L >= next) {
                        frame.longValue = now
                        next = if (next == 0L || now - next > FRAME_NS * 2) now + FRAME_NS else next + FRAME_NS
                    }
                }
            }
        }
    }
    Canvas(modifier.graphicsLayer().onGloballyPositioned { origin.value = it.positionInRoot() }) {
        // Only this draw node is invalidated on a frame; no UI recomposition or layout.
        val now = frame.longValue
        val offset = origin.value
        drawIntoCanvas { canvas ->
            engine.draw(canvas.nativeCanvas, size.width, size.height, density, now, options, registry, offset)
        }
    }
}

@Composable
internal fun SnowSettingsPanel(controller: SnowController, panel: Color, panel2: Color,
                               text: Color, muted: Color, accent: Color, border: Color, particlesOnly: Boolean = false) {
    val o = controller.options
    DisposableEffect(controller) { onDispose { controller.persist() } }
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().clip(shape).background(panel).border(1.dp, border, shape).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (particlesOnly) "Частицы" else "Частицы снега", color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            Switch(checked = o.enabled, onCheckedChange = { controller.change(controller.options.copy(enabled = it)) })
        }
        if(!particlesOnly){
        var previewOpen by remember { mutableStateOf(o.enabled) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Предпросмотр", color = muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
            TextButton(onClick = { previewOpen = !previewOpen }) {
                Text(if (previewOpen) "Скрыть" else "Показать", color = accent)
            }
        }
        if (previewOpen) SnowPreview(controller, panel2, text, border, particlesOnly)
        }
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(panel2).padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (if (particlesOnly) listOf("Спокойно", "Ветер") else listOf("Снежок", "Метель")).forEachIndexed { index, name ->
                val selected = o.storm == (index == 1)
                Box(Modifier.weight(1f).clip(RoundedCornerShape(9.dp))
                    .background(if (selected) accent.copy(alpha = .24f) else Color.Transparent)
                    .clickable { controller.change(controller.options.copy(storm = index == 1)) }.padding(11.dp),
                    contentAlignment = Alignment.Center) {
                    Text(name, color = if (selected) text else muted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        SnowColorSlider(controller, text, muted, border)
        SnowSlider("Размер", "${(o.radius * 10).roundToInt() / 10f} dp", o.radius, 1.5f..6f, text, accent,
            { controller.change(controller.options.copy(radius = it), false) }, controller::persist)
        SnowSlider(if(particlesOnly) "Плотность" else "Количество", o.count.toString(), o.count.toFloat(), 20f..MAX_FLAKES.toFloat(), text, accent,
            { controller.change(controller.options.copy(count = it.roundToInt()), false) }, controller::persist)
        SnowSlider("Скорость", "${(o.speed * 100).roundToInt()}%", o.speed, .4f..2.5f, text, accent,
            { controller.change(controller.options.copy(speed = it), false) }, controller::persist)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(if (particlesOnly) "Накопление" else "Кучки", color = text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Switch(checked = o.piles, onCheckedChange = { controller.change(controller.options.copy(piles = it)) })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SnowColorSlider(controller: SnowController, text: Color, muted: Color, border: Color) {
    // Existing saved colors remain unchanged until the user moves the slider.
    var position by remember(controller) { mutableFloatStateOf(SnowColorScale.positionOf(controller.options.color)) }
    val gradient = remember { Brush.horizontalGradient(SnowColorScale.anchors.map { Color(it) }) }
    val trackShape = RoundedCornerShape(8.dp)
    Column {
        Text("Цвет", color = text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        Slider(value = position, onValueChange = { value ->
            position = value
            controller.change(controller.options.copy(color = SnowColorScale.colorAt(value)), save = false)
        }, modifier = Modifier.fillMaxWidth(), onValueChangeFinished = controller::persist,
            thumb = {
                Box(Modifier.size(24.dp).background(Color(controller.options.color), CircleShape)
                    .border(3.dp, Color.White, CircleShape).border(1.dp, Color.Black, CircleShape))
            }, track = {
                Box(Modifier.fillMaxWidth().height(12.dp).clip(trackShape).background(gradient)
                    .border(1.dp, border, trackShape))
            })
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Белый", color = muted, fontSize = 11.sp)
            Text("Чёрный", color = muted, fontSize = 11.sp)
        }
    }
}

@Composable
private fun SnowSlider(label: String, valueLabel: String, value: Float, range: ClosedFloatingPointRange<Float>,
                       text: Color, accent: Color, change: (Float) -> Unit, finish: () -> Unit) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = text, fontSize = 13.sp, modifier = Modifier.weight(1f))
            Text(valueLabel, color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(value = value, onValueChange = change, valueRange = range, onValueChangeFinished = finish)
    }
}

@Composable
private fun SnowPreview(controller: SnowController, bg: Color, text: Color, border: Color, particlesOnly: Boolean = false) {
    var visible by remember { mutableStateOf(false) }
    DisposableEffect(controller, visible) {
        if (visible) controller.previewVisible = true
        onDispose { if (visible) controller.previewVisible = false }
    }
    BoxWithConstraints(Modifier.fillMaxWidth().height(152.dp).clip(RoundedCornerShape(12.dp)).background(bg)
        .border(1.dp, border, RoundedCornerShape(12.dp)).onGloballyPositioned {
            val rect = it.boundsInRoot()
            visible = rect.height > 8f && rect.width > 8f
        }) {
        val buttonWidth = maxWidth * .42f
        val buttonHeight = maxHeight * .20f
        Box(Modifier.offset(x = maxWidth * .08f, y = maxHeight * .42f).size(buttonWidth, buttonHeight)
            .clip(RoundedCornerShape(8.dp)).background(border.copy(alpha = .35f)))
        Box(Modifier.offset(x = maxWidth * .52f, y = maxHeight * .65f).size(buttonWidth, buttonHeight)
            .clip(RoundedCornerShape(8.dp)).background(border.copy(alpha = .35f)))
        Text("ETERNITY", color = text.copy(alpha = .65f), fontSize = 12.sp, fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 12.dp))
        if (visible) SnowCanvas(controller.options, null, true, Modifier.matchParentSize(), particlesOnly)
    }
}

/** Fixed-size particle pool; no allocations in the steady-state frame loop. */
internal class SnowEngine(private val preview: Boolean, private val particlesOnly: Boolean = false) {
    private val random = Random(if (preview) 1471 else Random.nextInt())
    private val x = FloatArray(MAX_FLAKES)
    private val y = FloatArray(MAX_FLAKES)
    private val depth = FloatArray(MAX_FLAKES)
    private val drift = FloatArray(MAX_FLAKES)
    private val phase = FloatArray(MAX_FLAKES)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val pilePath = Path()
    private val flakePath = Path().apply {
        for (i in 0 until 6) {
            val a = i * PI / 3.0
            val dx = cos(a).toFloat(); val dy = sin(a).toFloat()
            moveTo(0f, 0f); lineTo(dx, dy)
            for (side in -1..1 step 2) {
                val b = a + side * 2.35
                moveTo(dx * .72f, dy * .72f)
                lineTo(dx * .72f + cos(b).toFloat() * .34f, dy * .72f + sin(b).toFloat() * .34f)
            }
        }
    }
    private class Pile(val id: Any, var left: Float, var right: Float, var top: Float) {
        var amount = 0f
        var wind = 0f
        var center = .5f
    }
    private val piles = ArrayList<Pile>(16)
    private val floorIds = arrayOf(Any(), Any(), Any())
    private val previewIds = arrayOf(Any(), Any())
    private var width = 0f
    private var height = 0f
    private var density = 1f
    private var lastFrame = 0L
    private var revision = -1L
    private var oldOrigin = Offset.Zero
    private var hadPiles = false
    private var time = 0f
    private var nextFly = 3.5f
    private var flyAge = -1f
    private var flyY = .25f
    private var flyAngle = 0f
    private fun reset(i: Int, initial: Boolean = false) {
        x[i] = random.nextFloat() * width
        y[i] = if (initial) random.nextFloat() * height else -random.nextFloat() * 32f * density - 4f * density
        depth[i] = .45f + random.nextFloat() * .95f
        drift[i] = (random.nextFloat() - .5f) * 2f
        phase[i] = random.nextFloat() * 6.28f
    }
    private fun syncPiles(registry: LandingRegistry?, origin: Offset) {
        val old = piles.toList()
        piles.clear()
        fun add(id: Any, l: Float, r: Float, t: Float) {
            val left = l.coerceIn(0f, width); val right = r.coerceIn(0f, width)
            if (right - left < density * 15 || t < 0f || t > height) return
            val p = old.firstOrNull { it.id === id } ?: Pile(id, left, right, t).also { it.center = .25f + random.nextFloat() * .5f }
            p.left = left; p.right = right; p.top = t
            piles.add(p)
        }
        for (i in 0..2) add(floorIds[i], width * i / 3f, width * (i + 1) / 3f, height - 1f)
        if (preview) {
            add(previewIds[0], width * .08f, width * .50f, height * .42f)
            add(previewIds[1], width * .52f, width * .94f, height * .65f)
        } else if (registry != null) {
            for (a in registry.snapshot) {
                if (!a.snowEligible) continue
                if (piles.size >= 15) break
                add(a.token, a.rect.left - origin.x, a.rect.right - origin.x, a.rect.top - origin.y)
            }
        }
    }
    fun draw(canvas: NativeCanvas, w: Float, h: Float, d: Float, now: Long, o: SnowOptions,
             registry: LandingRegistry?, origin: Offset) {
        if (w <= 0f || h <= 0f) return
        val resized = w != width || h != height || d != density
        if (resized) {
            width = w; height = h; density = d
            for (i in 0 until MAX_FLAKES) reset(i, true)
            piles.clear()
        }
        if (o.piles && (resized || !hadPiles || revision != (registry?.revision ?: 0L) || oldOrigin != origin)) {
            syncPiles(registry, origin)
            revision = registry?.revision ?: 0L
            oldOrigin = origin
        } else if (!o.piles && hadPiles) piles.clear()
        hadPiles = o.piles
        val dt = if (lastFrame == 0L || now <= lastFrame || now - lastFrame > 250_000_000L) 0f else ((now - lastFrame) / 1e9f).coerceAtMost(.05f)
        lastFrame = now
        time += dt
        val count = if (preview) (o.count * .52f).roundToInt().coerceIn(8, 70) else o.count.coerceIn(12, MAX_FLAKES)
        val gust = if (o.storm) 1f + .27f * sin(time * 1.7f) else 0f
        paint.color = o.color
        paint.style = Paint.Style.FILL
        for (i in 0 until count) {
            val z = depth[i]
            val r = o.radius * density * z
            val oldY = y[i]
            val vy = (if (o.storm) 76f else 36f) * z * o.speed * density
            val vx = ((if (o.storm) 48f * gust else 0f) + drift[i] * 6f + sin(time * 1.1f + phase[i]) * 5f) * density * o.speed
            x[i] += vx * dt; y[i] += vy * dt
            if (x[i] > width + r) x[i] = -r
            if (x[i] < -r) x[i] = width + r
            var landed = false
            if (o.piles && dt > 0f) {
                for (j in piles.indices) {
                    val p = piles[j]
                    if (p.wind <= 0f && oldY < p.top && y[i] >= p.top && x[i] >= p.left && x[i] <= p.right) {
                        // Some flakes settle; others continue past the button.
                        if (j < 3 || (i + j) % 3 != 0) {
                            p.amount += .45f * z * (o.radius / 2.2f).coerceIn(.5f, 2f)
                            landed = true; break
                        }
                    }
                }
            }
            if (landed || y[i] > height + r) reset(i)
            paint.alpha = (85 + z * 112).toInt().coerceIn(0, 235)
            // Cached normalized snowflake path: the moving particles use true six-arm crystals.
            canvas.save();canvas.translate(x[i],y[i]);canvas.rotate(phase[i]*57.3f+time*(if(i%2==0)12f else -9f)*o.speed);canvas.scale(r,r)
            paint.style=Paint.Style.STROKE;paint.strokeCap=Paint.Cap.ROUND;paint.strokeJoin=Paint.Join.ROUND;paint.strokeWidth=.20f
            canvas.drawPath(flakePath,paint);canvas.restore();paint.style=Paint.Style.FILL
        }
        if (o.piles) {
            for (j in piles.indices) {
                val p = piles[j]
                val threshold = if (j < 3) 18f else 12f
                if (p.wind <= 0f && p.amount >= threshold) p.wind = .001f
                if (p.wind > 0f) {
                    p.wind += dt * (if (o.storm) 1.05f else .65f)
                    if (p.wind >= 1f) { p.wind = 0f; p.amount = 0f; p.center = .25f + random.nextFloat() * .5f }
                }
                if (p.amount <= .05f) continue
                val progress = (p.amount / threshold).coerceIn(0f, 1f)
                val span = (p.right - p.left)
                val half = min(span * .36f, (8f + progress * 24f) * density)
                val cx = (p.left + span * p.center).coerceIn(p.left + half, p.right - half)
                val shift = p.wind * 23f * density
                val mound = (1.5f + progress * (if (j < 3) 10f else 6f)) * density * (1f - p.wind)
                paint.alpha = (215f * (1f - p.wind)).toInt().coerceIn(0, 255)
                pilePath.rewind()
                pilePath.moveTo(cx - half + shift, p.top)
                pilePath.quadTo(cx - half * .55f + shift, p.top - mound * .7f, cx + shift, p.top - mound)
                pilePath.quadTo(cx + half * .55f + shift, p.top - mound * .9f, cx + half + shift, p.top)
                pilePath.close()
                canvas.drawPath(pilePath, paint)
                if (p.wind > 0f) {
                    for (k in 0..5) {
                        val travel = p.wind * (24f + k * 8f) * density
                        val px = cx + travel + (k - 2) * 4f * density
                        val py = p.top - (2f + k * .8f) * density - sin(p.wind * PI).toFloat() * (8f + k * 2f) * density
                        canvas.drawCircle(px, py, (1.1f - k * .08f) * density, paint)
                    }
                }
            }
        }
        if (o.storm && !particlesOnly) {
            if (flyAge < 0f && time >= nextFly) {
                flyAge = 0f; flyY = .13f + random.nextFloat() * .48f; flyAngle = random.nextFloat() * 360f
            }
            if (flyAge >= 0f) {
                flyAge += dt * o.speed
                val t = flyAge / 1.75f
                if (t >= 1f) { flyAge = -1f; nextFly = time + 5f + random.nextFloat() * 7f }
                else {
                    val r = (if (preview) 13f else 28f) * density * (.8f + o.radius * .09f)
                    val px = -r * 2 + (width + r * 4) * t
                    val py = height * (flyY + t * .24f)
                    val opacity = (sin(t * PI).toFloat() * 180).toInt().coerceIn(0, 180)
                    canvas.save(); canvas.translate(px, py); canvas.rotate(flyAngle + t * 170f); canvas.scale(r, r)
                    paint.style = Paint.Style.STROKE; paint.strokeCap = Paint.Cap.ROUND; paint.strokeJoin = Paint.Join.ROUND
                    paint.strokeWidth = .16f; paint.alpha = opacity / 4; canvas.drawPath(flakePath, paint)
                    paint.strokeWidth = .065f; paint.alpha = opacity; canvas.drawPath(flakePath, paint)
                    canvas.restore(); paint.style = Paint.Style.FILL
                }
            }
        } else { flyAge = -1f; nextFly = time + 3.5f }
    }
}
