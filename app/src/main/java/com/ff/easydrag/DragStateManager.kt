package com.ff.easydrag

import android.content.Context
import android.content.SharedPreferences

object DragStateManager {

    private const val PREFS = "ff_easydrag_state"
    private const val KEY_ENABLED = "easy_drag_enabled"
    private const val KEY_AUTO = "auto_drag_mode"
    private const val KEY_PROFILE = "sensi_profile"
    private const val KEY_LAST_GAME = "last_game_pkg"
    private const val KEY_CENTER_X = "center_ref_x"
    private const val KEY_CENTER_Y = "center_ref_y"
    private const val KEY_BYPASS = "bypass_enabled"

    private fun prefs(ctx: Context): SharedPreferences =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_ENABLED, false)

    fun setEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_ENABLED, enabled).apply()
    }

    fun isAutoMode(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_AUTO, false)

    fun setAutoMode(ctx: Context, auto: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_AUTO, auto).apply()
    }

    fun getProfileId(ctx: Context): Int =
        prefs(ctx).getInt(KEY_PROFILE, 1)

    fun setProfileId(ctx: Context, id: Int) {
        prefs(ctx).edit().putInt(KEY_PROFILE, id).apply()
    }

    fun getProfile(ctx: Context): DragProfile =
        DragConfig.byId(getProfileId(ctx))

    fun getCenterX(ctx: Context): Int =
        prefs(ctx).getInt(KEY_CENTER_X, ScreenCalibrator.REF_WIDTH / 2)

    fun getCenterY(ctx: Context): Int =
        prefs(ctx).getInt(KEY_CENTER_Y, 1400)

    fun setCenter(ctx: Context, refX: Int, refY: Int) {
        prefs(ctx).edit()
            .putInt(KEY_CENTER_X, refX)
            .putInt(KEY_CENTER_Y, refY)
            .apply()
    }

    fun setLastGame(ctx: Context, pkg: String) {
        prefs(ctx).edit().putString(KEY_LAST_GAME, pkg).apply()
    }

    fun getLastGame(ctx: Context): String? =
        prefs(ctx).getString(KEY_LAST_GAME, null)

    fun isBypassEnabled(ctx: Context): Boolean =
        prefs(ctx).getBoolean(KEY_BYPASS, false)

    fun setBypassEnabled(ctx: Context, enabled: Boolean) {
        prefs(ctx).edit().putBoolean(KEY_BYPASS, enabled).apply()
    }

    fun activateForGame(ctx: Context, pkg: String) {
        prefs(ctx).edit()
            .putBoolean(KEY_ENABLED, true)
            .putBoolean(KEY_AUTO, true)
            .putString(KEY_LAST_GAME, pkg)
            .apply()
    }

    fun deactivate(ctx: Context) {
        prefs(ctx).edit()
            .putBoolean(KEY_ENABLED, false)
            .putBoolean(KEY_AUTO, false)
            .apply()
    }
}