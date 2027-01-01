package com.ff.easydrag

import rikka.shizuku.Shizuku

object ShizukuStateListener {

    interface Callback {
        fun onShizukuStateChanged(active: Boolean)
    }

    private val callbacks = mutableListOf<Callback>()

    private val binderReceived = Shizuku.OnBinderReceivedListener { notifyAll(true) }
    private val binderDead = Shizuku.OnBinderDeadListener { notifyAll(false) }
    private val permissionResult = Shizuku.OnRequestPermissionResultListener { _, grantResult ->
        notifyAll(grantResult == android.content.pm.PackageManager.PERMISSION_GRANTED)
    }

    fun register(cb: Callback) {
        try {
            if (callbacks.isEmpty()) {
                Shizuku.addBinderReceivedListener(binderReceived)
                Shizuku.addBinderDeadListener(binderDead)
                Shizuku.addRequestPermissionResultListener(permissionResult)
            }
            callbacks.add(cb)
            cb.onShizukuStateChanged(isActive())
        } catch (t: Throwable) {
            callbacks.add(cb)
            try { cb.onShizukuStateChanged(false) } catch (_: Throwable) {}
        }
    }

    fun unregister(cb: Callback) {
        try {
            callbacks.remove(cb)
            if (callbacks.isEmpty()) {
                Shizuku.removeBinderReceivedListener(binderReceived)
                Shizuku.removeBinderDeadListener(binderDead)
                Shizuku.removeRequestPermissionResultListener(permissionResult)
            }
        } catch (t: Throwable) {}
    }

    fun isActive(): Boolean = try {
        ShizukuHelper.isAvailable() && ShizukuHelper.hasPermission()
    } catch (t: Throwable) {
        false
    }

    private fun notifyAll(active: Boolean) {
        try {
            callbacks.forEach { it.onShizukuStateChanged(active) }
        } catch (t: Throwable) {}
    }
}
