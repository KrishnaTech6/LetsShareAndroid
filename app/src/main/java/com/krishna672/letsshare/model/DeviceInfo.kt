package com.krishna672.letsshare.model


data class DeviceRequest(
    val deviceId: String,
    val deviceName: String
)

data class DeviceResponse(
    val message: String
)