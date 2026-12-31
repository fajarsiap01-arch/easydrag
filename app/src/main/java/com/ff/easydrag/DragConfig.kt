package com.ff.easydrag

data class DragProfile(
    val id: Int,
    val label: String,
    val overshoot: Float,
    val strokes: Int,
    val dragDurationMs: Int,
    val headshotDeltaX: Int,
    val headshotDeltaY: Int,
    val headshotFlickMs: Int,
    val headshotReturnMs: Int,
    val sensiX: Int,
    val sensiY: Int
)

object DragConfig {

    val LOW = DragProfile(
        id = 0,
        label = "LOW (sensi 0–30)",
        overshoot = 2.5f,
        strokes = 2,
        dragDurationMs = 80,
        headshotDeltaX = 220,
        headshotDeltaY = -140,
        headshotFlickMs = 30,
        headshotReturnMs = 20,
        sensiX = 180,
        sensiY = 180
    )

    val MEDIUM = DragProfile(
        id = 1,
        label = "MEDIUM (sensi 31–70)",
        overshoot = 1.5f,
        strokes = 1,
        dragDurationMs = 120,
        headshotDeltaX = 140,
        headshotDeltaY = -100,
        headshotFlickMs = 45,
        headshotReturnMs = 35,
        sensiX = 140,
        sensiY = 140
    )

    val HIGH = DragProfile(
        id = 2,
        label = "HIGH (sensi 71–100)",
        overshoot = 1.0f,
        strokes = 1,
        dragDurationMs = 180,
        headshotDeltaX = 80,
        headshotDeltaY = -60,
        headshotFlickMs = 60,
        headshotReturnMs = 50,
        sensiX = 100,
        sensiY = 100
    )

    val ALL = listOf(LOW, MEDIUM, HIGH)

    fun byId(id: Int): DragProfile = when (id) {
        0 -> LOW
        1 -> MEDIUM
        else -> HIGH
    }
}