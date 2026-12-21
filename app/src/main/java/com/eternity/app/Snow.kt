package com.eternity.app

import android.content.SharedPreferences
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.dp
import kotlin.math.*
import kotlin.random.Random

data class SnowSettings(val on: Boolean = false, val blizzard: Boolean = false, val piles: Boolean = false,
    val color: Int = -1, val size: Float = 3f, val count: Float = 70f, val speed: Float = 1f) {
    fun save(p: SharedPreferences) = p.edit().putBoolean("snow_on", on).putBoolean("snow_wind", blizzard)
        .putBoolean("snow_piles", piles).putInt("snow_color", color).putFloat("snow_size", size)
        .putFloat("snow_count", count).putFloat("snow_speed", speed).apply()
}

fun loadSnow(p: SharedPreferences) = SnowSettings(p.getBoolean("snow_on", false), p.getBoolean("snow_wind", false),
    p.getBoolean("snow_piles", false), p.getInt("snow_color", -1), p.getFloat("snow_size", 3f),
    p.getFloat("snow_count", 70f), p.getFloat("snow_speed", 1f))

val LocalSnow = compositionLocalOf<MutableState<SnowSettings>> { error("no snow") }
private val ledges = HashMap<Any, Rect>()

/** About two of three marked buttons collect snow. */
fun Modifier.snowLedge(): Modifier = composed {
    val key = remember { Any() }
    val chosen = remember { Random.nextInt(3) != 0 }
    DisposableEffect(key) { onDispose { ledges.remove(key) } }
    if (chosen) onGloballyPositioned { ledges[key] = it.boundsInRoot() } else this
}

