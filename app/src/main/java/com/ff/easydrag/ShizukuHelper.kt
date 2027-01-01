package com.ff.easydrag

import android.content.ComponentName
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object ShizukuHelper {

    private const val REQUEST_CODE = 1001

    @Volatile
    private var userService: IShizukuUserService? = null

    @Volatile
    private var serviceBound: Boolean = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName("com.ff.easydrag", ShizukuUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shell")
        .debuggable(false)
        .version(1)

    private val serviceListener = object : ServiceConnection {
        override fun onServiceConnected(componentName: ComponentName?, binder: IBinder?) {
            val svc = if (binder != null && binder.pingBinder()) {
                IShizukuUserService.Stub.asInterface(binder)
            } else null
            setService(svc)
        }

        override fun onServiceDisconnected(componentName: ComponentName?) {
            setService(null)
        }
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
        if (isAvailable() && !hasPermission()) {
            Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    fun bindService() {
        if (serviceBound || !isReady()) return
        try {
            Shizuku.bindUserService(userServiceArgs, serviceListener)
        } catch (t: Throwable) {
            // fallback ke rish jika bind gagal
        }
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
        val rishPaths = listOf(
            "/data/local/tmp/rish",
            "/system/bin/rish",
            "/system/xbin/rish"
        )
        for (path in rishPaths) {
            try {
                val p = ProcessBuilder(path, "-c", cmd)
                    .redirectErrorStream(true)
                    .start()
                val out = p.inputStream.bufferedReader().readText()
                p.waitFor()
                if (p.exitValue() == 0) {
                    return Pair(true, out)
                }
            } catch (t: Throwable) {
                continue
            }
        }
        return Pair(false, "")
    }

    // ============ DRAG INJECTION ============

    fun injectBurstDrag(
        startX: Int, startY: Int,
        endX: Int, endY: Int,
        overshoot: Float = 1.5f,
        steps: Int = 16,
        stepDelayMs: Int = 4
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

    fun injectMultiStroke(
        startX: Int, startY: Int,
        endX: Int, endY: Int,
        strokes: Int = 2,
        gapMs: Int = 16,
        perStrokeMs: Int = 80
    ): Boolean {
        if (!isReady()) return false
        val sb = StringBuilder()
        repeat(strokes) {
            sb.append("input swipe $startX $startY $endX $endY $perStrokeMs; ")
            if (gapMs > 0) sb.append("sleep ${gapMs / 1000.0}; ")
        }
        return runShell(sb.toString())
    }

    fun injectHeadshotFlick(
        centerX: Int, centerY: Int,
        deltaX: Int, deltaY: Int,
        flickMs: Int, returnMs: Int
    ): Boolean {
        if (!isReady()) return false
        val tx = centerX + deltaX
        val ty = centerY + deltaY
        val cmd = buildString {
            append("input motionevent DOWN $centerX $centerY; ")
            append("input motionevent MOVE $tx $ty; ")
            append("sleep ${flickMs / 1000.0}; ")
            append("input motionevent MOVE $centerX $centerY; ")
            append("sleep ${returnMs / 1000.0}; ")
            append("input motionevent UP $centerX $centerY")
        }
        return runShell(cmd)
    }
}
