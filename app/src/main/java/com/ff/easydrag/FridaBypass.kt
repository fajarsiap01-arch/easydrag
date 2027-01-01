package com.ff.easydrag

import android.content.Context

object FridaBypass {
    private const val ASSET_BYPASS_JS = "bypass.js"
    private const val ASSET_HIDE_MAPS = "hide_maps.sh"

    fun hasRoot(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val out = ShizukuHelper.runShellOutput("su -c id 2>/dev/null || echo NO_ROOT").trim()
        return out.contains("uid=0")
    }

    fun pushBypassScript(context: Context): Boolean {
        if (!ShizukuHelper.isReady()) return false
        return try {
            val bytes = context.assets.open(ASSET_BYPASS_JS).readBytes()
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            ShizukuHelper.runShell(
                "echo '$b64' | base64 -d > /sdcard/rcx_bypass.js && " +
                "cp /sdcard/rcx_bypass.js /data/local/tmp/ff_bypass.js && " +
                "chmod 644 /data/local/tmp/ff_bypass.js && rm -f /sdcard/rcx_bypass.js")
        } catch (t: Throwable) { false }
    }

    fun pushHideMapsScript(context: Context): Boolean {
        if (!ShizukuHelper.isReady()) return false
        return try {
            val bytes = context.assets.open(ASSET_HIDE_MAPS).readBytes()
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            ShizukuHelper.runShell(
                "echo '$b64' | base64 -d > /sdcard/rcx_hide_maps.sh && " +
                "cp /sdcard/rcx_hide_maps.sh /data/local/tmp/hide_maps.sh && " +
                "chmod 755 /data/local/tmp/hide_maps.sh && rm -f /sdcard/rcx_hide_maps.sh")
        } catch (t: Throwable) { false }
    }

    fun startFridaWithBypass(): Boolean {
        if (!hasRoot()) return false
        val hasServer = ShizukuHelper.runShellOutput(
            "su -c 'ls /data/local/tmp/frida-server 2>/dev/null || echo NO'").trim()
        if (hasServer == "NO") return false
        ShizukuHelper.runShell("su -c 'nohup /data/local/tmp/frida-server > /dev/null 2>&1 &'")
        Thread.sleep(800)
        return ShizukuHelper.runShell(
            "su -c 'frida -U -f com.dts.freefireth -l /data/local/tmp/ff_bypass.js --no-pause'")
    }

    fun stopFrida(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        return ShizukuHelper.runShell("su -c 'pkill -f frida-server'")
    }

    fun fullSetup(context: Context): Pair<Boolean, String> {
        if (!ShizukuHelper.isReady()) return Pair(false, "Shizuku tidak aktif")
        if (!hasRoot()) return Pair(false, "Butuh root (Magisk + Zygisk + Shamiko)")
        if (!pushBypassScript(context)) return Pair(false, "Gagal push bypass.js")
        if (!pushHideMapsScript(context)) return Pair(false, "Gagal push hide_maps.sh")
        val started = startFridaWithBypass()
        return if (started) Pair(true, "Bypass aktif. Launch FF.")
        else Pair(false, "Frida server tidak ditemukan di /data/local/tmp/")
    }
}