package com.example.fotocours.network

import com.example.fotocours.api.AuthApi
import com.example.fotocours.api.LocationApi
import com.example.fotocours.api.ScheduleApi
import com.example.fotocours.api.ServiceCatalogApi
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ApiClient {
    const val BASE_URL = "http://10.0.2.2:8080/" // эмулятор; для телефона — IP ПК в локальной сети

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy {
        retrofit.create(AuthApi::class.java)
    }

    val studioApi: StudioApi by lazy {
        retrofit.create(StudioApi::class.java)
    }

    val scheduleApi: ScheduleApi by lazy {
        retrofit.create(ScheduleApi::class.java)
    }

    val locationApi: LocationApi by lazy {
        retrofit.create(LocationApi::class.java)
    }

    val serviceCatalogApi: ServiceCatalogApi by lazy {
        retrofit.create(ServiceCatalogApi::class.java)
    }
}