package com.ff.easydrag

import android.content.Context
import android.content.SharedPreferences

object DragStateManager {
    private const val PREFS = "rcx_state"
    private const val KEY_ENABLED = "headlock_enabled"
    private const val KEY_LAST_GAME = "last_game_pkg"
    private const val KEY_BYPASS = "bypass_enabled"
    private const val KEY_HEAD_RATIO = "head_ratio"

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