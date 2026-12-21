package com.eternity.app

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class TradeAccessibility : AccessibilityService() {
    companion object {
        @Volatile internal var instance: TradeAccessibility? = null
        @Volatile internal var foreground: String = ""
    }
    override fun onServiceConnected() { super.onServiceConnected(); instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
            val p = event.packageName?.toString() ?: return
            if (p != packageName) foreground = p
            else if (event.className?.toString()?.contains("MainActivity") == true) foreground = p
        }
    }
    override fun onInterrupt() { foreground = "" }
    override fun onDestroy() { if (instance === this) { instance = null; foreground = "" }; super.onDestroy() }
    internal fun tap(x: Int, y: Int, target: String, allowed: () -> Boolean): Boolean {
        val latch = CountDownLatch(1); var success = false
        Handler(Looper.getMainLooper()).post {
            if (!allowed() || foreground != target || instance !== this) { latch.countDown(); return@post }
            val active = rootInActiveWindow?.packageName?.toString()
            if (active != null && active != target) { latch.countDown(); return@post }
            val path = Path().apply { moveTo(x.toFloat(),y.toFloat()) }
            val gesture = GestureDescription.Builder().addStroke(GestureDescription.StrokeDescription(path,0,35)).build()
            if (!dispatchGesture(gesture,object : GestureResultCallback() {
                override fun onCompleted(gestureDescription: GestureDescription?) { success = true; latch.countDown() }
                override fun onCancelled(gestureDescription: GestureDescription?) { latch.countDown() }
            },null)) latch.countDown()
        }
        return latch.await(1200,TimeUnit.MILLISECONDS) && success
    }
}
