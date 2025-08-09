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

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private lateinit var mediaProjectionManager: MediaProjectionManager
    private val screenCaptureLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            // Start screen sharing via ViewModel (or directly through repository)
            sharingViewModel.startScreenSharing(this, result.resultCode, result.data!!)

        }
    }
    private val sharingViewModel: ScreenSharingViewModel by viewModels()
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        mediaProjectionManager = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        setContent {
            LetsShareTheme {
                Scaffold(modifier = Modifier.Companion.fillMaxSize()) { innerPadding ->
                    DeviceRegistrationScreen(
                        context = this,
                        deviceViewModel = hiltViewModel<DeviceViewModel>(),
                        sharingViewModel = sharingViewModel,
                        startProjection = {
                            val permissionIntent =
                                mediaProjectionManager.createScreenCaptureIntent()
                            screenCaptureLauncher.launch(permissionIntent)
                        },
                        modifier = Modifier.Companion.padding(innerPadding)
                    )
                }
            }
        }
    }
    override fun onDestroy() {
        super.onDestroy()
        sharingViewModel.stopScreenSharing(this)
    }
}