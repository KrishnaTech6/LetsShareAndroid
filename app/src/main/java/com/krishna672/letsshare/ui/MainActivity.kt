package com.krishna672.letsshare.ui

import android.media.projection.MediaProjectionManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna672.letsshare.ui.theme.LetsShareTheme
import com.krishna672.letsshare.viewmodel.DeviceViewModel
import com.krishna672.letsshare.viewmodel.ScreenSharingViewModel
import dagger.hilt.android.AndroidEntryPoint
import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationManagerCompat
import com.krishna672.letsshare.service.ScreenCaptureService
import androidx.core.content.edit

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val launcher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            val svcIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START_WITH_RESULT
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
                Log.d("MainActivity","${result.data} + ${result.resultCode}")
            }
            startForegroundService(svcIntent)
        }
    }
    private val sharingViewModel: ScreenSharingViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val isStreamingStarted = intent.getBooleanExtra("start_streaming", false)
        if(isStreamingStarted){
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            val intent = mpm.createScreenCaptureIntent()
            launcher.launch(intent)
        }
        setContent {
            LetsShareTheme {
                // State to track permission
                var notificationPermissionGranted by remember {
                    mutableStateOf(
                        checkNotificationPermission()
                    )
                }
                val notificationPermissionLauncher =
                    rememberLauncherForActivityResult(RequestPermission()) { granted ->
                        notificationPermissionGranted = granted || checkNotificationPermission()
                    }
                Scaffold(modifier = Modifier.Companion.fillMaxSize()) { innerPadding ->
                    DeviceRegistrationScreen(
                        context = this,
                        deviceViewModel = hiltViewModel<DeviceViewModel>(),
                        notificationPermissionGranted = notificationPermissionGranted,
                        requestNotificationPermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        modifier = Modifier.Companion.padding(innerPadding)
                    )
                }
            }
        }
    }
    override fun onDestroy() {
        super.onDestroy()
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(this).areNotificationsEnabled()
        }
    }
}