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

    private lateinit var status: TextView
    private lateinit var overlayStatus: TextView
    private lateinit var shizukuStatus: TextView
    private lateinit var accessibilityStatus: TextView
    private lateinit var notificationStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
            setBackgroundColor(0xFF2D2D2D.toInt())
        }

        container.addView(TextView(this).apply {
            text = "FF Easy Drag"
            textSize = 28f
            setTextColor(0xFF9C27B0.toInt())
            setPadding(0, 0, 0, 8)
        })

        status = TextView(this).apply {
            text = "Aktifkan semua izin lalu tekan PROCEED"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            setPadding(0, 8, 0, 24)
        }
        container.addView(status)

        // Status bar per izin
        overlayStatus = createStatusRow(container, "Overlay")
        shizukuStatus = createStatusRow(container, "Shizuku")
        accessibilityStatus = createStatusRow(container, "Accessibility")
        notificationStatus = createStatusRow(container, "Notification")

        container.addView(createSpacer())
        container.addView(createTitle("1. Overlay"))
        container.addView(Button(this).apply {
            text = "Grant Overlay Permission"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")))
            }
        })

        container.addView(createTitle("2. Shizuku"))
        container.addView(TextView(this).apply {
            text = "Pastikan Shizuku app terinstall & service aktif via ADB/root. " +
                   "Lalu tekan tombol di bawah untuk request izin."
            textSize = 12f
            setTextColor(0xFFB0B0B0.toInt())
            setPadding(0, 4, 0, 8)
        })
        container.addView(Button(this).apply {
            text = "Request Shizuku Permission"
            setOnClickListener {
                if (ShizukuHelper.isAvailable()) {
                    ShizukuHelper.requestPermission()
                } else {
                    status.text = "Shizuku service tidak aktif. Start via ADB atau root."
                }
            }
        })
        container.addView(Button(this).apply {
            text = "Open Shizuku App"
            setOnClickListener {
                val intent = packageManager.getLaunchIntentForPackage("moe.shizuku.privileged.api")
                if (intent != null) startActivity(intent)
                else status.text = "Shizuku app tidak terinstall"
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
                        arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),
                        1002
                    )
                } else {
                    status.text = "Notification permission tidak perlu di Android < 13"
                }
            }
        })

        container.addView(createSpacer())
        container.addView(Button(this).apply {
            text = "PROCEED →"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF9C27B0.toInt())
            setOnClickListener {
                val overlayOk = Settings.canDrawOverlays(this@PermissionsActivity)
                val shizukuOk = ShizukuHelper.isReady()

                if (!overlayOk) {
                    status.text = "Overlay permission wajib!"
                    return@setOnClickListener
                }
                if (!shizukuOk) {
                    status.text = "Shizuku belum aktif. Easy Drag tidak akan jalan."
                } else {
                    // Bind UserService
                    ShizukuHelper.bindService()
                }

                startActivity(Intent(this@PermissionsActivity, MainActivity::class.java))
                startForegroundService(
                    Intent(this@PermissionsActivity, FloatingMenuService::class.java)
                )
                finish()
            }
        })

        container.addView(createSpacer())
        container.addView(TextView(this).apply {
            text = "Shizuku mode: ${if (ShizukuHelper.isReady()) "AKTIF" else "TIDAK AKTIF"}"
            textSize = 12f
            setTextColor(if (ShizukuHelper.isReady()) 0xFF4CAF50.toInt()
                          else 0xFFE53935.toInt())
            setPadding(0, 8, 0, 8)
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
        val st = TextView(this).apply {
            text = "..."
            textSize = 13f
        }
        row.addView(st)
        parent.addView(row)
        return st
    }

    private fun createTitle(text: String): TextView {
        return TextView(this).apply {
            text = text
            textSize = 16f
            setTextColor(0xFF9C27B0.toInt())
            setPadding(0, 24, 0, 8)
        }
    }

    private fun createSpacer(): TextView {
        return TextView(this).apply {
            text = ""
            setPadding(0, 16, 0, 0)
        }
    }

    override fun onResume() {
        super.onResume()
        refreshStatus()
        if (ShizukuHelper.isReady()) {
            ShizukuHelper.bindService()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        refreshStatus()
    }

    private fun refreshStatus() {
        // Overlay
        val overlayOk = Settings.canDrawOverlays(this)
        overlayStatus.text = if (overlayOk) "AKTIF ✓" else "BELUM"
        overlayStatus.setTextColor(if (overlayOk) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())

        // Shizuku
        val shizukuOk = ShizukuHelper.isReady()
        shizukuStatus.text = when {
            shizukuOk -> "AKTIF ✓"
            ShizukuHelper.isAvailable() -> "TERPASANG, izin belum"
            else -> "TIDAK AKTIF"
        }
        shizukuStatus.setTextColor(
            if (shizukuOk) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())

        // Accessibility
        val accessibilityOk = isAccessibilityServiceEnabled()
        accessibilityStatus.text = if (accessibilityOk) "AKTIF ✓" else "BELUM"
        accessibilityStatus.setTextColor(
            if (accessibilityOk) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())

        // Notification
        val notifOk = NotificationManagerCompat.from(this).areNotificationsEnabled()
        notificationStatus.text = if (notifOk) "AKTIF ✓" else "BELUM"
        notificationStatus.setTextColor(
            if (notifOk) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())
    }

    private fun isAccessibilityServiceEnabled(): Boolean {
        val expected = "$packageName/${DragService::class.java.name}"
        val enabled = Settings.Secure.getString(
            contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return enabled.split(":").any {
            it.equals(expected, ignoreCase = true)
        }
    }
}
