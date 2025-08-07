package com.krishna672.letsshare.di

import com.krishna672.letsshare.network.DeviceApiService
import com.krishna672.letsshare.repository.DeviceRepository
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.HiltAndroidApp
import dagger.hilt.components.SingletonComponent
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import javax.inject.Singleton


@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun providesRetrofit() = Retrofit.Builder()
        .baseUrl("http://10.0.2.2:8080/api/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides
    @Singleton
    fun providesDeviceApiService() = providesRetrofit().create(DeviceApiService::class.java)

    @Provides
    @Singleton
    fun provideDeviceRepository(api: DeviceApiService) = DeviceRepository(api)
}