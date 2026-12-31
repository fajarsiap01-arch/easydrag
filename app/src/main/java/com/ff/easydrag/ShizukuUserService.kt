package com.ff.easydrag

import android.os.IBinder
import android.os.RemoteException

class ShizukuUserService : IShizukuUserService.Stub() {

    override fun exec(cmd: String): Int {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            p.waitFor()
            p.exitValue()
        } catch (t: Throwable) {
            -1
        }
    }

    override fun execOutput(cmd: String): String? {
        return try {
            val p = Runtime.getRuntime().exec(arrayOf("sh", "-c", cmd))
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out
        } catch (t: Throwable) {
            null
        }
    }

    override fun destroy() {
        System.exit(0)
    }
}
