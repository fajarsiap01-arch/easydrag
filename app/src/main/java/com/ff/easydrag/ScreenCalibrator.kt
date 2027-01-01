package com.ff.easydrag

import android.content.Context
import android.util.DisplayMetrics
import android.view.WindowManager

object ScreenCalibrator {

    const val REF_WIDTH = 1080
    const val REF_HEIGHT = 2400

    data class ScreenInfo(
        val widthPx: Int,
        val heightPx: Int,
        val scaleX: Float,
        val scaleY: Float
    )

    fun getScreenInfo(context: Context): ScreenInfo {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val w = metrics.widthPixels
        val h = metrics.heightPixels
        return ScreenInfo(w, h, w.toFloat() / REF_WIDTH, h.toFloat() / REF_HEIGHT)
    }

    fun mapX(refX: Int, info: ScreenInfo): Int = (refX * info.scaleX).toInt()
    fun mapY(refY: Int, info: ScreenInfo): Int = (refY * info.scaleY).toInt()

    fun unmapX(px: Int, info: ScreenInfo): Int =
        if (info.scaleX == 0f) px else (px / info.scaleX).toInt()

    fun unmapY(px: Int, info: ScreenInfo): Int =
        if (info.scaleY == 0f) px else (px / info.scaleY).toInt()
}
