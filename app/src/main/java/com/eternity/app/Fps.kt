package com.eternity.app

import android.app.Activity
import android.content.SharedPreferences
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

internal class FpsController(private val prefs: SharedPreferences) {
    var enabled by mutableStateOf(prefs.getBoolean("fps_enabled", false))
        private set
    fun setVisible(value: Boolean) { enabled = value; prefs.edit().putBoolean("fps_enabled", value).apply() }
}
internal val LocalFps = staticCompositionLocalOf<FpsController?> { null }

@Composable
internal fun FpsSettings(controller: FpsController) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(18.dp)
    Column(Modifier.fillMaxWidth().background(p.panel, shape).border(1.dp, p.border, shape).padding(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Монитор FPS", color = p.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Text("Кадры окна · среднее · время кадра", color = p.muted, fontSize = 11.sp)
            }
            Switch(controller.enabled, controller::setVisible)
        }
        if (controller.enabled) Text("В покое FPS может быть низким: окно не перерисовывается без необходимости.", color = p.muted, fontSize = 11.sp)
    }
}

private data class FpsSample(val fps: Int = 0, val average: Int = 0, val ms: Float = 0f, val lost: Int = 0, val ready: Boolean = false)

@Composable
internal fun FpsOverlay(controller: FpsController, activity: Activity?, modifier: Modifier = Modifier) {
    if (!controller.enabled) return
    val p = LocalPalette.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var sample by remember { mutableStateOf(FpsSample()) }
    val supported = Build.VERSION.SDK_INT >= 24 && activity != null
    LaunchedEffect(activity, lifecycle) {
        if (Build.VERSION.SDK_INT >= 24 && activity != null) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                sample = FpsSample()
                var frames = 0; var totalNs = 0L; var lost = 0
                val history = IntArray(8); val intervals = LongArray(8)
                var index = 0; var start = SystemClock.elapsedRealtime()
                val listener = Window.OnFrameMetricsAvailableListener { _, metrics, dropped ->
                    val ns = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                    if (ns >= 0L) { frames++; totalNs += ns }
                    lost += dropped
                }
                activity.window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper()))
                try {
                    while (true) {
                        delay(500)
                        val now = SystemClock.elapsedRealtime(); val elapsed = (now - start).coerceAtLeast(1L)
                        history[index] = frames; intervals[index] = elapsed; index = (index + 1) % history.size
                        sample = FpsSample((frames * 1000.0 / elapsed).roundToInt(),
                            (history.sum() * 1000.0 / intervals.sum().coerceAtLeast(1L)).roundToInt(),
                            if (frames == 0) 0f else totalNs / frames / 1_000_000f, lost, true)
                        frames = 0; totalNs = 0L; lost = 0; start = now
                    }
                } finally { activity.window.removeOnFrameMetricsAvailableListener(listener) }
            }
        }
    }
    val shape = RoundedCornerShape(12.dp)
    val color = when { !sample.ready || sample.fps < 5 -> p.muted; sample.ms <= 17f -> Color(0xFF81E9AD); sample.ms <= 33f -> Color(0xFFFFCF78); else -> Color(0xFFFF8989) }
    Column(modifier.background(p.panel2, shape).border(1.dp, p.border, shape).padding(horizontal = 12.dp, vertical = 7.dp)) {
        Text(if (!supported) "FPS · н/д" else if (!sample.ready) "FPS · …" else "${sample.fps} FPS${if (sample.lost > 0) "*" else ""}", color = color, fontSize = 17.sp, fontWeight = FontWeight.Black)
        if (supported && sample.ready) {
            val duration = if (sample.fps == 0) "—" else "${(sample.ms * 10).roundToInt() / 10f} мс"
            Text("Ø ${sample.average} · $duration", color = p.text, fontSize = 10.sp)
            if (sample.lost > 0) Text("* неполные данные", color = p.muted, fontSize = 9.sp)
        }
    }
}
