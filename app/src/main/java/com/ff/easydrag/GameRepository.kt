package com.ff.easydrag

import android.content.Context
import android.content.Intent
import android.content.pm.ResolveInfo
import org.json.JSONArray
import org.json.JSONObject

data class GameInfo(val packageName: String, val label: String)

object GameRepository {
    private const val PREFS = "ff_easydrag_games"
    private const val KEY_LIST = "game_list"

    @Synchronized
    fun getSavedGames(context: Context): List<GameInfo> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LIST, "") ?: ""
        if (raw.isBlank()) return emptyList()
        if (raw.startsWith("[")) {
            return try {
                val array = JSONArray(raw)
                (0 until array.length()).mapNotNull { index ->
                    val item = array.optJSONObject(index) ?: return@mapNotNull null
                    val pkg = item.optString("packageName")
                    val label = item.optString("label")
                    if (pkg.isBlank()) null else GameInfo(pkg, label)
                }.distinctBy { it.packageName }
            } catch (_: org.json.JSONException) { emptyList() }
        }
        return raw.split("|").mapNotNull { e ->
            val p = e.split("::")
            if (p.size == 2) GameInfo(p[0], p[1]) else null
        }
    }

    @Synchronized
    fun saveGame(context: Context, game: GameInfo) {
        val list = getSavedGames(context).toMutableList()
        if (list.none { it.packageName == game.packageName }) list.add(game)
        persist(context, list)
    }

    @Synchronized
    fun removeGame(context: Context, packageName: String) {
        persist(context, getSavedGames(context).filter { it.packageName != packageName })
    }

    private fun persist(context: Context, list: List<GameInfo>) {
        val array = JSONArray()
        list.forEach { game ->
            array.put(JSONObject().put("packageName", game.packageName).put("label", game.label))
        }
        val raw = array.toString()
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_LIST, raw).apply()
    }

    fun scanLaunchableApps(context: Context): List<GameInfo> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps: List<ResolveInfo> = try { pm.queryIntentActivities(intent, 0) } catch (_: RuntimeException) { emptyList() }
        return apps.mapNotNull {
            try { GameInfo(it.activityInfo.packageName, it.loadLabel(pm).toString()) }
            catch (_: RuntimeException) { null }
        }.distinctBy { it.packageName }.sortedBy { it.label }
    }
}