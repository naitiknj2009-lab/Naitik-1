package com.nj.kingdomai

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.util.DisplayMetrics
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent

/**
 * User-enabled gesture bridge. It never chooses game actions by itself.
 * Future decision code must call ActionBridge only after validated state recognition.
 */
class GameAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        ActionBridge.attach(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        val packageName = event?.packageName?.toString() ?: return
        ActionBridge.updateForeground(packageName)
    }

    override fun onInterrupt() {
        ActionBridge.disarm("Accessibility service interrupted")
    }

    override fun onDestroy() {
        ActionBridge.detach(this)
        super.onDestroy()
    }

    internal fun dispatchTap(x: Float, y: Float): Boolean {
        if (!isAllowedForeground()) return false
        val bounds = displayBounds()
        if (x < 0f || y < 0f || x >= bounds.first || y >= bounds.second) return false
        val path = Path().apply { moveTo(x, y) }
        val stroke = GestureDescription.StrokeDescription(path, 0, 70)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    internal fun dispatchDrag(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long): Boolean {
        if (!isAllowedForeground()) return false
        val bounds = displayBounds()
        if (listOf(x1, y1, x2, y2).any { it < 0f } ||
            x1 >= bounds.first || x2 >= bounds.first || y1 >= bounds.second || y2 >= bounds.second) return false
        if (durationMs !in 150L..1200L) return false
        val path = Path().apply { moveTo(x1, y1); lineTo(x2, y2) }
        val stroke = GestureDescription.StrokeDescription(path, 0, durationMs)
        return dispatchGesture(GestureDescription.Builder().addStroke(stroke).build(), null, null)
    }

    private fun isAllowedForeground(): Boolean {
        val activePackage = rootInActiveWindow?.packageName?.toString()
        return activePackage != null &&
            activePackage == ActionBridge.foregroundPackage &&
            activePackage in ActionBridge.ALLOWED_BROWSER_PACKAGES
    }

    private fun displayBounds(): Pair<Float, Float> {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        (getSystemService(WINDOW_SERVICE) as WindowManager).defaultDisplay.getRealMetrics(metrics)
        return Pair(metrics.widthPixels.toFloat(), metrics.heightPixels.toFloat())
    }
}

object ActionBridge {
    val ALLOWED_BROWSER_PACKAGES = setOf(
        "com.android.chrome",
        "org.mozilla.firefox",
        "com.brave.browser",
        "com.microsoft.emmx",
        "com.opera.browser",
        "com.sec.android.app.sbrowser",
        "com.android.browser"
    )

    @Volatile private var service: GameAccessibilityService? = null
    @Volatile var foregroundPackage: String? = null
        private set
    @Volatile var lastStatus: String = "Accessibility control not connected"
        private set
    @Volatile private var lastActionAt: Long = 0L
    @Volatile private var armed: Boolean = false

    internal fun attach(instance: GameAccessibilityService) {
        service = instance
        lastStatus = "Accessibility control connected • waiting for supported browser"
    }

    internal fun detach(instance: GameAccessibilityService) {
        if (service === instance) service = null
        lastStatus = "Accessibility control disconnected"
    }

    internal fun updateForeground(packageName: String) {
        foregroundPackage = packageName
        if (packageName !in ALLOWED_BROWSER_PACKAGES) {
            lastStatus = "Paused • foreground app is not a supported browser"
        } else {
            lastStatus = "Ready • supported browser in foreground"
        }
    }

    fun isConnected(): Boolean = service != null

    /**
     * Action dispatch is deliberately disarmed by default. No game policy currently calls this.
     * Kept as a narrow, rate-limited bridge for a later validated controller.
     */
    @Synchronized
    fun requestTap(x: Float, y: Float): Boolean {
        if (!armed) {
            lastStatus = "Tap blocked • action bridge is disarmed"
            return false
        }
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 500L) return false
        val accepted = service?.dispatchTap(x, y) == true
        if (accepted) {
            lastActionAt = now
            lastStatus = "Tap gesture dispatched"
        } else {
            lastStatus = "Tap blocked • service, browser, or screen validation failed"
        }
        return accepted
    }

    @Synchronized
    fun requestDrag(x1: Float, y1: Float, x2: Float, y2: Float, durationMs: Long = 450L): Boolean {
        if (!armed) {
            lastStatus = "Drag blocked • action bridge is disarmed"
            return false
        }
        val now = System.currentTimeMillis()
        if (now - lastActionAt < 700L) return false
        val accepted = service?.dispatchDrag(x1, y1, x2, y2, durationMs) == true
        if (accepted) {
            lastActionAt = now
            lastStatus = "Drag gesture dispatched"
        } else {
            lastStatus = "Drag blocked • service, browser, or screen validation failed"
        }
        return accepted
    }

    fun armForFutureController(): Boolean {
        if (service == null || foregroundPackage !in ALLOWED_BROWSER_PACKAGES) return false
        armed = true
        lastStatus = "Gesture bridge armed • no autonomous policy is connected yet"
        return true
    }

    fun disarm(reason: String = "Automation stopped") {
        armed = false
        lastStatus = reason
    }
}
