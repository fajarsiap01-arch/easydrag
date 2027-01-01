package com.ff.easydrag

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import kotlin.random.Random

class HeadlockEngine(private val service: DragService) {

    companion object {
        private const val INTERVAL_MIN_MS = 1500L
        private const val INTERVAL_MAX_MS = 2500L
    }

    private val handler = Handler(Looper.getMainLooper())
    private var running = false
    private var runnable: Runnable? = null
    private var detector: Detector? = null
    private var aimEngine: AimEngine? = null
    private var frameCount = 0

    fun start() {
        if (running) return
        running = true
        if (detector == null) {
            detector = Detector(service.applicationContext)
            aimEngine = AimEngine(detector!!)
        }
        CaptureService.instance?.onFrame = { bitmap -> onFrame(bitmap) }
        scheduleTick()
    }

    fun stop() {
        running = false
        runnable?.let { handler.removeCallbacks(it) }
        runnable = null
        CaptureService.instance?.onFrame = null
    }

    fun isRunning(): Boolean = running

    fun resetSession() { aimEngine?.resetSession() }

    private fun scheduleTick() {
        if (!running) return
        runnable = object : Runnable {
            override fun run() {
                if (!running) return
                handler.postDelayed(this, Random.nextLong(INTERVAL_MIN_MS, INTERVAL_MAX_MS))
            }
        }
        handler.postDelayed(runnable!!, INTERVAL_MIN_MS)
    }

    private fun onFrame(bitmap: Bitmap) {
        if (!running) return
        if (!ShizukuHelper.isReady()) return
        if (!DragStateManager.isEnabled(service.applicationContext)) return

        frameCount++
        if (frameCount % 3 != 0) return

        val info = ScreenCalibrator.getScreenInfo(service)
        val crosshairX = info.widthPx / 2
        val crosshairY = info.heightPx / 2

        val plan = aimEngine?.onFrame(bitmap, crosshairX, crosshairY) ?: return
        TouchDriver.execute(plan)
    }
}
