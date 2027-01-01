package com.ff.easydrag

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class DragService : AccessibilityService() {
    companion object { var instance: DragService? = null }

    private var headlockEngine: HeadlockEngine? = null

    override fun onServiceConnected() {
        instance = this
        headlockEngine = HeadlockEngine(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    fun startHeadlock() { headlockEngine?.start() }
    fun stopHeadlock() { headlockEngine?.stop() }
    fun resetSession() { headlockEngine?.resetSession() }
    fun isHeadlockRunning(): Boolean = headlockEngine?.isRunning() == true
}