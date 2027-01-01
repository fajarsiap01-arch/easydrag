package com.ff.easydrag

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat

class PermissionsActivity : AppCompatActivity() {

    private var statusView: TextView? = null
    private var overlayStatusView: TextView? = null
    private var shizukuStatusView: TextView? = null
    private var accessibilityStatusView: TextView? = null
    private var notificationStatusView: TextView? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF0D1F0D.toInt())
        }

        container.addView(TextView(this).apply {
            text = "RCX"
            textSize = 32f
            setTextColor(0xFF00FF41.toInt())
            setPadding(0, 0, 0, 8)
        })
        container.addView(TextView(this).apply {
            text = "FF Easy Drag - Headlock Lock"
            textSize = 14f
            setTextColor(0xFFB0B0B0.toInt())
            setPadding(0, 0, 0, 16)
        })

        val statusTv = TextView(this).apply {
            text = "Aktifkan semua izin lalu tekan PROCEED"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 8, 0, 24)
        }
        statusView = statusTv
        container.addView(statusTv)

        overlayStatusView = createStatusRow(container, "Overlay")
        shizukuStatusView = createStatusRow(container, "Shizuku")
        accessibilityStatusView = createStatusRow(container, "Accessibility")
        notificationStatusView = createStatusRow(container, "Notification")

        container.addView(createTitle("1. Overlay"))
        container.addView(Button(this).apply {
            text = "Grant Overlay Permission"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })

        container.addView(createTitle("2. Shizuku"))
        container.addView(Button(this).apply {
            text = "Request Shizuku Permission"
            setOnClickListener {
                if (ShizukuHelper.isAvailable()) ShizukuHelper.requestPermission()
                else statusView?.text = "Shizuku service tidak aktif"
            }
        })
        container.addView(Button(this).apply {
            text = "Open Shizuku App"
            setOnClickListener {
                val launchIntent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (launchIntent != null) startActivity(launchIntent)
                else statusView?.text = "Shizuku app tidak terinstall"
            }
        })

        container.addView(createTitle("3. Accessibility Service"))
        container.addView(Button(this).apply {
            text = "Open Accessibility Settings"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        })

        container.addView(createTitle("4. Notification (Android 13+)"))
        container.addView(Button(this).apply {
            text = "Request Notification Permission"
            setOnClickListener {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestPermissions(
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1002)
                } else {
                    statusView?.text = "Notification permission tidak perlu"
                }
            }
        })

        container.addView(Button(this).apply {
            text = "PROCEED →"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF00FF41.toInt())
            setOnClickListener {
                if (!Settings.canDrawOverlays(this@PermissionsActivity)) {
                    statusView?.text = "Overlay permission wajib!"
                    return@setOnClickListener
                }
                if (!ShizukuHelper.isReady()) {
                    statusView?.text = "Shizuku belum aktif. Headlock tidak akan jalan."
                } else {
                    ShizukuHelper.bindService()
                }
                startActivity(Intent(this@PermissionsActivity, MainActivity::class.java))
                startForegroundService(
                    Intent(this@PermissionsActivity, FloatingMenuService::class.java))
                finish()
            }
        })

        scroll.addView(container)
        setContentView(scroll)
    }

    private fun createStatusRow(parent: LinearLayout, label: String): TextView {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 4, 0, 4)
        }
        row.addView(TextView(this).apply {
            text = "$label: "
            textSize = 13f
            setTextColor(0xFFFFFFFF.toInt())
        })
        val st = TextView(this).apply { text = "..."; textSize = 13f }
        row.addView(st)
        parent.addView(row)
        return st
    }

    private fun createTitle(text: String): TextView {
        return TextView(this).apply {
            text = text
            textSize = 16f
            setTextColor(0xFF00FF41.toInt())
            setPadding(0, 24, 0, 8)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (ShizukuHelper.isReady()) ShizukuHelper.bindService()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshStatus()
    }

    private fun refreshStatus() {
        val overlayOk = Settings.canDrawOverlays(this)
        overlayStatusView?.text = if (overlayOk) "AKTIF" else "BELUM"
        overlayStatusView?.setTextColor(
            if (overlayOk) 0xFF00FF41.toInt() else 0xFFE53935.toInt())

        val shizukuOk = ShizukuHelper.isReady()
        shizukuStatusView?.text = when {
            shizukuOk -> "AKTIF"
            ShizukuHelper.isAvailable() -> "TERPASANG, izin belum"
            else -> "TIDAK AKTIF"
        }
        shizukuStatusView?.setTextColor(
            if (shizukuOk) 0xFF00FF41.toInt() else 0xFFE53935.toInt())

        val accessibilityOk = isAccessibilityServiceEnabled()
        accessibilityStatusView?.text = if (accessibilityOk) "AKTIF" else "BELUM"
        accessibilityStatusView?.setTextColor(
            if (accessibilityOk) 0xFF00FF41.toInt() else 0xFFE53935.toInt())

        val notifOk = NotificationManagerCompat.from(this).areNotificationsEnabled()
        notificationStatusView?.text = if (notifOk) "AKTIF" else "BELUM"
        notificationStatusView?.setTextColor(
            if (notifOk) 0xFF00FF41.toInt() else 0xFFE53935.toInt())
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "$packageName/${DragService::class.java.name}"
        val enabled = Settings.Secure.getString(
            contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        return enabled.split(":").any { it.equals(expected, ignoreCase = true) }
    }
}
