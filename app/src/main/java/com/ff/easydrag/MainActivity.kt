package com.ff.easydrag

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) { super.onCreate(savedInstanceState); render() }
    private fun render() {
        val c = this
        val root = UiKit.column(c)
        val scroll = ScrollView(c).apply { isFillViewport = true }
        val body = UiKit.column(c).apply { UiKit.pad(c,this,20) }
        body.addView(UiKit.label(c,"FF EASY DRAG",12f,UiKit.accent,true))
        UiKit.space(c,body,6)
        body.addView(UiKit.label(c,"Game library",30f,0xffffffff.toInt(),true))
        body.addView(UiKit.label(c,"Kelola game yang tersimpan",14f,UiKit.muted))
        UiKit.space(c,body,22)
        val games = GameRepository.getSavedGames(c)
        val summary = UiKit.card(c)
        summary.addView(UiKit.label(c,"LIBRARY",12f,UiKit.accent,true))
        summary.addView(UiKit.label(c,"${games.size} game tersimpan",20f,0xffffffff.toInt(),true))
        UiKit.space(c,summary,12)
        summary.addView(UiKit.action(c,"+ Tambah game") { chooseGame() })
        body.addView(summary)
        UiKit.space(c,body,20)
        body.addView(UiKit.label(c,"Game tersimpan",18f,0xffffffff.toInt(),true))
        UiKit.space(c,body,10)
        if (games.isEmpty()) {
            val empty = UiKit.card(c)
            empty.addView(UiKit.label(c,"Belum ada game",17f,0xffffffff.toInt(),true))
            empty.addView(UiKit.label(c,"Gunakan Tambah game untuk memilih aplikasi terpasang.",14f,UiKit.muted))
            body.addView(empty)
        }
        games.forEach { game ->
            val card = UiKit.card(c)
            card.addView(UiKit.label(c,game.label,18f,0xffffffff.toInt(),true))
            card.addView(UiKit.label(c,game.packageName,12f,UiKit.muted))
            UiKit.space(c,card,10)
            card.addView(UiKit.action(c,"Buka game") { if (!GameLauncher.launch(c,game.packageName)) Toast.makeText(c,"Game gagal dibuka. Periksa Shizuku dan instalasi game.",Toast.LENGTH_LONG).show() })
            UiKit.space(c,card,6)
            card.addView(UiKit.action(c,"Hapus dari daftar",false) {
                AlertDialog.Builder(c).setTitle("Hapus game?").setMessage("${game.label} akan dihapus dari daftar, bukan dari perangkat.")
                    .setNegativeButton("Batal",null).setPositiveButton("Hapus") { _,_ -> GameRepository.removeGame(c,game.packageName); render() }.show()
            })
            body.addView(card); UiKit.space(c,body,10)
        }
        body.addView(UiKit.action(c,"Pengaturan izin",false) { startActivity(Intent(c,PermissionsActivity::class.java)) })
        scroll.addView(body); root.addView(scroll); setContentView(root)
    }
    private fun chooseGame() {
        val apps = GameRepository.scanLaunchableApps(this).filter { it.packageName != packageName }
        if (apps.isEmpty()) { Toast.makeText(this,"Tidak ada aplikasi tersedia",Toast.LENGTH_SHORT).show(); return }
        AlertDialog.Builder(this).setTitle("Pilih aplikasi")
            .setItems(apps.map { it.label }.toTypedArray()) { _,i -> GameRepository.saveGame(this,apps[i]); render() }
            .setNegativeButton("Batal",null).show()
    }
}
