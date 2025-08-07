package com.krishna672.letsshare.viewmodel

import android.content.Context
import android.media.projection.MediaProjection
import android.os.Build
import android.provider.Settings
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.krishna672.DeviceRegistrationState
import com.krishna672.letsshare.model.DeviceRequest
import com.krishna672.letsshare.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class DeviceViewModel @Inject constructor(
    private val repository: DeviceRepository) : ViewModel() {
    private val _registrationStatus = mutableStateOf<DeviceRegistrationState>(DeviceRegistrationState.Idle)
    val registrationStatus: State<DeviceRegistrationState> = _registrationStatus

    fun registerDevice(context: Context) {
        val deviceId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val deviceName = Build.MODEL ?: "Android Device"

        viewModelScope.launch {
            _registrationStatus.value = DeviceRegistrationState.Loading
            val response = repository.registerDevice(DeviceRequest(deviceId, deviceName))
            _registrationStatus.value = if (response.isSuccessful){
                val message = response.body()?.message ?: "Empty response"
                DeviceRegistrationState.Success(message)
            } else {
                DeviceRegistrationState.Error("Registration failed: ${response.code()}")
            }
        }
    }
}