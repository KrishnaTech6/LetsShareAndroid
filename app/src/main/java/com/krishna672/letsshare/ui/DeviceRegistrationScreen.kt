package com.krishna672.letsshare.ui

import android.content.Context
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
import com.krishna672.letsshare.viewmodel.DeviceViewModel
import com.krishna672.letsshare.viewmodel.ScreenSharingViewModel

@Composable
fun DeviceRegistrationScreen(
    context: Context,
    deviceViewModel: DeviceViewModel,
    sharingViewModel: ScreenSharingViewModel,
    startProjection: () -> Unit,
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
                Text(currentStatus.message, fontSize = 20.sp)

                Spacer(modifier = Modifier.Companion.height(16.dp))

                Button(onClick = { startProjection() }) {
                    Text("Start Screen Sharing")
                }

                Spacer(modifier = Modifier.Companion.height(8.dp))

                Button(onClick = { sharingViewModel.stopScreenSharing(context) }) {
                    Text("Stop Screen Sharing")
                }
            }
        }

        Spacer(modifier = Modifier.Companion.height(16.dp))

        Button(onClick = { deviceViewModel.registerDevice(context) }, enabled = !isDeviceShared) {
            Text("Register Device")
        }

    }
}