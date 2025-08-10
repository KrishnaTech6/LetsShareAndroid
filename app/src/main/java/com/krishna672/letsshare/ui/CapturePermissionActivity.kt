package com.krishna672.letsshare.ui

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.krishna672.letsshare.service.ScreenCaptureService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CapturePermissionActivity : ComponentActivity() {

    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            // Start service with result to begin projection + streaming
            val svcIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START_WITH_RESULT
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
            }
            startForegroundService(svcIntent)
        }
        finish() // close activity either way
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val intent = mpm.createScreenCaptureIntent()
        launcher.launch(intent)
    }
}