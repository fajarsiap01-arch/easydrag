package com.ff.easydrag

import android.content.Context
import android.content.SharedPreferences

object DragStateManager {

    private const val PREFS = "rcx_state"
    private const val KEY_ENABLED = "headlock_enabled"
    private const val KEY_LAST_GAME = "last_game_pkg"
    private const val KEY_BYPASS = "bypass_enabled"
    private const val KEY_HEAD_RATIO = "head_ratio"
    private const val KEY_HEAD_X = "head_ref_x"
    private const val KEY_HEAD_Y = "head_ref_y"
    private const val KEY_BODY_X = "body_ref_x"
    private const val KEY_BODY_Y = "body_ref_y"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_ENABLED, false)
    fun setEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun getHeadRatio(ctx: Context): Float = prefs(ctx).getFloat(KEY_HEAD_RATIO, 0.70f)
    fun setHeadRatio(ctx: Context, r: Float) {
        prefs(ctx).edit().putFloat(KEY_HEAD_RATIO, r.coerceIn(0f, 1f)).apply()
    }

    fun getCenterX(ctx: Context): Int =
        prefs(ctx).getInt(KEY_HEAD_X, ScreenCalibrator.REF_WIDTH / 2)
    fun getCenterY(ctx: Context): Int =
        prefs(ctx).getInt(KEY_HEAD_Y, 1350)
    fun setCenter(ctx: Context, refX: Int, refY: Int) {
        prefs(ctx).edit().putInt(KEY_HEAD_X, refX).putInt(KEY_HEAD_Y, refY).apply()
    }

    fun getBodyX(ctx: Context): Int =
        prefs(ctx).getInt(KEY_BODY_X, ScreenCalibrator.REF_WIDTH / 2)
    fun getBodyY(ctx: Context): Int =
        prefs(ctx).getInt(KEY_BODY_Y, 1550)
    fun setBody(ctx: Context, refX: Int, refY: Int) {
        prefs(ctx).edit().putInt(KEY_BODY_X, refX).putInt(KEY_BODY_Y, refY).apply()
    }

    fun setLastGame(ctx: Context, pkg: String) {
        prefs(ctx).edit().putString(KEY_LAST_GAME, pkg).apply()
    }
    fun getLastGame(ctx: Context): String? = prefs(ctx).getString(KEY_LAST_GAME, null)

    fun isBypassEnabled(ctx: Context): Boolean = prefs(ctx).getBoolean(KEY_BYPASS, false)
    fun setBypassEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_BYPASS, enabled).apply()
    }

    fun activateForGame(ctx: Context, pkg: String) {
        prefs(ctx).edit()
            .putBoolean(KEY_ENABLED, true)
            .putString(KEY_LAST_GAME, pkg)
            .apply()
    }

    fun deactivate(ctx: Context) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, false).apply()
    }
}
