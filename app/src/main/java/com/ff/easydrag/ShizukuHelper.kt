package com.ff.easydrag

import android.content.ComponentName
import android.content.pm.PackageManager
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuUserServiceArgs

object ShizukuHelper {

    private const val REQUEST_CODE = 1001

    // UserService args — di-bind sekali, dipakai untuk semua shell command
    private var userService: IShizukuUserService? = null
    private var serviceBound = false

    private val serviceConnection = Shizuku.UserServiceArgs(
        ComponentName("com.ff.easydrag", ShizukuUserService::class.java.name)
    )
        .daemon(false)
        .processNameSuffix("shell")
        .debuggable(false)
        .version(1)

    fun isAvailable(): Boolean = try { Shizuku.pingBinder() } catch (t: Throwable) { false }

    fun hasPermission(): Boolean = try {
        Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    } catch (t: Throwable) { false }

    fun isReady(): Boolean = isAvailable() && hasPermission()

    fun requestPermission() {
        if (isAvailable() && !hasPermission()) Shizuku.requestPermission(REQUEST_CODE)
    }

    /**
     * Bind UserService. Panggil sekali di Application.onCreate atau PermissionsActivity.
     * Setelah bound, runShell() bisa dipakai.
     */
    fun bindService() {
        if (serviceBound || !isReady()) return
        try {
            Shizuku.bindUserService(serviceConnection, object : Shizuku.ServiceListener {
                override fun onServiceConnected(componentName: ComponentName?, binder: android.os.IBinder?) {
                    userService = IShizukuUserService.Stub.asInterface(binder)
                    serviceBound = true
                }
                override fun onServiceDisconnected(componentName: ComponentName?) {
                    userService = null
                    serviceBound = false
                }
            })
        } catch (t: Throwable) {
            // bind gagal — fallback ke rish
        }
    }

    /**
     * Jalankan shell command via UserService.
     * Fallback ke rish jika UserService belum bound.
     */
    fun runShell(cmd: String): Boolean {
        if (!isReady()) return false

        // Prioritas 1: UserService
        userService?.let { svc ->
            return try {
                svc.exec(cmd) == 0
            } catch (t: Throwable) {
                false
            }
        }

        // Prioritas 2: rish (executable di /data/local/tmp/rish atau PATH)
        return try {
            val p = ProcessBuilder("sh", "-c", "rish -c '$cmd'").start()
            p.waitFor()
            p.exitValue() == 0
        } catch (t: Throwable) {
            false
        }
    }

    fun runShellOutput(cmd: String): String {
        if (!isReady()) return ""
        userService?.let { svc ->
            return try {
                svc.execOutput(cmd) ?: ""
            } catch (t: Throwable) { "" }
        }
        return try {
            val p = ProcessBuilder("sh", "-c", "rish -c '$cmd'").start()
            val out = p.inputStream.bufferedReader().readText()
            p.waitFor()
            out
        } catch (t: Throwable) { "" }
    }

    // ... injectBurstDrag, injectMultiStroke, injectHeadshotFlick tetap sama,
    // tapi panggil runShell() yang sudah di-rewrite di atas
}
