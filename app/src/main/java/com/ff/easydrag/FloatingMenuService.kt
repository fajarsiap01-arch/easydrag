package com.ff.easydrag

import android.app.Activity
import android.app.AlertDialog
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.PixelFormat
import android.media.projection.MediaProjectionManager
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.Settings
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
        private const val REQ_CAPTURE = 2001
    }

    private lateinit var windowManager: WindowManager
    private lateinit var rootView: View
    private lateinit var statusDot: View
    private lateinit var statusText: TextView
    private lateinit var infoText: TextView
    private lateinit var captureStatusText: TextView
    private lateinit var headlockToggle: Button
    private lateinit var ratioBtn: Button
    private lateinit var bypassBtn: Button

    private val handler = Handler(Looper.getMainLooper())
    private var centerPickerView: View? = null

    private val gameLaunchReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == ACTION_GAME_LAUNCHED) {
                val pkg = intent.getStringExtra("pkg") ?: return
                DragStateManager.activateForGame(applicationContext, pkg)
                refreshUi()
                startHeadlock()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        buildOverlay()
        ShizukuStateListener.register(this)
        refreshUi()
        if (DragStateManager.isEnabled(applicationContext)) startHeadlock()
        registerReceiver(gameLaunchReceiver,
            IntentFilter(ACTION_GAME_LAUNCHED), Context.RECEIVER_NOT_EXPORTED)
    }

    override fun onDestroy() {
        ShizukuStateListener.unregister(this)
        try { unregisterReceiver(gameLaunchReceiver) } catch (_: Throwable) {}
        DragService.instance?.stopHeadlock()
        exitCenterPickMode()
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
        statusText.setTextColor(if (active) 0xFF00FF41.toInt() else 0xFFE53935.toInt())
        statusDot.setBackgroundColor(if (active) 0xFF00FF41.toInt() else 0xFFE53935.toInt())
        headlockToggle.isEnabled = active
        headlockToggle.alpha = if (active) 1f else 0.4f
        ratioBtn.isEnabled = active
        ratioBtn.alpha = if (active) 1f else 0.4f
        bypassBtn.isEnabled = active
        bypassBtn.alpha = if (active) 1f else 0.4f
        if (!active) {
            DragStateManager.deactivate(applicationContext)
            DragService.instance?.stopHeadlock()
            refreshUi()
        }
    }

    private fun refreshUi() {
        val enabled = DragStateManager.isEnabled(applicationContext)
        val ratio = (DragStateManager.getHeadRatio(applicationContext) * 100).toInt()
        val bypass = DragStateManager.isBypassEnabled(applicationContext)
        val captureOn = CaptureService.instance != null

        headlockToggle.text = if (enabled) "Headlock Lock: ON" else "Headlock Lock: OFF"
        headlockToggle.setBackgroundColor(
            if (enabled) 0xFF00FF41.toInt() else 0xFF1A3D1A.toInt())
        ratioBtn.text = "Head: $ratio% / Body: ${100 - ratio}%"
        bypassBtn.text = if (bypass) "Bypass: ON" else "Bypass: OFF"
        bypassBtn.setBackgroundColor(
            if (bypass) 0xFF00FF41.toInt() else 0xFF1A3D1A.toInt())
        captureStatusText.text = if (captureOn) "Capture: AKTIF" else "Capture: OFF"
        captureStatusText.setTextColor(
            if (captureOn) 0xFF00FF41.toInt() else 0xFF9E9E9E.toInt())
        infoText.text = "Head: $ratio% | Body: ${100 - ratio}% | Capture: ${if (captureOn) "ON" else "OFF"}"
    }

    private fun startHeadlock() {
        if (!ShizukuHelper.isReady()) return
        if (CaptureService.instance == null) {
            toast("Grant Screen Capture dulu!")
            return
        }
        DragStateManager.setEnabled(applicationContext, true)
        DragService.instance?.startHeadlock()
        refreshUi()
    }

    private fun stopHeadlock() {
        DragStateManager.setEnabled(applicationContext, false)
        DragService.instance?.stopHeadlock()
        refreshUi()
    }

    private fun buildOverlay() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = ContextCompat.getDrawable(this@FloatingMenuService,
                R.drawable.bg_rcx_hijau_hitam)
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
            setTextColor(0xFF00FF41.toInt())
        }
        statusRow.addView(statusDot)
        statusRow.addView(statusText)

        infoText = TextView(this).apply {
            text = "Head: 70% | Body: 30% | Capture: OFF"
            textSize = 11f
            setTextColor(0xFFB0B0B0.toInt())
            setPadding(0, 0, 0, 4)
        }

        captureStatusText = TextView(this).apply {
            text = "Capture: OFF"
            textSize = 11f
            setTextColor(0xFF9E9E9E.toInt())
            setPadding(0, 0, 0, 12)
        }

        val bubble = TextView(this).apply {
            text = "RCX"
            textSize = 12f
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            setBackgroundColor(0xCC00FF41.toInt())
            layoutParams = LinearLayout.LayoutParams(84, 84)
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(520, LinearLayout.LayoutParams.WRAP_CONTENT)
        }

        val captureBtn = makeButton("Grant Screen Capture") {
            requestScreenCapture()
        }

        val headlockBtn = makeButton("Headlock Lock: OFF") {
            if (!ShizukuHelper.isReady()) {
                toast("Shizuku tidak aktif!")
                return@makeButton
            }
            if (DragStateManager.isEnabled(applicationContext)) {
                stopHeadlock()
            } else {
                startHeadlock()
            }
        }
        headlockToggle = headlockBtn

        ratioBtn = makeButton("Head: 70% / Body: 30%") {
            if (!ShizukuHelper.isReady()) {
                toast("Shizuku tidak aktif!")
                return@makeButton
            }
            val options = arrayOf(
                "30% head / 70% body",
                "50% head / 50% body",
                "60% head / 40% body",
                "70% head / 30% body",
                "80% head / 20% body",
                "100% head"
            )
            val values = floatArrayOf(0.3f, 0.5f, 0.6f, 0.7f, 0.8f, 1.0f)
            AlertDialog.Builder(this@FloatingMenuService)
                .setTitle("Rasio head : body")
                .setItems(options) { _, which ->
                    DragStateManager.setHeadRatio(applicationContext, values[which])
                    refreshUi()
                    toast("Rasio ${options[which]}")
                }.show()
        }

        val setHeadBtn = makeButton("Set Center Head") { enterCenterPickMode(isHead = true) }
        val setBodyBtn = makeButton("Set Center Body") { enterCenterPickMode(isHead = false) }

        val resetBtn = makeButton("Reset Session") {
            DragService.instance?.resetSession()
            toast("Session reset")
        }

        bypassBtn = makeButton("Bypass: OFF") {
            if (!ShizukuHelper.isReady()) {
                toast("Shizuku tidak aktif!")
                return@makeButton
            }
            val now = !DragStateManager.isBypassEnabled(applicationContext)
            if (now) {
                val (ok, msg) = FridaBypass.fullSetup(applicationContext)
                toast(msg)
                if (ok) DragStateManager.setBypassEnabled(applicationContext, true)
            } else {
                FridaBypass.stopFrida()
                DragStateManager.setBypassEnabled(applicationContext, false)
                toast("Bypass OFF")
            }
            refreshUi()
        }

        val launchBtn = makeButton("Launch FF") {
            if (!ShizukuHelper.isReady()) {
                toast("Shizuku tidak aktif!")
                return@makeButton
            }
            val games = GameRepository.getSavedGames(this@FloatingMenuService)
            if (games.isEmpty()) {
                toast("Belum ada game.")
                return@makeButton
            }
            AlertDialog.Builder(this@FloatingMenuService)
                .setTitle("Pilih game")
                .setItems(games.map { it.label }.toTypedArray()) { _, which ->
                    GameLauncher.launch(this@FloatingMenuService, games[which].packageName)
                }.show()
        }

        val addGameBtn = makeButton("Add Game") {
            startActivity(Intent(this@FloatingMenuService, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }

        panel.addView(captureBtn)
        panel.addView(headlockBtn)
        panel.addView(ratioBtn)
        panel.addView(setHeadBtn)
        panel.addView(setBodyBtn)
        panel.addView(resetBtn)
        panel.addView(bypassBtn)
        panel.addView(launchBtn)
        panel.addView(addGameBtn)

        bubble.setOnClickListener {
            panel.visibility = if (panel.visibility == View.VISIBLE) View.GONE else View.VISIBLE
        }

        container.addView(statusRow)
        container.addView(infoText)
        container.addView(captureStatusText)
        container.addView(bubble)
        container.addView(panel)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 100
            y = 200
        }

        container.setOnTouchListener(object : View.OnTouchListener {
            private var ix = 0; private var iy = 0
            private var itx = 0f; private var ity = 0f
            private var moved = false
            override fun onTouch(v: View?, e: MotionEvent): Boolean {
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        ix = params.x; iy = params.y
                        itx = e.rawX; ity = e.rawY
                        moved = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - itx).toInt()
                        val dy = (e.rawY - ity).toInt()
                        if (dx * dx + dy * dy > 100) moved = true
                        params.x = ix + dx; params.y = iy + dy
                        windowManager.updateViewLayout(rootView, params)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!moved) v?.performClick()
                        return true
                    }
                }
                return false
            }
        })

        rootView = container
        windowManager.addView(rootView, params)
    }

    private fun makeButton(label: String, onClick: () -> Unit): Button {
        return Button(this).apply {
            text = label
            setTextColor(0xFFFFFFFF.toInt())
            setBackgroundColor(0xFF1A3D1A.toInt())
            setOnClickListener { onClick() }
        }
    }

    private fun requestScreenCapture() {
        val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val intent = mpm.createScreenCaptureIntent()
        val activityIntent = Intent(this, CapturePermissionActivity::class.java).apply {
            putExtra("capture_intent", intent)
        }
        activityIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(activityIntent)
    }

    /** Dipanggil CapturePermissionActivity setelah user grant */
    fun onCaptureGranted(resultCode: Int, data: Intent?) {
        if (data == null) {
            toast("Capture permission ditolak")
            return
        }
        val i = Intent(this, CaptureService::class.java).apply {
            putExtra(CaptureService.EXTRA_RESULT_CODE, resultCode)
            putExtra(CaptureService.EXTRA_DATA, data)
        }
        startForegroundService(i)
        toast("Capture aktif")
        handler.postDelayed({ refreshUi() }, 500)
    }

    private fun enterCenterPickMode(isHead: Boolean) {
        if (centerPickerView != null) return
        if (!Settings.canDrawOverlays(this)) {
            toast("Overlay permission wajib!")
            return
        }
        val info = ScreenCalibrator.getScreenInfo(this)
        val picker = View(this).apply { setBackgroundColor(0x33000000) }
        val params = WindowManager.LayoutParams(
            info.widthPx, info.heightPx,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = 0
            y = 0
        }
        picker.setOnTouchListener { _, ev ->
            if (ev.action == MotionEvent.ACTION_UP) {
                val refX = ScreenCalibrator.unmapX(ev.rawX.toInt(), info)
                val refY = ScreenCalibrator.unmapY(ev.rawY.toInt(), info)
                val cx = refX.coerceIn(0, ScreenCalibrator.REF_WIDTH)
                val cy = refY.coerceIn(0, ScreenCalibrator.REF_HEIGHT)
                if (isHead) {
                    DragStateManager.setCenter(applicationContext, cx, cy)
                    toast("Center head diset: ref ($cx, $cy)")
                } else {
                    DragStateManager.setBody(applicationContext, cx, cy)
                    toast("Center body diset: ref ($cx, $cy)")
                }
                exitCenterPickMode()
                true
            } else false
        }
        centerPickerView = picker
        windowManager.addView(picker, params)
        toast(if (isHead) "Tap posisi head" else "Tap posisi body")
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