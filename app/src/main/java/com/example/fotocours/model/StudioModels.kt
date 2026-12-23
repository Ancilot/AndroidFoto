package com.example.fotocours.model

data class LocationBookingDto(
    val idLocation: Int?,
    val nameLocation: String?,
    val description: String?,
    val capacity: Int?,
    val topic: Int?,
    val status: String?
)

data class CreateBookingRequest(
    val clientId: Int,
    val photographerId: Int,
    val locationId: Int,
    val numberPeople: Int,
    val dateTimeStart: String,
    val dateTimeFinish: String,
    val propsId: Int? = null,
    val serviceIds: List<Int>? = null,
    val priceDate: String? = null
)

data class CreateBookingResponse(val idBooking: Int)
data class CancelBookingResponse(val cancelled: Boolean)
data class ActionCodeResponse(val actionCode: Int)
data class PriceResponse(val finishPrice: Double)