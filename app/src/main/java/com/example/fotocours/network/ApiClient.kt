package com.example.fotocours.network

import com.example.fotocours.api.AuthApi
import com.example.fotocours.api.BookingApi
import com.example.fotocours.api.LocationApi
import com.example.fotocours.api.PortfolioApi
import com.example.fotocours.api.ScheduleApi
import com.example.fotocours.api.ServiceCatalogApi
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.ConcurrentHashMap

object ApiClient {
    const val BASE_URL = "http://192.168.0.103:8080/"

    private val cookieJar = InMemoryCookieJar()

    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .cookieJar(cookieJar)
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    val authApi: AuthApi by lazy { retrofit.create(AuthApi::class.java) }
    val studioApi: StudioApi by lazy { retrofit.create(StudioApi::class.java) }
    val scheduleApi: ScheduleApi by lazy { retrofit.create(ScheduleApi::class.java) }
    val locationApi: LocationApi by lazy { retrofit.create(LocationApi::class.java) }
    val serviceCatalogApi: ServiceCatalogApi by lazy { retrofit.create(ServiceCatalogApi::class.java) }
    val portfolioApi: PortfolioApi by lazy { retrofit.create(PortfolioApi::class.java) }
    val bookingApi: BookingApi by lazy { retrofit.create(BookingApi::class.java) }

    fun clearSession() {
        cookieJar.clear()
    }

    private class InMemoryCookieJar : CookieJar {
        private val store = ConcurrentHashMap<String, MutableList<Cookie>>()

        override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
            val hostCookies = store.computeIfAbsent(url.host) { mutableListOf() }
            synchronized(hostCookies) {
                cookies.forEach { newCookie ->
                    hostCookies.removeAll { it.name == newCookie.name }
                    hostCookies.add(newCookie)
                }
            }
        }

        override fun loadForRequest(url: HttpUrl): List<Cookie> {
            val hostCookies = store[url.host] ?: return emptyList()
            val now = System.currentTimeMillis()
            synchronized(hostCookies) {
                hostCookies.removeAll { it.expiresAt < now }
                return hostCookies.toList()
            }
        }

        fun clear() {
            store.clear()
        }
    }
}