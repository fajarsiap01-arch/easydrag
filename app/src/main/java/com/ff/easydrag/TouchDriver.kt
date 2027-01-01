package com.ff.easydrag

import android.os.Handler
import android.os.Looper

/**
 * Touch driver: eksekusi DragPlan via Shizuku injectHeadlockPull.
 * Reaction delay dulu, baru swipe.
 */
object TouchDriver {

    private val handler = Handler(Looper.getMainLooper())

    fun execute(plan: AimEngine.DragPlan): Boolean {
        if (!ShizukuHelper.isReady()) return false

        handler.postDelayed({
            ShizukuHelper.injectHeadlockPull(
                fromX = plan.startX,
                fromY = plan.startY,
                toX = plan.endX,
                toY = plan.endY,
                strength = 1.0f,  // endX/endY sudah overshoot, strength 1.0
                durationMs = plan.durationMs
            )
        }, plan.reactionMs.toLong())

        return true
    }
}