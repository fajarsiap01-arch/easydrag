package com.ff.easydrag

object SensiConfigWriter {

    private const val FF_PKG = "com.dts.freefireth"
    private const val FF_MAX_PKG = "com.dts.freefiremax"
    private const val CFG_NAME = "ff_sensi_override.cfg"

    data class SensiValues(val x: Int, val y: Int, val mode: String)

    fun valuesForMode(profileId: Int): SensiValues = when (profileId) {
        0 -> SensiValues(180, 180, "LOW")
        1 -> SensiValues(140, 140, "MEDIUM")
        else -> SensiValues(100, 100, "HIGH")
    }

    fun writeConfig(profileId: Int): Boolean {
        if (!ShizukuHelper.isReady()) return false
        val v = valuesForMode(profileId)
        val content = buildString {
            appendLine("<?xml version=\"1.0\" encoding=\"utf-8\"?>")
            appendLine("<configuration>")
            appendLine("  <appSettings>")
            appendLine("    <add key=\"SensitivityX\" value=\"${v.x}\" />")
            appendLine("    <add key=\"SensitivityY\" value=\"${v.y}\" />")
            appendLine("  </appSettings>")
            appendLine("  <mode>${v.mode}</mode>")
            appendLine("</configuration>")
        }

        var anyOk = false
        for (pkg in listOf(FF_PKG, FF_MAX_PKG)) {
            val dir = "/sdcard/Android/data/$pkg/files"
            val exists = ShizukuHelper.runShellOutput("test -d $dir && echo OK || echo NO").trim()
            if (exists != "OK") continue

            val tmpPath = "/sdcard/ff_sensi_tmp.cfg"
            // Tulis via echo + base64 untuk hindari escaping
            val b64 = android.util.Base64.encodeToString(
                content.toByteArray(), android.util.Base64.NO_WRAP)
            val cmd = "echo '$b64' | base64 -d > '$tmpPath' && " +
                      "cp '$tmpPath' '$dir/$CFG_NAME' && " +
                      "chmod 644 '$dir/$CFG_NAME' && " +
                      "rm -f '$tmpPath'"
            if (ShizukuHelper.runShell(cmd)) anyOk = true
        }
        return anyOk
    }

    fun removeConfig(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        var ok = false
        for (pkg in listOf(FF_PKG, FF_MAX_PKG)) {
            val path = "/sdcard/Android/data/$pkg/files/$CFG_NAME"
            if (ShizukuHelper.runShell("rm -f '$path'")) ok = true
        }
        return ok
    }

    fun configExists(): Boolean {
        if (!ShizukuHelper.isReady()) return false
        for (pkg in listOf(FF_PKG, FF_MAX_PKG)) {
            val path = "/sdcard/Android/data/$pkg/files/$CFG_NAME"
            val out = ShizukuHelper.runShellOutput("test -f '$path' && echo YES || echo NO").trim()
            if (out == "YES") return true
        }
        return false
    }
}