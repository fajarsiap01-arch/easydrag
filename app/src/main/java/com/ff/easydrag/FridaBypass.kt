package com.ff.easydrag

import android.content.Context

/**
 * Integrasi bypass Frida/anti-cheat dari BAYAPS-FF.
 * Semua operasi via Shizuku shell (uid 2000).
 * Untuk hide maps + detach FFAC butuh root — dicek via `su -c id`.
 */
object FridaBypass {

    private const val ASSET_BYPASS_JS = "bypass.js"
    private const val ASSET_HIDE_MAPS = "hide_maps.sh"

    /** Cek apakah device punya root (Magisk) */
    fun hasRoot(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val out = ShizukuHelper.runShellOutput("su -c id 2>/dev/null || echo NO_ROOT").trim()
        return out.contains("uid=0")
    }

    /** Cek apakah Frida server sudah jalan di device */
    fun isFridaRunning(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val out = ShizukuHelper.runShellOutput("ps -A | grep -i frida | head -1").trim()
        return out.isNotEmpty()
    }

    /** Push asset bypass.js ke /data/local/tmp (butuh root untuk akses Frida) */
    fun pushBypassScript(context: Context): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val target = "/data/local/tmp/ff_bypass.js"
        val tmp = "/sdcard/ff_bypass_tmp.js"
        return try {
            val bytes = context.assets.open(ASSET_BYPASS_JS).readBytes()
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            ShizukuHelper.runShell("echo '$b64' | base64 -d > '$tmp'") &&
                ShizukuHelper.runShell("cp '$tmp' '$target' && chmod 644 '$target' && rm -f '$tmp'")
        } catch (t: Throwable) { false }
    }

    /** Push hide_maps.sh ke /data/local/tmp */
    fun pushHideMapsScript(context: Context): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val target = "/data/local/tmp/hide_maps.sh"
        val tmp = "/sdcard/hide_maps_tmp.sh"
        return try {
            val bytes = context.assets.open(ASSET_HIDE_MAPS).readBytes()
            val b64 = android.util.Base64.encodeToString(bytes, android.util.Base64.NO_WRAP)
            ShizukuHelper.runShell("echo '$b64' | base64 -d > '$tmp'") &&
                ShizukuHelper.runShell("cp '$tmp' '$target' && chmod 755 '$target' && rm -f '$tmp'")
        } catch (t: Throwable) { false }
    }

    /**
     * Start Frida server dengan bypass script untuk FF.
     * Butuh root + Frida server binary di /data/local/tmp/frida-server.
     */
    fun startFridaWithBypass(): Boolean {
        if (!hasRoot()) return false
        val out = ShizukuHelper.runShellOutput(
            "su -c 'ls /data/local/tmp/frida-server 2>/dev/null || echo NO'").trim()
        if (out == "NO") return false

        // Start frida-server background
        ShizukuHelper.runShell(
            "su -c 'nohup /data/local/tmp/frida-server > /dev/null 2>&1 &'")
        // Tunggu
        Thread.sleep(800)
        // Attach ke FF dengan bypass script
        val cmd = "su -c 'frida -U -f com.dts.freefireth -l /data/local/tmp/ff_bypass.js --no-pause'"
        return ShizukuHelper.runShell(cmd)
    }

    /** Hentikan frida-server */
    fun stopFrida(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        return ShizukuHelper.runShell("su -c 'pkill -f frida-server'")
    }

    /**
     * Hide maps: filter /proc/<pid>/maps supaya Frida/Magisk path tersembunyi.
     * Butuh root + hide_maps.sh sudah di-push.
     */
    fun applyHideMaps(ffPid: String): Boolean {
        if (!hasRoot()) return false
        return ShizukuHelper.runShell("su -c 'sh /data/local/tmp/hide_maps.sh $ffPid'")
    }

    /** Cari PID Free Fire yang sedang jalan */
    fun findFreeFirePid(): String {
        if (!ShizukuHelper.isReady()) return ""
        val out = ShizukuHelper.runShellOutput("pidof com.dts.freefireth").trim()
        if (out.isNotEmpty()) return out
        return ShizukuHelper.runShellOutput("pidof com.dts.freefiremax").trim()
    }

    /** Full setup: push scripts + start frida + hide maps */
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