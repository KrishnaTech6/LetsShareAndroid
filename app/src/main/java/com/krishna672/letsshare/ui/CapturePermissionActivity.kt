package com.krishna672.letsshare.ui

import android.app.Activity
import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.krishna672.letsshare.service.ScreenCaptureService
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CapturePermissionActivity : ComponentActivity() {



    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

    }
}