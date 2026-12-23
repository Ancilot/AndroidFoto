package com.example.fotocours.network

import com.example.fotocours.model.ActionCodeResponse
import com.example.fotocours.model.CancelBookingResponse
import com.example.fotocours.model.CreateBookingRequest
import com.example.fotocours.model.CreateBookingResponse
import com.example.fotocours.model.LocationBookingDto
import com.example.fotocours.model.PriceResponse
import retrofit2.http.*
import retrofit2.http.*

interface StudioApi {
    @GET("api/locations")
    suspend fun getLocations(): List<LocationBookingDto>

    @GET("api/reports/available-locations")
    suspend fun getAvailableLocations(
        @Query("start") start: String,
        @Query("finish") finish: String,
        @Query("people") people: Int = 1
    ): List<LocationBookingDto>

    @GET("api/reports/calculate-price")
    suspend fun calculatePrice(
        @Query("locationId") locationId: Int,
        @Query("propsId") propsId: Int? = null,
        @Query("serviceIds") serviceIds: List<Int>? = null,
        @Query("priceDate") priceDate: String? = null
    ): PriceResponse

    @POST("api/bookings")
    suspend fun createBooking(@Body request: CreateBookingRequest): CreateBookingResponse

    @POST("api/bookings/{id}/cancel")
    suspend fun cancelBooking(@Path("id") id: Int): CancelBookingResponse

    @DELETE("api/users/{id}")
    suspend fun deleteOrArchiveUser(@Path("id") id: Int): ActionCodeResponse
}