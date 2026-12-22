package com.eternity.app

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.SystemClock
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit

internal data class TradeStatus(val request: Long? = null, val lot: Long? = null, val bids: Int = 0, val purchases: Int = 0, val message: String = "Ожидание", val balance: Long? = null)
internal class TradeEngine(private val context: Context, private val frames: TradeFrames, private val config: TradeConfig,
    private val allowed: () -> Boolean, private val pointClear: (TradeSelection, Boolean) -> Boolean,
    private val infoVisible: () -> Boolean = { false }, private val publish: (TradeStatus) -> Unit) {
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    private data class Cached(val hash: Long, val price: Long?)
    private val cache = HashMap<TradeField,Cached>()
    private var state = TradeStatus()
    private var purchaseSeen = false
    private var activeOrder = false
    private var lastBalancePoll = -2000L
    private fun selection(f: TradeField) = config.selections.getValue(f)
    private fun check() { if (!allowed() || TradeAccessibility.instance == null || TradeAccessibility.foreground != config.target) throw InterruptedException() }
    private fun guard(f: TradeField): Boolean = pointClear(selection(f),false) && frames.matches(selection(f))
    private fun status(message: String) { state = state.copy(message=message); publish(state) }
    private fun delay(ms: Long) { val end = SystemClock.elapsedRealtime()+ms; while (SystemClock.elapsedRealtime()<end) { check(); Thread.sleep(minOf(25,(end-SystemClock.elapsedRealtime()).coerceAtLeast(1))) } }
    private fun waitFor(message: String, timeout: Long = 2500, condition: ()->Boolean) {
        val end = SystemClock.elapsedRealtime()+timeout
        while (true) { check(); if (condition()) return; if (SystemClock.elapsedRealtime()>=end) error(message); Thread.sleep(18) }
    }
    private fun tap(f: TradeField, required: TradeField) {
        check(); if (!guard(required)) error("Маркер: ${required.title}")
        val s = selection(f); if (!pointClear(s,false)) error("Панель закрывает ${f.title}")
        val seq = frames.seq()
        if (TradeAccessibility.instance?.tap(s.x,s.y,config.target,allowed) != true) error("Нажатие отменено")
        waitFor("Нет свежего кадра") { frames.fresh(seq) }
    }
    private fun price(f: TradeField, timeoutMs:Long=3000): Long? {
        check(); val s = selection(f); if (!pointClear(s,true)) error("Панель закрывает ${f.title}")
        val old = cache[f]; val crop = frames.crop(s,old?.hash) ?: return null
        val bitmap = crop.bitmap ?: return old?.price
        // ML Kit bundled model: no network dependency. Do not recycle while an async task still owns the bitmap.
        val task = recognizer.process(InputImage.fromBitmap(bitmap,0))
        task.addOnCompleteListener { bitmap.recycle() }
        val text = Tasks.await(task,timeoutMs,TimeUnit.MILLISECONDS).text
        val value = TradePrice.parse(text)
        cache[f] = Cached(crop.hash,value); check(); return value
    }
    private fun refreshInfoBalance() {
        if(!infoVisible()) return
        val now=SystemClock.elapsedRealtime()
        if(now-lastBalancePoll<2000 || !pointClear(selection(TradeField.BALANCE),true))return
        lastBalancePoll=now
        try {
            val balance=price(TradeField.BALANCE,350) ?: return
            if(state.balance!=balance){state=state.copy(balance=balance);publish(state)}
        } catch(e:InterruptedException){throw e} catch(_:Exception){ /* Optional read; mandatory pre-confirmation check remains. */ }
    }
    private fun purchase() {
        val s = config.selections[TradeField.PURCHASE] ?: return
        val visible = pointClear(s,false) && frames.matches(s)
        if (visible && !purchaseSeen && activeOrder) { state = state.copy(purchases=state.purchases+1); publish(state) }
        purchaseSeen = visible
    }
    fun run() {
        try {
            check(); if (!config.ready(frames.width,frames.height)) error("Настрой скрипт")
            if (!guard(TradeField.MAIN) || guard(TradeField.ACTIVE) || guard(TradeField.DIALOG)) error("Открой рынок без активного заказа")
            var previous: Long? = null
            while (true) {
                check(); status("Открытие заказа")
                tap(TradeField.OPEN,TradeField.MAIN)
                waitFor("Окно заказа не найдено") { guard(TradeField.DIALOG) && !guard(TradeField.ACTIVE) }
                tap(TradeField.FOCUS,TradeField.DIALOG)
                status("Ожидание цены")
                var invalidSince = SystemClock.elapsedRealtime()
                var candidate: Long? = null
                var confirmedSeq = -1L
                var lot: Long? = null
                var bid: Long? = null
                while (bid == null) {
                    check(); if (!guard(TradeField.DIALOG) || guard(TradeField.ACTIVE)) error("Окно заказа изменилось")
                    val seq = frames.seq()
                    if (seq == confirmedSeq) { Thread.sleep(12); continue }
                    confirmedSeq = seq
                    val req = price(TradeField.REQUEST); val currentLot = price(TradeField.LOT)
                    if (req == null || currentLot == null || req >= currentLot) {
                        candidate = null
                        if (SystemClock.elapsedRealtime()-invalidSince>5000) error("Не удалось прочитать цены")
                        Thread.sleep(20); continue
                    }
                    invalidSince = SystemClock.elapsedRealtime()
                    if (state.request != req || state.lot != currentLot) { state = state.copy(request=req,lot=currentLot); publish(state) }
                    if (previous == null) previous = req
                    if (req < previous!!) previous = req
                    if (req > previous!!) {
                        if (candidate == req && lot == currentLot) bid = TradePrice.bid(req,currentLot)
                        candidate = req; lot = currentLot
                    } else { candidate = null; lot = null; refreshInfoBalance() }
                    if (bid == null) Thread.sleep(12)
                }
                val value = bid ?: error("Цена")
                check(); if (!guard(TradeField.DIALOG)) error("Окно заказа изменилось")
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("ETERNITY",TradePrice.format(value)))
                tap(TradeField.PASTE,TradeField.DIALOG)
                waitFor("Введённая цена не совпадает",2200) { guard(TradeField.DIALOG) && price(TradeField.INPUT_VALUE)==value }
                // Re-read market and lot before the irreversible confirmation; verify the current market price and available balance.
                val reqNow = price(TradeField.REQUEST); val lotNow = price(TradeField.LOT)
                val balance = price(TradeField.BALANCE) ?: error("Не удалось прочитать баланс")
                if (state.balance != balance) { state = state.copy(balance=balance); publish(state) }
                if (value > balance) error("Недостаточно средств")
                if (reqNow == null || lotNow == null || TradePrice.bid(reqNow,lotNow)!=value) error("Цена изменилась перед подтверждением")
                purchaseSeen = config.selections[TradeField.PURCHASE]?.let { frames.matches(it) } ?: false
                activeOrder = true // uncertain until a verified marker; keep warning on interruption
                tap(TradeField.CONFIRM,TradeField.DIALOG)
                waitFor("Подтверждение заказа не найдено") { purchase(); guard(TradeField.ACTIVE) || (purchaseSeen && guard(TradeField.MAIN)) }
                state = state.copy(bids=state.bids+1); status("Запрос выставлен")
                val end = SystemClock.elapsedRealtime()+config.holdMs
                while (SystemClock.elapsedRealtime()<end) { check(); purchase(); if (guard(TradeField.MAIN) && !guard(TradeField.ACTIVE)) break; delay(30) }
                if (guard(TradeField.ACTIVE)) {
                    tap(TradeField.CANCEL,TradeField.ACTIVE)
                    waitFor("Отмена не подтверждена") { purchase(); guard(TradeField.MAIN) && !guard(TradeField.ACTIVE) }
                } else if (!guard(TradeField.MAIN)) error("Неизвестное состояние заказа")
                activeOrder = false; previous = state.request; cache.clear()
            }
        } catch (_: InterruptedException) { status(if (activeOrder) "Стоп · проверь заказ" else "Остановлено") }
        catch (e: Exception) { status((e.message ?: "Ошибка") + if (activeOrder) " · проверь заказ" else "") }
        finally { recognizer.close() }
    }
}
