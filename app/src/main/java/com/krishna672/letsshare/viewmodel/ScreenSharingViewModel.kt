package com.krishna672.letsshare.viewmodel

import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjection
import androidx.lifecycle.ViewModel
import com.krishna672.letsshare.repository.DeviceRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class ScreenSharingViewModel @Inject constructor(
    private val repository: DeviceRepository
) : ViewModel() {

    fun startScreenSharing(context: Context, resultCode: Int, data: Intent) {
        repository.startScreenSharing(context, resultCode, data)
    }

    fun stopScreenSharing(context: Context) {
        repository.stopScreenSharing(context = context)
    }
}