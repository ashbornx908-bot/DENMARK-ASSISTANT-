package com.denmark.assistant.service

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.Context
import android.graphics.Rect
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class DenmarkAccessibilityService : AccessibilityService() {

    private val scope = CoroutineScope(Dispatchers.IO)
    private var displayMetrics: DisplayMetrics? = null
    private val handler = Handler(Looper.getMainLooper())
    private var isConnected = false

    companion object {
        var state: AccessibilityState? = null
    }

    override fun onCreate() {
        super.onCreate()
        displayMetrics = resources.displayMetrics
        state?.setService(this)
        isConnected = true
    }

    override fun onDestroy() {
        isConnected = false
        state?.clearService()
        scope.cancel()
        super.onDestroy()
    }

    override fun onInterrupt() {
        isConnected = false
        state?.isConnected.value = false
    }

    override fun onUnbind(): Boolean {
        isConnected = false
        state?.isConnected.value = false
        return super.onUnbind()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}

    override fun onServiceConnected() {
        super.onServiceConnected()
        info.let { info ->
            info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK
            info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC
            info.flags = (
                AccessibilityServiceInfo.DEFAULT or
                AccessibilityServiceInfo.FLAG_RETRIEVE_INTERACTIVE_WINDOWS or
                AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS or
                AccessibilityServiceInfo.FLAG_REPORT_VIEW_IDS
            )
            info.notificationTimeout = 100
            info.canRetrieveWindowContent = true
            info.canPerformGestures = true
            setServiceInfo(info)
        }
        isConnected = true
        state?.isConnected.value = true
    }

    // ==================== Public API ====================

    fun clickByText(query: String): String {
        return withRetry {
            rootInActiveWindow?.let { root ->
                findNodeByText(root, query)?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
            } == true
        }.let { success ->
            if (success) "Clicked: $query" else "Not found: $query"
        }
    }

    fun typeText(text: String): String {
        return withRetry {
            rootInActiveWindow?.let { root ->
                val focused = root.findFocus(AccessibilityNodeInfo.FOCUS_INPUT)
                focused?.performAction(AccessibilityNodeInfo.ACTION_FOCUS)
                focused?.apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfo.ARGUMENT_TEXT, text) }
                        performAction(AccessibilityNodeInfo.ACTION_SET_TEXT, args)
                    } else {
                        val args = Bundle().apply { putCharSequence(AccessibilityNodeInfoCompat.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE, text) }
                        performAction(AccessibilityNodeInfoCompat.ACTION_SET_TEXT, args)
                    }
                } == true
            } == true
        }.let { success ->
            if (success) "Typed: $text" else "No input field focused"
        }
    }

    fun tapByCoordinates(x: Float, y: Float): String {
        val dm = displayMetrics ?: return "Display metrics not available"
        val clampedX = x.coerceIn(0f, dm.widthPixels.toFloat())
        val clampedY = y.coerceIn(0f, dm.heightPixels.toFloat())
        
        return withRetry {
            rootInActiveWindow?.let { root ->
                val node = findNodeAtCoordinates(root, clampedX, clampedY)
                node?.performAction(AccessibilityNodeInfo.ACTION_CLICK) == true
            } == true
        }.let { success ->
            if (success) "Tapped at ($clampedX, $clampedY)" else "No clickable element at coordinates"
        }
    }

    fun swipeByCoordinates(startX: Float, startY: Float, endX: Float, endY: Float, durationMs: Long): String {
        val dm = displayMetrics ?: return "Display metrics not available"
        
        val clampedStartX = startX.coerceIn(0f, dm.widthPixels.toFloat())
        val clampedStartY = startY.coerceIn(0f, dm.heightPixels.toFloat())
        val clampedEndX = endX.coerceIn(0f, dm.widthPixels.toFloat())
        val clampedEndY = endY.coerceIn(0f, dm.heightPixels.toFloat())
        
        val gesture = android.accessibilityservice.GestureDescription.Builder()
            .addStroke(
                android.accessibilityservice.GestureDescription.StrokeDescription(
                    android.graphics.Path().apply {
                        moveTo(clampedStartX, clampedStartY)
                        lineTo(clampedEndX, clampedEndY)
                    },
                    0,
                    durationMs
                )
            )
            .build()
        
        return if (dispatchGesture(gesture, null, null)) {
            "Swiped from ($clampedStartX, $clampedStartY) to ($clampedEndX, $clampedEndY)"
        } else {
            "Swipe failed"
        }
    }

    fun scroll(direction: String): String {
        return withRetry {
            rootInActiveWindow?.let { root ->
                val scrollable = findScrollableNode(root)
                scrollable?.let { node ->
                    val action = when (direction.lowercase()) {
                        "up" -> AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD
                        "down" -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                        "left" -> AccessibilityNodeInfo.ACTION_SCROLL_LEFT
                        "right" -> AccessibilityNodeInfo.ACTION_SCROLL_RIGHT
                        else -> AccessibilityNodeInfo.ACTION_SCROLL_FORWARD
                    }
                    node.performAction(action)
                } == true
            } == true
        }.let { success ->
            if (success) "Scrolled $direction" else "No scrollable content found"
        }
    }

    fun performGlobal(command: String): String {
        return when (command.lowercase().trim()) {
            "back" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_BACK); "Back" }
            "home" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_HOME); "Home" }
            "recents", "overview" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_RECENTS); "Recents" }
            "notifications" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS); "Notifications" }
            "quick_settings" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_QUICK_SETTINGS); "Quick Settings" }
            "power_dialog" -> { 
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    performGlobalAction(AccessibilityService.GLOBAL_ACTION_POWER_DIALOG)
                    "Power Dialog"
                } else {
                    "Requires Android 11+"
                }
            }
            "lock" -> { performGlobalAction(AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN); "Lock Screen" }
            else -> "Unknown global command: $command"
        }
    }

    fun dumpScreenNodes(maxNodes: Int = 40): String {
        val root = rootInActiveWindow
        val builder = StringBuilder()
        var count = 0
        
        fun dumpNode(node: AccessibilityNodeInfo, depth: Int) {
            if (count >= maxNodes) return
            val indent = "  ".repeat(depth)
            val bounds = Rect()
            node.getBoundsInScreen(bounds)
            val text = node.text?.toString()?.take(50) ?: ""
            val desc = node.contentDescription?.toString()?.take(50) ?: ""
            val className = node.className?.toString() ?: ""
            val clickable = node.isClickable
            val editable = node.isEditable
            val focusable = node.isFocusable
            val flags = buildList {
                if (clickable) add("clickable")
                if (editable) add("editable")
                if (focusable) add("focusable")
            }.joinToString(", ")
            
            builder.append("$indent$className @[$bounds] text='$text' desc='$desc' [$flags]\n")
            count++
            
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { dumpNode(it, depth + 1) }
            }
        }
        
        root?.let { dumpNode(it, 0) }
        return builder.toString()
    }

    // ==================== Helpers ====================

    private fun findNodeByText(node: AccessibilityNodeInfo, query: String): AccessibilityNodeInfo? {
        val lowerQuery = query.lowercase()
        val text = node.text?.toString()?.lowercase() ?: ""
        val desc = node.contentDescription?.toString()?.lowercase() ?: ""
        
        if (text.contains(lowerQuery) || desc.contains(lowerQuery)) {
            if (node.isClickable || node.parent?.isClickable == true) {
                return if (node.isClickable) node else node.parent
            }
        }
        
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { child ->
                findNodeByText(child, lowerQuery)?.let { return it }
            }
        }
        return null
    }

    private fun findNodeAtCoordinates(node: AccessibilityNodeInfo, x: Float, y: Float): AccessibilityNodeInfo? {
        val bounds = Rect()
        node.getBoundsInScreen(bounds)
        
        if (bounds.contains(x.toInt(), y.toInt())) {
            var result = node
            for (i in 0 until node.childCount) {
                node.getChild(i)?.let { child ->
                    findNodeAtCoordinates(child, x, y)?.let { result = it }
                }
            }
            if (result.isClickable) return result
            return if (node.isClickable) node else result
        }
        return null
    }

    private fun findScrollableNode(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { findScrollableNode(it) }?.let { return it }
        }
        return null
    }

    private inline fun <T> withRetry(times: Int = 3, delayMs: Long = 650L, crossinline block: () -> T): T {
        var lastResult: T? = null
        var lastException: Exception? = null
        
        repeat(times) {
            try {
                lastResult = block()
                if (lastResult != null) return lastResult
            } catch (e: Exception) {
                lastException = e
            }
            if (it < times - 1) {
                Thread.sleep(delayMs)
            }
        }
        
        return lastResult ?: throw lastException ?: Exception("Retry exhausted")
    }
}