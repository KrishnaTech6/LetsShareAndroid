package com.krishna672

sealed class DeviceRegistrationState {
    object Idle : DeviceRegistrationState()
    object Loading : DeviceRegistrationState()
    data class Success(val message: String) : DeviceRegistrationState()
    data class Error(val message: String) : DeviceRegistrationState()
}
