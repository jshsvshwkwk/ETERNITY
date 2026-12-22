package com.eternity.app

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
    fun ready(w: Int = width, h: Int = height): Boolean = w == width && h == height && w > 0 && h > 0 && target.isNotBlank() &&
        TradeField.entries.filter { it != TradeField.PURCHASE }.all { selections[it]?.valid(it,w,h) == true } &&
        (selections[TradeField.PURCHASE]?.valid(TradeField.PURCHASE,w,h) != false) &&
        listOf(TradeField.MAIN,TradeField.DIALOG,TradeField.ACTIVE).map { selections[it] }.distinct().size == 3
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
    fun bid(request: Long, lot: Long, max: Long = 99_999_999_999L): Long? = (request + 1).takeIf { request >= 0 && request < 99_999_999_999L && it < lot && it <= max }
}

internal object TradeOverlayGeometry {
    fun point(x:Int,y:Int,width:Int,height:Int):Pair<Int,Int> = x.coerceIn(0,width-1) to y.coerceIn(0,height-1)
    fun centered(screen:Int,window:Int):Int = ((screen-window)/2).coerceAtLeast(0)
    fun patchClear(x:Int,y:Int,half:Int,left:Int,top:Int,right:Int,bottom:Int):Boolean =
        x+half<left || x-half>=right || y+half<top || y-half>=bottom
    fun unit(width:Int,height:Int,density:Float,nominalWidth:Int,fraction:Float):Float =
        minOf(density,minOf(width,height)*fraction/nominalWidth).coerceAtLeast(.1f)
}

/** Pasted coordinates use inclusive physical-pixel corners, like the pipette. */
internal object TradeCoordinateInput {
    private val pair=Regex("""\s*\(?\s*(\d+)\s*[,; ]\s*(\d+)\s*\)?\s*""")
    fun point(value:String):Pair<Int,Int>? {
        val trimmed=value.trim();if(trimmed.startsWith("(")!=trimmed.endsWith(")"))return null
        val m=pair.matchEntire(trimmed)?:return null
        val x=m.groupValues[1].toIntOrNull()?:return null
        val y=m.groupValues[2].toIntOrNull()?:return null
        return x to y
    }
    fun selection(field:TradeField,first:String,second:String,color:String,w:Int,h:Int):TradeSelection? {
        val a=point(first)?:return null
        if(a.first !in 0 until w||a.second !in 0 until h)return null
        val s=when(field.kind){
            2->{val b=point(second)?:return null
                if(b.first !in 0 until w||b.second !in 0 until h||b.first<a.first||b.second<a.second)return null
                TradeSelection(a.first,a.second,b.first+1,b.second+1)}
            1->{val rgb=color.trim().toIntOrNull()?.takeIf{it in 0..0xffffff}?:return null;TradeSelection(a.first,a.second,color=rgb or 0xff000000.toInt())}
            else->TradeSelection(a.first,a.second)
        }
        return s.takeIf{it.valid(field,w,h)}
    }
}

/** The small launcher restores the last expanded view without changing engine state. */
internal enum class TradePanelMode(val width:Int,val height:Int) {
    CONTROLS(224,84), INFO(224,148), COLLAPSED(42,42)
}
internal object TradePanelGeometry {
    fun resizeAxis(screen:Int,oldStart:Int?,oldSize:Int?,newSize:Int):Int {
        val start=if(oldStart==null||oldSize==null) (screen-newSize)/2 else oldStart+(oldSize-newSize)/2
        return start.coerceIn(0,(screen-newSize).coerceAtLeast(0))
    }
}
