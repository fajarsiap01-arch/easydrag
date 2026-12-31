package com.ff.easydrag

import android.content.ComponentName
import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object ShizukuHelper {

    private const val REQUEST_CODE = 1001

    // UserService binder — di-bind sekali, dipakai untuk semua shell command
    private var userService: IShizukuUserService? = null
    private var serviceBound = false

    private val userServiceArgs = Shizuku.UserServiceArgs(
        ComponentName("com.ff.easydrag", ShizukuUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shell")
        .debuggable(false)
        .version(1)

    private val serviceListener = object : Shizuku.ServiceListener {
        override fun onServiceConnected(componentName: ComponentName?, binder: IBinder?) {
            userService = if (binder != null && binder.pingBinder()) {
                IShizukuUserService.Stub.asInterface(binder)
            } else null
            serviceBound = userService != null
        }

        override fun onServiceDisconnected(componentName: ComponentName?) {
            userService = null
            serviceBound = false
        }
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

    /**
     * Bind UserService. Panggil sekali setelah Shizuku ready.
     * Setelah bound, runShell() bisa dipakai.
     */
    fun bindService() {
        if (serviceBound || !isReady()) return
        try {
            Shizuku.bindUserService(userServiceArgs, serviceListener)
        } catch (t: Throwable) {
            // bind gagal — runShell akan fallback ke rish
        }
    }

    /**
     * Jalankan shell command dengan uid 2000.
     * Prioritas: UserService → rish fallback.
     */
    fun runShell(cmd: String): Boolean {
        if (!isReady()) return false

        // Prioritas 1: UserService (AIDL)
        val svc = userService
        if (svc != null && serviceBound) {
            return try {
                svc.exec(cmd) == 0
            } catch (t: Throwable) {
                false
            }
        }

        // Prioritas 2: rish executable
        return tryRish(cmd).first
    }

    /**
     * Jalankan shell command dan ambil output stdout.
     */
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

    /**
     * Fallback via rish executable. Coba beberapa path umum.
     */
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

    /**
     * Burst drag: satu DOWN→MOVE×steps→UP dengan overshoot factor.
     * Koordinat sudah piksel aktual.
     */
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

    /**
     * Multi-stroke: N swipe berturut dalam satu perintah.
     */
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

    /**
     * Headshot flick: swipe cepat ke target lalu balik.
     */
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
