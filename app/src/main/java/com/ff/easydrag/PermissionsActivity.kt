package com.ff.easydrag

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class PermissionsActivity : AppCompatActivity() {
    private lateinit var status: TextView
    private lateinit var overlay: TextView
    private lateinit var shizuku: TextView
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }
    private fun render() {
        val c = this
        val scroll = ScrollView(c).apply { setBackgroundColor(UiKit.bg) }
        val body = UiKit.column(c).apply { UiKit.pad(c,this,20) }
        body.addView(UiKit.label(c,"FF EASY DRAG",12f,UiKit.accent,true))
        UiKit.space(c,body,8)
        body.addView(UiKit.label(c,"Setup izin",30f,0xffffffff.toInt(),true))
        body.addView(UiKit.label(c,"Atur akses aplikasi sebelum membuka library.",14f,UiKit.muted))
        UiKit.space(c,body,20)
        val a = UiKit.card(c)
        a.addView(UiKit.label(c,"01  Overlay",18f,0xffffffff.toInt(),true))
        overlay = UiKit.label(c,"",14f,UiKit.muted); a.addView(overlay)
        UiKit.space(c,a,8)
        a.addView(UiKit.action(c,"Buka pengaturan overlay",false) {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:$packageName")))
        }); body.addView(a); UiKit.space(c,body,12)
        val b = UiKit.card(c)
        b.addView(UiKit.label(c,"02  Shizuku",18f,0xffffffff.toInt(),true))
        shizuku = UiKit.label(c,"",14f,UiKit.muted); b.addView(shizuku)
        UiKit.space(c,b,8)
        b.addView(UiKit.action(c,"Minta izin Shizuku",false) {
            if (!ShizukuHelper.isAvailable()) Toast.makeText(c,"Shizuku belum aktif",Toast.LENGTH_SHORT).show()
            else ShizukuHelper.requestPermission()
        }); body.addView(b); UiKit.space(c,body,12)
        val d = UiKit.card(c)
        d.addView(UiKit.label(c,"03  Aksesibilitas",18f,0xffffffff.toInt(),true))
        d.addView(UiKit.label(c,"Kelola layanan melalui pengaturan Android.",14f,UiKit.muted))
        UiKit.space(c,d,8)
        d.addView(UiKit.action(c,"Buka aksesibilitas",false) { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) })
        body.addView(d); UiKit.space(c,body,16)
        status = UiKit.label(c,"",14f,UiKit.muted); body.addView(status)
        UiKit.space(c,body,8)
        body.addView(UiKit.action(c,"Lanjut ke library") {
            if (!Settings.canDrawOverlays(c)) { status.text = "Izin overlay wajib diaktifkan."; return@action }
            if (!ShizukuHelper.isReady()) status.text = "Shizuku belum siap. Sebagian mode tidak berjalan."
            try {
                startService(Intent(c,FloatingMenuService::class.java))
            } catch (_: RuntimeException) {
                status.text = "Layanan overlay gagal dimulai. Periksa izin dan coba lagi."
                return@action
            }
            startActivity(Intent(c,MainActivity::class.java)); finish()
        })
        scroll.addView(body); setContentView(scroll)
    }
    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            overlay.text = if (Settings.canDrawOverlays(this)) "Izin diberikan" else "Izin belum diberikan"
            shizuku.text = when { ShizukuHelper.isReady() -> "Aktif dan diizinkan"; ShizukuHelper.isAvailable() -> "Izin belum diberikan"; else -> "Layanan belum aktif" }
            status.text = "Periksa status izin di atas."
        }
    }
}
