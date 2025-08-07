package com.krishna672.letsshare.repository

import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import android.provider.Settings
import com.krishna672.letsshare.model.DeviceRequest
import com.krishna672.letsshare.model.DeviceResponse
import com.krishna672.letsshare.network.DeviceApiService
import com.krishna672.letsshare.service.ScreenCaptureService
import retrofit2.Response
import javax.inject.Inject

class DeviceRepository @Inject constructor(
    private val api: DeviceApiService
) {

    suspend fun registerDevice(device: DeviceRequest): Response<DeviceResponse> {
        return api.registerDevice(device)
    }

    fun startScreenSharing(context: Context, resultCode: Int, data: Intent) {
        val senderId = Settings.Secure.getString(context.contentResolver, Settings.Secure.ANDROID_ID)
        val intent = Intent(context, ScreenCaptureService::class.java).apply {
            putExtra("resultCode", resultCode)
            putExtra("data", data)
            putExtra("senderId", senderId)
        }
        context.startForegroundService(intent)
    }

    fun stopScreenSharing(context: Context) {
        val intent = Intent(context, ScreenCaptureService::class.java)
        context.stopService(intent)
    }
}
