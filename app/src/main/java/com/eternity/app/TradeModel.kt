package com.eternity.app

import android.content.Context
import org.json.JSONObject
import java.util.Locale

internal enum class TradeField(val title: String, val kind: Int) {
    REQUEST("Цена запроса", 2), LOT("Цена лота", 2), INPUT_VALUE("Введённая цена", 2), BALANCE("Баланс", 2),
    OPEN("Открыть заказ", 0), FOCUS("Поле цены", 0), PASTE("Вставить", 0), CONFIRM("Подтвердить", 0), CANCEL("Отменить", 0),
    MAIN("Маркер рынка", 1), DIALOG("Маркер окна заказа", 1), ACTIVE("Маркер активного заказа", 1),
    PURCHASE("Маркер покупки (необязательно)", 1)
}
// All positions are physical display pixels. Rectangles have exclusive right/bottom.
internal data class TradeSelection(val x: Int, val y: Int, val x2: Int = x, val y2: Int = y, val color: Int = 0) {
    fun valid(field: TradeField, w: Int, h: Int): Boolean = x in 0 until w && y in 0 until h &&
        (field.kind != 2 || (x2 in (x + 1)..w && y2 in (y + 1)..h && x2-x >= 4 && y2-y >= 4 && (x2-x).toLong()*(y2-y) <= 300_000))
    fun text(field: TradeField): String = when(field.kind) {
        2 -> "$x,$y – $x2,$y2"
        1 -> "$x,$y · ${color and 0xffffff}"
        else -> "$x,$y"
    }
}
internal data class TradeConfig(val width: Int = 0, val height: Int = 0, val selections: Map<TradeField,TradeSelection> = emptyMap(),
    val maxCents: Long = 0, val holdMs: Long = 1000, val opacity: Float = .92f, val target: String = "") {
    fun ready(w: Int = width, h: Int = height): Boolean = w == width && h == height && w > 0 && h > 0 && maxCents > 0 && target.isNotBlank() &&
        TradeField.entries.filter { it != TradeField.PURCHASE }.all { selections[it]?.valid(it,w,h) == true } &&
        (selections[TradeField.PURCHASE]?.valid(TradeField.PURCHASE,w,h) != false) &&
        listOf(TradeField.MAIN,TradeField.DIALOG,TradeField.ACTIVE).map { selections[it] }.distinct().size == 3
}
internal object TradeStore {
    private fun prefs(c: Context) = c.getSharedPreferences("eternity_trade", Context.MODE_PRIVATE)
    @Synchronized fun read(c: Context): TradeConfig = try {
        val j = JSONObject(prefs(c).getString("config", "{}") ?: "{}")
        val fields = TradeField.entries.mapNotNull { f -> j.optJSONObject(f.name)?.let { f to TradeSelection(it.getInt("x"),it.getInt("y"),it.optInt("x2"),it.optInt("y2"),it.optInt("color")) } }.toMap()
        TradeConfig(j.optInt("w"),j.optInt("h"),fields,j.optLong("max").coerceAtLeast(0),j.optLong("hold",1000).coerceIn(100,10000),j.optDouble("opacity",.92).toFloat().coerceIn(.35f,1f),j.optString("target"))
    } catch (_: Exception) { TradeConfig() }
    @Synchronized fun write(c: Context, v: TradeConfig): Boolean {
        val j = JSONObject().put("w",v.width).put("h",v.height).put("max",v.maxCents).put("hold",v.holdMs).put("opacity",v.opacity.toDouble()).put("target",v.target)
        v.selections.forEach { (f,s) -> j.put(f.name,JSONObject().put("x",s.x).put("y",s.y).put("x2",s.x2).put("y2",s.y2).put("color",s.color)) }
        return prefs(c).edit().putString("config",j.toString()).commit()
    }
    @Synchronized fun update(c: Context, change: (TradeConfig)->TradeConfig) = write(c,change(read(c)))
}
internal object TradePrice {
    private val decimalPattern = Regex("[0-9]{1,9}\\.[0-9]{2}")
    // Strict decimal parsing: no guessed decimal separators, no OCR letter substitutions.
    fun parse(text: String): Long? {
        val s = text.trim().removeSuffix("G").trim().replace(',', '.')
        if (!decimalPattern.matches(s)) return null
        val n = s.replace(".", "").toLongOrNull() ?: return null
        return n.takeIf { it in 0..99_999_999_999L }
    }
    fun format(cents: Long): String = String.format(Locale.US,"%d.%02d",cents/100,cents%100)
    fun bid(request: Long, lot: Long, max: Long): Long? = (request + 1).takeIf { request >= 0 && request < 99_999_999_999L && it < lot && it <= max }
}
