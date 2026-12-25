package com.example.fotocours.api

import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class AvailablePhotographerDto(
    val idPhotog: Int,
    val fio: String
)

data class ActivePropDto(
    val idProps: Int,
    val nameProps: String,
    val description: String?,
    val foto: String?,
    val status: String?,
    val price: Double?
)

data class ActiveServiceDto(
    val idServices: Int,
    val nameServices: String,
    val description: String?,
    val status: String?,
    val price: Double?
)

data class ClientBookingHistoryDto(
    val idBooking: Int?,
    val dateBooking: String?,
    val dateTimeStart: String?,
    val dateTimeFinish: String?,
    val stateB: String?,
    val numberPeople: Int?,
    val finishPrice: Double?,
    val idLocation: Int?,
    val nameLocation: String?,
    val idProps: Int?,
    val nameProps: String?,
    val idPhotog: Int?,
    val photographerFio: String?,
    val servicesList: String?
)

data class PhotographerBookingDto(
    val idBooking: Int?,
    val dayRu: String?,
    val bookingDate: String?,
    val timeStart: String?,
    val timeFinish: String?,
    val dateTimeStart: String?,
    val dateTimeFinish: String?,
    val stateB: String?,
    val numberPeople: Int?,
    val finishPrice: Double?,
    val idClient: Int?,
    val clientFio: String?,
    val idLocation: Int?,
    val nameLocation: String?,
    val idProps: Int?,
    val nameProps: String?,
    val servicesList: String?
)

data class CreateBookingRequest(
    val clientId: Int,
    val photographerId: Int,
    val locationId: Int,
    val numberPeople: Int,
    val dateTimeStart: String,
    val dateTimeFinish: String,
    val propsId: Int?,
    val serviceIds: List<Int>,
    val priceDate: String
)

data class CreateBookingResponse(
    val idBooking: Int
)

data class CancelBookingResponse(
    val cancelled: Boolean
)

data class CalculatePriceResponse(
    val price: Double
)

interface BookingApi {
    @GET("api/bookings/available-photographers")
    suspend fun getAvailablePhotographers(
        @Query("startAt") startAt: String,
        @Query("finishAt") finishAt: String
    ): List<AvailablePhotographerDto>

    @GET("api/bookings/props")
    suspend fun getActiveProps(
        @Query("priceDate") priceDate: String? = null
    ): List<ActivePropDto>

    @GET("api/bookings/services")
    suspend fun getActiveServices(
        @Query("priceDate") priceDate: String? = null
    ): List<ActiveServiceDto>

    @GET("api/bookings/calculate-price")
    suspend fun calculatePrice(
        @Query("locationId") locationId: Int,
        @Query("propsId") propsId: Int? = null,
        @Query("serviceIds") serviceIds: List<Int>? = null,
        @Query("priceDate") priceDate: String? = null
    ): CalculatePriceResponse

    @GET("api/bookings/history/{clientId}")
    suspend fun getClientHistory(
        @Path("clientId") clientId: Int
    ): List<ClientBookingHistoryDto>

    @GET("api/bookings/photographer/{photographerId}")
    suspend fun getPhotographerBookings(
        @Path("photographerId") photographerId: Int,
        @Query("dayRu") dayRu: String? = null,
        @Query("includeCancelled") includeCancelled: Boolean = true
    ): List<PhotographerBookingDto>

    @POST("api/bookings")
    suspend fun createBooking(
        @Body body: CreateBookingRequest
    ): CreateBookingResponse

    @POST("api/bookings/{id}/cancel")
    suspend fun cancelBooking(
        @Path("id") bookingId: Int
    ): CancelBookingResponse
}