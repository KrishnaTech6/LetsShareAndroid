package com.krishna672.letsshare.network

import com.krishna672.letsshare.model.DeviceRequest
import com.krishna672.letsshare.model.DeviceResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface DeviceApiService {
    @POST("register")
    suspend fun registerDevice(@Body deviceInfo: DeviceRequest): Response<DeviceResponse>
}
