package com.eternity.app

import android.content.Context
import org.json.JSONObject

internal object TradeStore {
    private fun prefs(c: Context) = c.getSharedPreferences("eternity_trade", Context.MODE_PRIVATE)
    fun decode(raw:String): TradeConfig {
        val j = JSONObject(raw)
        val fields = TradeField.entries.mapNotNull { f -> j.optJSONObject(f.name)?.let { f to TradeSelection(it.getInt("x"),it.getInt("y"),it.optInt("x2"),it.optInt("y2"),it.optInt("color")) } }.toMap()
        return TradeConfig(j.optInt("w"),j.optInt("h"),fields,j.optLong("max").coerceIn(0,99_999_999_999L),j.optLong("hold",1000).coerceIn(100,10000),j.optDouble("opacity",.92).toFloat().takeIf{it.isFinite()}?.coerceIn(.35f,1f)?:.92f,j.optString("target"))
    }
    @Synchronized fun read(c: Context): TradeConfig = try { decode(prefs(c).getString("config", "{}") ?: "{}") } catch (_: Exception) { TradeConfig() }
    fun encode(v:TradeConfig):String {
        val j = JSONObject().put("w",v.width).put("h",v.height).put("max",v.maxCents).put("hold",v.holdMs).put("opacity",v.opacity.toDouble()).put("target",v.target)
        v.selections.forEach { (f,s) -> j.put(f.name,JSONObject().put("x",s.x).put("y",s.y).put("x2",s.x2).put("y2",s.y2).put("color",s.color)) }
        return j.toString()
    }
    @Synchronized fun write(c:Context,v:TradeConfig):Boolean = prefs(c).edit().putString("config",encode(v)).commit()
    fun importPreset(c:Context,raw:String):Boolean {
        val v=decode(raw)
        require(v.width in 1..16384 && v.height in 1..16384 && v.selections.isNotEmpty()) { "Некорректный пресет" }
        require(v.selections.all{(f,s)->s.valid(f,v.width,v.height)}) { "Некорректные координаты" }
        return write(c,v)&&read(c)==v
    }
    @Synchronized fun update(c: Context, change: (TradeConfig)->TradeConfig) = write(c,change(read(c)))
}
