package com.ff.easydrag

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

class DragService : AccessibilityService() {

    companion object { var instance: DragService? = null }

    override fun onServiceConnected() { instance = this }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) {}
    override fun onInterrupt() {}

    private fun guard(): Boolean =
        ShizukuHelper.isReady() && DragStateManager.isEnabled(applicationContext)

    private fun info() = ScreenCalibrator.getScreenInfo(this)

    private fun clampX(x: Int, i: ScreenCalibrator.ScreenInfo) = x.coerceIn(0, i.widthPx - 1)
    private fun clampY(y: Int, i: ScreenCalibrator.ScreenInfo) = y.coerceIn(0, i.heightPx - 1)

    fun dragWithProfile(
        startRefX: Int, startRefY: Int,
        endRefX: Int, endRefY: Int
    ): Boolean {
        if (!guard()) return false
        val p = DragStateManager.getProfile(applicationContext)
        val i = info()
        val sx = clampX(ScreenCalibrator.mapX(startRefX, i), i)
        val sy = clampY(ScreenCalibrator.mapY(startRefY, i), i)
        val ex = clampX(ScreenCalibrator.mapX(endRefX, i), i)
        val ey = clampY(ScreenCalibrator.mapY(endRefY, i), i)

        return if (p.strokes > 1) {
            ShizukuHelper.injectMultiStroke(sx, sy, ex, ey,
                strokes = p.strokes, gapMs = 16, perStrokeMs = p.dragDurationMs)
        } else {
            ShizukuHelper.injectBurstDrag(sx, sy, ex, ey,
                overshoot = p.overshoot, steps = 16, stepDelayMs = 4)
        }
    }

    fun headshotWithProfile(): Boolean {
        if (!guard()) return false
        val p = DragStateManager.getProfile(applicationContext)
        val i = info()
        val cx = clampX(ScreenCalibrator.mapX(DragStateManager.getCenterX(applicationContext), i), i)
        val cy = clampY(ScreenCalibrator.mapY(DragStateManager.getCenterY(applicationContext), i), i)
        val dx = (p.headshotDeltaX * i.scaleX).toInt()
        val dy = (p.headshotDeltaY * i.scaleY).toInt()
        return ShizukuHelper.injectHeadshotFlick(
            cx, cy, dx, dy, p.headshotFlickMs, p.headshotReturnMs)
    }

    fun autoDrag(): Boolean = dragWithProfile(540, 1600, 540, 800)
}