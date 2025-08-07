package com.krishna672.letsshare.repository

import com.krishna672.letsshare.model.DeviceRequest
import com.krishna672.letsshare.model.DeviceResponse
import com.krishna672.letsshare.network.DeviceApiService
import retrofit2.Response
import javax.inject.Inject

class DeviceRepository @Inject constructor(
    private val api: DeviceApiService)
{
    suspend fun registerDevice(device: DeviceRequest): Response<DeviceResponse> {
        return api.registerDevice(device)
    }
}