package com.krishna672.letsshare.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.krishna672.DeviceRegistrationState
import com.krishna672.letsshare.utils.SocketManager
import com.krishna672.letsshare.viewmodel.DeviceViewModel
import com.krishna672.letsshare.viewmodel.ScreenSharingViewModel

@Composable
fun DeviceRegistrationScreen(
    context: Context,
    deviceViewModel: DeviceViewModel,
    notificationPermissionGranted: Boolean,
    requestNotificationPermission: () -> Unit,
    modifier: Modifier = Modifier.Companion
) {
    val status by deviceViewModel.registrationStatus
    var isDeviceShared by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.Companion.CenterHorizontally
    ) {
        when (val currentStatus = status) {
            is DeviceRegistrationState.Error -> {
                Text(
                    "Error: ${currentStatus.message}",
                    color = Color.Companion.Red,
                    fontSize = 20.sp
                )
            }

            DeviceRegistrationState.Idle -> {
                Text("Press the button to register your device.", fontSize = 18.sp)
            }

            DeviceRegistrationState.Loading -> {
                CircularProgressIndicator()
            }

            is DeviceRegistrationState.Success -> {
                isDeviceShared = true
                // after registration success:
                LaunchedEffect(Unit){
                    val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
                    SocketManager.connect(context.applicationContext, "ws://10.0.2.2:8080/ws/screen", deviceId)
                }
            }
        }

        if (!notificationPermissionGranted) {
            Text(
                "Push notification permission is required to register your device.",
                color = Color.Red,
                fontSize = 18.sp
            )
        }
        Spacer(modifier = Modifier.Companion.height(16.dp))

        Button(
            onClick = {
                if (!notificationPermissionGranted) {
                    requestNotificationPermission()
                } else {
                    deviceViewModel.registerDevice(context)
                }
            },
            enabled = !isDeviceShared && notificationPermissionGranted
        ) {
            Text("Register Device")
        }

    }
}