package com.ff.easydrag

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo

data class GameInfo(val packageName: String, val label: String)

object GameRepository {
    private const val PREFS = "rcx_games"
    private const val KEY_LIST = "game_list"

    fun getSavedGames(context: Context): List<GameInfo> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { e ->
            val p = e.split("::")
            if (p.size == 2) GameInfo(p[0], p[1]) else null
        }
    }

    fun saveGame(context: Context, game: GameInfo) {
        val list = getSavedGames(context).toMutableList()
        if (list.none { it.packageName == game.packageName }) list.add(game)
        persist(context, list)
    }

    fun removeGame(context: Context, packageName: String) {
        persist(context, getSavedGames(context).filter { it.packageName != packageName })
    }

    private fun persist(context: Context, list: List<GameInfo>) {
        val raw = list.joinToString("|") { "${it.packageName}::${it.label}" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, raw).apply()
    }

    fun scanLaunchableApps(context: Context): List<GameInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = pm.queryIntentActivities(intent, 0)
        return apps.map {
            GameInfo(it.activityInfo.packageName, it.loadLabel(pm).toString())
        }.sortedBy { it.label }
    }
}