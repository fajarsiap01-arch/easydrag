package com.ff.easydrag

import android.graphics.Bitmap
import kotlin.math.hypot
import kotlin.random.Random

/**
 * Aim engine: pilih target dari deteksi, hitung drag yang perlu,
 * shaper probabilistik untuk jaga rasio headshot 70/30.
 *
 * Pola dari Spotifiy [citation:5][citation:17]:
 * - kandidat harus dalam FOV cone sekitar crosshair
 * - shaper pilih head vs chest probabilistik
 * - planDrag: reaction delay -> overshoot swipe -> micro correction
 * - durasi >= 33ms, jitter di origin
 */
class AimEngine(private val detector: Detector) {

    companion object {
        const val HEAD_RATIO_TARGET = 0.70f   // 70% kepala
        const val BODY_RATIO_TARGET = 0.30f   // 30% badan
        const val SNAP_CEILING_PX = 180       // max px per koreksi
        const val MIN_DURATION_MS = 33
        const val FOV_RADIUS_PX = 400
    }

    private var sessionHeadHits = 0
    private var sessionTotal = 0
    private var lastTarget: Detector.DetectedTarget? = null

    fun onFrame(bitmap: Bitmap, crosshairX: Int, crosshairY: Int): DragPlan? {
        val targets = detector.detect(bitmap)
        if (targets.isEmpty()) return null

        // Filter: hanya target dalam FOV cone sekitar crosshair
        val inFov = targets.filter {
            hypot((it.x - crosshairX).toDouble(),
                  (it.y - crosshairY).toDouble()) < FOV_RADIUS_PX
        }
        if (inFov.isEmpty()) return null

        // Pilih target terdekat
        val nearest = inFov.minByOrNull {
            hypot((it.x - crosshairX).toDouble(),
                  (it.y - crosshairY).toDouble())
        } ?: return null

        // Shaper: pilih head atau body berdasarkan rasio sesi
        val currentRatio = if (sessionTotal > 0)
            sessionHeadHits.toFloat() / sessionTotal else 0.5f
        val pickHead = Random.nextFloat() < (HEAD_RATIO_TARGET - currentRatio + 0.5f)
            .coerceIn(0f, 1f)

        val chosen = if (pickHead && nearest.isHead) nearest
        else if (!pickHead && !nearest.isHead) nearest
        else if (pickHead) inFov.firstOrNull { it.isHead } ?: nearest
        else inFov.firstOrNull { !it.isHead } ?: nearest

        val dx = chosen.x - crosshairX
        val dy = chosen.y - crosshairY
        val dist = hypot(dx.toDouble(), dy.toDouble())
        if (dist < 5) return null

        // Reaction delay random 30-80ms
        val reactionMs = Random.nextInt(30, 81)
        // Overshoot: 1.1-1.3x jarak
        val overshoot = Random.nextDouble(1.1, 1.3).toFloat()
        // Snap ceiling
        val clampedDx = (dx * overshoot).coerceIn(-SNAP_CEILING_PX.toFloat(), SNAP_CEILING_PX.toFloat())
        val clampedDy = (dy * overshoot).coerceIn(-SNAP_CEILING_PX.toFloat(), SNAP_CEILING_PX.toFloat())
        // Duration: 33-80ms
        val durationMs = Random.nextInt(MIN_DURATION_MS, 81)

        lastTarget = chosen
        sessionTotal++
        if (chosen.isHead) sessionHeadHits++

        return DragPlan(
            startX = crosshairX, startY = crosshairY,
            endX = crosshairX + clampedDx.toInt(),
            endY = crosshairY + clampedDy.toInt(),
            durationMs = durationMs,
            reactionMs = reactionMs,
            targetIsHead = chosen.isHead
        )
    }

    data class DragPlan(
        val startX: Int, val startY: Int,
        val endX: Int, val endY: Int,
        val durationMs: Int,
        val reactionMs: Int,
        val targetIsHead: Boolean
    )

    fun resetSession() {
        sessionHeadHits = 0
        sessionTotal = 0
        lastTarget = null
    }

    fun getSessionRatio(): Float =
        if (sessionTotal > 0) sessionHeadHits.toFloat() / sessionTotal else 0f
}