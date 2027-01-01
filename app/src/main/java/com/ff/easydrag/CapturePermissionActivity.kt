package com.ff.easydrag

import android.app.Activity
import android.content.Intent
import android.os.Bundle

class CapturePermissionActivity : Activity() {

    companion object {
        private const val REQ = 2001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val intent = intent.getParcelableExtra<Intent>("capture_intent")
        if (intent == null) {
            finish()
            return
        }
        startActivityForResult(intent, REQ)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQ) {
            FloatingMenuService.instance?.onCaptureGranted(resultCode, data)
            finish()
        }
    }
}