@Composable
fun SnowLayer(s: SnowSettings, modifier: Modifier, useLedges: Boolean = true) {
    val n = 160
    val x = remember { FloatArray(n) { Random.nextFloat() } }
    val y = remember { FloatArray(n) { Random.nextFloat() } }
    val v = remember { FloatArray(n) { .5f + Random.nextFloat() * .7f } }
    val piles = remember { HashMap<Long, Float>(64) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var time by remember { mutableFloatStateOf(0f) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    val clock = remember { floatArrayOf(0f, 0f) }
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            var last = 0L
            while (true) withFrameNanos { now ->
                if (last != 0L) time += ((now - last) / 1e9f).coerceIn(0f, .05f)
                last = now
            }
        }
    }
    Canvas(modifier.clipToBounds().onGloballyPositioned { origin = it.boundsInRoot().topLeft }) {
        val dt = (time - clock[0]).coerceIn(0f, .05f)
        clock[0] = time
        val w = size.width
        val h = size.height
        val color = Color(s.color)
        val r = s.size.dp.toPx()
        val wind = if (s.blizzard) .28f + .1f * sin(time) else 0f
        val pileW = 46.dp.toPx()
        val maxH = 11.dp.toPx()
        for (i in 0 until s.count.toInt().coerceIn(0, n)) {
            val oldY = y[i] * h
            y[i] += dt * s.speed * v[i] * if (s.blizzard) .22f else .1f
            x[i] += dt * (wind * v[i] * s.speed + sin(time + i) * .012f)
            val px = x[i] * w
            val py = y[i] * h
            var landed = py > h
            if (s.piles) {
                var floor = h
                var slot = (px / pileW).toInt().toLong()
                if (useLedges) for (b in ledges.values) {
                    val top = b.top - origin.y
                    val left = b.left - origin.x
                    if (px > left && px < left + b.width && oldY <= top && py >= top) {
                        floor = top
                        slot += (top.toLong() + 1) * 1000
                        landed = true
                        break
                    }
                }
                if (landed && (floor < h || (slot % 3) != 1L)) {
                    if (piles.size < 128 || piles.containsKey(slot)) {
                        piles[slot] = ((piles[slot] ?: 0f) + r * .5f).coerceAtMost(maxH)
                    }
                }
            }
            if (landed) { y[i] = -.03f; x[i] = Random.nextFloat() }
            if (x[i] > 1f) x[i] -= 1f
            if (x[i] < 0f) x[i] += 1f
            drawCircle(color, r * (v[i] * .7f), Offset(x[i] * w, y[i] * h), alpha = .35f + v[i] * .45f)
        }
        if (!s.piles) piles.clear()
        // a full pile is swept away by the wind
        var sweeping = clock[1] > 0f && time - clock[1] < 1.2f
        if (!sweeping) {
            val pileIterator = piles.values.iterator()
            while (pileIterator.hasNext()) {
                if (pileIterator.next() >= maxH) {
                    clock[1] = time
                    sweeping = true
                    break
                }
            }
        }
        val it = piles.entries.iterator()
        while (it.hasNext()) {
            val e = it.next()
            val top = e.key / 1000
            val base = if (top == 0L) h else (top - 1).toFloat()
            val cx = (e.key % 1000 + .5f) * pileW
            var height = e.value.coerceAtMost(maxH)
            if (sweeping && height > maxH * .6f) e.setValue(maxH)
            if (e.value >= maxH * .99f || (sweeping && height > maxH * .6f)) {
                val t = ((time - clock[1]) / 1.2f).coerceIn(0f, 1f)
                for (k in 0..9) drawCircle(color, r * .7f, Offset(cx + t * w * .35f * (1 + k * .08f) + k * 4f, base - k % 4 * r * 2 - t * 40f), alpha = 1f - t)
                height *= 1f - t
                if (t > .95f) { it.remove(); continue }
            }
            val onLedge = top == 0L || !useLedges || ledges.values.any { b -> abs(b.top - origin.y - base) < 2f }
            if (!onLedge) { it.remove(); continue }
            drawArc(color, 180f, 180f, true, Offset(cx - pileW / 2, base - height), Size(pileW, height * 2), alpha = .85f)
        }
        // blizzard: a big flake flies past from time to time
        val cycle = time % 7f
        if (s.blizzard && cycle < 1.8f) {
            val t = cycle / 1.8f
            val c = Offset(-60f + t * (w + 120f), h * (.2f + (time / 7f).toInt() % 4 * .15f) + sin(t * 6f) * 50f + t * 120f)
            val len = 22.dp.toPx()
            for (k in 0..5) {
                val a = k * PI.toFloat() / 3 + t * 5f
                drawLine(color, c, c + Offset(cos(a) * len, sin(a) * len), 3.dp.toPx(), alpha = .65f)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnowControls(text: Color, panel: Color, accent: Color) {
    var s by LocalSnow.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(panel).padding(15.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        @Composable fun toggle(label: String, value: Boolean, change: (Boolean) -> Unit) =
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(label, color = text, modifier = Modifier.weight(1f))
                Switch(value, change)
            }
        @Composable fun slider(label: String, value: Float, range: ClosedFloatingPointRange<Float>, change: (Float) -> Unit) {
            Text(label, color = text)
            Slider(value, change, valueRange = range)
        }
        toggle("Частицы снега", s.on) { s = s.copy(on = it) }
        Box(Modifier.fillMaxWidth().height(130.dp).clip(RoundedCornerShape(13.dp)).background(Color(0xFF070D1B))) {
            SnowLayer(s, Modifier.fillMaxSize(), useLedges = false)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(!s.blizzard, { s = s.copy(blizzard = false) }, { Text("Снежок", color = text) })
            FilterChip(s.blizzard, { s = s.copy(blizzard = true) }, { Text("Метель", color = text) })
        }
        toggle("Кучки", s.piles) { s = s.copy(piles = it) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(-1, 0xFF91CFFF.toInt(), 0xFF58B5FF.toInt(), 0xFFC9A7FF.toInt(), 0xFFFFB7D5.toInt(), 0xFFFFD76A.toInt()).forEach { c ->
                Box(Modifier.size(30.dp).clip(RoundedCornerShape(15.dp)).background(Color(c))
                    .border(if (s.color == c) 3.dp else 0.dp, accent, RoundedCornerShape(15.dp)).clickable { s = s.copy(color = c) })
            }
        }
        var hex by remember(s.color) {
            mutableStateOf(if (s.color == -1) "" else "#%06X".format(0xFFFFFF and s.color))
        }
        OutlinedTextField(
            value = hex,
            onValueChange = { value ->
                hex = value.take(9)
                val normalized = hex.trim().removePrefix("#")
                if (normalized.matches(Regex("(?i)[0-9a-f]{6}"))) {
                    s = s.copy(color = (0xFF000000L or normalized.toLong(16)).toInt())
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Цвет HEX (например #91CFFF)") },
            placeholder = { Text("По умолчанию") }
        )
        slider("Размер", s.size, 1.5f..6f) { s = s.copy(size = it) }
        slider("Количество", s.count, 20f..160f) { s = s.copy(count = it) }
        slider("Скорость", s.speed, .4f..2.5f) { s = s.copy(speed = it) }
    }
}
