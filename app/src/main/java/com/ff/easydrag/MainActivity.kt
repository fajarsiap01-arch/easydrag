package com.ff.easydrag

import android.app.AlertDialog
import android.os.Bundle
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val scroll = ScrollView(this)
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            setBackgroundColor(0xFF0D1F0D.toInt())
        }
        container.addView(TextView(this).apply {
            text = "RCX - Add Game"
            textSize = 22f
            setTextColor(0xFF00FF41.toInt())
            setPadding(0, 0, 0, 16)
        })

        GameRepository.getSavedGames(this).forEach { game ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                setPadding(0, 16, 0, 16)
            }
            row.addView(TextView(this).apply {
                text = game.label
                setTextColor(0xFFFFFFFF.toInt())
                layoutParams = LinearLayout.LayoutParams(0,
                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(Button(this).apply {
                text = "Launch"
                setOnClickListener { GameLauncher.launch(this@MainActivity, game.packageName) }
            })
            row.addView(Button(this).apply {
                text = "✕"
                setOnClickListener {
                    GameRepository.removeGame(this@MainActivity, game.packageName)
                    recreate()
                }
            })
            container.addView(row)
        }

        container.addView(Button(this).apply {
            text = "Scan Installed Apps"
            setOnClickListener {
                val apps = GameRepository.scanLaunchableApps(this@MainActivity)
                AlertDialog.Builder(this@MainActivity)
                    .setTitle("Pilih Game")
                    .setItems(apps.map { it.label }.toTypedArray()) { _, which ->
                        GameRepository.saveGame(this@MainActivity, apps[which])
                        recreate()
                    }.show()
            }
        })

        scroll.addView(container)
        setContentView(scroll)
    }
}