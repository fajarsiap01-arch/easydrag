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
        if (callbacks.isEmpty()) {
            Shizuku.addBinderReceivedListener(binderReceived)
            Shizuku.addBinderDeadListener(binderDead)
            Shizuku.addRequestPermissionResultListener(permissionResult)
        }
        callbacks.add(cb)
        cb.onShizukuStateChanged(isActive())
    }

    fun unregister(cb: Callback) {
        callbacks.remove(cb)
        if (callbacks.isEmpty()) {
            Shizuku.removeBinderReceivedListener(binderReceived)
            Shizuku.removeBinderDeadListener(binderDead)
            Shizuku.removeRequestPermissionResultListener(permissionResult)
        }
    }

    fun isActive(): Boolean =
        ShizukuHelper.isAvailable() && ShizukuHelper.hasPermission()

    private fun notifyAll(active: Boolean) {
        callbacks.forEach { it.onShizukuStateChanged(active) }
    }
}
