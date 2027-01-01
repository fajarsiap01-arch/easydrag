package com.ff.easydrag

import android.app.AlertDialog
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.content.ContextCompat

class FloatingMenuService : Service(), ShizukuStateListener.Callback {

    companion object {
        const val ACTION_GAME_LAUNCHED = "com.ff.easydrag.GAME_LAUNCHED"
        private const val AUTO_DRAG_INTERVAL_MS = 1500L
    }

    private lateinit var windowManager: WindowManager
    private lateinit var rootView: View
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var modeText: TextView
    private lateinit var autoText: TextView
    private lateinit var dragToggle: Button
    private lateinit var profileBtn: Button
    private lateinit var bypassBtn: Button

    private val handler = Handler(Looper.getMainLooper())
    private var autoRunnable: Runnable? = null

    private val gameLaunchReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_GAME_LAUNCHED) {
                val pkg = intent.getStringExtra("pkg") ?: return
                DragStateManager.activateForGame(applicationContext, pkg)
                refreshUi()
                startAutoLoop()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        val channelId = "floating_menu"
        val manager = getSystemService(android.app.NotificationManager::class.java)
        manager.createNotificationChannel(android.app.NotificationChannel(
            channelId, "Floating menu", android.app.NotificationManager.IMPORTANCE_LOW
        ))
        val notification = android.app.Notification.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("FF Easy Drag")
            .setContentText("Floating menu aktif")
            .setOngoing(true)
            .build()
        startForeground(1, notification)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        buildOverlay()
        ShizukuStateListener.register(this)
        refreshUi()
        if (DragStateManager.isAutoMode(applicationContext)) startAutoLoop()
        registerReceiver(gameLaunchReceiver,
            IntentFilter(ACTION_GAME_LAUNCHED), Context.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        ShizukuStateListener.unregister(this)
        try { unregisterReceiver(gameLaunchReceiver) } catch (_: Throwable) {}
        stopAutoLoop()
        if (::rootView.isInitialized) {
            try { windowManager.removeView(rootView) } catch (_: Throwable) {}
        }
        super.onDestroy()
    }

    override fun onShizukuStateChanged(active: Boolean) {
        handler.post { updateShizukuUi(active) }
    }

    private fun updateShizukuUi(active: Boolean) {
        if (!::statusText.isInitialized) return
        statusText.text = if (active) "Shizuku: AKTIF" else "Shizuku: NONAKTIF"
        statusText.setTextColor(if (active) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())
        statusDot.setBackgroundColor(if (active) 0xFF4CAF50.toInt() else 0xFFE53935.toInt())
        dragToggle.isEnabled = active
        dragToggle.alpha = if (active) 1f else 0.4f
        profileBtn.isEnabled = active
        profileBtn.alpha = if (active) 1f else 0.4f
        bypassBtn.isEnabled = active
        bypassBtn.alpha = if (active) 1f else 0.4f
        if (!active) {
            DragStateManager.deactivate(applicationContext)
            stopAutoLoop()
            refreshUi()
        }
    }

    private fun refreshUi() {
        val enabled = DragStateManager.isEnabled(applicationContext)
        val auto = DragStateManager.isAutoMode(applicationContext)
        val profile = DragStateManager.getProfile(applicationContext)
        val bypass = DragStateManager.isBypassEnabled(applicationContext)
        dragToggle.text = when {
            auto -> "Easy Drag: AUTO ON"
            enabled -> "Easy Drag: ON"
            else -> "Easy Drag: OFF"
        }
        dragToggle.setBackgroundColor(
            if (enabled) 0xCC9C27B0.toInt() else 0x997B2FBE.toInt())
        modeText.text = "Mode: ${profile.label}"
        autoText.text = "Auto: ${if (auto) "AKTIF" else "NONAKTIF"} | Bypass: ${if (bypass) "ON" else "OFF"}"
        autoText.setTextColor(if (auto) 0xFF4CAF50.toInt() else 0xFF9E9E9E.toInt())
        profileBtn.text = "Mode: ${profile.label}"
        bypassBtn.text = if (bypass) "Bypass: ON" else "Bypass: OFF"
        bypassBtn.setBackgroundColor(
            if (bypass) 0xFF4CAF50.toInt() else 0xFF5A3A7A.toInt())
    }

    private fun startAutoLoop() {
        stopAutoLoop()
        autoRunnable = object : Runnable {
            override fun run() {
                if (DragStateManager.isEnabled(applicationContext) &&
                    ShizukuHelper.isReady()) {
                    DragService.instance?.autoDrag()
                }
                handler.postDelayed(this, AUTO_DRAG_INTERVAL_MS)
            }
        }
        handler.postDelayed(autoRunnable!!, AUTO_DRAG_INTERVAL_MS)
    }

    private fun stopAutoLoop() {
        autoRunnable?.let { handler.removeCallbacks(it) }
        autoRunnable = null
    }

    private fun buildOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ContextCompat.getDrawable(this@FloatingMenuService,
                R.drawable.bg_gradient_purple_gray)
            setPadding(28, 28, 28, 28)
        }

        val statusRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 8)
        }
        statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(20, 20).apply { rightMargin = 12 }
        }
        statusText = TextView(this).apply {
            text = "Shizuku: ..."
            textSize = 12f
            setTextColor(0xFFFFFFFF.toInt())
        }
        statusRow.addView(statusDot)
        statusRow.addView(statusText)

        modeText = TextView(this).apply {
            text = "Mode: ..."
            textSize = 11f
            setTextColor(0xFFD1C4E9.toInt())
            setPadding(0, 0, 0, 4)
        }
        autoText = TextView(this).apply {
            text = "Auto: NONAKTIF | Bypass: OFF"
            textSize = 11f
            setTextColor(0xFF9E9E9E.toInt())
            setPadding(0, 0, 0, 12)
        }

        val bubble = TextView(this).apply {
            text = "FF"
            textSize = 14f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setBackgroundColor(0xCC7B2FBE.toInt())
            layoutParams = LinearLayout.LayoutParams(84, 84)
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(520, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        dragToggle = Button(this).apply {
            text = "Easy Drag: OFF"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x997B2FBE.toInt())
            setOnClickListener {
                if (!ShizukuHelper.isReady()) {
                    toast("Shizuku tidak aktif!")
                    return@setOnClickListener
                }
                val now = !DragStateManager.isEnabled(applicationContext)
                DragStateManager.setEnabled(applicationContext, now)
                DragStateManager.setAutoMode(applicationContext, now)
                if (now) startAutoLoop() else stopAutoLoop()
                refreshUi()
            }
        }

        profileBtn = Button(this).apply {
            text = "Mode: MEDIUM"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x997B2FBE.toInt())
            setOnClickListener {
                if (!ShizukuHelper.isReady()) {
                    toast("Shizuku tidak aktif!")
                    return@setOnClickListener
                }
                val labels = DragConfig.ALL.map { it.label }.toTypedArray()
                AlertDialog.Builder(this@FloatingMenuService)
                    .setTitle("Pilih mode sensi")
                    .setItems(labels) { _, which ->
                        DragStateManager.setProfileId(applicationContext, which)
                        // Auto-apply sensi config saat ganti mode
                        val ok = SensiConfigWriter.writeConfig(which)
                        refreshUi()
                        toast(if (ok) "Mode ${labels[which]} + sensi X/Y applied" else "Mode ${labels[which]} aktif")
                    }.show()
            }
        }

        val headshotBtn = Button(this).apply {
            text = "Headshot Flick"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xCC9C27B0.toInt())
            setOnClickListener {
                val ok = DragService.instance?.headshotWithProfile() ?: false
                toast(if (ok) "Flick terkirim" else "Shizuku tidak aktif!")
            }
        }

        val setCenterBtn = Button(this).apply {
            text = "Set Center (tap crosshair)"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF5A3A7A.toInt())
            setOnClickListener { enterCenterPickMode() }
        }

        val applySensiBtn = Button(this).apply {
            text = "Apply Sensi X/Y ke FF"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF4CAF50.toInt())
            setOnClickListener {
                if (!ShizukuHelper.isReady()) { toast("Shizuku tidak aktif!"); return@setOnClickListener }
                val pid = DragStateManager.getProfileId(applicationContext)
                val ok = SensiConfigWriter.writeConfig(pid)
                if (ok) {
                    val v = SensiConfigWriter.valuesForMode(pid)
                    toast("Sensi X=${v.x} Y=${v.y} ditulis. Restart FF.")
                } else {
                    toast("Gagal tulis config. Cek folder FF.")
                }
            }
        }

        val removeSensiBtn = Button(this).apply {
            text = "Hapus Sensi Override"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFFE53935.toInt())
            setOnClickListener {
                if (!ShizukuHelper.isReady()) { toast("Shizuku tidak aktif!"); return@setOnClickListener }
                val ok = SensiConfigWriter.removeConfig()
                toast(if (ok) "Config dihapus." else "Gagal hapus.")
            }
        }

        bypassBtn = Button(this).apply {
            text = "Bypass: OFF"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF5A3A7A.toInt())
            setOnClickListener {
                if (!ShizukuHelper.isReady()) { toast("Shizuku tidak aktif!"); return@setOnClickListener }
                val now = !DragStateManager.isBypassEnabled(applicationContext)
                if (now) {
                    val (ok, msg) = FridaBypass.fullSetup(applicationContext)
                    if (ok) {
                        DragStateManager.setBypassEnabled(applicationContext, true)
                        toast(msg)
                    } else {
                        toast(msg)
                    }
                } else {
                    FridaBypass.stopFrida()
                    DragStateManager.setBypassEnabled(applicationContext, false)
                    toast("Bypass dimatikan")
                }
                refreshUi()
            }
        }

        val addGameBtn = Button(this).apply {
            text = "Add Game"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x997B2FBE.toInt())
            setOnClickListener {
                startActivity(Intent(this@FloatingMenuService, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }

        val launchBtn = Button(this).apply {
            text = "Launch Game"
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0x997B2FBE.toInt())
            setOnClickListener {
                val games = GameRepository.getSavedGames(this@FloatingMenuService)
                if (games.isEmpty()) { toast("Belum ada game."); return@setOnClickListener }
                if (!ShizukuHelper.isReady()) { toast("Shizuku tidak aktif!"); return@setOnClickListener }
                AlertDialog.Builder(this@FloatingMenuService)
                    .setTitle("Pilih game")
                    .setItems(games.map { it.label }.toTypedArray()) { _, which ->
                        GameLauncher.launch(this@FloatingMenuService, games[which].packageName)
                    }.show()
            }
        }

        panel.addView(dragToggle)
        panel.addView(profileBtn)
        panel.addView(headshotBtn)
        panel.addView(setCenterBtn)
        panel.addView(applySensiBtn)
        panel.addView(removeSensiBtn)
        panel.addView(bypassBtn)
        panel.addView(addGameBtn)
        panel.addView(launchBtn)

        bubble.setOnClickListener {
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        container.addView(statusRow)
        container.addView(modeText)
        container.addView(autoText)
        container.addView(bubble)
        container.addView(panel)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 100; y = 200 }

        container.setOnTouchListener(object : View.OnTouchListener {
            private var ix = 0; private var iy = 0
            private var itx = 0f; private var ity = 0f; private var moved = false
            override fun onTouch(v: View?, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        ix = params.x; iy = params.y
                        itx = e.rawX; ity = e.rawY; moved = false; return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - itx).toInt(); val dy = (e.rawY - ity).toInt()
                        if (dx*dx + dy*dy > 100) moved = true
                        params.x = ix + dx; params.y = iy + dy
                        windowManager.updateViewLayout(rootView, params); return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) v?.performClick(); return true
                    }
                }
                return false
            }
        })

        rootView = container
        windowManager.addView(rootView, params)
    }

    private var centerPickerView: View? = null

    private fun enterCenterPickMode() {
        if (centerPickerView != null) return
        if (!android.provider.Settings.canDrawOverlays(this)) {
            toast("Overlay permission wajib!"); return
        }
        val info = ScreenCalibrator.getScreenInfo(this)
        val picker = View(this).apply { setBackgroundColor(0x33000000) }
        val params = WindowManager.LayoutParams(
            info.widthPx, info.heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 0; y = 0 }
        picker.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_UP) {
                val refX = ScreenCalibrator.unmapX(ev.rawX.toInt(), info)
                val refY = ScreenCalibrator.unmapY(ev.rawY.toInt(), info)
                DragStateManager.setCenter(applicationContext,
                    refX.coerceIn(0, ScreenCalibrator.REF_WIDTH),
                    refY.coerceIn(0, ScreenCalibrator.REF_HEIGHT))
                exitCenterPickMode()
                toast("Center diset: ref ($refX, $refY)")
                true
            } else false
        }
        centerPickerView = picker
        windowManager.addView(picker, params)
        toast("Tap posisi crosshair di layar")
    }

    private fun exitCenterPickMode() {
        centerPickerView?.let {
            try { windowManager.removeView(it) } catch (_: Throwable) {}
        }
        centerPickerView = null
    }

    private fun toast(msg: String) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
    }

    override fun onBind(intent: Intent?): IBinder? = null
}