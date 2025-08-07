package com.krishna672.letsshare

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.krishna672.DeviceRegistrationState
import com.krishna672.letsshare.ui.theme.LetsShareTheme
import com.krishna672.letsshare.viewmodel.DeviceViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LetsShareTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    DeviceRegistrationScreen(
                        viewModel = hiltViewModel<DeviceViewModel>(),
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}


@Composable
fun DeviceRegistrationScreen(viewModel: DeviceViewModel, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val status by viewModel.registrationStatus

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (val currentStatus = status) {
            is DeviceRegistrationState.Error -> {
                Text("Error: ${currentStatus.message}", color = Color.Red, fontSize = 20.sp)
            }

            DeviceRegistrationState.Idle -> {
                Text("Press the button to register your device.", fontSize = 18.sp)
            }

            DeviceRegistrationState.Loading -> {
                CircularProgressIndicator()
            }

            is DeviceRegistrationState.Success -> {
                Text(currentStatus.message, fontSize = 20.sp)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(onClick = { viewModel.registerDevice(context) }) {
            Text("Register Device")
        }
    }
}
