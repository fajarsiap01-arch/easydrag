package com.ff.easydrag

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object ShizukuHelper {

    private const val REQUEST_CODE = 1001

    @Volatile private var userService: IShizukuUserService? = null
    @Volatile private var serviceBound: Boolean = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName("com.ff.easydrag", ShizukuUserService::class.java.name)
    ).daemon(false).processNameSuffix("shell").debuggable(false).version(1)

    private val serviceListener = object : ServiceConnection {
        override fun onServiceConnected(componentName: ComponentName?, binder: IBinder?) {
            try {
                val svc = if (binder != null && binder.pingBinder()) {
                    IShizukuUserService.Stub.asInterface(binder)
                } else null
                setService(svc)
            } catch (t: Throwable) {
                setService(null)
            }
        }
        override fun onServiceDisconnected(componentName: ComponentName?) { setService(null) }
    }

    private fun setService(svc: IShizukuUserService?) {
        userService = svc
        serviceBound = svc != null
    }

    fun isAvailable(): Boolean = try {
        Shizuku.pingBinder()
    } catch (t: Throwable) {
        false
    }

    fun hasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (t: Throwable) {
        false
    }

    fun isReady(): Boolean = isAvailable() && hasPermission()

    fun requestPermission() {
        try {
            if (isAvailable() && !hasPermission()) Shizuku.requestPermission(REQUEST_CODE)
        } catch (t: Throwable) {}
    }

    fun bindService() {
        try {
            if (serviceBound || !isReady()) return
            Shizuku.bindUserService(userServiceArgs, serviceListener)
        } catch (t: Throwable) {}
    }

    fun runShell(cmd: String): Boolean {
        if (!isReady()) return false
        val svc = userService
        if (svc != null && serviceBound) {
            return try {
                svc.exec(cmd) == 0
            } catch (t: Throwable) {
                false
            }
        }
        return tryRish(cmd).first
    }

    fun runShellOutput(cmd: String): String {
        if (!isReady()) return ""
        val svc = userService
        if (svc != null && serviceBound) {
            return try {
                svc.execOutput(cmd) ?: ""
            } catch (t: Throwable) {
                ""
            }
        }
        return tryRish(cmd).second
    }

    private fun tryRish(cmd: String): Pair<Boolean, String> {
        for (path in listOf("/data/local/tmp/rish", "/system/bin/rish", "/system/xbin/rish")) {
            try {
                val p = ProcessBuilder(path, "-c", cmd).redirectErrorStream(true).start()
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                if (p.exitValue() == 0) return Pair(true, out)
            } catch (t: Throwable) {
                continue
            }
        }
        return Pair(false, "")
    }

    fun injectBurstDrag(
        startX: Int, startY: Int, endX: Int, endY: Int,
        overshoot: Float = 1.5f, steps: Int = 16, stepDelayMs: Int = 4
    ): Boolean {
        if (!isReady()) return false
        val dxTotal = (endX - startX) * overshoot
        val dyTotal = (endY - startY) * overshoot
        val sb = StringBuilder()
        sb.append("input motionevent DOWN $startX $startY; ")
        for (i in 1..steps) {
            val x = (startX + dxTotal * i / steps).toInt()
            val y = (startY + dyTotal * i / steps).toInt()
            sb.append("input motionevent MOVE $x $y; ")
            if (stepDelayMs > 0) sb.append("sleep ${stepDelayMs / 1000.0}; ")
        }
        sb.append("input motionevent UP $endX $endY")
        return runShell(sb.toString())
    }

    fun injectHeadlockPull(
        fromX: Int, fromY: Int, toX: Int, toY: Int,
        strength: Float = 0.5f, durationMs: Int = 60
    ): Boolean {
        if (!isReady()) return false
        val dx = (toX - fromX) * strength
        val dy = (toY - fromY) * strength
        val tx = (fromX + dx).toInt()
        val ty = (fromY + dy).toInt()
        val cmd = buildString {
            append("input motionevent DOWN $fromX $fromY; ")
            append("input motionevent MOVE $tx $ty; ")
            append("sleep ${durationMs / 1000.0}; ")
            append("input motionevent UP $tx $ty")
        }
        return runShell(cmd)
    }
}
