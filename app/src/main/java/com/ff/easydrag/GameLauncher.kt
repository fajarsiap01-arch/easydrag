package com.ff.easydrag

import android.content.Context
import android.content.Intent

object GameLauncher {
    fun launch(context: Context, packageName: String): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val ok = try {
            ShizukuHelper.runShell(
                "monkey -p $packageName -c android.intent.category.LAUNCHER 1")
        } catch (t: Throwable) { false }
        if (ok) {
            DragStateManager.activateForGame(context, packageName)
            context.sendBroadcast(
                Intent(FloatingMenuService.ACTION_GAME_LAUNCHED)
                    .setPackage(context.packageName)
                    .putExtra("pkg", packageName))
        }
        return ok
    }
}