package com.eternity.app

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.util.DisplayMetrics
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

@Composable
fun InfoCard(
    title: String,
    rows: List<Pair<String, String>>,
    text: Color,
    muted: Color,
    panel: Color,
    border: Color
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
            .background(panel).border(1.dp, border, RoundedCornerShape(18.dp)).padding(15.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        Text(title, color = text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        rows.forEach { (name, value) ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(name, color = muted, fontSize = 12.sp, modifier = Modifier.weight(1f))
                Text(value, color = text, fontSize = 12.sp, modifier = Modifier.weight(1.3f))
            }
        }
    }
}

@Suppress("DEPRECATION")
@Composable
fun deviceRows(): List<Pair<String, String>> {
    val context = LocalContext.current
    return remember(context) {
        fun unavailable() = "Недоступно"
        fun safe(block: () -> String): String = runCatching(block).getOrDefault(unavailable())
        val displayInfo = safe {
            val metrics = DisplayMetrics()
            val manager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                ?: return@safe unavailable()
            val display = manager.defaultDisplay
            display.getRealMetrics(metrics)
            "${metrics.widthPixels} × ${metrics.heightPixels}"
        }
        val refreshRate = safe {
            val manager = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                ?: return@safe unavailable()
            val hz = manager.defaultDisplay.refreshRate
            if (hz.isFinite() && hz > 0f) String.format(Locale.getDefault(), "%.0f Гц", hz)
            else unavailable()
        }
        val memory = safe {
            val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
                ?: return@safe unavailable()
            val info = ActivityManager.MemoryInfo()
            manager.getMemoryInfo(info)
            fun gb(bytes: Long) = String.format(Locale.getDefault(), "%.1f ГБ", bytes / 1_073_741_824.0)
            "${gb(info.totalMem)} / ${gb(info.availMem)} свободно"
        }
        val freeStorage = safe {
            val stat = StatFs(Environment.getDataDirectory().path)
            val bytes = stat.availableBytes
            String.format(Locale.getDefault(), "%.1f ГБ", bytes / 1_073_741_824.0)
        }
        val abis = safe {
            val supported = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                Build.SUPPORTED_ABIS
            } else {
                @Suppress("DEPRECATION")
                arrayOf(Build.CPU_ABI, Build.CPU_ABI2).filter { it.isNotBlank() }.toTypedArray()
            }
            supported.distinct().takeIf { it.isNotEmpty() }?.joinToString() ?: unavailable()
        }
        listOf(
            "Модель" to Build.MODEL.orEmpty().ifBlank { unavailable() },
            "Производитель" to Build.MANUFACTURER.orEmpty().ifBlank { unavailable() },
            "Архитектура (ABI)" to abis,
            "Количество ядер" to safe { Runtime.getRuntime().availableProcessors().toString() },
            "Android" to "${Build.VERSION.RELEASE ?: unavailable()} (API ${Build.VERSION.SDK_INT})",
            "Разрешение экрана" to displayInfo,
            "Частота экрана" to refreshRate,
            "ОЗУ (всего / свободно)" to memory,
            "Свободное хранилище" to freeStorage
        )
    }
}
